package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HabitEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CadenceDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    companion object {
        const val DB_NAME = "cadence_local.db"

        @Volatile
        private var instance: CadenceDatabase? = null

        fun getInstance(context: Context): CadenceDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CadenceDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
        }
    }
}
