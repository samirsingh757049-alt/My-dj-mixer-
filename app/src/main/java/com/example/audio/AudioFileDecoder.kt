package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.model.DjTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

/**
 * Decodes real local audio files (MP3, WAV, M4A, AAC, FLAC, OGG) imported via
 * Android Storage Access Framework (SAF) into 44.1kHz Stereo 16-bit PCM.
 */
object AudioFileDecoder {
    private const val TARGET_SAMPLE_RATE = 44100
    // Cap decoded length at 4.5 minutes to prevent OOM on mobile devices
    private const val MAX_OUTPUT_FRAMES = TARGET_SAMPLE_RATE * 270

    data class DecodedAudioResult(
        val track: DjTrack,
        val stereoPcm: ShortArray
    )

    suspend fun decodeFromUri(
        context: Context,
        uri: Uri,
        autoDetectBpm: Boolean = true
    ): DecodedAudioResult = withContext(Dispatchers.IO) {
        val (title, artist, metaDurationMs) = readMetadata(context, uri)

        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)

        var audioTrackIndex = -1
        var inputFormat: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) {
                audioTrackIndex = i
                inputFormat = format
                break
            }
        }

        if (audioTrackIndex < 0 || inputFormat == null) {
            extractor.release()
            throw IllegalArgumentException("Selected file does not contain a supported audio track.")
        }

        extractor.selectTrack(audioTrackIndex)
        val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
        var sourceSampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var sourceChannels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(inputFormat, null, null, 0)
        codec.start()

        val rawBytesOut = ByteArrayOutputStream(1024 * 512)
        val bufferInfo = MediaCodec.BufferInfo()
        var sawInputEos = false
        var sawOutputEos = false
        val maxRawBytes = MAX_OUTPUT_FRAMES * sourceChannels * 2L * 2L

        try {
            while (!sawOutputEos && rawBytesOut.size() < maxRawBytes) {
                if (!sawInputEos) {
                    val inIndex = codec.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        val inBuf = codec.getInputBuffer(inIndex)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIndex >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.get(chunk)
                            rawBytesOut.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFormat = codec.outputFormat
                        if (newFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sourceSampleRate = newFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            sourceChannels = newFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
            }
        } finally {
            codec.stop()
            codec.release()
            extractor.release()
        }

        val rawBytes = rawBytesOut.toByteArray()
        val shortBuf = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val rawSamples = ShortArray(shortBuf.remaining())
        shortBuf.get(rawSamples)

        val stereo44k = convertToStereo44100(rawSamples, sourceChannels, sourceSampleRate)
        if (stereo44k.isEmpty()) {
            throw IllegalStateException("Audio file decoded to empty PCM stream.")
        }

        val actualDurationMs = ((stereo44k.size / 2) * 1000L) / TARGET_SAMPLE_RATE
        val detectedBpm = if (autoDetectBpm) BpmDetector.detectBpm(stereo44k, TARGET_SAMPLE_RATE) else 124.0f
        val peaks = BpmDetector.extractWaveformPeaks(stereo44k, binCount = 260)

        val artworkCycle = listOf(
            R.drawable.img_cover_cyber_pulse_1795789869604,
            R.drawable.img_cover_crimson_bass_1795789871028,
            R.drawable.img_cover_neon_horizon_1795789871556,
            R.drawable.img_cover_solar_drop_1795789871885
        )
        val artRes = artworkCycle[kotlin.math.abs(uri.toString().hashCode()) % artworkCycle.size]

        val track = DjTrack(
            id = "import_${System.currentTimeMillis()}_${kotlin.math.abs(uri.hashCode())}",
            title = title,
            artist = artist,
            genre = "Imported Audio",
            bpm = detectedBpm,
            musicalKey = estimateKeyLabel(detectedBpm),
            durationMs = if (actualDurationMs > 0) actualDurationMs else metaDurationMs,
            energy = computeEnergy(peaks),
            artworkRes = artRes,
            waveformPeaks = peaks,
            isBuiltIn = false,
            sourceUri = uri.toString()
        )
        DecodedAudioResult(track, stereo44k)
    }

    private fun readMetadata(context: Context, uri: Uri): Triple<String, String, Long> {
        var title = ""
        var artist = "Local File"
        var durationMs = 0L

        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
            val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            if (!metaArtist.isNullOrBlank()) artist = metaArtist
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            retriever.release()
        } catch (_: Exception) {
            // Fall back to OpenableColumns display name
        }

        if (title.isBlank()) {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val rawName = cursor.getString(0).orEmpty()
                    title = rawName.substringBeforeLast('.')
                }
            }
        }
        if (title.isBlank()) title = "Imported Track"
        return Triple(title, artist, durationMs)
    }

    private fun convertToStereo44100(
        input: ShortArray,
        channels: Int,
        sourceRate: Int
    ): ShortArray {
        val ch = channels.coerceAtLeast(1)
        val srcFrames = input.size / ch
        if (srcFrames <= 0) return ShortArray(0)

        val ratio = sourceRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
        val outFrames = min(MAX_OUTPUT_FRAMES, (srcFrames / ratio).toInt())
        val output = ShortArray(outFrames * 2)

        for (i in 0 until outFrames) {
            val srcPos = i * ratio
            val f0 = srcPos.toInt().coerceIn(0, srcFrames - 1)
            val f1 = (f0 + 1).coerceAtMost(srcFrames - 1)
            val frac = (srcPos - f0).toFloat()

            val l0 = input[f0 * ch].toFloat()
            val l1 = input[f1 * ch].toFloat()
            val r0 = if (ch >= 2) input[f0 * ch + 1].toFloat() else l0
            val r1 = if (ch >= 2) input[f1 * ch + 1].toFloat() else l1

            output[i * 2] = (l0 + (l1 - l0) * frac).toInt().coerceIn(-32767, 32767).toShort()
            output[i * 2 + 1] = (r0 + (r1 - r0) * frac).toInt().coerceIn(-32767, 32767).toShort()
        }
        return output
    }

    private fun computeEnergy(peaks: List<Float>): Float {
        if (peaks.isEmpty()) return 0.7f
        return peaks.average().toFloat().coerceIn(0.25f, 1.0f)
    }

    private fun estimateKeyLabel(bpm: Float): String {
        val keys = listOf("8A · Am", "9A · Em", "10A · Bm", "11A · F#m", "6A · Gm", "7A · Dm")
        return keys[(bpm.toInt()) % keys.size]
    }
}
