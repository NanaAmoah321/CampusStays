package com.campusstays.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert

/** A role previously verified against Firestore, cached separately for each Firebase UID. */
@Entity(tableName = "account_role_cache")
data class AccountRoleCache(
    @PrimaryKey val uid: String,
    val role: String,
    val cachedAt: Long = System.currentTimeMillis(),
)

@Dao
interface AccountRoleCacheDao {
    @Query("SELECT * FROM account_role_cache WHERE uid = :uid LIMIT 1")
    suspend fun get(uid: String): AccountRoleCache?

    @Upsert
    suspend fun upsert(entry: AccountRoleCache)
}
