package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.data.PlayerProfile
import com.example.data.WeaponSpecs
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_player_profile")
data class LocalPlayerEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "طيار محلي",
    val coins: Long = 0L,
    val fireRateLevel: Int = 1,
    val damageLevel: Int = 1,
    val highScore: Long = 0L,
    val highestWave: Int = 1,
    val totalEnemiesDestroyed: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toPlayerProfile(): PlayerProfile = PlayerProfile(
        id = "local_1",
        userId = "local_offline",
        displayName = displayName,
        coins = coins,
        fireRateLevel = fireRateLevel,
        damageLevel = damageLevel,
        highScore = highScore,
        highestWave = highestWave,
        totalEnemiesDestroyed = totalEnemiesDestroyed
    )
}

@Dao
interface LocalPlayerDao {
    @Query("SELECT * FROM local_player_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<LocalPlayerEntity?>

    @Query("SELECT * FROM local_player_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): LocalPlayerEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(profile: LocalPlayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: LocalPlayerEntity)

    @Transaction
    suspend fun recordRunRewards(
        earnedCoins: Long,
        score: Long,
        waveReached: Int,
        enemiesDestroyed: Long
    ) {
        val current = getProfileOnce() ?: LocalPlayerEntity()
        val updated = current.copy(
            coins = (current.coins + earnedCoins.coerceAtLeast(0L)).coerceAtMost(100_000_000L),
            highScore = maxOf(current.highScore, score.coerceAtLeast(0L)),
            highestWave = maxOf(current.highestWave, waveReached.coerceAtLeast(1)),
            totalEnemiesDestroyed = (current.totalEnemiesDestroyed + enemiesDestroyed.coerceAtLeast(0L)),
            updatedAtMillis = System.currentTimeMillis()
        )
        upsert(updated)
    }

    @Transaction
    suspend fun upgradeFireRate() {
        val current = getProfileOnce() ?: LocalPlayerEntity()
        check(current.fireRateLevel < WeaponSpecs.MAX_UPGRADE_LEVEL) {
            "تم الوصول للحد الأقصى لسرعة الإطلاق"
        }
        val cost = WeaponSpecs.fireRateCost(current.fireRateLevel)
        check(current.coins >= cost) { "رصيد العملات غير كافٍ" }
        upsert(
            current.copy(
                coins = current.coins - cost,
                fireRateLevel = current.fireRateLevel + 1,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    @Transaction
    suspend fun upgradeDamage() {
        val current = getProfileOnce() ?: LocalPlayerEntity()
        check(current.damageLevel < WeaponSpecs.MAX_UPGRADE_LEVEL) {
            "تم الوصول للحد الأقصى لقوة الضرر"
        }
        val cost = WeaponSpecs.damageCost(current.damageLevel)
        check(current.coins >= cost) { "رصيد العملات غير كافٍ" }
        upsert(
            current.copy(
                coins = current.coins - cost,
                damageLevel = current.damageLevel + 1,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }
}

@Database(entities = [LocalPlayerEntity::class], version = 1, exportSchema = false)
abstract class LocalPlayerDatabase : RoomDatabase() {
    abstract fun localPlayerDao(): LocalPlayerDao

    companion object {
        @Volatile
        private var INSTANCE: LocalPlayerDatabase? = null

        fun getInstance(context: Context): LocalPlayerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalPlayerDatabase::class.java,
                    "galaxy_guardian_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
