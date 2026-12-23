package com.parcelbox.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ParcelEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ParcelDatabase : RoomDatabase() {
    abstract fun parcelDao(): ParcelDao

    companion object {
        private const val DB_NAME = "parcel_box.db"

        @Volatile
        private var instance: ParcelDatabase? = null

        fun getInstance(context: Context): ParcelDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParcelDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
    }
}
