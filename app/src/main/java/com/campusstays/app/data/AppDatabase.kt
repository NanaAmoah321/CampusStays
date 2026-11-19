package com.campusstays.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Main Room Database configuration for Campus Stays.
 * Stores accommodation listings and persistent student profile settings locally in SQLite ("campus_stays.db").
 */
@Database(
    entities = [Accommodation::class, UserProfile::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    /** Data Access Object for accommodations table queries. */
    abstract fun accommodationDao(): AccommodationDao

    /** Data Access Object for user profile table queries. */
    abstract fun profileDao(): ProfileDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * Thread-safe Singleton factory method to instantiate or retrieve the AppDatabase instance.
         */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "campus_stays.db",
                )
                .fallbackToDestructiveMigration()
                .build().also { instance = it }
            }
    }
}


