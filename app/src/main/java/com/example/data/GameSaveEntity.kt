package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_save")
data class GameSaveEntity(
    @PrimaryKey val id: Int = 1,
    val currentNight: Int = 1,
    val highestNight: Int = 1,
    val totalMoney: Int = 0,
    val lifetimeEarnings: Int = 0,
    val activeNightProgress: Boolean = false,
    val savedClockMinutes: Float = 0f,
    val savedNightMoney: Int = 0,
    val savedHijaCalm: Float = 100f,
    val savedPowerOn: Boolean = true,
    val savedCoopMode: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val ringLightLevel: Int = 0,
    val nightlightLevel: Int = 0,
    val microphoneLevel: Int = 0,
    val doorLatchLevel: Int = 0,
    val lastSavedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "night_history")
data class NightHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nightNumber: Int,
    val earnedMoney: Int,
    val shadowsBanished: Int,
    val survived: Boolean,
    val coopMode: Boolean,
    val playedAt: Long = System.currentTimeMillis()
)
