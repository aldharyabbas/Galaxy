package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class PlayerProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(userId)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(userId: String, displayName: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "قائد النجوم" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "coins" to 0L,
                    "fireRateLevel" to 1,
                    "damageLevel" to 1,
                    "highScore" to 0L,
                    "highestWave" to 1,
                    "totalEnemiesDestroyed" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordRunRewards(
        userId: String,
        earnedCoins: Long,
        score: Long,
        waveReached: Int,
        enemiesDestroyed: Long
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeCoins = earnedCoins.coerceAtLeast(0L)
            val safeScore = score.coerceAtLeast(0L)
            val safeWave = waveReached.coerceAtLeast(1)
            val safeKills = enemiesDestroyed.coerceAtLeast(0L)
            val docRef = db.collection("users").document(userId)

            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentCoins = (snapshot.get("coins") as? Number)?.toLong() ?: 0L
                val currentHighScore = (snapshot.get("highScore") as? Number)?.toLong() ?: 0L
                val currentHighestWave = (snapshot.get("highestWave") as? Number)?.toInt() ?: 1
                val currentKills = (snapshot.get("totalEnemiesDestroyed") as? Number)?.toLong() ?: 0L

                val updates = mapOf(
                    "coins" to (currentCoins + safeCoins).coerceAtMost(100_000_000L),
                    "highScore" to maxOf(currentHighScore, safeScore).coerceAtMost(1_000_000_000L),
                    "highestWave" to maxOf(currentHighestWave, safeWave).coerceAtMost(10_000),
                    "totalEnemiesDestroyed" to (currentKills + safeKills).coerceAtMost(100_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                transaction.update(docRef, updates)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upgradeFireRate(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(userId)

            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentCoins = (snapshot.get("coins") as? Number)?.toLong() ?: 0L
                val currentLevel = (snapshot.get("fireRateLevel") as? Number)?.toInt() ?: 1
                check(currentLevel < WeaponSpecs.MAX_UPGRADE_LEVEL) { "تم الوصول للحد الأقصى لسرعة الإطلاق" }
                val cost = WeaponSpecs.fireRateCost(currentLevel)
                check(currentCoins >= cost) { "رصيد العملات غير كافٍ" }

                transaction.update(
                    docRef,
                    mapOf(
                        "coins" to (currentCoins - cost),
                        "fireRateLevel" to (currentLevel + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upgradeDamage(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(userId)

            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentCoins = (snapshot.get("coins") as? Number)?.toLong() ?: 0L
                val currentLevel = (snapshot.get("damageLevel") as? Number)?.toInt() ?: 1
                check(currentLevel < WeaponSpecs.MAX_UPGRADE_LEVEL) { "تم الوصول للحد الأقصى لقوة الضرر" }
                val cost = WeaponSpecs.damageCost(currentLevel)
                check(currentCoins >= cost) { "رصيد العملات غير كافٍ" }

                transaction.update(
                    docRef,
                    mapOf(
                        "coins" to (currentCoins - cost),
                        "damageLevel" to (currentLevel + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
