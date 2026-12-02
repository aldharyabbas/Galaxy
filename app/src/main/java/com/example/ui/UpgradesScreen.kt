package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.data.WeaponSpecs
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SpaceOutline
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.SpaceVoid

@Composable
fun UpgradesScreen(
    profileState: UiState<PlayerProfile>,
    isMutating: Boolean,
    feedbackMessage: String?,
    onUpgradeFireRate: () -> Unit,
    onUpgradeDamage: () -> Unit,
    onDismissFeedback: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SpaceVoid, Color(0xFF0A1026), SpaceVoid)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val coins = (profileState as? UiState.Success)?.data?.coins ?: 0L

            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = SpaceSurfaceElevated,
                        border = BorderStroke(1.dp, SpaceOutline)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("upgrades_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.upgrades_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                CoinWalletChip(coins = coins)
            }

            AnimatedVisibility(visible = feedbackMessage != null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AlertRed.copy(alpha = 0.18f)),
                    border = BorderStroke(1.dp, AlertRed),
                    onClick = onDismissFeedback,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = feedbackMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlertRed,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (profileState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = profileState.message,
                        color = AlertRed,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                is UiState.Success -> {
                    val profile = profileState.data

                    WeaponLivePreviewCard(
                        fireRateLevel = profile.fireRateLevel,
                        damageLevel = profile.damageLevel
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Fire Rate Upgrade Card
                    val fireRateCost = WeaponSpecs.fireRateCost(profile.fireRateLevel)
                    val fireRateAtMax = profile.fireRateLevel >= WeaponSpecs.MAX_UPGRADE_LEVEL
                    val currentShots = WeaponSpecs.shotsPerSecond(profile.fireRateLevel)
                    val nextShots = WeaponSpecs.shotsPerSecond(
                        (profile.fireRateLevel + 1).coerceAtMost(WeaponSpecs.MAX_UPGRADE_LEVEL)
                    )

                    UpgradeStatCard(
                        title = stringResource(R.string.fire_rate_title),
                        description = stringResource(R.string.fire_rate_desc),
                        icon = Icons.Filled.Bolt,
                        accent = ElectricCyan,
                        level = profile.fireRateLevel,
                        maxLevel = WeaponSpecs.MAX_UPGRADE_LEVEL,
                        statSummary = if (fireRateAtMax) {
                            stringResource(R.string.shots_per_sec, currentShots)
                        } else {
                            "${stringResource(R.string.shots_per_sec, currentShots)}  ←  ${stringResource(R.string.shots_per_sec, nextShots)}"
                        },
                        cost = fireRateCost,
                        canAfford = profile.coins >= fireRateCost,
                        isAtMax = fireRateAtMax,
                        isMutating = isMutating,
                        testTag = "upgrade_fire_rate_button",
                        onUpgrade = onUpgradeFireRate
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Damage Power Upgrade Card
                    val damageCost = WeaponSpecs.damageCost(profile.damageLevel)
                    val damageAtMax = profile.damageLevel >= WeaponSpecs.MAX_UPGRADE_LEVEL
                    val currentDmg = WeaponSpecs.damagePerBolt(profile.damageLevel)
                    val nextDmg = WeaponSpecs.damagePerBolt(
                        (profile.damageLevel + 1).coerceAtMost(WeaponSpecs.MAX_UPGRADE_LEVEL)
                    )

                    UpgradeStatCard(
                        title = stringResource(R.string.damage_power_title),
                        description = stringResource(R.string.damage_power_desc),
                        icon = Icons.Filled.Whatshot,
                        accent = PlasmaMagenta,
                        level = profile.damageLevel,
                        maxLevel = WeaponSpecs.MAX_UPGRADE_LEVEL,
                        statSummary = if (damageAtMax) {
                            stringResource(R.string.damage_per_shot, currentDmg)
                        } else {
                            "${stringResource(R.string.damage_per_shot, currentDmg)}  ←  ${stringResource(R.string.damage_per_shot, nextDmg)}"
                        },
                        cost = damageCost,
                        canAfford = profile.coins >= damageCost,
                        isAtMax = damageAtMax,
                        isMutating = isMutating,
                        testTag = "upgrade_damage_button",
                        onUpgrade = onUpgradeDamage
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun WeaponLivePreviewCard(
    fireRateLevel: Int,
    damageLevel: Int
) {
    val transition = rememberInfiniteTransition(label = "weapon_preview")
    val animProgress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (WeaponSpecs.fireIntervalSeconds(fireRateLevel) * 1400f).toInt().coerceIn(220, 650),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "bolt_cycle"
    )

    val streams = WeaponSpecs.cannonStreams(fireRateLevel)
    val boltColor = when {
        damageLevel >= 10 -> SolarGold
        damageLevel >= 6 -> NebulaViolet
        damageLevel >= 3 -> Color(0xFF40C4FF)
        else -> ElectricCyan
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        border = BorderStroke(1.dp, boltColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SpaceVoid.copy(alpha = 0.75f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val shipY = size.height * 0.76f
                val r = 24.dp.toPx()

                // Draw simulated plasma bolts shooting upward
                val travel = (shipY - 12.dp.toPx())
                val t = animProgress.value
                for (waveIdx in 0..1) {
                    val phase = (t + waveIdx * 0.5f) % 1f
                    val by = shipY - r - phase * travel
                    val boltOffsets = when (streams) {
                        1 -> listOf(0f to 0f)
                        2 -> listOf(-14.dp.toPx() to 0f, 14.dp.toPx() to 0f)
                        3 -> listOf(0f to 0f, -16.dp.toPx() to -18.dp.toPx() * phase, 16.dp.toPx() to 18.dp.toPx() * phase)
                        else -> listOf(
                            -9.dp.toPx() to -4.dp.toPx() * phase,
                            9.dp.toPx() to 4.dp.toPx() * phase,
                            -20.dp.toPx() to -24.dp.toPx() * phase,
                            20.dp.toPx() to 24.dp.toPx() * phase
                        )
                    }
                    boltOffsets.forEach { (ox, spreadX) ->
                        val bx = cx + ox + spreadX
                        drawLine(
                            color = boltColor.copy(alpha = 0.45f),
                            start = Offset(bx, by - 12.dp.toPx()),
                            end = Offset(bx, by + 10.dp.toPx()),
                            strokeWidth = (5.dp.toPx() + damageLevel * 0.25.dp.toPx()),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(bx, by - 9.dp.toPx()),
                            end = Offset(bx, by + 7.dp.toPx()),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Draw fighter ship
                translate(left = cx, top = shipY) {
                    val hull = Path().apply {
                        moveTo(0f, -r * 1.15f)
                        lineTo(r * 0.38f, -r * 0.2f)
                        lineTo(r * 1.15f, r * 0.65f)
                        lineTo(r * 0.45f, r * 0.55f)
                        lineTo(r * 0.24f, r * 0.85f)
                        lineTo(-r * 0.24f, r * 0.85f)
                        lineTo(-r * 0.45f, r * 0.55f)
                        lineTo(-r * 1.15f, r * 0.65f)
                        lineTo(-r * 0.38f, -r * 0.2f)
                        close()
                    }
                    drawPath(hull, color = Color(0xFF102244))
                    drawPath(hull, color = ElectricCyan, style = Stroke(width = 2.dp.toPx()))
                }
            }
        }
    }
}

@Composable
private fun UpgradeStatCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    level: Int,
    maxLevel: Int,
    statSummary: String,
    cost: Long,
    canAfford: Boolean,
    isAtMax: Boolean,
    isMutating: Boolean,
    testTag: String,
    onUpgrade: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = statSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = SpaceSurfaceElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stringResource(R.string.level_badge, level, maxLevel),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 15-pip Level Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (pip in 1..maxLevel) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (pip <= level) accent else SpaceSurfaceElevated
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onUpgrade,
                enabled = !isAtMax && canAfford && !isMutating,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford && !isAtMax) accent else SpaceSurfaceElevated,
                    contentColor = if (canAfford && !isAtMax) SpaceVoid else MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledContainerColor = SpaceSurfaceElevated,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                if (isMutating) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (isAtMax) {
                    Text(
                        text = stringResource(R.string.max_level_reached),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.MonetizationOn,
                        contentDescription = null,
                        tint = if (canAfford) SpaceVoid else SolarGold.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (canAfford) {
                            stringResource(R.string.upgrade_action, cost)
                        } else {
                            "${stringResource(R.string.insufficient_coins)} ($cost)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
