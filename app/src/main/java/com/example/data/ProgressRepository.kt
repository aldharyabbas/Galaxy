package com.example.data

import com.example.data.local.LocalPlayerDao
import com.example.data.local.LocalPlayerEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

interface ProgressRepository {
    val isOfflineMode: Boolean
    fun observeProfile(): Flow<PlayerProfile?>
    suspend fun ensureInitialized(): Result<Unit>
    suspend fun recordRunRewards(
        earnedCoins: Long,
        score: Long,
        waveReached: Int,
        enemiesDestroyed: Long
    ): Result<Unit>
    suspend fun upgradeFireRate(): Result<Unit>
    suspend fun upgradeDamage(): Result<Unit>
}

class CloudProgressRepository(
    private val firestoreRepository: PlayerProgressRepository,
    private val userId: String,
    private val displayName: String
) : ProgressRepository {
    override val isOfflineMode: Boolean = false

    override fun observeProfile(): Flow<PlayerProfile?> =
        firestoreRepository.observeProfile(userId)

    override suspend fun ensureInitialized(): Result<Unit> =
        firestoreRepository.ensureProfileExists(userId, displayName)

    override suspend fun recordRunRewards(
        earnedCoins: Long,
        score: Long,
        waveReached: Int,
        enemiesDestroyed: Long
    ): Result<Unit> = firestoreRepository.recordRunRewards(
        userId = userId,
        earnedCoins = earnedCoins,
        score = score,
        waveReached = waveReached,
        enemiesDestroyed = enemiesDestroyed
    )

    override suspend fun upgradeFireRate(): Result<Unit> =
        firestoreRepository.upgradeFireRate(userId)

    override suspend fun upgradeDamage(): Result<Unit> =
        firestoreRepository.upgradeDamage(userId)
}

class LocalProgressRepository(
    private val dao: LocalPlayerDao
) : ProgressRepository {
    override val isOfflineMode: Boolean = true

    override fun observeProfile(): Flow<PlayerProfile?> =
        dao.observeProfile().map { it?.toPlayerProfile() }

    override suspend fun ensureInitialized(): Result<Unit> = try {
        dao.insertIfAbsent(LocalPlayerEntity())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun recordRunRewards(
        earnedCoins: Long,
        score: Long,
        waveReached: Int,
        enemiesDestroyed: Long
    ): Result<Unit> = try {
        dao.recordRunRewards(earnedCoins, score, waveReached, enemiesDestroyed)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun upgradeFireRate(): Result<Unit> = try {
        dao.upgradeFireRate()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun upgradeDamage(): Result<Unit> = try {
        dao.upgradeDamage()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
