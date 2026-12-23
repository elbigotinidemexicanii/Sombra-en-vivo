package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameSaveDao {
    @Query("SELECT * FROM game_save WHERE id = 1 LIMIT 1")
    fun observeSave(): Flow<GameSaveEntity?>

    @Query("SELECT * FROM game_save WHERE id = 1 LIMIT 1")
    suspend fun getSaveOnce(): GameSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(save: GameSaveEntity)

    @Query("DELETE FROM game_save")
    suspend fun clearSave()

    @Query("SELECT * FROM night_history ORDER BY playedAt DESC LIMIT 12")
    fun observeHistory(): Flow<List<NightHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: NightHistoryEntity)

    @Query("DELETE FROM night_history")
    suspend fun clearHistory()
}
