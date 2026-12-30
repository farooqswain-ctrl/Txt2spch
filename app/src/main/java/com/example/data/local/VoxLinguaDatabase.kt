package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [AudioClipEntity::class], version = 1, exportSchema = false)
abstract class VoxLinguaDatabase : RoomDatabase() {
    abstract fun audioClipDao(): AudioClipDao

    companion object {
        @Volatile
        private var instance: VoxLinguaDatabase? = null

        fun getInstance(context: Context): VoxLinguaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoxLinguaDatabase::class.java,
                    "voxlingua.db",
                ).build().also { instance = it }
            }
    }
}
