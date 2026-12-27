package com.costevital.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedEventDao {

    @Query("SELECT * FROM saved_events ORDER BY savedAtEpochMs DESC")
    fun observeAll(): Flow<List<SavedEvent>>

    @Query("SELECT IFNULL(SUM(amountSaved), 0.0) FROM saved_events")
    fun observeTotalSaved(): Flow<Double>

    @Query("SELECT IFNULL(SUM(amountSaved), 0.0) FROM saved_events WHERE savedAtEpochMs >= :sinceEpochMs")
    fun observeSavedSince(sinceEpochMs: Long): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: SavedEvent): Long

    @Query("SELECT IFNULL(SUM(amountSaved), 0.0) FROM saved_events WHERE savedAtEpochMs >= :startMs AND savedAtEpochMs < :endMs")
    suspend fun totalSavedBetween(startMs: Long, endMs: Long): Double
}
