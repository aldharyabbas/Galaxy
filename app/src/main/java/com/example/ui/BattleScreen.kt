package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.SoundEffectsManager
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.SpaceCanvas
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.SpaceVoid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BattleScreen(
    fireRateLevel: Int,
    damageLevel: Int,
    soundEffectsManager: SoundEffectsManager,
    screenShakeEnabled: Boolean,
    controlSensitivity: Float,
    onRunFinished: (earnedCoins: Long, score: Long, waveReached: Int, enemiesDestroyed: Long) -> Unit,
    onNavigateToUpgrades: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToHangar: () -> Unit
) {
    val engine = remember(soundEffectsManager) {
        GameEngine(onSoundEvent = { soundEffectsManager.play(it) })
    }
    val hudState by engine.hudState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    var viewWidthPx by remember { mutableFloatStateOf(1080f) }
    var runSaved by remember { mutableStateOf(false) }
    var prevHp by remember { mutableIntStateOf(5) }
    var prevBombs by remember { mutableIntStateOf(3) }

    LaunchedEffect(screenShakeEnabled) {
        engine.screenShakeEnabled = screenShakeEnabled
    }

    LaunchedEffect(Unit) {
        runSaved = false
        prevHp = 5
        prevBombs = GameEngine.MAX_BOMBS
        engine.startNewRun(fireRateLevel = fireRateLevel, damageLevel = damageLevel)
    }

    LaunchedEffect(hudState.hp, hudState.bombs) {
        if (hudState.hp < prevHp || hudState.bombs < prevBombs) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevHp = hudState.hp
        prevBombs = hudState.bombs
    }

    // Save rewards automatically once when Game Over occurs
    LaunchedEffect(hudState.phase) {
        if (hudState.phase == GamePhase.GAME_OVER && !runSaved) {
            runSaved = true
            onRunFinished(
                hudState.coinsCollected,
                hudState.score,
                hudState.wave,
                hudState.enemiesDestroyed
            )
        }
    }

    // 60 FPS frame loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    engine.step(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    BackHandler(enabled = hudState.phase == GamePhase.PLAYING) {
        engine.setPaused(true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    viewWidthPx = size.width.toFloat()
                    engine.updateViewport(size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(controlSensitivity) {
                var lastTapTimeMs = 0L
                val doubleTapTimeoutMs = 340L
                val tapSlopPx = viewConfiguration.touchSlop * 1.4f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val pointerId = down.id
                    var totalDragDistance = 0f
                    var upTimeMs = down.uptimeMillis
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            upTimeMs = change.uptimeMillis
                            break
                        }
                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            totalDragDistance += delta.getDistance()
                            change.consume()
                            val scale = (viewWidthPx / GameEngine.WORLD_WIDTH).coerceAtLeast(0.1f)
                            engine.movePlayerBy(
                                dxWorld = (delta.x / scale) * controlSensitivity,
                                dyWorld = (delta.y / scale) * controlSensitivity
                            )
                        }
                    }
                    if (totalDragDistance <= tapSlopPx) {
                        if (lastTapTimeMs > 0L && (upTimeMs - lastTapTimeMs) <= doubleTapTimeoutMs) {
                            engine.launchBomb()
                            lastTapTimeMs = 0L
                        } else {
                            lastTapTimeMs = upTimeMs
                        }
                    } else {
                        lastTapTimeMs = 0L
                    }
                }
            }
    ) {
        // 60 FPS Space Combat Canvas
        SpaceCanvas(engine = engine, modifier = Modifier.fillMaxSize())

        // Safe-Area Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Wave & Score Pill + Wave Progress Bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SpaceSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.wave_number, hudState.wave),
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = hudState.score.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { hudState.waveProgress },
                            color = if (hudState.isBossWave) PlasmaMagenta else ElectricCyan,
                            trackColor = SpaceSurfaceElevated,
                            modifier = Modifier
                                .width(126.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }

                // Coins + HP + Pause
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SpaceSurface.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = stringResource(R.string.coins_label),
                                tint = SolarGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = hudState.coinsCollected.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = SpaceSurface.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                    ) {
                        IconButton(
                            onClick = { engine.setPaused(hudState.phase == GamePhase.PLAYING) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_battle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(R.string.pause_cd),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Player Hull Integrity Hearts + Bomb Stock + Active Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..hudState.maxHp) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = if (i <= hudState.hp) hudState.hpColor else SpaceSurfaceElevated,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                val bombLaunchCd = stringResource(R.string.bomb_launch_cd)
                Surface(
                    onClick = { engine.launchBomb() },
                    enabled = hudState.bombs > 0 && hudState.phase == GamePhase.PLAYING,
                    shape = RoundedCornerShape(14.dp),
                    color = SpaceSurface.copy(alpha = 0.80f),
                    border = BorderStroke(
                        1.dp,
                        if (hudState.bombs > 0) SolarGold.copy(alpha = 0.65f) else SpaceSurfaceElevated
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = bombLaunchCd }
                        .testTag("bomb_stock_indicator")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.bombs_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hudState.bombs > 0) SolarGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        for (i in 1..hudState.maxBombs) {
                            Icon(
                                imageVector = Icons.Filled.Flare,
                                contentDescription = null,
                                tint = if (i <= hudState.bombs) SolarGold else SpaceSurfaceElevated,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (
                hudState.comboMultiplier > 1 ||
                hudState.tempShieldSecondsLeft > 0f ||
                hudState.spreadShotSecondsLeft > 0f ||
                hudState.speedBoostSecondsLeft > 0f
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hudState.comboMultiplier > 1) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NebulaViolet.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, NebulaViolet)
                        ) {
                            Text(
                                text = stringResource(R.string.combo_badge, hudState.comboMultiplier),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (hudState.tempShieldSecondsLeft > 0f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldShield.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, EmeraldShield)
                        ) {
                            Text(
                                text = "${stringResource(R.string.powerup_shield_active)} ${hudState.tempShieldSecondsLeft.toInt() + 1}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldShield,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (hudState.spreadShotSecondsLeft > 0f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PlasmaMagenta.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, PlasmaMagenta)
                        ) {
                            Text(
                                text = "${stringResource(R.string.powerup_spread_active)} ${hudState.spreadShotSecondsLeft.toInt() + 1}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = PlasmaMagenta,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (hudState.speedBoostSecondsLeft > 0f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SolarGold.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, SolarGold)
                        ) {
                            Text(
                                text = "${stringResource(R.string.powerup_speed_active)} ${hudState.speedBoostSecondsLeft.toInt() + 1}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarGold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Boss Health Bar
            val bossHp = hudState.bossHpFraction
            if (bossHp != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val bossPhaseText = when (hudState.bossPhase) {
                    3 -> stringResource(R.string.boss_phase_3)
                    2 -> stringResource(R.string.boss_phase_2)
                    else -> stringResource(R.string.boss_phase_1)
                }
                val bossBarColor = when (hudState.bossPhase) {
                    3 -> AlertRed
                    2 -> SolarGold
                    else -> PlasmaMagenta
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = bossPhaseText,
                        style = MaterialTheme.typography.labelLarge,
                        color = bossBarColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { bossHp },
                        color = bossBarColor,
                        trackColor = SpaceSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Wave Announcement Banner
        AnimatedVisibility(
            visible = hudState.waveBannerTimer > 0f && hudState.phase == GamePhase.PLAYING,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SpaceSurface.copy(alpha = 0.86f),
                border = BorderStroke(
                    1.5.dp,
                    if (hudState.isBossWave) PlasmaMagenta else ElectricCyan
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (hudState.isBossWave) {
                            stringResource(R.string.boss_wave_banner)
                        } else {
                            stringResource(R.string.wave_banner, hudState.wave)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (hudState.isBossWave) PlasmaMagenta else ElectricCyan,
                        textAlign = TextAlign.Center
                    )
                    if (hudState.wave == 1) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.drag_to_fly_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Pause Overlay
        if (hudState.phase == GamePhase.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceVoid.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = SpaceSurface),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.pause_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = ElectricCyan,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = { engine.setPaused(false) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = SpaceVoid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_battle_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.resume_battle),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.settings_title))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExitToHangar,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("retreat_to_hangar_button")
                        ) {
                            Text(text = stringResource(R.string.retreat_to_hangar))
                        }
                    }
                }
            }
        }

        // Game Over Summary Overlay
        if (hudState.phase == GamePhase.GAME_OVER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceVoid.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = SpaceSurface),
                    border = BorderStroke(1.5.dp, PlasmaMagenta.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.game_over_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = AlertRed,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        SummaryRow(
                            label = stringResource(R.string.run_score),
                            value = hudState.score.toString(),
                            accent = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SummaryRow(
                            label = stringResource(R.string.run_wave_reached),
                            value = hudState.wave.toString(),
                            accent = NebulaViolet
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SummaryRow(
                            label = stringResource(R.string.run_coins_earned),
                            value = "+${hudState.coinsCollected}",
                            accent = SolarGold
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Button(
                            onClick = {
                                runSaved = false
                                engine.startNewRun(
                                    fireRateLevel = fireRateLevel,
                                    damageLevel = damageLevel
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = SpaceVoid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("play_again_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.play_again),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onNavigateToUpgrades,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SolarGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("gameover_upgrades_button")
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.weapon_upgrades),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onExitToHangar,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("gameover_hangar_button")
                        ) {
                            Text(text = stringResource(R.string.retreat_to_hangar))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SpaceSurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
    }
}
