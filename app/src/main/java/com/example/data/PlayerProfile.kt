package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "قائد النجوم",
    val coins: Long = 0L,
    val fireRateLevel: Int = 1,
    val damageLevel: Int = 1,
    val highScore: Long = 0L,
    val highestWave: Int = 1,
    val totalEnemiesDestroyed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object WeaponSpecs {
    const val MAX_UPGRADE_LEVEL = 15

    fun fireRateCost(currentLevel: Int): Long {
        val lvl = currentLevel.coerceAtLeast(1)
        return 40L + (lvl - 1) * 35L + (lvl - 1L) * (lvl - 1L) * 8L
    }

    fun damageCost(currentLevel: Int): Long {
        val lvl = currentLevel.coerceAtLeast(1)
        return 50L + (lvl - 1) * 40L + (lvl - 1L) * (lvl - 1L) * 10L
    }

    fun fireIntervalSeconds(level: Int): Float {
        val lvl = level.coerceIn(1, MAX_UPGRADE_LEVEL)
        return (0.30f - (lvl - 1) * 0.015f).coerceAtLeast(0.085f)
    }

    fun shotsPerSecond(level: Int): Float {
        return 1f / fireIntervalSeconds(level)
    }

    fun cannonStreams(fireRateLevel: Int): Int {
        return when {
            fireRateLevel >= 10 -> 4
            fireRateLevel >= 6 -> 3
            fireRateLevel >= 3 -> 2
            else -> 1
        }
    }

    fun damagePerBolt(damageLevel: Int): Int {
        val lvl = damageLevel.coerceIn(1, MAX_UPGRADE_LEVEL)
        return 12 + (lvl - 1) * 7
    }
}
