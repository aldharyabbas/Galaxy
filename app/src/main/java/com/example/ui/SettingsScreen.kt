package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.GameSettings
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
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onMusicEnabledChange: (Boolean) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxEnabledChange: (Boolean) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onScreenShakeChange: (Boolean) -> Unit,
    onControlSensitivityChange: (Float) -> Unit,
    onTestSfx: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SpaceVoid, Color(0xFF0A1028), SpaceVoid)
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
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = SpaceSurfaceElevated,
                    border = BorderStroke(1.dp, SpaceOutline)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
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
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Background Music Card with Equalizer Preview
            SettingsSectionCard(
                title = stringResource(R.string.music_section_title),
                icon = Icons.Filled.MusicNote,
                accent = ElectricCyan
            ) {
                // Now Playing Banner for Vector of the Vanguard
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SpaceSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (settings.musicEnabled) ElectricCyan.copy(alpha = 0.45f) else SpaceOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.music_track_name),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ElectricCyan
                            )
                            Text(
                                text = stringResource(R.string.music_track_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AudioEqualizerBars(isActive = settings.musicEnabled && settings.musicVolume > 0.01f)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                ToggleSettingRow(
                    label = stringResource(R.string.enable_music),
                    checked = settings.musicEnabled,
                    accent = ElectricCyan,
                    testTag = "music_toggle_switch",
                    onCheckedChange = onMusicEnabledChange
                )

                Spacer(modifier = Modifier.height(8.dp))

                SliderSettingRow(
                    label = stringResource(R.string.music_volume),
                    value = settings.musicVolume,
                    valueRange = 0f..1f,
                    valueLabel = "${(settings.musicVolume * 100).roundToInt()}%",
                    enabled = settings.musicEnabled,
                    accent = ElectricCyan,
                    onValueChange = onMusicVolumeChange
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sound Effects Card
            SettingsSectionCard(
                title = stringResource(R.string.sfx_section_title),
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                accent = SolarGold
            ) {
                ToggleSettingRow(
                    label = stringResource(R.string.enable_sfx),
                    checked = settings.sfxEnabled,
                    accent = SolarGold,
                    testTag = "sfx_toggle_switch",
                    onCheckedChange = onSfxEnabledChange
                )

                Spacer(modifier = Modifier.height(8.dp))

                SliderSettingRow(
                    label = stringResource(R.string.sfx_volume),
                    value = settings.sfxVolume,
                    valueRange = 0f..1f,
                    valueLabel = "${(settings.sfxVolume * 100).roundToInt()}%",
                    enabled = settings.sfxEnabled,
                    accent = SolarGold,
                    onValueChange = onSfxVolumeChange
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onTestSfx,
                    enabled = settings.sfxEnabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarGold,
                        contentColor = SpaceVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_sfx_button")
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.test_sfx_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Gameplay & Controls Card
            SettingsSectionCard(
                title = stringResource(R.string.gameplay_section_title),
                icon = Icons.Filled.TouchApp,
                accent = NebulaViolet
            ) {
                ToggleSettingRow(
                    label = stringResource(R.string.screen_shake_label),
                    checked = settings.screenShakeEnabled,
                    accent = PlasmaMagenta,
                    icon = Icons.Filled.Vibration,
                    testTag = "screen_shake_switch",
                    onCheckedChange = onScreenShakeChange
                )

                Spacer(modifier = Modifier.height(8.dp))

                SliderSettingRow(
                    label = stringResource(R.string.control_sensitivity_label),
                    value = settings.controlSensitivity,
                    valueRange = 0.8f..1.5f,
                    valueLabel = String.format("%.2fx", settings.controlSensitivity),
                    enabled = true,
                    accent = NebulaViolet,
                    onValueChange = onControlSensitivityChange
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AudioEqualizerBars(isActive: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(26.dp)
    ) {
        for (i in 0..3) {
            val h = if (isActive) {
                8.dp + (16.dp * abs(sin(phase + i * 0.9f)))
            } else {
                5.dp
            }
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isActive) ElectricCyan else SpaceOutline)
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    label: String,
    checked: Boolean,
    accent: Color,
    icon: ImageVector? = null,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SpaceVoid,
                checkedTrackColor = accent
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    enabled: Boolean,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SpaceSurfaceElevated
            )
        )
    }
}
