package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChallengeHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RiseDatabase : RoomDatabase() {
    abstract fun challengeHistoryDao(): ChallengeHistoryDao

    companion object {
        @Volatile
        private var instance: RiseDatabase? = null

        fun getInstance(context: Context): RiseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RiseDatabase::class.java,
                    "rise500_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
