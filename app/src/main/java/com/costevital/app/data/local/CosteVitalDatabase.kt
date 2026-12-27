package com.costevital.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ProfileConfig::class,
        PausedItem::class,
        SubscriptionItem::class,
        SavedEvent::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class CosteVitalDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun pausedItemDao(): PausedItemDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun savedEventDao(): SavedEventDao
}
