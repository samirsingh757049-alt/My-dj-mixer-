package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DeckId
import com.example.model.DjConsoleUiState
import com.example.model.DjScreen
import com.example.model.DjTrack
import com.example.ui.components.ConsoleSubScreenScaffold
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.ConsoleNavyDark
import com.example.ui.theme.ConsoleNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DjViewModel

@Composable
fun MusicLibraryScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, STUDIO, IMPORTED

    val filteredTracks = remember(state.libraryTracks, searchQuery, filterMode) {
        state.libraryTracks.filter { track ->
            val matchesFilter = when (filterMode) {
                "STUDIO" -> track.isBuiltIn
                "IMPORTED" -> !track.isBuiltIn
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                track.title.contains(searchQuery, ignoreCase = true) ||
                track.artist.contains(searchQuery, ignoreCase = true) ||
                track.genre.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    ConsoleSubScreenScaffold(
        title = "Music Library",
        subtitle = "${state.libraryTracks.size} Tracks · Instant Dual-Deck Loading",
        accentColor = NeonCyan,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() },
        trailingAction = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonPurple.copy(alpha = 0.25f))
                    .border(1.dp, NeonPurpleBright, RoundedCornerShape(10.dp))
                    .clickable { viewModel.navigateTo(DjScreen.FILE_IMPORT) }
                    .padding(horizontal = 10.dp)
                    .testTag("library_open_import_btn")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = "Import files", tint = NeonPurpleBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("IMPORT", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search tracks, artists, genres...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NeonCyan) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ConsoleBorderSubtle,
                    focusedContainerColor = ConsoleNavySurface,
                    unfocusedContainerColor = ConsoleNavySurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_field")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All Tracks", "STUDIO" to "Studio Packs", "IMPORTED" to "Imported").forEach { (key, label) ->
                    val active = filterMode == key
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) NeonCyan.copy(alpha = 0.22f) else ConsoleNavySurface)
                            .border(1.dp, if (active) NeonCyan else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable { filterMode = key }
                            .padding(horizontal = 14.dp)
                            .testTag("library_filter_${key.lowercase()}")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) NeonCyan else TextSecondary)
                    }
                }
            }

            if (filteredTracks.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = TextMuted, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No tracks found", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Import MP3, WAV, FLAC, or M4A files via File Manager.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTracks, key = { it.id }) { track ->
                        TrackLibraryCard(
                            track = track,
                            isLoadedA = state.deckA.track?.id == track.id,
                            isLoadedB = state.deckB.track?.id == track.id,
                            onLoadA = { viewModel.loadTrackToDeck(track, DeckId.A, returnToConsole = true) },
                            onLoadB = { viewModel.loadTrackToDeck(track, DeckId.B, returnToConsole = true) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackLibraryCard(
    track: DjTrack,
    isLoadedA: Boolean,
    isLoadedB: Boolean,
    onLoadA: () -> Unit,
    onLoadB: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ConsoleNavySurface.copy(alpha = 0.94f))
            .border(
                width = 1.dp,
                color = when {
                    isLoadedA -> NeonCyan
                    isLoadedB -> NeonMagenta
                    else -> ConsoleBorderSubtle
                },
                shape = RoundedCornerShape(16.dp)
            )
            .padding(10.dp)
            .testTag("track_card_${track.id}")
    ) {
        Image(
            painter = painterResource(id = track.artworkRes),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, NeonPurple.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.artist} · ${track.genre}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${"%.1f".format(track.bpm)} BPM",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = NeonCyan
                )
                Text(
                    text = track.musicalKey,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = NeonPurpleBright
                )
                Text(
                    text = formatTimeMs(track.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextMuted
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(64.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLoadedA) NeonCyan else NeonCyan.copy(alpha = 0.18f))
                    .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                    .clickable { onLoadA() }
                    .testTag("load_a_${track.id}")
            ) {
                Text(
                    text = if (isLoadedA) "ON A" else "DECK A",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLoadedA) Color.Black else NeonCyan,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(64.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLoadedB) NeonMagenta else NeonMagenta.copy(alpha = 0.18f))
                    .border(1.dp, NeonMagenta, RoundedCornerShape(8.dp))
                    .clickable { onLoadB() }
                    .testTag("load_b_${track.id}")
            ) {
                Text(
                    text = if (isLoadedB) "ON B" else "DECK B",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLoadedB) Color.Black else NeonMagenta,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Android File Manager Import Screen:
 * Uses zero-permission Storage Access Framework (OpenMultipleDocuments) to import real
 * MP3, WAV, FLAC, AAC, M4A, and OGG files, decode them to stereo PCM, detect BPM, and generate waveforms.
 */
@Composable
fun FileImportScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    var autoLoadTarget by remember { mutableStateOf<DeckId?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(uris, autoLoadDeck = autoLoadTarget)
        }
    }

    val importedTracks = remember(state.libraryTracks) {
        state.libraryTracks.filter { !it.isBuiltIn }
    }

    ConsoleSubScreenScaffold(
        title = "Android File Import",
        subtitle = "MP3 · WAV · M4A · FLAC · OGG · Auto BPM & Waveform",
        accentColor = NeonCyan,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Main Import Dropzone Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.94f))
                    .border(1.4.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Import Local Audio Tracks",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Select audio files directly from your Motorola File Manager or Downloads. EchoBeat decodes stereo PCM, detects real BPM, and builds scrubbable waveforms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))

                // Target Auto-Load Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(null to "Library Only", DeckId.A to "Load Deck A", DeckId.B to "Load Deck B").forEach { (target, label) ->
                        val active = autoLoadTarget == target
                        val color = when (target) {
                            DeckId.A -> NeonCyan
                            DeckId.B -> NeonMagenta
                            null -> NeonPurpleBright
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) color.copy(alpha = 0.24f) else ConsoleNavyDark)
                                .border(1.dp, if (active) color else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { autoLoadTarget = target }
                                .testTag("import_target_${target?.name?.lowercase() ?: "library"}")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else color)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    enabled = !state.isImportingFile,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("browse_android_files_btn")
                ) {
                    if (state.isImportingFile) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("ANALYZING AUDIO...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Filled.AudioFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("BROWSE ANDROID FILE MANAGER", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (!state.importStatusMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = state.importStatusMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = LedGreen
                    )
                }
            }

            // Imported Tracks List
            Text(
                text = "IMPORTED TRACKS (${importedTracks.size})",
                style = MaterialTheme.typography.titleSmall,
                color = NeonPurpleBright
            )

            if (importedTracks.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ConsoleNavyDark.copy(alpha = 0.75f))
                        .border(1.dp, ConsoleBorderSubtle, RoundedCornerShape(16.dp))
                ) {
                    Text(
                        text = "No local files imported yet. Tap Browse above to load songs from storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(importedTracks, key = { it.id }) { track ->
                        TrackLibraryCard(
                            track = track,
                            isLoadedA = state.deckA.track?.id == track.id,
                            isLoadedB = state.deckB.track?.id == track.id,
                            onLoadA = { viewModel.loadTrackToDeck(track, DeckId.A, returnToConsole = true) },
                            onLoadB = { viewModel.loadTrackToDeck(track, DeckId.B, returnToConsole = true) }
                        )
                    }
                }
            }
        }
    }
}
