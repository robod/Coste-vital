package com.costevital.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    @Query("SELECT * FROM subscriptions ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<SubscriptionItem>>

    @Query("SELECT * FROM subscriptions WHERE active = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeActive(): Flow<List<SubscriptionItem>>

    @Query("SELECT COUNT(*) FROM subscriptions WHERE active = 1")
    suspend fun countActive(): Int

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: Long): SubscriptionItem?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: SubscriptionItem): Long

    @Update
    suspend fun update(item: SubscriptionItem)

    @Delete
    suspend fun delete(item: SubscriptionItem)
}
