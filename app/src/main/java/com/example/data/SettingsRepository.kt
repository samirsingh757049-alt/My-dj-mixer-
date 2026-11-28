package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CrossfaderCurve
import com.example.model.DjSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.djSettingsDataStore by preferencesDataStore(name = "echobeat_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CROSSFADER_CURVE = stringPreferencesKey("crossfader_curve")
        val TEMPO_RANGE = floatPreferencesKey("tempo_range")
        val BUFFER_FRAMES = intPreferencesKey("buffer_frames")
        val AUTO_BPM = booleanPreferencesKey("auto_bpm_on_import")
        val JOG_SENSITIVITY = floatPreferencesKey("jog_sensitivity")
        val PURE_AMOLED = booleanPreferencesKey("pure_amoled_black")
        val HAPTIC = booleanPreferencesKey("haptic_feedback")
        val SPLIT_CUE = booleanPreferencesKey("split_headphone_cue")
    }

    val settingsFlow: Flow<DjSettings> = context.djSettingsDataStore.data.map { prefs ->
        val curveName = prefs[Keys.CROSSFADER_CURVE] ?: CrossfaderCurve.CONSTANT_POWER.name
        val curve = runCatching { CrossfaderCurve.valueOf(curveName) }
            .getOrDefault(CrossfaderCurve.CONSTANT_POWER)
        DjSettings(
            crossfaderCurve = curve,
            tempoRangePercent = prefs[Keys.TEMPO_RANGE] ?: 16f,
            bufferFrames = prefs[Keys.BUFFER_FRAMES] ?: 1024,
            autoBpmOnImport = prefs[Keys.AUTO_BPM] ?: true,
            jogSensitivity = prefs[Keys.JOG_SENSITIVITY] ?: 1.0f,
            pureAmoledBlack = prefs[Keys.PURE_AMOLED] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC] ?: true,
            splitHeadphoneCue = prefs[Keys.SPLIT_CUE] ?: false
        )
    }

    suspend fun saveSettings(settings: DjSettings) {
        context.djSettingsDataStore.edit { prefs ->
            prefs[Keys.CROSSFADER_CURVE] = settings.crossfaderCurve.name
            prefs[Keys.TEMPO_RANGE] = settings.tempoRangePercent
            prefs[Keys.BUFFER_FRAMES] = settings.bufferFrames
            prefs[Keys.AUTO_BPM] = settings.autoBpmOnImport
            prefs[Keys.JOG_SENSITIVITY] = settings.jogSensitivity
            prefs[Keys.PURE_AMOLED] = settings.pureAmoledBlack
            prefs[Keys.HAPTIC] = settings.hapticFeedback
            prefs[Keys.SPLIT_CUE] = settings.splitHeadphoneCue
        }
    }
}
