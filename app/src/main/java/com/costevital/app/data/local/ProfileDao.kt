package com.costevital.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {

    @Query("SELECT * FROM profile_config LIMIT 1")
    fun observe(): Flow<ProfileConfig?>

    @Query("SELECT * FROM profile_config LIMIT 1")
    suspend fun get(): ProfileConfig?

    @Upsert
    suspend fun upsert(profile: ProfileConfig)
}
