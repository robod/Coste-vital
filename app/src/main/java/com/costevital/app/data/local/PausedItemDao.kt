package com.costevital.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PausedItemDao {

    @Query("SELECT * FROM paused_items ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<PausedItem>>

    @Query("SELECT * FROM paused_items WHERE status = :status ORDER BY createdAtEpochMs DESC")
    fun observeByStatus(status: PausedStatus): Flow<List<PausedItem>>

    @Query("SELECT COUNT(*) FROM paused_items WHERE status = :status")
    suspend fun countByStatus(status: PausedStatus): Int

    @Query("SELECT * FROM paused_items WHERE id = :id")
    suspend fun getById(id: Long): PausedItem?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: PausedItem): Long

    @Update
    suspend fun update(item: PausedItem)

    @Query("UPDATE paused_items SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: PausedStatus)

    @Delete
    suspend fun delete(item: PausedItem)
}
