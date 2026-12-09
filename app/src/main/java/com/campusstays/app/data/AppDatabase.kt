package com.campusstays.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Main Room Database configuration for Campus Stays.
 * Stores accommodation listings, student profile, student reviews and roommate preferences
 * locally in SQLite ("campus_stays.db").
 *
 * MODIFICATION/ADDITION: Added Review::class entity and incremented database version to 3.
 * MODIFICATION/ADDITION: Added RoommatePreference::class entity (Roommate Finder) and
 * incremented database version to 6, with MIGRATION_5_6 creating the new table.
 */
@Database(
    entities = [Accommodation::class, UserProfile::class, Review::class, RoommatePreference::class, AccountRoleCache::class],
    version = 11,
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

    /** Data Access Object for roommate preference queries (Roommate Finder). */
    abstract fun roommateDao(): RoommateDao

    /** UID-keyed cache of roles verified against Firestore. */
    abstract fun accountRoleCacheDao(): AccountRoleCacheDao

    companion object {
        /** Preserve version-3 listings while adding the photo resource column introduced in v4. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accommodations ADD COLUMN imageRes INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accommodations ADD COLUMN syncState INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Roommate Finder: creates the roommate_preferences table. */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Some existing version-5 databases were created without syncState.
                // Repair those databases without resetting accommodations or profiles.
                val hasSyncState = db.query("PRAGMA table_info(`accommodations`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndexOrThrow("name")
                    var found = false
                    while (cursor.moveToNext()) {
                        if (cursor.getString(nameIndex) == "syncState") {
                            found = true
                            break
                        }
                    }
                    found
                }
                if (!hasSyncState) {
                    db.execSQL("ALTER TABLE accommodations ADD COLUMN syncState INTEGER NOT NULL DEFAULT 0")
                }
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `roommate_preferences` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`lookingForRoommate` INTEGER NOT NULL, " +
                        "`roomSize` INTEGER NOT NULL, " +
                        "`myGender` TEXT NOT NULL, " +
                        "`roommateGender` TEXT NOT NULL, " +
                        "`studyTime` TEXT NOT NULL, " +
                        "`noiseLevel` TEXT NOT NULL, " +
                        "`budgetSplit` TEXT NOT NULL, " +
                        "`maxShare` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accommodations ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE accommodations ADD COLUMN isAvailable INTEGER NOT NULL DEFAULT 1")
            }
        }

        // Version 7 existed in two development variants. Preserve both databases.
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(accommodations)").use { cursor ->
                    val index = cursor.getColumnIndexOrThrow("name")
                    while (cursor.moveToNext()) columns.add(cursor.getString(index))
                }
                if ("ownerId" !in columns) {
                    db.execSQL("ALTER TABLE accommodations ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''")
                }
                if ("isAvailable" !in columns) {
                    db.execSQL("ALTER TABLE accommodations ADD COLUMN isAvailable INTEGER NOT NULL DEFAULT 1")
                }
                db.execSQL("DROP TABLE IF EXISTS recent_searches")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN role TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN accountUid TEXT NOT NULL DEFAULT ''")
            }
        }


        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS account_role_cache (" +
                        "uid TEXT NOT NULL, " +
                        "role TEXT NOT NULL, " +
                        "cachedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(uid))"
                )
                // Preserve roles already verified and stored in the existing local profile.
                db.execSQL(
                    "INSERT OR REPLACE INTO account_role_cache (uid, role, cachedAt) " +
                        "SELECT accountUid, role, CAST(strftime('%s','now') AS INTEGER) * 1000 " +
                        "FROM user_profile WHERE accountUid != '' AND role IN ('student','caretaker')"
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accommodations ADD COLUMN photoData TEXT NOT NULL DEFAULT ''")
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
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .build().also { instance = it }
            }
    }
}
