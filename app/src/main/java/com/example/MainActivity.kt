package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.DjScreen
import com.example.ui.screens.AiAutoDjScreen
import com.example.ui.screens.AudioEffectsScreen
import com.example.ui.screens.FileImportScreen
import com.example.ui.screens.MainConsoleScreen
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.RecordingStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StemSeparationScreen
import com.example.ui.screens.TenBandEqScreen
import com.example.ui.screens.VocalRemoverScreen
import com.example.ui.theme.EchoBeatTheme
import com.example.util.configureAppCheck
import com.example.viewmodel.DjViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Full-bleed edge-to-edge AMOLED dark system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // STEP 3: Mount EchoBeat Pro DJ Console UI
        setContent {
            EchoBeatTheme {
                EchoBeatApp()
            }
        }
    }
}

@Composable
fun EchoBeatApp(
    viewModel: DjViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Crossfade(
        targetState = state.currentScreen,
        animationSpec = tween(durationMillis = 180),
        label = "echobeat_screen_transition"
    ) { screen ->
        when (screen) {
            DjScreen.CONSOLE -> MainConsoleScreen(state = state, viewModel = viewModel)
            DjScreen.LIBRARY -> MusicLibraryScreen(state = state, viewModel = viewModel)
            DjScreen.FILE_IMPORT -> FileImportScreen(state = state, viewModel = viewModel)
            DjScreen.VOCAL_REMOVER -> VocalRemoverScreen(state = state, viewModel = viewModel)
            DjScreen.STEM_SEPARATION -> StemSeparationScreen(state = state, viewModel = viewModel)
            DjScreen.AI_AUTO_DJ -> AiAutoDjScreen(state = state, viewModel = viewModel)
            DjScreen.TEN_BAND_EQ -> TenBandEqScreen(state = state, viewModel = viewModel)
            DjScreen.AUDIO_EFFECTS -> AudioEffectsScreen(state = state, viewModel = viewModel)
            DjScreen.RECORDING_STUDIO -> RecordingStudioScreen(state = state, viewModel = viewModel)
            DjScreen.SETTINGS -> SettingsScreen(state = state, viewModel = viewModel)
        }
    }
}
