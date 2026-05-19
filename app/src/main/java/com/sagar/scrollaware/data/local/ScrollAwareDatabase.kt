package com.sagar.scrollaware.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.sagar.scrollaware.data.local.dao.UsageDao
import com.sagar.scrollaware.data.local.entities.*

@Database(
    entities = [
        ReelSessionEntity::class,
        InterventionEntity::class,
        UsageStatsEntity::class,
        GoalEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ScrollAwareDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao

    companion object {
        @Volatile
        private var INSTANCE: ScrollAwareDatabase? = null

        fun getDatabase(context: Context): ScrollAwareDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ScrollAwareDatabase::class.java,
                    "scrollaware_database"
                )
                .fallbackToDestructiveMigration() // For development; use migrations in production
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
