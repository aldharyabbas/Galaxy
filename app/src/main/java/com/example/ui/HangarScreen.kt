package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun HangarScreen(
    profileState: UiState<PlayerProfile>,
    isOfflineMode: Boolean,
    onLaunchBattle: () -> Unit,
    onOpenUpgrades: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    onSignOutOrSwitchMode: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hangar_nebula_1796227512700),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.35f
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SpaceVoid.copy(alpha = 0.65f),
                            SpaceVoid.copy(alpha = 0.90f),
                            SpaceVoid
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (profileState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
                is UiState.Error -> {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 64.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = profileState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = AlertRed
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onRetry) {
                                Text(text = stringResource(R.string.retry))
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val profile = profileState.data

                    // Top Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hangar_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.pilot_callsign, profile.displayName),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isOfflineMode) SolarGold.copy(alpha = 0.15f) else ElectricCyan.copy(alpha = 0.15f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isOfflineMode) SolarGold.copy(alpha = 0.5f) else ElectricCyan.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (isOfflineMode) R.string.mode_local_badge else R.string.mode_cloud_badge
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isOfflineMode) SolarGold else ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CoinWalletChip(coins = profile.coins)
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = SpaceSurfaceElevated,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                            ) {
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = stringResource(R.string.settings_cd),
                                        tint = ElectricCyan
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = SpaceSurfaceElevated,
                                border = BorderStroke(1.dp, SpaceOutline)
                            ) {
                                IconButton(
                                    onClick = onSignOutOrSwitchMode,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = stringResource(
                                            if (isOfflineMode) R.string.switch_mode else R.string.sign_out
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Animated Spacecraft Showcase Card
                    HangarShipShowcase(profile = profile)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Pilot Stats Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            title = stringResource(R.string.high_score_label),
                            value = profile.highScore.toString(),
                            icon = Icons.Filled.EmojiEvents,
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = stringResource(R.string.highest_wave_label),
                            value = profile.highestWave.toString(),
                            icon = Icons.Filled.Explore,
                            accent = NebulaViolet,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = stringResource(R.string.enemies_destroyed_label),
                            value = profile.totalEnemiesDestroyed.toString(),
                            icon = Icons.Filled.Whatshot,
                            accent = PlasmaMagenta,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Launch Battle Primary Action
                    Button(
                        onClick = onLaunchBattle,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = SpaceVoid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("launch_battle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.launch_battle),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Weapon Upgrades Secondary Action
                    OutlinedButton(
                        onClick = onOpenUpgrades,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, SolarGold.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SpaceSurfaceElevated.copy(alpha = 0.85f),
                            contentColor = SolarGold
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("open_upgrades_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.weapon_upgrades),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tactical Combat Briefing Tip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SpaceSurface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flare,
                                contentDescription = null,
                                tint = SolarGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.hangar_bomb_tip),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
fun CoinWalletChip(
    coins: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = SpaceSurfaceElevated,
        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = stringResource(R.string.coins_label),
                tint = SolarGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = SolarGold
            )
        }
    }
}

@Composable
private fun HangarShipShowcase(profile: PlayerProfile) {
    val transition = rememberInfiniteTransition(label = "hangar_hover")
    val hoverOffset by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hover_offset"
    )
    val thrusterPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "thruster_pulse"
    )

    val streams = WeaponSpecs.cannonStreams(profile.fireRateLevel)
    val tierTitle = when (streams) {
        1 -> stringResource(R.string.weapon_tier_single)
        2 -> stringResource(R.string.weapon_tier_twin)
        3 -> stringResource(R.string.weapon_tier_triple)
        else -> stringResource(R.string.weapon_tier_hyper)
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface.copy(alpha = 0.88f)),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                NebulaViolet.copy(alpha = 0.25f),
                                ElectricCyan.copy(alpha = 0.09f),
                                SpaceVoid.copy(alpha = 0.85f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.48f + hoverOffset.dp.toPx() * 0.5f
                    val r = 42.dp.toPx()

                    // Subtle drifting starfield in Hangar viewport
                    val starPhase = thrusterPulse / 6.28f
                    for (sIdx in 0..17) {
                        val sx = ((sIdx * 73 + 29) % 100) / 100f * size.width
                        val sy = ((((sIdx * 37) % 100) / 100f + starPhase) % 1f) * size.height
                        drawCircle(
                            color = (if (sIdx % 3 == 0) ElectricCyan else Color.White).copy(alpha = 0.42f),
                            radius = (1.1f + (sIdx % 2) * 0.8f).dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }

                    // Rotating holographic orbital radar ring around ship
                    val ringR = r * 1.55f
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.16f),
                        radius = ringR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawArc(
                        color = ElectricCyan.copy(alpha = 0.55f),
                        startAngle = starPhase * 360f,
                        sweepAngle = 85f,
                        useCenter = false,
                        topLeft = Offset(cx - ringR, cy - ringR),
                        size = Size(ringR * 2f, ringR * 2f),
                        style = Stroke(width = 2.2.dp.toPx())
                    )

                    translate(left = cx, top = cy) {
                        val flameLen = r * (0.8f + 0.28f * abs(sin(thrusterPulse)))
                        for (ox in listOf(-r * 0.32f, r * 0.32f)) {
                            drawOval(
                                brush = Brush.verticalGradient(
                                    listOf(SolarGold, ElectricCyan.copy(alpha = 0.5f), Color.Transparent),
                                    startY = r * 0.55f,
                                    endY = r * 0.55f + flameLen
                                ),
                                topLeft = Offset(ox - r * 0.13f, r * 0.55f),
                                size = Size(r * 0.26f, flameLen)
                            )
                        }

                        val hull = Path().apply {
                            moveTo(0f, -r * 1.25f)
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
                        drawPath(
                            hull,
                            brush = Brush.verticalGradient(listOf(Color(0xFF1A3A5F), Color(0xFF0A142E)))
                        )
                        drawPath(hull, color = ElectricCyan, style = Stroke(width = 3.dp.toPx()))

                        if (streams >= 2) {
                            for (side in listOf(-1f, 1f)) {
                                drawCircle(
                                    color = if (streams >= 4) SolarGold else NebulaViolet,
                                    radius = r * 0.16f,
                                    center = Offset(side * r * 0.82f, r * 0.25f)
                                )
                            }
                        }

                        val canopy = Path().apply {
                            moveTo(0f, -r * 0.62f)
                            lineTo(r * 0.22f, 0f)
                            lineTo(0f, r * 0.35f)
                            lineTo(-r * 0.22f, 0f)
                            close()
                        }
                        drawPath(canopy, color = ElectricCyan.copy(alpha = 0.88f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = NebulaViolet.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, NebulaViolet.copy(alpha = 0.6f))
            ) {
                Text(
                    text = tierTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.shots_per_sec,
                            WeaponSpecs.shotsPerSecond(profile.fireRateLevel)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Whatshot, contentDescription = null, tint = PlasmaMagenta, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.damage_per_shot,
                            WeaponSpecs.damagePerBolt(profile.damageLevel)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface.copy(alpha = 0.9f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
