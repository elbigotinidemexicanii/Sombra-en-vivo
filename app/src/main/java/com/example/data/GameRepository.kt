package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

enum class AppLanguage(val code: String) {
    ES("es"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == "en") EN else ES
    }
}

data class GameSettings(
    val language: AppLanguage = AppLanguage.ES,
    val performanceMode60Fps: Boolean = true,
    val ps1VertexJitter: Boolean = true,
    val crtScanlines: Boolean = true,
    val musicVolume: Float = 0.72f,
    val sfxVolume: Float = 0.85f,
    val lookSensitivity: Float = 1.0f,
    val invertY: Boolean = false
)

class GameRepository(
    context: Context,
    private val dao: GameSaveDao
) {
    private val prefs = context.getSharedPreferences("sombra_settings_local", Context.MODE_PRIVATE)

    val saveFlow: Flow<GameSaveEntity?> = dao.observeSave()
    val historyFlow: Flow<List<NightHistoryEntity>> = dao.observeHistory()

    suspend fun getSaveOnce(): GameSaveEntity = dao.getSaveOnce() ?: GameSaveEntity()

    suspend fun upsertSave(save: GameSaveEntity) {
        dao.upsertSave(save.copy(lastSavedAt = System.currentTimeMillis()))
    }

    suspend fun recordHistory(
        nightNumber: Int,
        earnedMoney: Int,
        shadowsBanished: Int,
        survived: Boolean,
        coopMode: Boolean
    ) {
        dao.insertHistory(
            NightHistoryEntity(
                nightNumber = nightNumber,
                earnedMoney = earnedMoney,
                shadowsBanished = shadowsBanished,
                survived = survived,
                coopMode = coopMode
            )
        )
    }

    suspend fun resetAllProgress() {
        dao.clearSave()
        dao.clearHistory()
    }

    fun loadSettings(): GameSettings = GameSettings(
        language = AppLanguage.fromCode(prefs.getString("language", "es")),
        performanceMode60Fps = prefs.getBoolean("perf_60fps", true),
        ps1VertexJitter = prefs.getBoolean("ps1_jitter", true),
        crtScanlines = prefs.getBoolean("crt_scanlines", true),
        musicVolume = prefs.getFloat("music_vol", 0.72f),
        sfxVolume = prefs.getFloat("sfx_vol", 0.85f),
        lookSensitivity = prefs.getFloat("look_sens", 1.0f),
        invertY = prefs.getBoolean("invert_y", false)
    )

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putString("language", settings.language.code)
            .putBoolean("perf_60fps", settings.performanceMode60Fps)
            .putBoolean("ps1_jitter", settings.ps1VertexJitter)
            .putBoolean("crt_scanlines", settings.crtScanlines)
            .putFloat("music_vol", settings.musicVolume)
            .putFloat("sfx_vol", settings.sfxVolume)
            .putFloat("look_sens", settings.lookSensitivity)
            .putBoolean("invert_y", settings.invertY)
            .apply()
    }
}
