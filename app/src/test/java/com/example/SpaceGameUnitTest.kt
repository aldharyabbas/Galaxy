package com.example

import com.example.audio.SoundEvent
import com.example.data.WeaponSpecs
import com.example.game.EnemyEntity
import com.example.game.EnemyType
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.PowerUpDrop
import com.example.game.PowerUpType
import com.example.game.WaveDirector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpaceGameUnitTest {

    @Test
    fun `wave director scales difficulty and introduces diverse enemy types`() {
        val wave1 = WaveDirector.buildWaveQueue(1)
        assertTrue(wave1.all { it.type == EnemyType.SCOUT })

        val wave4 = WaveDirector.buildWaveQueue(4)
        assertTrue(wave4.size > wave1.size)

        val wave5 = WaveDirector.buildWaveQueue(5)
        assertTrue(WaveDirector.isBossWave(5))
        assertTrue(wave5.any { it.type == EnemyType.BOSS })

        assertTrue(WaveDirector.hpScaleForWave(5) > WaveDirector.hpScaleForWave(1))
        assertTrue(WaveDirector.speedScaleForWave(5) > WaveDirector.speedScaleForWave(1))
    }

    @Test
    fun `weapon specs increase fire rate streams and damage with level`() {
        assertEquals(1, WeaponSpecs.cannonStreams(1))
        assertEquals(2, WeaponSpecs.cannonStreams(3))
        assertEquals(3, WeaponSpecs.cannonStreams(6))
        assertEquals(4, WeaponSpecs.cannonStreams(10))

        assertTrue(WeaponSpecs.fireIntervalSeconds(10) < WeaponSpecs.fireIntervalSeconds(1))
        assertTrue(WeaponSpecs.damagePerBolt(10) > WeaponSpecs.damagePerBolt(1))
    }

    @Test
    fun `game engine handles smooth player drag movement, auto firing, and sound events`() {
        val events = mutableListOf<SoundEvent>()
        val engine = GameEngine(onSoundEvent = { events.add(it) })
        engine.startNewRun(fireRateLevel = 3, damageLevel = 2)
        val initialX = engine.player.x
        engine.movePlayerBy(45f, -20f)
        assertTrue(engine.player.x > initialX)

        // Step simulation forward to trigger auto-fire and enemy spawn
        repeat(40) {
            engine.step(0.016f)
        }
        assertEquals(GamePhase.PLAYING, engine.hudState.value.phase)
        assertTrue(engine.projectiles.any { it.isPlayer })
        assertTrue(events.contains(SoundEvent.WAVE_START))
        assertTrue(events.contains(SoundEvent.LASER))
    }

    @Test
    fun `collecting powerups activates temporary shield, spread shot, and speed boost`() {
        val events = mutableListOf<SoundEvent>()
        val engine = GameEngine(onSoundEvent = { events.add(it) })
        engine.startNewRun(fireRateLevel = 1, damageLevel = 1)
        engine.player.hp = 3

        engine.powerUps.add(PowerUpDrop(x = engine.player.x, y = engine.player.y, type = PowerUpType.TEMP_SHIELD))
        engine.powerUps.add(PowerUpDrop(x = engine.player.x, y = engine.player.y, type = PowerUpType.SPREAD_SHOT))
        engine.powerUps.add(PowerUpDrop(x = engine.player.x, y = engine.player.y, type = PowerUpType.SPEED_BOOST))
        engine.step(0.016f)

        assertEquals(4, engine.player.hp)
        assertTrue(engine.tempShieldTimer > 7.0f)
        assertTrue(engine.spreadShotTimer > 7.0f)
        assertTrue(engine.speedBoostTimer > 7.0f)
        assertTrue(engine.movementSpeedMultiplier > 1.2f)
        assertTrue(engine.hudState.value.tempShieldSecondsLeft > 7.0f)
        assertTrue(engine.hudState.value.spreadShotSecondsLeft > 7.0f)
        assertTrue(engine.hudState.value.speedBoostSecondsLeft > 7.0f)
        assertTrue(events.contains(SoundEvent.POWERUP))

        // Advance simulation to next auto-fire volley and verify 5 angled spread trajectories
        engine.projectiles.clear()
        repeat(20) { engine.step(0.016f) }
        val playerProjectiles = engine.projectiles.filter { it.isPlayer }
        assertTrue(playerProjectiles.size >= 5)
        assertEquals(5, playerProjectiles.map { it.vx }.distinct().size)
    }

    @Test
    fun `temporary shield absorbs enemy collision damage without losing hp`() {
        val engine = GameEngine()
        engine.startNewRun(fireRateLevel = 1, damageLevel = 1)
        engine.player.invulnTimer = 0f
        engine.powerUps.add(PowerUpDrop(x = engine.player.x, y = engine.player.y, type = PowerUpType.TEMP_SHIELD))
        engine.step(0.016f)

        val hpBeforeCollision = engine.player.hp
        engine.enemies.add(
            EnemyEntity(
                id = 888,
                type = EnemyType.SCOUT,
                x = engine.player.x,
                y = engine.player.y,
                baseX = engine.player.x,
                vx = 0f,
                vy = 0f,
                hp = 20f,
                maxHp = 20f,
                radius = 16f,
                scoreValue = 100L,
                coinValue = 10L
            )
        )
        engine.step(0.016f)
        assertEquals(hpBeforeCollision, engine.player.hp)
    }

    @Test
    fun `combo multiplier scales as enemies are destroyed in quick succession`() {
        val engine = GameEngine()
        engine.startNewRun(fireRateLevel = 10, damageLevel = 10)
        // Spawn 2 cruisers directly in front of player bolts
        engine.enemies.add(
            EnemyEntity(
                id = 900,
                type = EnemyType.CRUISER,
                x = engine.player.x,
                y = engine.player.y - 44f,
                baseX = engine.player.x,
                vx = 0f,
                vy = 0f,
                hp = 1f,
                maxHp = 1f,
                radius = 27f,
                scoreValue = 100L,
                coinValue = 10L
            )
        )
        engine.enemies.add(
            EnemyEntity(
                id = 901,
                type = EnemyType.CRUISER,
                x = engine.player.x,
                y = engine.player.y - 96f,
                baseX = engine.player.x,
                vx = 0f,
                vy = 0f,
                hp = 1f,
                maxHp = 1f,
                radius = 27f,
                scoreValue = 100L,
                coinValue = 10L
            )
        )
        repeat(45) { engine.step(0.016f) }
        assertTrue(engine.hudState.value.enemiesDestroyed >= 2L)
        assertTrue(engine.hudState.value.comboMultiplier >= 2)
    }

    @Test
    fun `boss escalates through phases and triggers glowing explosion particles and player hit flash`() {
        val engine = GameEngine()
        engine.startNewRun(fireRateLevel = 1, damageLevel = 1)
        engine.enemies.clear()

        val boss = EnemyEntity(
            id = 999,
            type = EnemyType.BOSS,
            x = GameEngine.WORLD_WIDTH * 0.5f,
            y = 126f,
            baseX = GameEngine.WORLD_WIDTH * 0.5f,
            vx = 60f,
            vy = 0f,
            hp = 1000f,
            maxHp = 1000f,
            radius = 50f,
            bossPhase = 1,
            bossBeamState = 0,
            bossBeamTimer = 0.2f,
            scoreValue = 2000L,
            coinValue = 150L
        )
        engine.enemies.add(boss)

        // Drop boss HP below 25% to trigger Phase 3 and phase-transition glowing particles
        boss.hp = 200f
        engine.step(0.016f)
        assertEquals(3, boss.bossPhase)
        assertEquals(3, engine.hudState.value.bossPhase)
        assertTrue(engine.particles.any { it.isGlowing })

        // Verify player hit flash triggers when damaged without temporary shield
        engine.player.invulnTimer = 0f
        val hpBefore = engine.player.hp
        engine.enemies.add(
            EnemyEntity(
                id = 998,
                type = EnemyType.SCOUT,
                x = engine.player.x,
                y = engine.player.y,
                baseX = engine.player.x,
                vx = 0f,
                vy = 0f,
                hp = 10f,
                maxHp = 10f,
                radius = 16f,
                scoreValue = 100L,
                coinValue = 10L
            )
        )
        engine.step(0.016f)
        assertEquals(hpBefore - 1, engine.player.hp)
        assertTrue(engine.player.hitFlashTimer > 0f)
        assertTrue(engine.playerHitFlashAlpha > 0f)
    }

    @Test
    fun `bomb arsenal starts at 3, clears threats on launch, and replenishes up to max 3`() {
        val engine = GameEngine()
        engine.startNewRun(fireRateLevel = 1, damageLevel = 1)
        assertEquals(3, engine.bombs)
        assertEquals(3, engine.hudState.value.bombs)

        // Add enemy + enemy projectile + boss and trigger bomb
        engine.enemies.clear()
        engine.enemies.add(
            EnemyEntity(
                id = 700,
                type = EnemyType.SCOUT,
                x = 120f,
                y = 200f,
                baseX = 120f,
                vx = 0f,
                vy = 0f,
                hp = 50f,
                maxHp = 50f,
                radius = 16f,
                scoreValue = 100L,
                coinValue = 10L
            )
        )
        engine.enemies.add(
            EnemyEntity(
                id = 701,
                type = EnemyType.BOSS,
                x = 200f,
                y = 126f,
                baseX = 200f,
                vx = 0f,
                vy = 0f,
                hp = 1000f,
                maxHp = 1000f,
                radius = 50f,
                scoreValue = 2000L,
                coinValue = 100L
            )
        )
        engine.projectiles.add(
            com.example.game.Projectile(
                x = 200f,
                y = 300f,
                vx = 0f,
                vy = 180f,
                radius = 5f,
                damage = 1f,
                isPlayer = false
            )
        )

        assertTrue(engine.launchBomb())
        assertEquals(2, engine.bombs)
        assertEquals(2, engine.hudState.value.bombs)
        assertTrue(engine.bombShockwaves.isNotEmpty())
        assertTrue(engine.projectiles.none { !it.isPlayer })
        assertTrue(engine.enemies.none { it.type == EnemyType.SCOUT })
        val boss = engine.enemies.first { it.type == EnemyType.BOSS }
        assertTrue(boss.hp < 1000f)

        // Fire remaining 2 bombs and confirm 4th attempt returns false
        assertTrue(engine.launchBomb())
        assertTrue(engine.launchBomb())
        assertEquals(0, engine.bombs)
        org.junit.Assert.assertFalse(engine.launchBomb())

        // Collect 4 falling bomb drops and confirm stock strictly caps at 3
        repeat(4) {
            engine.powerUps.add(
                PowerUpDrop(
                    x = engine.player.x,
                    y = engine.player.y,
                    type = PowerUpType.BOMB
                )
            )
            engine.step(0.016f)
        }
        assertEquals(3, engine.bombs)
        assertEquals(3, engine.hudState.value.bombs)
    }

    @Test
    fun `near miss graze awards bonus score and bomb interrupts boss laser charge`() {
        val engine = GameEngine()
        engine.startNewRun(fireRateLevel = 1, damageLevel = 1)
        val initialScore = engine.hudState.value.score

        // Place an enemy bolt just outside hit radius (~26px away) to trigger graze bonus
        engine.projectiles.add(
            com.example.game.Projectile(
                x = engine.player.x + 25f,
                y = engine.player.y,
                vx = 0f,
                vy = 180f,
                radius = 5f,
                damage = 1f,
                isPlayer = false
            )
        )
        engine.step(0.016f)
        assertTrue(engine.hudState.value.score > initialScore)

        // Boss charging beam (bossBeamState = 1) gets interrupted by bomb launch
        val boss = EnemyEntity(
            id = 777,
            type = EnemyType.BOSS,
            x = 200f,
            y = 126f,
            baseX = 200f,
            vx = 0f,
            vy = 0f,
            hp = 1000f,
            maxHp = 1000f,
            radius = 50f,
            bossPhase = 2,
            bossBeamState = 1,
            bossBeamTimer = 0.8f,
            scoreValue = 2000L,
            coinValue = 100L
        )
        engine.enemies.clear()
        engine.enemies.add(boss)

        assertTrue(engine.launchBomb())
        assertEquals(0, boss.bossBeamState)
        assertTrue(engine.bombFlashAlpha > 0.2f)
    }
}
