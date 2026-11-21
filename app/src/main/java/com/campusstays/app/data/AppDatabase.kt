package com.campusstays.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Main Room Database configuration for Campus Stays.
 * Stores accommodation listings, student profile, and student reviews locally in SQLite ("campus_stays.db").
 *
 * MODIFICATION/ADDITION: Added Review::class entity and incremented database version to 3.
 */
@Database(
    entities = [Accommodation::class, UserProfile::class, Review::class],
    version = 5,
    exportSchema = false,
)

abstract class AppDatabase : RoomDatabase() {

    /** Data Access Object for accommodations table queries. */
    abstract fun accommodationDao(): AccommodationDao

    /** Data Access Object for user profile table queries. */
    abstract fun profileDao(): ProfileDao

    /**
     * MODIFICATION/ADDITION: Abstract getter for ReviewDao to access review queries.
     */
    abstract fun reviewDao(): ReviewDao

    companion object {
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accommodations ADD COLUMN syncState INTEGER NOT NULL DEFAULT 0")
            }
        }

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
                    // Preserve existing version 4 records; unknown versions fail safely.
                    .addMigrations(MIGRATION_4_5)
                    .build().also { instance = it }
            }
    }
}