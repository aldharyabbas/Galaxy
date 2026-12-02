package com.example.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.audio.SoundEvent
import com.example.data.WeaponSpecs
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SolarGold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameEngine(
    private val onSoundEvent: (SoundEvent) -> Unit = {}
) {

    companion object {
        const val WORLD_WIDTH = 400f
        const val PLAYER_RADIUS = 18f
        const val MAX_BOMBS = 3
    }

    var worldHeight: Float = 780f
        private set

    val player = PlayerState()
    val enemies = mutableListOf<EnemyEntity>()
    val projectiles = mutableListOf<Projectile>()
    val coins = mutableListOf<CoinDrop>()
    val powerUps = mutableListOf<PowerUpDrop>()
    val bombShockwaves = mutableListOf<BombShockwave>()
    val afterimages = mutableListOf<ShipAfterimage>()
    val wingTrails = mutableListOf<WingTrailPoint>()
    val shrapnelShards = mutableListOf<ShrapnelShard>()
    val shootingStars = mutableListOf<ShootingStar>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()
    val stars = mutableListOf<Star>()

    var bombs: Int = MAX_BOMBS
        private set

    var screenShake: Float = 0f
        private set

    var playerHitFlashAlpha: Float = 0f
        private set

    var bombFlashAlpha: Float = 0f
        private set

    var screenShakeEnabled: Boolean = true

    var fireRateLevel: Int = 1
        private set

    var damageLevel: Int = 1
        private set

    var tempShieldTimer: Float = 0f
        private set

    var spreadShotTimer: Float = 0f
        private set

    var speedBoostTimer: Float = 0f
        private set

    val movementSpeedMultiplier: Float
        get() = if (speedBoostTimer > 0f) 1.45f else 1f

    var frameTick by mutableLongStateOf(0L)
        private set

    private val _hudState = MutableStateFlow(BattleHudState())
    val hudState: StateFlow<BattleHudState> = _hudState.asStateFlow()

    private val random = Random(System.currentTimeMillis())
    private var nextEnemyId = 1
    private var waveQueue = ArrayDeque<EnemySpawnSpec>()
    private var totalWaveEnemies = 1
    private var waveEnemiesDefeated = 0
    private var spawnTimer = 0f
    private var waveTransitionTimer = 0f
    private var exhaustTimer = 0f
    private var afterimageTimer = 0f
    private var wingTrailTimer = 0f
    private var shootingStarTimer = 1.6f
    private var grazeCooldown = 0f
    private var comboStreak = 0
    private var comboTimer = 0f

    init {
        initStars()
    }

    private fun initStars() {
        stars.clear()
        val colors = listOf(Color.White, ElectricCyan, NebulaViolet, SolarGold)
        repeat(80) { idx ->
            val layer = idx % 3
            stars.add(
                Star(
                    xNorm = random.nextFloat(),
                    yNorm = random.nextFloat(),
                    speedFactor = when (layer) {
                        0 -> 0.06f
                        1 -> 0.14f
                        else -> 0.28f
                    },
                    sizeDp = when (layer) {
                        0 -> 1.1f
                        1 -> 1.8f
                        else -> 2.6f
                    },
                    alpha = when (layer) {
                        0 -> 0.35f
                        1 -> 0.65f
                        else -> 0.95f
                    },
                    tint = colors[idx % colors.size]
                )
            )
        }
    }

    fun updateViewport(widthPx: Float, heightPx: Float) {
        if (widthPx <= 0f || heightPx <= 0f) return
        val newHeight = WORLD_WIDTH * (heightPx / widthPx)
        val oldHeight = worldHeight
        worldHeight = newHeight
        if (oldHeight > 0f && abs(newHeight - oldHeight) > 1f) {
            player.y = (player.y / oldHeight * newHeight).coerceIn(100f, newHeight - 52f)
        }
    }

    fun startNewRun(fireRateLevel: Int, damageLevel: Int) {
        this.fireRateLevel = fireRateLevel.coerceIn(1, WeaponSpecs.MAX_UPGRADE_LEVEL)
        this.damageLevel = damageLevel.coerceIn(1, WeaponSpecs.MAX_UPGRADE_LEVEL)

        enemies.clear()
        projectiles.clear()
        coins.clear()
        powerUps.clear()
        bombShockwaves.clear()
        afterimages.clear()
        wingTrails.clear()
        shrapnelShards.clear()
        shootingStars.clear()
        particles.clear()
        floatingTexts.clear()

        player.x = WORLD_WIDTH * 0.5f
        player.y = (worldHeight - 110f).coerceAtLeast(320f)
        player.vxSmooth = 0f
        player.hp = 5
        player.maxHp = 5
        player.invulnTimer = 1.0f
        player.hitFlashTimer = 0f
        player.fireCooldown = 0f
        player.muzzleFlashTimer = 0f

        bombs = MAX_BOMBS
        screenShake = 0f
        playerHitFlashAlpha = 0f
        bombFlashAlpha = 0f
        tempShieldTimer = 0f
        spreadShotTimer = 0f
        speedBoostTimer = 0f
        grazeCooldown = 0f
        comboStreak = 0
        comboTimer = 0f
        exhaustTimer = 0f
        afterimageTimer = 0f
        wingTrailTimer = 0f
        shootingStarTimer = 1.4f
        nextEnemyId = 1

        _hudState.value = BattleHudState(
            phase = GamePhase.PLAYING,
            wave = 1,
            score = 0L,
            coinsCollected = 0L,
            enemiesDestroyed = 0L,
            hp = player.hp,
            maxHp = player.maxHp,
            bombs = bombs,
            maxBombs = MAX_BOMBS,
            waveProgress = 0f,
            waveBannerTimer = 2.1f,
            isBossWave = false,
            bossHpFraction = null,
            bossPhase = 1,
            fireRateLevel = this.fireRateLevel,
            damageLevel = this.damageLevel,
            comboMultiplier = 1,
            tempShieldSecondsLeft = 0f,
            spreadShotSecondsLeft = 0f,
            speedBoostSecondsLeft = 0f
        )

        startWave(1)
        frameTick++
    }

    private fun startWave(wave: Int) {
        waveQueue = WaveDirector.buildWaveQueue(wave, random)
        totalWaveEnemies = waveQueue.size.coerceAtLeast(1)
        waveEnemiesDefeated = 0
        spawnTimer = 0.5f
        waveTransitionTimer = 0f
        val hud = _hudState.value
        _hudState.value = hud.copy(
            wave = wave,
            waveProgress = 0f,
            waveBannerTimer = 2.2f,
            isBossWave = WaveDirector.isBossWave(wave),
            bossHpFraction = null
        )
        onSoundEvent(SoundEvent.WAVE_START)
    }

    fun setPaused(paused: Boolean) {
        val current = _hudState.value
        if (current.phase == GamePhase.GAME_OVER) return
        _hudState.value = current.copy(
            phase = if (paused) GamePhase.PAUSED else GamePhase.PLAYING
        )
    }

    fun movePlayerBy(dxWorld: Float, dyWorld: Float) {
        if (_hudState.value.phase != GamePhase.PLAYING) return
        val mult = movementSpeedMultiplier
        val scaledDx = dxWorld * mult
        val scaledDy = dyWorld * mult
        val marginX = 26f
        val minY = 96f
        val maxY = (worldHeight - 48f).coerceAtLeast(minY + 40f)
        player.x = (player.x + scaledDx).coerceIn(marginX, WORLD_WIDTH - marginX)
        player.y = (player.y + scaledDy).coerceIn(minY, maxY)
        player.vxSmooth = (player.vxSmooth * 0.55f + scaledDx * 1.9f).coerceIn(-34f, 34f)
    }

    fun launchBomb(): Boolean {
        val currentHud = _hudState.value
        if (currentHud.phase != GamePhase.PLAYING || bombs <= 0) return false

        bombs = (bombs - 1).coerceIn(0, MAX_BOMBS)
        bombShockwaves.add(BombShockwave(x = player.x, y = player.y))
        bombFlashAlpha = 0.40f
        player.invulnTimer = maxOf(player.invulnTimer, 0.85f)
        if (screenShakeEnabled) {
            screenShake = 13f
        }
        onSoundEvent(SoundEvent.BOSS_EXPLOSION)

        // Vaporize all active enemy projectiles into golden sparks
        val pIter = projectiles.iterator()
        while (pIter.hasNext()) {
            val proj = pIter.next()
            if (!proj.isPlayer) {
                spawnSparks(proj.x, proj.y, ParticleTone.GOLD, 2)
                pIter.remove()
            }
        }

        // Destroy standard enemies and deal massive tactical damage (plus beam interrupt) to Bosses
        val eIter = enemies.iterator()
        while (eIter.hasNext()) {
            val enemy = eIter.next()
            if (enemy.type == EnemyType.BOSS) {
                val bombDamage = maxOf(220f, enemy.maxHp * 0.28f)
                enemy.hp -= bombDamage
                enemy.hitFlashTimer = 0.22f
                if (enemy.bossBeamState == 1) {
                    enemy.bossBeamState = 0
                    enemy.bossBeamTimer = 3.6f
                }
                spawnExplosion(enemy.x, enemy.y, ParticleTone.GOLD, 18)
                if (enemy.hp <= 0f) {
                    onEnemyDestroyed(enemy)
                    eIter.remove()
                }
            } else {
                onEnemyDestroyed(enemy)
                eIter.remove()
            }
        }

        spawnExplosion(player.x, player.y, ParticleTone.GOLD, 28)
        floatingTexts.add(
            FloatingText(
                x = player.x,
                y = (player.y - 34f).coerceAtLeast(80f),
                text = "انفجار فائق!",
                life = 1.15f,
                maxLife = 1.15f,
                color = SolarGold
            )
        )

        _hudState.value = _hudState.value.copy(bombs = bombs)
        frameTick++
        return true
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        val hud = _hudState.value

        val starSpeedMult = when {
            hud.phase != GamePhase.PLAYING -> 0.25f
            speedBoostTimer > 0f -> 1.95f
            else -> 1f
        }
        for (i in stars.indices) {
            val s = stars[i]
            s.yNorm += s.speedFactor * starSpeedMult * dt
            if (s.yNorm > 1f) s.yNorm -= 1f
        }

        // Occasional diagonal shooting stars across deep space
        shootingStarTimer -= dt
        if (shootingStarTimer <= 0f) {
            shootingStarTimer = if (speedBoostTimer > 0f) 1.1f + random.nextFloat() * 1.2f else 2.4f + random.nextFloat() * 2.2f
            val fromLeft = random.nextBoolean()
            val startX = if (fromLeft) random.nextFloat() * 0.6f else 0.4f + random.nextFloat() * 0.6f
            val vxNorm = (if (fromLeft) 1f else -1f) * (0.45f + random.nextFloat() * 0.35f)
            val tint = if (random.nextBoolean()) ElectricCyan else Color.White
            shootingStars.add(
                ShootingStar(
                    xNorm = startX,
                    yNorm = random.nextFloat() * 0.42f,
                    vxNorm = vxNorm,
                    vyNorm = 0.55f + random.nextFloat() * 0.35f,
                    lengthDp = 26f + random.nextFloat() * 22f,
                    life = 0.55f,
                    maxLife = 0.55f,
                    tint = tint
                )
            )
        }
        val ssIter = shootingStars.iterator()
        while (ssIter.hasNext()) {
            val st = ssIter.next()
            st.life -= dt
            if (st.life <= 0f) {
                ssIter.remove()
            } else {
                st.xNorm += st.vxNorm * dt
                st.yNorm += st.vyNorm * dt
            }
        }

        if (hud.phase != GamePhase.PLAYING) {
            frameTick++
            return
        }

        screenShake = if (screenShakeEnabled) {
            (screenShake - dt * 18f).coerceAtLeast(0f)
        } else {
            0f
        }
        if (playerHitFlashAlpha > 0f) {
            playerHitFlashAlpha = (playerHitFlashAlpha - dt * 2.1f).coerceAtLeast(0f)
        }
        if (bombFlashAlpha > 0f) {
            bombFlashAlpha = (bombFlashAlpha - dt * 1.45f).coerceAtLeast(0f)
        }
        if (grazeCooldown > 0f) {
            grazeCooldown = (grazeCooldown - dt).coerceAtLeast(0f)
        }

        player.vxSmooth *= (1f - (dt * 10f).coerceAtMost(0.9f))
        player.thrusterPhase += dt * 18f
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.hitFlashTimer > 0f) player.hitFlashTimer = (player.hitFlashTimer - dt).coerceAtLeast(0f)
        if (player.muzzleFlashTimer > 0f) player.muzzleFlashTimer = (player.muzzleFlashTimer - dt).coerceAtLeast(0f)

        // Thruster plasma exhaust trail particles
        exhaustTimer -= dt
        if (exhaustTimer <= 0f) {
            exhaustTimer = if (speedBoostTimer > 0f) 0.028f else 0.045f
            val tone = when {
                speedBoostTimer > 0f -> ParticleTone.GOLD
                spreadShotTimer > 0f -> ParticleTone.MAGENTA
                else -> ParticleTone.CYAN
            }
            particles.add(
                Particle(
                    x = player.x + (random.nextFloat() - 0.5f) * 8f,
                    y = player.y + 18f,
                    vx = (random.nextFloat() - 0.5f) * 18f,
                    vy = (if (speedBoostTimer > 0f) 135f else 85f) + random.nextFloat() * 45f,
                    radius = if (speedBoostTimer > 0f) 2.5f else 2.1f,
                    life = 0.22f,
                    maxLife = 0.22f,
                    tone = tone
                )
            )
        }

        // Luminous fighter afterimage silhouettes during Speed Boost or sharp banking
        afterimageTimer -= dt
        if ((speedBoostTimer > 0f || abs(player.vxSmooth) > 7f) && afterimageTimer <= 0f) {
            afterimageTimer = if (speedBoostTimer > 0f) 0.036f else 0.055f
            afterimages.add(
                ShipAfterimage(
                    x = player.x,
                    y = player.y,
                    bankSmooth = player.vxSmooth,
                    life = 0.20f,
                    maxLife = 0.20f,
                    isSpeedBoost = speedBoostTimer > 0f
                )
            )
            if (afterimages.size > 6) {
                afterimages.removeAt(0)
            }
        }
        val aIter = afterimages.iterator()
        while (aIter.hasNext()) {
            val ghost = aIter.next()
            ghost.life -= dt
            if (ghost.life <= 0f) aIter.remove()
        }

        // Continuous wingtip energy ribbons
        wingTrailTimer -= dt
        if (wingTrailTimer <= 0f) {
            wingTrailTimer = 0.022f
            val bankScale = (1f - abs(player.vxSmooth) / 90f).coerceIn(0.74f, 1f)
            val halfSpan = PLAYER_RADIUS * 1.12f * bankScale
            wingTrails.add(
                WingTrailPoint(
                    leftX = player.x - halfSpan,
                    rightX = player.x + halfSpan,
                    y = player.y + PLAYER_RADIUS * 0.65f,
                    life = 0.24f,
                    maxLife = 0.24f,
                    isSpeedBoost = speedBoostTimer > 0f,
                    isSpread = spreadShotTimer > 0f
                )
            )
            if (wingTrails.size > 14) {
                wingTrails.removeAt(0)
            }
        }
        val wtIter = wingTrails.iterator()
        while (wtIter.hasNext()) {
            val pt = wtIter.next()
            pt.life -= dt
            if (pt.life <= 0f) wtIter.remove()
        }

        if (tempShieldTimer > 0f) {
            tempShieldTimer = (tempShieldTimer - dt).coerceAtLeast(0f)
        }
        if (spreadShotTimer > 0f) {
            spreadShotTimer = (spreadShotTimer - dt).coerceAtLeast(0f)
        }
        if (speedBoostTimer > 0f) {
            speedBoostTimer = (speedBoostTimer - dt).coerceAtLeast(0f)
        }

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                comboStreak = 0
            }
        }

        if (hud.waveBannerTimer > 0f) {
            _hudState.value = _hudState.value.copy(
                waveBannerTimer = (hud.waveBannerTimer - dt).coerceAtLeast(0f)
            )
        }

        // Player auto-fire (boosted during Speed Boost!)
        player.fireCooldown -= dt
        if (player.fireCooldown <= 0f) {
            firePlayerWeapons()
            val baseInterval = WeaponSpecs.fireIntervalSeconds(fireRateLevel)
            player.fireCooldown = if (speedBoostTimer > 0f) baseInterval * 0.65f else baseInterval
        }

        if (waveQueue.isNotEmpty()) {
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                val spec = waveQueue.removeFirst()
                spawnEnemy(spec, _hudState.value.wave)
                spawnTimer = waveQueue.firstOrNull()?.delaySeconds ?: 0f
            }
        } else if (enemies.isEmpty()) {
            waveTransitionTimer += dt
            if (waveTransitionTimer >= 1.15f) {
                val finishedWave = _hudState.value.wave
                val nextWave = finishedWave + 1
                val clearCoins = (5L + finishedWave * 2L).coerceAtMost(25L)
                val currentHudForBonus = _hudState.value
                _hudState.value = currentHudForBonus.copy(
                    coinsCollected = currentHudForBonus.coinsCollected + clearCoins,
                    score = currentHudForBonus.score + finishedWave * 100L
                )
                floatingTexts.add(
                    FloatingText(
                        x = WORLD_WIDTH * 0.5f,
                        y = (player.y - 44f).coerceAtLeast(120f),
                        text = "موجة مكتملة! +$clearCoins",
                        life = 1.25f,
                        maxLife = 1.25f,
                        color = SolarGold
                    )
                )
                if (WaveDirector.isBossWave(finishedWave) && player.hp < player.maxHp) {
                    player.hp++
                    floatingTexts.add(
                        FloatingText(
                            x = player.x,
                            y = player.y - 26f,
                            text = "+1 درع",
                            life = 1.2f,
                            maxLife = 1.2f,
                            color = EmeraldShield
                        )
                    )
                }
                startWave(nextWave)
            }
        }

        updateEnemies(dt, _hudState.value.wave)
        updateProjectiles(dt)
        updateCoins(dt)
        updatePowerUps(dt)
        updateBombShockwaves(dt)
        updateShrapnel(dt)
        updateParticles(dt)
        updateFloatingTexts(dt)

        val boss = enemies.firstOrNull { it.type == EnemyType.BOSS }
        val currentHud = _hudState.value
        val bossFrac = boss?.let { (it.hp / it.maxHp).coerceIn(0f, 1f) }
        val bossPhase = boss?.bossPhase ?: 1
        val comboMult = currentComboMultiplier()
        val waveProg = when {
            bossFrac != null -> (1f - bossFrac).coerceIn(0f, 1f)
            else -> (waveEnemiesDefeated.toFloat() / totalWaveEnemies.coerceAtLeast(1)).coerceIn(0f, 1f)
        }
        if (
            currentHud.hp != player.hp ||
            currentHud.bombs != bombs ||
            abs(currentHud.waveProgress - waveProg) > 0.02f ||
            currentHud.bossHpFraction != bossFrac ||
            currentHud.bossPhase != bossPhase ||
            currentHud.comboMultiplier != comboMult ||
            abs(currentHud.tempShieldSecondsLeft - tempShieldTimer) > 0.08f ||
            abs(currentHud.spreadShotSecondsLeft - spreadShotTimer) > 0.08f ||
            abs(currentHud.speedBoostSecondsLeft - speedBoostTimer) > 0.08f
        ) {
            _hudState.value = currentHud.copy(
                hp = player.hp,
                bombs = bombs,
                waveProgress = waveProg,
                bossHpFraction = bossFrac,
                bossPhase = bossPhase,
                comboMultiplier = comboMult,
                tempShieldSecondsLeft = tempShieldTimer,
                spreadShotSecondsLeft = spreadShotTimer,
                speedBoostSecondsLeft = speedBoostTimer
            )
        }

        frameTick++
    }

    private fun currentComboMultiplier(): Int = when {
        comboStreak >= 12 -> 5
        comboStreak >= 8 -> 4
        comboStreak >= 5 -> 3
        comboStreak >= 2 -> 2
        else -> 1
    }

    private fun firePlayerWeapons() {
        val dmg = WeaponSpecs.damagePerBolt(damageLevel).toFloat()
        val streams = WeaponSpecs.cannonStreams(fireRateLevel)
        val tier = when {
            speedBoostTimer > 0f || damageLevel >= 10 -> 4
            spreadShotTimer > 0f || damageLevel >= 6 -> 3
            damageLevel >= 3 -> 2
            else -> 1
        }
        val bulletSpeed = 630f
        player.muzzleFlashTimer = 0.06f
        onSoundEvent(SoundEvent.LASER)

        if (spreadShotTimer > 0f) {
            // Wide 5-way fan spread volley when Spread Shot power-up is active
            val anglesDeg = floatArrayOf(-24f, -12f, 0f, 12f, 24f)
            for (deg in anglesDeg) {
                val rad = deg * (PI.toFloat() / 180f)
                val vx = sin(rad) * bulletSpeed
                val vy = -cos(rad) * bulletSpeed
                val boltDmg = if (deg == 0f) dmg * 0.95f else dmg * 0.72f
                projectiles.add(
                    Projectile(
                        x = player.x + sin(rad) * 14f,
                        y = player.y - 20f,
                        vx = vx,
                        vy = vy,
                        radius = 4.4f,
                        damage = boltDmg,
                        isPlayer = true,
                        tier = tier
                    )
                )
            }
            return
        }

        val negBulletSpeed = -bulletSpeed
        when (streams) {
            1 -> {
                projectiles.add(
                    Projectile(player.x, player.y - 22f, 0f, negBulletSpeed, 4.2f, dmg, true, tier)
                )
            }
            2 -> {
                projectiles.add(
                    Projectile(player.x - 10f, player.y - 18f, 0f, negBulletSpeed, 4.2f, dmg * 0.85f, true, tier)
                )
                projectiles.add(
                    Projectile(player.x + 10f, player.y - 18f, 0f, negBulletSpeed, 4.2f, dmg * 0.85f, true, tier)
                )
            }
            3 -> {
                projectiles.add(
                    Projectile(player.x, player.y - 22f, 0f, negBulletSpeed, 4.6f, dmg * 0.9f, true, tier)
                )
                projectiles.add(
                    Projectile(player.x - 12f, player.y - 16f, -65f, negBulletSpeed * 0.97f, 3.9f, dmg * 0.65f, true, tier)
                )
                projectiles.add(
                    Projectile(player.x + 12f, player.y - 16f, 65f, negBulletSpeed * 0.97f, 3.9f, dmg * 0.65f, true, tier)
                )
            }
            else -> {
                projectiles.add(
                    Projectile(player.x - 7f, player.y - 22f, -15f, negBulletSpeed * 1.04f, 4.5f, dmg * 0.78f, true, tier)
                )
                projectiles.add(
                    Projectile(player.x + 7f, player.y - 22f, 15f, negBulletSpeed * 1.04f, 4.5f, dmg * 0.78f, true, tier)
                )
                projectiles.add(
                    Projectile(player.x - 16f, player.y - 14f, -95f, negBulletSpeed * 0.96f, 3.8f, dmg * 0.58f, true, tier)
                )
                projectiles.add(
                    Projectile(player.x + 16f, player.y - 14f, 95f, negBulletSpeed * 0.96f, 3.8f, dmg * 0.58f, true, tier)
                )
            }
        }
    }

    private fun spawnEnemy(spec: EnemySpawnSpec, wave: Int) {
        val hpScale = WaveDirector.hpScaleForWave(wave)
        val spdScale = WaveDirector.speedScaleForWave(wave)
        val x = spec.xNorm * WORLD_WIDTH

        val enemy = when (spec.type) {
            EnemyType.SCOUT -> EnemyEntity(
                id = nextEnemyId++,
                type = EnemyType.SCOUT,
                x = x,
                y = -28f,
                baseX = x,
                vx = 0f,
                vy = 92f * spdScale,
                hp = 26f * hpScale,
                maxHp = 26f * hpScale,
                radius = 16f,
                shootTimer = 1.0f + random.nextFloat() * 0.9f,
                scoreValue = 100L + wave * 15L,
                coinValue = 8L + (wave / 2) * 3L
            )
            EnemyType.RAIDER -> EnemyEntity(
                id = nextEnemyId++,
                type = EnemyType.RAIDER,
                x = x,
                y = -32f,
                baseX = x,
                vx = (if (x < WORLD_WIDTH * 0.5f) 1f else -1f) * 115f * spdScale,
                vy = 78f * spdScale,
                hp = 48f * hpScale,
                maxHp = 48f * hpScale,
                radius = 19f,
                shootTimer = 1.1f + random.nextFloat() * 0.7f,
                scoreValue = 180L + wave * 20L,
                coinValue = 14L + (wave / 2) * 4L
            )
            EnemyType.CRUISER -> EnemyEntity(
                id = nextEnemyId++,
                type = EnemyType.CRUISER,
                x = x,
                y = -42f,
                baseX = x,
                vx = 0f,
                vy = 42f * spdScale,
                hp = 125f * hpScale,
                maxHp = 125f * hpScale,
                radius = 27f,
                shootTimer = 1.6f,
                scoreValue = 320L + wave * 35L,
                coinValue = 28L + (wave / 2) * 6L
            )
            EnemyType.STRIKER -> EnemyEntity(
                id = nextEnemyId++,
                type = EnemyType.STRIKER,
                x = x,
                y = -30f,
                baseX = x,
                vx = 0f,
                vy = 85f * spdScale,
                hp = 38f * hpScale,
                maxHp = 38f * hpScale,
                radius = 17f,
                shootTimer = 99f,
                stateTimer = 1.1f,
                lockedTargetX = player.x,
                scoreValue = 220L + wave * 25L,
                coinValue = 18L + (wave / 2) * 5L
            )
            EnemyType.BOSS -> EnemyEntity(
                id = nextEnemyId++,
                type = EnemyType.BOSS,
                x = WORLD_WIDTH * 0.5f,
                y = -70f,
                baseX = WORLD_WIDTH * 0.5f,
                vx = 78f * spdScale,
                vy = 64f,
                hp = 840f * hpScale,
                maxHp = 840f * hpScale,
                radius = 50f,
                shootTimer = 1.15f,
                bossPhase = 1,
                bossBeamState = 0,
                bossBeamTimer = 4.5f,
                scoreValue = 1800L + wave * 180L,
                coinValue = 150L + wave * 15L
            )
        }
        enemies.add(enemy)
    }

    private fun updateEnemies(dt: Float, wave: Int) {
        val fireScale = WaveDirector.fireRateScaleForWave(wave)
        val spdScale = WaveDirector.speedScaleForWave(wave)
        val iter = enemies.iterator()

        while (iter.hasNext()) {
            val e = iter.next()
            e.age += dt
            if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)

            when (e.type) {
                EnemyType.SCOUT -> {
                    e.y += e.vy * dt
                    e.x = (e.baseX + sin(e.age * 3.2f) * 44f).coerceIn(22f, WORLD_WIDTH - 22f)
                    e.shootTimer -= dt * fireScale
                    if (e.shootTimer <= 0f && e.y in 20f..(worldHeight * 0.65f)) {
                        spawnEnemyShot(e.x, e.y + e.radius, 0f, 230f * spdScale, 5.2f)
                        e.shootTimer = 1.9f
                    }
                }
                EnemyType.RAIDER -> {
                    e.y += e.vy * dt
                    e.x += e.vx * dt
                    if (e.x < 24f) {
                        e.x = 24f
                        e.vx = abs(e.vx)
                    } else if (e.x > WORLD_WIDTH - 24f) {
                        e.x = WORLD_WIDTH - 24f
                        e.vx = -abs(e.vx)
                    }
                    e.shootTimer -= dt * fireScale
                    if (e.shootTimer <= 0f && e.y in 20f..(worldHeight * 0.65f)) {
                        val dx = player.x - e.x
                        val dy = (player.y - e.y).coerceAtLeast(40f)
                        val angle = atan2(dy, dx)
                        val spd = 250f * spdScale
                        spawnEnemyShot(e.x - 7f, e.y + 10f, cos(angle) * spd, sin(angle) * spd, 5f)
                        spawnEnemyShot(e.x + 7f, e.y + 10f, cos(angle) * spd, sin(angle) * spd, 5f)
                        e.shootTimer = 2.1f
                    }
                }
                EnemyType.CRUISER -> {
                    if (e.y < worldHeight * 0.34f) {
                        e.y += e.vy * dt
                    } else {
                        e.y += e.vy * 0.35f * dt
                    }
                    e.x = (e.baseX + sin(e.age * 1.3f) * 28f).coerceIn(32f, WORLD_WIDTH - 32f)
                    e.shootTimer -= dt * fireScale
                    if (e.shootTimer <= 0f && e.y > 16f && e.y < worldHeight * 0.72f) {
                        val spd = 205f * spdScale
                        for (spread in -1..1) {
                            val angle = (PI / 2.0).toFloat() + spread * 0.28f
                            spawnEnemyShot(e.x, e.y + e.radius, cos(angle) * spd, sin(angle) * spd, 6f)
                        }
                        e.shootTimer = 2.2f
                    }
                }
                EnemyType.STRIKER -> {
                    if (!e.isDiving) {
                        if (e.y < 115f) {
                            e.y += e.vy * dt
                        } else {
                            e.stateTimer -= dt
                            e.lockedTargetX = e.lockedTargetX * 0.85f + player.x * 0.15f
                            val diff = e.lockedTargetX - e.x
                            e.x += diff.coerceIn(-120f * dt, 120f * dt)
                            if (e.stateTimer <= 0f) {
                                e.isDiving = true
                                e.vy = 340f * spdScale
                            }
                        }
                    } else {
                        e.y += e.vy * dt
                    }
                }
                EnemyType.BOSS -> {
                    val targetY = 126f
                    val hpFrac = (e.hp / e.maxHp).coerceIn(0f, 1f)
                    val nextPhase = when {
                        hpFrac <= 0.30f -> 3
                        hpFrac <= 0.65f -> 2
                        else -> 1
                    }
                    if (nextPhase > e.bossPhase) {
                        e.bossPhase = nextPhase
                        onSoundEvent(SoundEvent.WAVE_START)
                        if (screenShakeEnabled) {
                            screenShake = (screenShake + 6f).coerceAtMost(14f)
                        }
                        bombShockwaves.add(BombShockwave(x = e.x, y = e.y, radius = 24f, life = 0.50f, maxLife = 0.50f))
                        bombFlashAlpha = maxOf(bombFlashAlpha, 0.16f)
                        spawnExplosion(e.x, e.y, if (nextPhase == 3) ParticleTone.RED else ParticleTone.GOLD, 24)
                        floatingTexts.add(
                            FloatingText(
                                x = e.x,
                                y = e.y + 42f,
                                text = if (nextPhase == 3) "طور الغضب!" else "المرحلة 2!",
                                life = 1.4f,
                                maxLife = 1.4f,
                                color = if (nextPhase == 3) AlertRed else SolarGold
                            )
                        )
                        if (nextPhase == 2 && e.bossBeamState == 0) {
                            e.bossBeamTimer = 1.6f
                        }
                    }

                    if (e.y < targetY) {
                        e.y = (e.y + e.vy * dt).coerceAtMost(targetY)
                    } else {
                        // Tactical Mega-Beam state machine (Phase 2 & 3)
                        when (e.bossBeamState) {
                            0 -> {
                                val patrolMult = if (e.bossPhase == 3) 1.45f else 1f
                                e.x += e.vx * patrolMult * dt
                                if (e.x < 64f) {
                                    e.x = 64f
                                    e.vx = abs(e.vx)
                                } else if (e.x > WORLD_WIDTH - 64f) {
                                    e.x = WORLD_WIDTH - 64f
                                    e.vx = -abs(e.vx)
                                }
                                if (e.bossPhase >= 2) {
                                    e.bossBeamTimer -= dt
                                    if (e.bossBeamTimer <= 0f) {
                                        e.bossBeamState = 1
                                        e.bossBeamTimer = 1.15f
                                        onSoundEvent(SoundEvent.WAVE_START)
                                    }
                                }
                            }
                            1 -> {
                                // Telegraph charge: slow movement and emit warning sparks
                                e.x += e.vx * 0.12f * dt
                                e.bossBeamTimer -= dt
                                if ((e.bossBeamTimer * 20f).toInt() % 3 == 0) {
                                    spawnSparks(e.x, e.y + 30f, ParticleTone.GOLD, 2)
                                }
                                if (e.bossBeamTimer <= 0f) {
                                    e.bossBeamState = 2
                                    e.bossBeamTimer = 0.85f
                                    onSoundEvent(SoundEvent.EXPLOSION)
                                    if (screenShakeEnabled) {
                                        screenShake = (screenShake + 5f).coerceAtMost(14f)
                                    }
                                }
                            }
                            2 -> {
                                // Firing Mega-Beam straight down + continuous beam emitter sparks
                                e.bossBeamTimer -= dt
                                if (random.nextFloat() < 0.65f) {
                                    spawnSparks(e.x + (random.nextFloat() - 0.5f) * 18f, e.y + 32f, ParticleTone.GOLD, 1)
                                    spawnSparks(e.x + (random.nextFloat() - 0.5f) * 26f, (worldHeight - 16f).coerceAtLeast(200f), ParticleTone.MAGENTA, 1)
                                }
                                val beamHalfWidth = 22f
                                if (player.y > e.y && abs(player.x - e.x) <= beamHalfWidth + PLAYER_RADIUS * 0.55f) {
                                    damagePlayer()
                                }
                                if (e.bossBeamTimer <= 0f) {
                                    e.bossBeamState = 0
                                    e.bossBeamTimer = if (e.bossPhase == 3) 3.4f else 4.8f
                                }
                            }
                        }
                    }

                    e.shootTimer -= dt * fireScale
                    if (e.shootTimer <= 0f && e.y >= targetY - 10f && e.bossBeamState != 2) {
                        val pattern = ((e.age * 1.35f).toInt()) % 3
                        val spd = 215f * spdScale
                        when {
                            e.bossPhase == 1 && pattern == 0 -> {
                                // 5-way sweeping fan
                                for (k in -2..2) {
                                    val angle = (PI / 2.0).toFloat() + k * 0.24f
                                    spawnEnemyShot(e.x, e.y + 34f, cos(angle) * spd, sin(angle) * spd, 6.5f)
                                }
                                e.shootTimer = 1.3f
                            }
                            e.bossPhase == 1 || (e.bossPhase == 2 && pattern == 1) -> {
                                // Rotating orbital ring burst forcing lateral weaving
                                val count = if (e.bossPhase >= 2) 10 else 8
                                e.bossSpiralOffset += 0.38f
                                for (k in 0 until count) {
                                    val angle = e.bossSpiralOffset + (2f * PI.toFloat() * k / count)
                                    spawnEnemyShot(e.x, e.y + 12f, cos(angle) * spd * 0.88f, sin(angle) * spd * 0.88f, 6f)
                                }
                                e.shootTimer = if (e.bossPhase >= 2) 1.15f else 1.35f
                            }
                            e.bossPhase >= 3 -> {
                                // Enraged cross-spiral + twin aimed wing salvos
                                e.bossSpiralOffset += 0.46f
                                for (k in 0 until 12) {
                                    val angle = e.bossSpiralOffset + (2f * PI.toFloat() * k / 12f)
                                    spawnEnemyShot(e.x, e.y + 10f, cos(angle) * spd * 0.92f, sin(angle) * spd * 0.92f, 6f)
                                }
                                for (offsetX in listOf(-28f, 28f)) {
                                    val dx = player.x - (e.x + offsetX)
                                    val dy = (player.y - e.y).coerceAtLeast(50f)
                                    val angle = atan2(dy, dx)
                                    spawnEnemyShot(
                                        e.x + offsetX,
                                        e.y + 24f,
                                        cos(angle) * spd * 1.22f,
                                        sin(angle) * spd * 1.22f,
                                        6.2f
                                    )
                                }
                                e.shootTimer = 0.95f
                            }
                            else -> {
                                // Phase 2 aimed dual wing cannons + center orb
                                for (offsetX in listOf(-26f, 0f, 26f)) {
                                    val dx = player.x - (e.x + offsetX)
                                    val dy = (player.y - e.y).coerceAtLeast(50f)
                                    val angle = atan2(dy, dx)
                                    spawnEnemyShot(
                                        e.x + offsetX,
                                        e.y + 24f,
                                        cos(angle) * spd * 1.16f,
                                        sin(angle) * spd * 1.16f,
                                        6f
                                    )
                                }
                                e.shootTimer = 1.15f
                            }
                        }
                    }
                }
            }

            val distSq = (e.x - player.x) * (e.x - player.x) + (e.y - player.y) * (e.y - player.y)
            val hitDist = e.radius + PLAYER_RADIUS * 0.72f
            if (distSq <= hitDist * hitDist) {
                damagePlayer()
                if (e.type != EnemyType.BOSS) {
                    spawnExplosion(e.x, e.y, ParticleTone.MAGENTA, 14)
                    iter.remove()
                    continue
                }
            }

            if (e.y > worldHeight + 60f) {
                iter.remove()
            }
        }
    }

    private fun spawnEnemyShot(x: Float, y: Float, vx: Float, vy: Float, radius: Float) {
        projectiles.add(
            Projectile(
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                radius = radius,
                damage = 1f,
                isPlayer = false,
                tier = 1
            )
        )
    }

    private fun updateProjectiles(dt: Float) {
        val pIter = projectiles.iterator()
        while (pIter.hasNext()) {
            val proj = pIter.next()
            proj.x += proj.vx * dt
            proj.y += proj.vy * dt

            if (proj.y < -30f || proj.y > worldHeight + 30f || proj.x < -30f || proj.x > WORLD_WIDTH + 30f) {
                pIter.remove()
                continue
            }

            if (proj.isPlayer) {
                var hit = false
                val eIter = enemies.iterator()
                while (eIter.hasNext()) {
                    val enemy = eIter.next()
                    val dx = proj.x - enemy.x
                    val dy = proj.y - enemy.y
                    val rSum = proj.radius + enemy.radius
                    if (dx * dx + dy * dy <= rSum * rSum) {
                        enemy.hp -= proj.damage
                        enemy.hitFlashTimer = 0.08f
                        spawnSparks(proj.x, proj.y, ParticleTone.CYAN, 5)
                        particles.add(
                            Particle(
                                x = proj.x,
                                y = proj.y,
                                vx = 0f,
                                vy = 0f,
                                radius = 2.5f,
                                life = 0.15f,
                                maxLife = 0.15f,
                                tone = if (proj.tier >= 3) ParticleTone.GOLD else ParticleTone.CYAN,
                                isRing = true,
                                isGlowing = true
                            )
                        )
                        hit = true
                        if (enemy.hp <= 0f) {
                            onEnemyDestroyed(enemy)
                            eIter.remove()
                        } else {
                            onSoundEvent(SoundEvent.HIT)
                        }
                        break
                    }
                }
                if (hit) pIter.remove()
            } else {
                val dx = proj.x - player.x
                val dy = proj.y - player.y
                val distSq = dx * dx + dy * dy
                val rSum = proj.radius + PLAYER_RADIUS * 0.65f
                if (distSq <= rSum * rSum) {
                    pIter.remove()
                    damagePlayer()
                } else if (!proj.grazed && grazeCooldown <= 0f) {
                    val grazeR = proj.radius + PLAYER_RADIUS * 1.95f
                    if (distSq <= grazeR * grazeR) {
                        proj.grazed = true
                        grazeCooldown = 0.35f
                        val bonus = 25L * currentComboMultiplier()
                        val hudNow = _hudState.value
                        _hudState.value = hudNow.copy(score = hudNow.score + bonus)
                        spawnSparks((player.x + proj.x) * 0.5f, (player.y + proj.y) * 0.5f, ParticleTone.CYAN, 4)
                        floatingTexts.add(
                            FloatingText(
                                x = player.x,
                                y = player.y - 24f,
                                text = "+$bonus تفادي!",
                                life = 0.75f,
                                maxLife = 0.75f,
                                color = ElectricCyan
                            )
                        )
                    }
                }
            }
        }
    }

    private fun onEnemyDestroyed(enemy: EnemyEntity) {
        waveEnemiesDefeated++
        val isBoss = enemy.type == EnemyType.BOSS
        onSoundEvent(if (isBoss) SoundEvent.BOSS_EXPLOSION else SoundEvent.EXPLOSION)
        if (isBoss) {
            bombShockwaves.add(BombShockwave(x = enemy.x, y = enemy.y, radius = 26f, life = 0.75f, maxLife = 0.75f))
            bombFlashAlpha = maxOf(bombFlashAlpha, 0.28f)
        }
        spawnExplosion(
            x = enemy.x,
            y = enemy.y,
            tone = if (isBoss) ParticleTone.GOLD else ParticleTone.MAGENTA,
            count = if (isBoss) 42 else 16
        )
        if (screenShakeEnabled) {
            screenShake = (screenShake + if (isBoss) 11f else 2.5f).coerceAtMost(14f)
        }

        // Combo tracking
        comboStreak++
        comboTimer = 2.4f
        val mult = currentComboMultiplier()

        // Drop spinning coins
        val coinPieces = when (enemy.type) {
            EnemyType.BOSS -> 10
            EnemyType.CRUISER -> 4
            EnemyType.RAIDER, EnemyType.STRIKER -> 2
            EnemyType.SCOUT -> 1
        }
        val perCoin = (enemy.coinValue / coinPieces).coerceAtLeast(1L)
        val remainder = enemy.coinValue - perCoin * coinPieces
        for (i in 0 until coinPieces) {
            val angle = -PI.toFloat() * 0.5f + (random.nextFloat() - 0.5f) * 1.4f
            val burstSpeed = 45f + random.nextFloat() * 55f
            coins.add(
                CoinDrop(
                    x = enemy.x + (random.nextFloat() - 0.5f) * 14f,
                    y = enemy.y + (random.nextFloat() - 0.5f) * 14f,
                    vx = cos(angle) * burstSpeed,
                    vy = sin(angle) * burstSpeed * 0.6f + 65f,
                    value = perCoin + if (i == 0) remainder else 0L,
                    spinPhase = random.nextFloat() * 6.28f
                )
            )
        }

        // Power-up & falling bomb drop chance from destroyed enemies & bosses
        val powerUpChance = when (enemy.type) {
            EnemyType.BOSS -> 1.0f
            EnemyType.CRUISER -> if (bombs < MAX_BOMBS) 0.44f else 0.38f
            EnemyType.STRIKER -> if (bombs < MAX_BOMBS) 0.28f else 0.22f
            EnemyType.RAIDER -> if (bombs < MAX_BOMBS) 0.22f else 0.16f
            EnemyType.SCOUT -> if (bombs < MAX_BOMBS) 0.14f else 0.09f
        }
        if (isBoss) {
            // Boss drops two distinct power-ups (guarantees a falling bomb if player is below max stock)
            val firstType = if (bombs < MAX_BOMBS) PowerUpType.BOMB else pickPowerUpType()
            val secondType = PowerUpType.entries.firstOrNull { it != firstType } ?: PowerUpType.SPREAD_SHOT
            powerUps.add(
                PowerUpDrop(
                    x = (enemy.x - 28f).coerceIn(28f, WORLD_WIDTH - 28f),
                    y = enemy.y,
                    type = firstType,
                    vx = -28f,
                    vy = -40f
                )
            )
            powerUps.add(
                PowerUpDrop(
                    x = (enemy.x + 28f).coerceIn(28f, WORLD_WIDTH - 28f),
                    y = enemy.y,
                    type = secondType,
                    vx = 28f,
                    vy = -40f
                )
            )
        } else if (random.nextFloat() < powerUpChance) {
            powerUps.add(
                PowerUpDrop(
                    x = enemy.x,
                    y = enemy.y,
                    type = pickPowerUpType(),
                    vx = (random.nextFloat() - 0.5f) * 50f,
                    vy = -35f
                )
            )
        }

        val current = _hudState.value
        _hudState.value = current.copy(
            score = current.score + enemy.scoreValue * mult,
            enemiesDestroyed = current.enemiesDestroyed + 1L,
            comboMultiplier = mult
        )
    }

    private fun pickPowerUpType(): PowerUpType {
        val roll = random.nextFloat()
        return when {
            bombs < MAX_BOMBS && roll < 0.34f -> PowerUpType.BOMB
            player.hp <= 2 && tempShieldTimer <= 0f -> {
                val sub = random.nextFloat()
                when {
                    sub < 0.48f -> PowerUpType.TEMP_SHIELD
                    sub < 0.76f -> PowerUpType.SPREAD_SHOT
                    else -> PowerUpType.SPEED_BOOST
                }
            }
            bombs >= MAX_BOMBS -> {
                val nonBomb = listOf(PowerUpType.TEMP_SHIELD, PowerUpType.SPREAD_SHOT, PowerUpType.SPEED_BOOST)
                nonBomb[(random.nextFloat() * nonBomb.size).toInt().coerceIn(0, nonBomb.lastIndex)]
            }
            else -> {
                PowerUpType.entries[(random.nextFloat() * PowerUpType.entries.size).toInt().coerceIn(0, PowerUpType.entries.lastIndex)]
            }
        }
    }

    private fun updateCoins(dt: Float) {
        val magnetRadius = 115f
        val pickupRadius = 26f
        val cIter = coins.iterator()
        while (cIter.hasNext()) {
            val coin = cIter.next()
            coin.spinPhase += dt * 7f

            val dx = player.x - coin.x
            val dy = player.y - coin.y
            val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)

            if (dist < pickupRadius) {
                onSoundEvent(SoundEvent.COIN)
                val current = _hudState.value
                _hudState.value = current.copy(
                    coinsCollected = current.coinsCollected + coin.value
                )
                spawnSparks(coin.x, coin.y, ParticleTone.GOLD, 5)
                floatingTexts.add(
                    FloatingText(
                        x = coin.x,
                        y = coin.y - 10f,
                        text = "+${coin.value}",
                        life = 0.75f,
                        maxLife = 0.75f,
                        color = SolarGold
                    )
                )
                cIter.remove()
                continue
            }

            if (dist < magnetRadius || coin.magnetized) {
                coin.magnetized = true
                val pullSpeed = 430f
                coin.vx = (dx / dist) * pullSpeed
                coin.vy = (dy / dist) * pullSpeed
            } else {
                coin.vx *= (1f - (dt * 2.5f).coerceAtMost(0.5f))
                coin.vy = (coin.vy + 120f * dt).coerceAtMost(135f)
            }

            coin.x += coin.vx * dt
            coin.y += coin.vy * dt

            if (coin.y > worldHeight + 40f) {
                cIter.remove()
            }
        }
    }

    private fun updatePowerUps(dt: Float) {
        val pickupRadius = 32f
        val iter = powerUps.iterator()
        while (iter.hasNext()) {
            val orb = iter.next()
            orb.age += dt
            orb.pulsePhase += dt * 6f

            val magnetRadius = if (orb.type == PowerUpType.BOMB && bombs < MAX_BOMBS) 180f else 100f
            val dx = player.x - orb.x
            val dy = player.y - orb.y
            val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)

            if (dist <= pickupRadius) {
                onSoundEvent(SoundEvent.POWERUP)
                when (orb.type) {
                    PowerUpType.TEMP_SHIELD -> {
                        tempShieldTimer = 8.0f
                        if (player.hp < player.maxHp) player.hp++
                        floatingTexts.add(
                            FloatingText(
                                x = player.x,
                                y = player.y - 26f,
                                text = "درع مؤقت!",
                                life = 1.2f,
                                maxLife = 1.2f,
                                color = EmeraldShield
                            )
                        )
                        spawnSparks(orb.x, orb.y, ParticleTone.CYAN, 12)
                    }
                    PowerUpType.SPREAD_SHOT -> {
                        spreadShotTimer = 8.0f
                        floatingTexts.add(
                            FloatingText(
                                x = player.x,
                                y = player.y - 26f,
                                text = "طلقة متفرقة!",
                                life = 1.2f,
                                maxLife = 1.2f,
                                color = PlasmaMagenta
                            )
                        )
                        spawnSparks(orb.x, orb.y, ParticleTone.MAGENTA, 12)
                    }
                    PowerUpType.SPEED_BOOST -> {
                        speedBoostTimer = 7.5f
                        floatingTexts.add(
                            FloatingText(
                                x = player.x,
                                y = player.y - 26f,
                                text = "سرعة فائقة!",
                                life = 1.2f,
                                maxLife = 1.2f,
                                color = SolarGold
                            )
                        )
                        spawnSparks(orb.x, orb.y, ParticleTone.GOLD, 12)
                    }
                    PowerUpType.BOMB -> {
                        if (bombs < MAX_BOMBS) {
                            bombs = (bombs + 1).coerceAtMost(MAX_BOMBS)
                            _hudState.value = _hudState.value.copy(bombs = bombs)
                            floatingTexts.add(
                                FloatingText(
                                    x = player.x,
                                    y = player.y - 26f,
                                    text = "+1 قنبلة",
                                    life = 1.2f,
                                    maxLife = 1.2f,
                                    color = SolarGold
                                )
                            )
                            spawnSparks(orb.x, orb.y, ParticleTone.GOLD, 14)
                        } else {
                            // Strictly never exceed 3 bombs; grant bonus coins/score instead
                            val current = _hudState.value
                            _hudState.value = current.copy(
                                bombs = MAX_BOMBS,
                                coinsCollected = current.coinsCollected + 10L,
                                score = current.score + 150L
                            )
                            floatingTexts.add(
                                FloatingText(
                                    x = player.x,
                                    y = player.y - 26f,
                                    text = "القنابل مكتملة +10",
                                    life = 1.15f,
                                    maxLife = 1.15f,
                                    color = SolarGold
                                )
                            )
                            spawnSparks(orb.x, orb.y, ParticleTone.GOLD, 10)
                        }
                    }
                }
                iter.remove()
                continue
            }

            if (dist < magnetRadius || orb.magnetized) {
                orb.magnetized = true
                val pullSpeed = if (orb.type == PowerUpType.BOMB && bombs < MAX_BOMBS) 440f else 380f
                orb.vx = (dx / dist) * pullSpeed
                orb.vy = (dy / dist) * pullSpeed
            } else {
                orb.vx *= (1f - (dt * 2.2f).coerceAtMost(0.45f))
                orb.vy = (orb.vy + 140f * dt).coerceAtMost(76f)
            }

            orb.x = (orb.x + orb.vx * dt).coerceIn(22f, WORLD_WIDTH - 22f)
            orb.y += orb.vy * dt

            if (orb.y > worldHeight + 40f) {
                iter.remove()
            }
        }
    }

    private fun updateBombShockwaves(dt: Float) {
        val iter = bombShockwaves.iterator()
        while (iter.hasNext()) {
            val sw = iter.next()
            sw.life -= dt
            if (sw.life <= 0f) {
                iter.remove()
            } else {
                sw.radius += 720f * dt
            }
        }
    }

    private fun damagePlayer() {
        if (player.invulnTimer > 0f || _hudState.value.phase != GamePhase.PLAYING) return

        // Temporary Energy Shield absorbs incoming damage completely
        if (tempShieldTimer > 0f) {
            onSoundEvent(SoundEvent.HIT)
            player.invulnTimer = 0.45f
            player.hitFlashTimer = 0.22f
            if (screenShakeEnabled) {
                screenShake = 3.5f
            }
            spawnExplosion(player.x, player.y, ParticleTone.CYAN, 12)
            floatingTexts.add(
                FloatingText(
                    x = player.x,
                    y = player.y - 28f,
                    text = "تم صد الضرر!",
                    life = 0.85f,
                    maxLife = 0.85f,
                    color = EmeraldShield
                )
            )
            return
        }

        onSoundEvent(SoundEvent.PLAYER_HIT)
        player.hp = (player.hp - 1).coerceAtLeast(0)
        player.invulnTimer = 1.4f
        player.hitFlashTimer = 0.30f
        playerHitFlashAlpha = 0.42f
        comboStreak = 0
        comboTimer = 0f
        if (screenShakeEnabled) {
            screenShake = 9.5f
        }
        spawnExplosion(player.x, player.y, ParticleTone.RED, 22)

        val current = _hudState.value
        if (player.hp <= 0) {
            _hudState.value = current.copy(
                hp = 0,
                phase = GamePhase.GAME_OVER,
                comboMultiplier = 1
            )
        } else {
            _hudState.value = current.copy(
                hp = player.hp,
                comboMultiplier = 1
            )
        }
    }

    private fun spawnExplosion(x: Float, y: Float, tone: ParticleTone, count: Int) {
        // Primary expanding shockwave ring
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                radius = 7f,
                life = 0.36f,
                maxLife = 0.36f,
                tone = tone,
                isRing = true,
                isGlowing = true
            )
        )
        // Secondary bright inner flash ring
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                radius = 3f,
                life = 0.22f,
                maxLife = 0.22f,
                tone = ParticleTone.WHITE,
                isRing = true,
                isGlowing = true
            )
        )
        // Central luminous fireball flash
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                radius = if (count >= 28) 18f else 10f,
                life = 0.20f,
                maxLife = 0.20f,
                tone = ParticleTone.GOLD,
                isRing = false,
                isGlowing = true
            )
        )
        val total = (count * 1.35f).toInt().coerceAtLeast(count)
        repeat(total) {
            val angle = random.nextFloat() * 6.283f
            val spd = 45f + random.nextFloat() * 215f
            val life = 0.30f + random.nextFloat() * 0.42f
            val sparkTone = when (it % 4) {
                0 -> ParticleTone.WHITE
                1 -> tone
                2 -> ParticleTone.GOLD
                else -> tone
            }
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    radius = 2.4f + random.nextFloat() * 3.8f,
                    life = life,
                    maxLife = life,
                    tone = sparkTone,
                    isRing = false,
                    isGlowing = true
                )
            )
        }
        // Tumbling glowing shrapnel fragments
        val shardCount = (count / 4).coerceIn(3, 12)
        repeat(shardCount) { idx ->
            val angle = (idx.toFloat() / shardCount) * 6.283f + (random.nextFloat() - 0.5f) * 0.5f
            val spd = 75f + random.nextFloat() * 140f
            val life = 0.42f + random.nextFloat() * 0.34f
            shrapnelShards.add(
                ShrapnelShard(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    angle = random.nextFloat() * 6.283f,
                    angularVel = (if (idx % 2 == 0) 1f else -1f) * (6f + random.nextFloat() * 8f),
                    length = 5.5f + random.nextFloat() * 6.5f,
                    life = life,
                    maxLife = life,
                    tone = if (idx % 2 == 0) tone else ParticleTone.GOLD
                )
            )
        }
    }

    private fun updateShrapnel(dt: Float) {
        val iter = shrapnelShards.iterator()
        while (iter.hasNext()) {
            val shard = iter.next()
            shard.life -= dt
            if (shard.life <= 0f) {
                iter.remove()
                continue
            }
            shard.x += shard.vx * dt
            shard.y += shard.vy * dt
            shard.vx *= 0.96f
            shard.vy = shard.vy * 0.96f + 32f * dt
            shard.angle += shard.angularVel * dt
        }
    }

    private fun spawnSparks(x: Float, y: Float, tone: ParticleTone, count: Int) {
        repeat(count) {
            val angle = random.nextFloat() * 6.283f
            val spd = 35f + random.nextFloat() * 95f
            val life = 0.18f + random.nextFloat() * 0.18f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    radius = 1.6f + random.nextFloat() * 2f,
                    life = life,
                    maxLife = life,
                    tone = tone,
                    isRing = false
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            if (p.isRing) {
                p.radius += 130f * dt
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= 0.96f
                p.vy *= 0.96f
            }
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        val iter = floatingTexts.iterator()
        while (iter.hasNext()) {
            val ft = iter.next()
            ft.life -= dt
            ft.y -= 34f * dt
            if (ft.life <= 0f) iter.remove()
        }
    }
}
