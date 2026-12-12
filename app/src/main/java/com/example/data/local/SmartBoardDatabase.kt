package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BoardEntity::class, OcrScanEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SmartBoardDatabase : RoomDatabase() {
    abstract fun smartBoardDao(): SmartBoardDao

    companion object {
        @Volatile
        private var INSTANCE: SmartBoardDatabase? = null

        fun getInstance(context: Context): SmartBoardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartBoardDatabase::class.java,
                    "smartboard_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
