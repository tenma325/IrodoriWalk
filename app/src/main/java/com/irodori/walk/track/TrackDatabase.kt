package com.irodori.walk.track

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [TrackPoint::class], version = 1, exportSchema = false)
abstract class TrackDatabase : RoomDatabase() {
    abstract fun dao(): TrackDao

    companion object {
        @Volatile private var instance: TrackDatabase? = null

        fun get(context: Context): TrackDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrackDatabase::class.java,
                    "tracks.db",
                ).build().also { instance = it }
            }
    }
}
