package com.serenity.player.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [MediaEntity::class], version = 1, exportSchema = true)
abstract class SerenityDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao

    companion object {
        @Volatile
        private var instance: SerenityDatabase? = null

        fun getInstance(context: Context): SerenityDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SerenityDatabase::class.java,
                    "serenity-player.db"
                ).build().also { instance = it }
            }
    }
}
