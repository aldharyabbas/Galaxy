package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.GameSettingsRepository
import com.example.data.LocalProgressRepository
import com.example.data.WeaponSpecs
import com.example.data.local.LocalPlayerDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("حارس المجرة", appName)
    }

    @Test
    fun `local room repository persists coins upgrades and high scores offline`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LocalPlayerDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = LocalProgressRepository(db.localPlayerDao())
            assertTrue(repo.ensureInitialized().isSuccess)

            // Record run rewards offline
            assertTrue(
                repo.recordRunRewards(
                    earnedCoins = 120L,
                    score = 3400L,
                    waveReached = 4,
                    enemiesDestroyed = 25L
                ).isSuccess
            )

            // Upgrade Fire Rate (cost at level 1 is 40 coins)
            val fireRateCost = WeaponSpecs.fireRateCost(1)
            assertTrue(repo.upgradeFireRate().isSuccess)

            // Upgrade Damage Power (cost at level 1 is 50 coins)
            val damageCost = WeaponSpecs.damageCost(1)
            assertTrue(repo.upgradeDamage().isSuccess)

            val profile = repo.observeProfile().first()
            assertNotNull(profile)
            assertEquals(120L - fireRateCost - damageCost, profile!!.coins)
            assertEquals(2, profile.fireRateLevel)
            assertEquals(2, profile.damageLevel)
            assertEquals(3400L, profile.highScore)
            assertEquals(4, profile.highestWave)
            assertEquals(25L, profile.totalEnemiesDestroyed)
        } finally {
            db.close()
        }
    }

    @Test
    fun `game settings repository persists music, sfx, shake, and sensitivity preferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GameSettingsRepository(context)
        repo.setMusicEnabled(false)
        repo.setMusicVolume(0.45f)
        repo.setSfxEnabled(false)
        repo.setSfxVolume(0.6f)
        repo.setScreenShakeEnabled(false)
        repo.setControlSensitivity(1.35f)

        val reloaded = GameSettingsRepository(context).settings.value
        assertFalse(reloaded.musicEnabled)
        assertEquals(0.45f, reloaded.musicVolume, 0.001f)
        assertFalse(reloaded.sfxEnabled)
        assertEquals(0.6f, reloaded.sfxVolume, 0.001f)
        assertFalse(reloaded.screenShakeEnabled)
        assertEquals(1.35f, reloaded.controlSensitivity, 0.001f)
    }
}
