package com.example.game

import kotlin.math.min
import kotlin.random.Random

data class EnemySpawnSpec(
    val type: EnemyType,
    val xNorm: Float,
    val delaySeconds: Float
)

object WaveDirector {

    fun hpScaleForWave(wave: Int): Float = 1f + (wave - 1) * 0.20f

    fun speedScaleForWave(wave: Int): Float = min(2.15f, 1f + (wave - 1) * 0.065f)

    fun fireRateScaleForWave(wave: Int): Float = min(1.85f, 1f + (wave - 1) * 0.05f)

    fun isBossWave(wave: Int): Boolean = wave >= 5 && wave % 5 == 0

    fun buildWaveQueue(wave: Int, random: Random = Random): ArrayDeque<EnemySpawnSpec> {
        val queue = ArrayDeque<EnemySpawnSpec>()
        val spawnIntervalScale = (1f - (wave - 1) * 0.045f).coerceAtLeast(0.45f)

        if (isBossWave(wave)) {
            queue.addLast(
                EnemySpawnSpec(
                    type = EnemyType.BOSS,
                    xNorm = 0.5f,
                    delaySeconds = 0.8f
                )
            )
            // Add flanking escorts during boss fight
            val escortCount = 4 + (wave / 5) * 2
            for (i in 0 until escortCount) {
                val type = if (i % 2 == 0) EnemyType.SCOUT else EnemyType.RAIDER
                queue.addLast(
                    EnemySpawnSpec(
                        type = type,
                        xNorm = if (i % 2 == 0) 0.18f else 0.82f,
                        delaySeconds = 2.6f * spawnIntervalScale
                    )
                )
            }
            return queue
        }

        val totalEnemies = (7 + wave * 3).coerceAtMost(36)
        for (i in 0 until totalEnemies) {
            val type = pickEnemyType(wave, i, random)
            val xNorm = when (type) {
                EnemyType.SCOUT -> 0.14f + (i % 5) * 0.18f
                EnemyType.RAIDER -> 0.2f + random.nextFloat() * 0.6f
                EnemyType.CRUISER -> if (i % 2 == 0) 0.28f else 0.72f
                EnemyType.STRIKER -> 0.15f + random.nextFloat() * 0.7f
                EnemyType.BOSS -> 0.5f
            }.coerceIn(0.12f, 0.88f)

            val baseDelay = when (type) {
                EnemyType.SCOUT -> 0.72f
                EnemyType.RAIDER -> 0.95f
                EnemyType.CRUISER -> 1.45f
                EnemyType.STRIKER -> 1.05f
                EnemyType.BOSS -> 1.5f
            }
            queue.addLast(
                EnemySpawnSpec(
                    type = type,
                    xNorm = xNorm,
                    delaySeconds = (baseDelay * spawnIntervalScale).coerceAtLeast(0.32f)
                )
            )
        }
        return queue
    }

    private fun pickEnemyType(wave: Int, index: Int, random: Random): EnemyType {
        val roll = random.nextFloat()
        return when {
            wave == 1 -> EnemyType.SCOUT
            wave == 2 -> if (index % 3 == 2 || roll < 0.35f) EnemyType.RAIDER else EnemyType.SCOUT
            wave == 3 -> when {
                index % 5 == 4 -> EnemyType.CRUISER
                roll < 0.42f -> EnemyType.RAIDER
                else -> EnemyType.SCOUT
            }
            wave == 4 -> when {
                roll < 0.22f -> EnemyType.STRIKER
                roll < 0.40f -> EnemyType.CRUISER
                roll < 0.70f -> EnemyType.RAIDER
                else -> EnemyType.SCOUT
            }
            else -> when {
                roll < 0.25f -> EnemyType.STRIKER
                roll < 0.48f -> EnemyType.CRUISER
                roll < 0.76f -> EnemyType.RAIDER
                else -> EnemyType.SCOUT
            }
        }
    }
}
