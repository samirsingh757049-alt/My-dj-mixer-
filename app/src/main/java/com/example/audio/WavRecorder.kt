package com.example.audio

import android.content.Context
import android.os.Environment
import com.example.model.RecordingItem
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Real-time stereo 16-bit 44.1kHz WAV recorder capturing the live DJ master mix.
 */
class WavRecorder(private val context: Context) {
    private var outputFile: File? = null
    private var outputStream: BufferedOutputStream? = null
    @Volatile private var totalDataBytes: Long = 0L
    @Volatile private var recordingActive = false

    val recordingsDir: File
        get() {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            return File(base, "EchoBeatRecordings").apply { if (!exists()) mkdirs() }
        }

    fun startRecording(): File {
        stopRecording()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(recordingsDir, "EchoBeat_Mix_$stamp.wav")
        val fos = FileOutputStream(file)
        val bos = BufferedOutputStream(fos, 32768)
        // Write 44-byte placeholder WAV header
        bos.write(ByteArray(44))
        outputFile = file
        outputStream = bos
        totalDataBytes = 0L
        recordingActive = true
        return file
    }

    fun writePcmChunk(interleavedShorts: ShortArray, sampleCount: Int) {
        if (!recordingActive) return
        val stream = outputStream ?: return
        val bytes = ByteArray(sampleCount * 2)
        var bIdx = 0
        for (i in 0 until sampleCount) {
            val s = interleavedShorts[i].toInt()
            bytes[bIdx++] = (s and 0xFF).toByte()
            bytes[bIdx++] = ((s ushr 8) and 0xFF).toByte()
        }
        try {
            stream.write(bytes)
            totalDataBytes += bytes.size
        } catch (_: Exception) {
            recordingActive = false
        }
    }

    fun stopRecording(): RecordingItem? {
        if (!recordingActive && outputStream == null) return null
        recordingActive = false
        val file = outputFile
        val dataSize = totalDataBytes
        try {
            outputStream?.flush()
            outputStream?.close()
        } catch (_: Exception) {
        } finally {
            outputStream = null
            outputFile = null
        }

        if (file == null || !file.exists()) return null

        // Patch RIFF / WAVE header with exact recorded byte lengths
        try {
            RandomAccessFile(file, "rw").use { raf ->
                raf.seek(0)
                raf.write(buildWavHeader(dataSize, sampleRate = 44100, channels = 2, bitsPerSample = 16))
            }
        } catch (_: Exception) {
            return null
        }

        val durationMs = (dataSize * 1000L) / (44100L * 2L * 2L)
        return RecordingItem(
            fileName = file.name,
            filePath = file.absolutePath,
            durationMs = durationMs,
            sizeBytes = file.length(),
            createdAtMs = file.lastModified()
        )
    }

    fun listRecordings(): List<RecordingItem> {
        val files = recordingsDir.listFiles { f -> f.isFile && f.name.endsWith(".wav") } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.map { f ->
            val pcmBytes = (f.length() - 44L).coerceAtLeast(0L)
            val durationMs = (pcmBytes * 1000L) / (44100L * 2L * 2L)
            RecordingItem(
                fileName = f.name,
                filePath = f.absolutePath,
                durationMs = durationMs,
                sizeBytes = f.length(),
                createdAtMs = f.lastModified()
            )
        }
    }

    fun readWavAsStereoPcm(filePath: String): ShortArray {
        val file = File(filePath)
        if (!file.exists() || file.length() <= 44) return ShortArray(0)
        val raw = file.readBytes()
        val dataBytes = raw.size - 44
        val shorts = ShortArray(dataBytes / 2)
        ByteBuffer.wrap(raw, 44, dataBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        return shorts
    }

    fun deleteRecording(filePath: String): Boolean {
        val f = File(filePath)
        return f.exists() && f.delete()
    }

    private fun buildWavHeader(
        pcmDataSize: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = channels * (bitsPerSample / 8)
        val totalSize = pcmDataSize + 36
        val buf = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(totalSize.toInt())
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM subchunk size
        buf.putShort(1.toShort()) // AudioFormat = 1 (PCM)
        buf.putShort(channels.toShort())
        buf.putInt(sampleRate)
        buf.putInt(byteRate)
        buf.putShort(blockAlign.toShort())
        buf.putShort(bitsPerSample.toShort())
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(pcmDataSize.toInt())
        return buf.array()
    }
}
