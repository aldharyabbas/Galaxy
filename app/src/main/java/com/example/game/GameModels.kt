package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SolarGold

enum class GamePhase {
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class EnemyType {
    SCOUT,
    RAIDER,
    CRUISER,
    STRIKER,
    BOSS
}

enum class ParticleTone {
    CYAN,
    MAGENTA,
    GOLD,
    VIOLET,
    WHITE,
    RED
}

fun ParticleTone.toColor(): Color = when (this) {
    ParticleTone.CYAN -> ElectricCyan
    ParticleTone.MAGENTA -> PlasmaMagenta
    ParticleTone.GOLD -> SolarGold
    ParticleTone.VIOLET -> NebulaViolet
    ParticleTone.WHITE -> Color.White
    ParticleTone.RED -> AlertRed
}

data class PlayerState(
    var x: Float = 200f,
    var y: Float = 620f,
    var vxSmooth: Float = 0f,
    var hp: Int = 5,
    var maxHp: Int = 5,
    var invulnTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var fireCooldown: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var thrusterPhase: Float = 0f
)

data class EnemyEntity(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var baseX: Float,
    var vx: Float,
    var vy: Float,
    var hp: Float,
    val maxHp: Float,
    val radius: Float,
    var age: Float = 0f,
    var shootTimer: Float = 1.2f,
    var hitFlashTimer: Float = 0f,
    var stateTimer: Float = 0f,
    var lockedTargetX: Float = 0f,
    var isDiving: Boolean = false,
    var bossPhase: Int = 1,
    var bossBeamState: Int = 0,
    var bossBeamTimer: Float = 4.5f,
    var bossSpiralOffset: Float = 0f,
    val scoreValue: Long,
    val coinValue: Long
)

data class Projectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val damage: Float,
    val isPlayer: Boolean,
    val tier: Int = 1,
    var grazed: Boolean = false
)

data class CoinDrop(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val value: Long,
    var spinPhase: Float = 0f,
    var magnetized: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var life: Float,
    val maxLife: Float,
    val tone: ParticleTone,
    val isRing: Boolean = false,
    val isGlowing: Boolean = true
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    var life: Float,
    val maxLife: Float,
    val color: Color = SolarGold
)

data class Star(
    val xNorm: Float,
    var yNorm: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val alpha: Float,
    val tint: Color
)

enum class PowerUpType {
    TEMP_SHIELD,
    SPREAD_SHOT,
    SPEED_BOOST,
    BOMB
}

data class PowerUpDrop(
    var x: Float,
    var y: Float,
    val type: PowerUpType,
    var vx: Float = 0f,
    var vy: Float = 72f,
    var age: Float = 0f,
    var pulsePhase: Float = 0f,
    var magnetized: Boolean = false
)

data class BombShockwave(
    val x: Float,
    val y: Float,
    var radius: Float = 18f,
    var life: Float = 0.65f,
    val maxLife: Float = 0.65f
)

data class ShipAfterimage(
    val x: Float,
    val y: Float,
    val bankSmooth: Float,
    var life: Float,
    val maxLife: Float,
    val isSpeedBoost: Boolean
)

data class ShootingStar(
    var xNorm: Float,
    var yNorm: Float,
    val vxNorm: Float,
    val vyNorm: Float,
    val lengthDp: Float,
    var life: Float,
    val maxLife: Float,
    val tint: Color
)

data class WingTrailPoint(
    val leftX: Float,
    val rightX: Float,
    val y: Float,
    var life: Float,
    val maxLife: Float,
    val isSpeedBoost: Boolean,
    val isSpread: Boolean
)

data class ShrapnelShard(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    val angularVel: Float,
    val length: Float,
    var life: Float,
    val maxLife: Float,
    val tone: ParticleTone
)

data class BattleHudState(
    val phase: GamePhase = GamePhase.PLAYING,
    val wave: Int = 1,
    val score: Long = 0L,
    val coinsCollected: Long = 0L,
    val enemiesDestroyed: Long = 0L,
    val hp: Int = 5,
    val maxHp: Int = 5,
    val bombs: Int = 3,
    val maxBombs: Int = 3,
    val waveProgress: Float = 0f,
    val waveBannerTimer: Float = 2.2f,
    val isBossWave: Boolean = false,
    val bossHpFraction: Float? = null,
    val bossPhase: Int = 1,
    val fireRateLevel: Int = 1,
    val damageLevel: Int = 1,
    val comboMultiplier: Int = 1,
    val tempShieldSecondsLeft: Float = 0f,
    val spreadShotSecondsLeft: Float = 0f,
    val speedBoostSecondsLeft: Float = 0f
) {
    val hpColor: Color
        get() = when {
            hp <= 1 -> AlertRed
            hp <= 2 -> SolarGold
            else -> ElectricCyan
        }
}
