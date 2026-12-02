package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WeaponSpecs
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SpaceVoid
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpaceCanvas(
    engine: GameEngine,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val tick = engine.frameTick // Subscribes Canvas redraws to 60 FPS frame ticks

    val popupStyle = remember {
        TextStyle(
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read tick explicitly so Compose invalidates draw pass every frame
        @Suppress("UNUSED_EXPRESSION")
        tick

        val scale = size.width / GameEngine.WORLD_WIDTH
        val shakeOffset = if (engine.screenShake > 0.2f) {
            val phase = (tick % 100L).toFloat()
            Offset(
                x = sin(phase * 1.9f) * engine.screenShake * scale,
                y = cos(phase * 2.3f) * engine.screenShake * scale
            )
        } else {
            Offset.Zero
        }

        // Deep Space Backdrop
        drawRect(color = SpaceVoid)
        val isBossPresent = engine.enemies.any { it.type == EnemyType.BOSS }
        drawNebulaGlows(size, tick = tick, isBossPresent = isBossPresent)
        drawDistantPlanet(size, tick = tick, isBossPresent = isBossPresent)
        drawShootingStars(engine.shootingStars, size)
        drawStars(engine.stars, size, tick = tick, isWarpActive = engine.speedBoostTimer > 0f)

        withTransform({
            translate(left = shakeOffset.x, top = shakeOffset.y)
        }) {
            drawCoins(engine.coins, scale)
            drawPowerUps(engine.powerUps, scale)
            drawWingTrails(engine.wingTrails, scale)
            drawProjectiles(engine.projectiles, scale, tick)
            drawEnemies(engine.enemies, scale, tick)
            drawAfterimages(engine.afterimages, scale)
            drawPlayerShip(engine, scale)
            drawBombShockwaves(engine.bombShockwaves, scale)
            drawShrapnel(engine.shrapnelShards, scale)
            drawParticles(engine.particles, scale)
            drawFloatingPopups(engine.floatingTexts, scale, textMeasurer, popupStyle)
        }

        // Golden-white screen flash during bomb shockwave detonation
        if (engine.bombFlashAlpha > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = engine.bombFlashAlpha * 0.75f),
                        SolarGold.copy(alpha = engine.bombFlashAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.6f),
                    radius = size.maxDimension * 0.85f
                )
            )
        }

        // Hyperspace edge speed lines during Speed Boost
        if (engine.speedBoostTimer > 0f) {
            drawSpeedWarpLines(size, tick)
        }

        // Red damage impact screen vignette flash
        if (engine.playerHitFlashAlpha > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, AlertRed.copy(alpha = engine.playerHitFlashAlpha)),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.maxDimension * 0.72f
                )
            )
        } else {
            // Subtle deep-space peripheral vignette for cinematic contrast
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, SpaceVoid.copy(alpha = 0.42f)),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.maxDimension * 0.78f
                )
            )
        }
    }
}

private fun DrawScope.drawSpeedWarpLines(canvasSize: Size, tick: Long) {
    val phase = (tick % 600L).toFloat() * 0.14f
    for (idx in 0..9) {
        val isLeft = idx % 2 == 0
        val lane = idx / 2
        val x = if (isLeft) canvasSize.width * (0.04f + lane * 0.025f) else canvasSize.width * (0.96f - lane * 0.025f)
        val yProgress = ((phase + idx * 0.37f) % 1.4f) - 0.2f
        val yStart = yProgress * canvasSize.height
        val len = canvasSize.height * 0.14f
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, SolarGold.copy(alpha = 0.32f), ElectricCyan.copy(alpha = 0.24f), Color.Transparent),
                startY = yStart,
                endY = yStart + len
            ),
            start = Offset(x, yStart),
            end = Offset(x, yStart + len),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawNebulaGlows(canvasSize: Size, tick: Long, isBossPresent: Boolean) {
    val drift = (tick % 10000L).toFloat() * 0.012f
    val c1 = Offset(
        x = canvasSize.width * (0.20f + 0.04f * sin(drift)),
        y = canvasSize.height * (0.28f + 0.03f * cos(drift * 0.8f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(NebulaViolet.copy(alpha = 0.25f), Color.Transparent),
            center = c1,
            radius = canvasSize.width * 0.74f
        ),
        center = c1,
        radius = canvasSize.width * 0.74f
    )
    val c2 = Offset(
        x = canvasSize.width * (0.84f - 0.04f * cos(drift * 0.9f)),
        y = canvasSize.height * (0.65f + 0.04f * sin(drift * 0.7f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ElectricCyan.copy(alpha = 0.17f), Color.Transparent),
            center = c2,
            radius = canvasSize.width * 0.70f
        ),
        center = c2,
        radius = canvasSize.width * 0.70f
    )
    val c3 = Offset(
        x = canvasSize.width * (0.52f + 0.05f * sin(drift * 0.6f)),
        y = canvasSize.height * 0.14f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isBossPresent) AlertRed.copy(alpha = 0.18f + 0.06f * abs(sin(drift * 4f)))
                else PlasmaMagenta.copy(alpha = 0.11f),
                Color.Transparent
            ),
            center = c3,
            radius = canvasSize.width * 0.62f
        ),
        center = c3,
        radius = canvasSize.width * 0.62f
    )
}

private fun DrawScope.drawDistantPlanet(canvasSize: Size, tick: Long, isBossPresent: Boolean) {
    val drift = (tick % 20000L).toFloat() * 0.004f
    val px = canvasSize.width * (0.82f + 0.02f * sin(drift))
    val py = canvasSize.height * (0.22f + 0.015f * cos(drift))
    val pr = canvasSize.width * 0.15f
    val rimColor = if (isBossPresent) AlertRed else ElectricCyan

    // Soft planetary atmospheric halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(rimColor.copy(alpha = 0.14f), NebulaViolet.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(px, py),
            radius = pr * 1.65f
        ),
        radius = pr * 1.65f,
        center = Offset(px, py)
    )

    // Planet body (shaded sphere)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isBossPresent) Color(0xFF3A1326) else Color(0xFF1F2B57),
                SpaceVoid.copy(alpha = 0.94f)
            ),
            center = Offset(px - pr * 0.35f, py - pr * 0.35f),
            radius = pr * 1.3f
        ),
        radius = pr,
        center = Offset(px, py)
    )

    // Crescent rim highlight
    drawArc(
        color = rimColor.copy(alpha = 0.34f),
        startAngle = 155f,
        sweepAngle = 125f,
        useCenter = false,
        topLeft = Offset(px - pr, py - pr),
        size = Size(pr * 2f, pr * 2f),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
    )

    // Tilted planetary ring
    withTransform({
        translate(left = px, top = py)
        rotate(degrees = -22f, pivot = Offset.Zero)
    }) {
        drawArc(
            color = rimColor.copy(alpha = 0.24f),
            startAngle = -15f,
            sweepAngle = 210f,
            useCenter = false,
            topLeft = Offset(-pr * 1.75f, -pr * 0.36f),
            size = Size(pr * 3.5f, pr * 0.72f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = NebulaViolet.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(-pr * 1.52f, -pr * 0.28f),
            size = Size(pr * 3.04f, pr * 0.56f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawShootingStars(shootingStars: List<ShootingStar>, canvasSize: Size) {
    for (i in shootingStars.indices) {
        val st = shootingStars[i]
        val alpha = (st.life / st.maxLife).coerceIn(0f, 1f)
        val head = Offset(st.xNorm * canvasSize.width, st.yNorm * canvasSize.height)
        val mag = kotlin.math.sqrt(st.vxNorm * st.vxNorm + st.vyNorm * st.vyNorm).coerceAtLeast(0.01f)
        val tailLenPx = st.lengthDp.dp.toPx()
        val tail = Offset(
            x = head.x - (st.vxNorm / mag) * tailLenPx,
            y = head.y - (st.vyNorm / mag) * tailLenPx
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = alpha * 0.9f), st.tint.copy(alpha = alpha * 0.5f), Color.Transparent),
                start = head,
                end = tail
            ),
            start = head,
            end = tail,
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = 1.8.dp.toPx(),
            center = head
        )
    }
}

private fun DrawScope.drawStars(stars: List<Star>, canvasSize: Size, tick: Long, isWarpActive: Boolean) {
    val phaseBase = (tick % 3600L).toFloat() * 0.055f
    for (i in stars.indices) {
        val star = stars[i]
        val center = Offset(star.xNorm * canvasSize.width, star.yNorm * canvasSize.height)
        val radiusPx = star.sizeDp.dp.toPx() * 0.5f
        val twinkle = (0.72f + 0.28f * sin(phaseBase + star.xNorm * 23f + i * 0.9f)).coerceIn(0.35f, 1f)
        val starAlpha = (star.alpha * twinkle).coerceIn(0.15f, 1f)

        if (isWarpActive && star.sizeDp >= 1.6f) {
            val streakLen = (star.sizeDp * 9.5f).dp.toPx()
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, star.tint.copy(alpha = starAlpha * 0.85f)),
                    startY = center.y - streakLen,
                    endY = center.y
                ),
                start = Offset(center.x, center.y - streakLen),
                end = center,
                strokeWidth = radiusPx * 1.45f,
                cap = StrokeCap.Round
            )
        } else if (star.sizeDp >= 2.2f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(star.tint.copy(alpha = starAlpha * 0.48f), Color.Transparent),
                    center = center,
                    radius = radiusPx * 3.4f
                ),
                radius = radiusPx * 3.4f,
                center = center
            )
        }

        drawCircle(
            color = star.tint.copy(alpha = starAlpha),
            radius = radiusPx,
            center = center
        )
    }
}

private fun DrawScope.drawPlayerShip(engine: GameEngine, scale: Float) {
    val p = engine.player
    if (p.hp <= 0) return

    // Blink during post-hit invulnerability, but always keep ship visible during initial bright hit-flash
    if (p.hitFlashTimer <= 0f && p.invulnTimer > 0f && ((p.invulnTimer * 18f).toInt() % 2 == 1)) return

    val cx = p.x * scale
    val cy = p.y * scale
    val r = GameEngine.PLAYER_RADIUS * scale
    val bankRatio = (1f - abs(p.vxSmooth) / 90f).coerceIn(0.74f, 1f)

    withTransform({
        translate(left = cx, top = cy)
        rotate(degrees = p.vxSmooth * 0.55f, pivot = Offset.Zero)
        scale(scaleX = bankRatio, scaleY = 1f, pivot = Offset.Zero)
    }) {
        // Ambient engine thruster glow halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(0f, r * 0.95f),
                radius = r * 1.15f
            ),
            radius = r * 1.15f,
            center = Offset(0f, r * 0.95f)
        )

        // Dual thruster flames with white-hot plasma inner cores
        val flameLen = r * (0.95f + 0.35f * abs(sin(p.thrusterPhase)))
        for (offsetX in listOf(-r * 0.34f, r * 0.34f)) {
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(SolarGold, ElectricCyan.copy(alpha = 0.68f), Color.Transparent),
                    startY = r * 0.55f,
                    endY = r * 0.55f + flameLen
                ),
                topLeft = Offset(offsetX - r * 0.16f, r * 0.55f),
                size = Size(r * 0.32f, flameLen)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.88f),
                topLeft = Offset(offsetX - r * 0.07f, r * 0.56f),
                size = Size(r * 0.14f, flameLen * 0.45f)
            )
        }

        // Wingtip motion streaks during Speed Boost or sharp banking
        if (engine.speedBoostTimer > 0f || abs(p.vxSmooth) > 6f) {
            val trailLen = if (engine.speedBoostTimer > 0f) r * 2.1f else r * 1.15f
            val trailColor = if (engine.speedBoostTimer > 0f) SolarGold else ElectricCyan
            for (side in listOf(-1f, 1f)) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(trailColor.copy(alpha = 0.68f), Color.Transparent),
                        startY = r * 0.62f,
                        endY = r * 0.62f + trailLen
                    ),
                    start = Offset(side * r * 1.08f, r * 0.62f),
                    end = Offset(side * r * 1.08f, r * 0.62f + trailLen),
                    strokeWidth = (2.2f * scale).coerceAtLeast(1.8f),
                    cap = StrokeCap.Round
                )
            }
        }

        // Main fighter hull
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
            path = hull,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1A3A5F), Color(0xFF0A142E)),
                startY = -r * 1.2f,
                endY = r * 0.9f
            )
        )
        drawPath(
            path = hull,
            color = ElectricCyan,
            style = Stroke(width = (2.2f * scale).coerceAtLeast(2f))
        )

        // Inner wing circuit trim lines
        for (side in listOf(-1f, 1f)) {
            drawLine(
                color = ElectricCyan.copy(alpha = 0.45f),
                start = Offset(side * r * 0.26f, r * 0.05f),
                end = Offset(side * r * 0.78f, r * 0.48f),
                strokeWidth = (1.4f * scale).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
        }

        // Wingtip weapon pods for upgraded fire rates
        val streams = WeaponSpecs.cannonStreams(engine.fireRateLevel)
        if (streams >= 2) {
            for (side in listOf(-1f, 1f)) {
                drawCircle(
                    color = if (streams >= 4) SolarGold else NebulaViolet,
                    radius = r * 0.16f,
                    center = Offset(side * r * 0.82f, r * 0.25f)
                )
            }
        }

        // Glowing cockpit canopy + specular highlight
        val canopy = Path().apply {
            moveTo(0f, -r * 0.62f)
            lineTo(r * 0.22f, 0f)
            lineTo(0f, r * 0.35f)
            lineTo(-r * 0.22f, 0f)
            close()
        }
        drawPath(path = canopy, color = ElectricCyan.copy(alpha = 0.88f))
        drawLine(
            color = Color.White.copy(alpha = 0.78f),
            start = Offset(-r * 0.04f, -r * 0.44f),
            end = Offset(-r * 0.10f, -r * 0.04f),
            strokeWidth = (1.6f * scale).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )

        // Hit flash overlay when player takes damage (bright white/red flash)
        if (p.hitFlashTimer > 0f) {
            val flashAlpha = (p.hitFlashTimer / 0.30f).coerceIn(0f, 1f)
            val flashTint = if (engine.tempShieldTimer > 0f) EmeraldShield else AlertRed
            drawPath(
                path = hull,
                color = Color.White.copy(alpha = 0.85f * flashAlpha)
            )
            drawPath(
                path = hull,
                color = flashTint.copy(alpha = 0.9f * flashAlpha),
                style = Stroke(width = (4.2f * scale).coerceAtLeast(3f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f * flashAlpha), Color.Transparent),
                    center = Offset.Zero,
                    radius = r * 1.9f
                ),
                radius = r * 1.9f,
                center = Offset.Zero
            )
        }

        // Star-flare plasma muzzle flash
        if (p.muzzleFlashTimer > 0f) {
            val muzzleCenter = Offset(0f, -r * 1.32f)
            val muzzleColor = if (engine.speedBoostTimer > 0f || engine.damageLevel >= 6) SolarGold else ElectricCyan
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, muzzleColor.copy(alpha = 0.7f), Color.Transparent),
                    center = muzzleCenter,
                    radius = r * 0.58f
                ),
                radius = r * 0.58f,
                center = muzzleCenter
            )
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(-r * 0.35f, -r * 1.32f),
                end = Offset(r * 0.35f, -r * 1.32f),
                strokeWidth = (1.8f * scale).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
        }
    }

    // Shield ripple when recently hit
    if (p.invulnTimer > 0f) {
        drawCircle(
            color = ElectricCyan.copy(alpha = 0.35f),
            radius = r * 1.55f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f * scale)
        )
    }

    // Temporary Energy Shield dome around player
    if (engine.tempShieldTimer > 0f) {
        val expiringSoon = engine.tempShieldTimer < 2.0f
        val blinkVisible = !expiringSoon || ((engine.tempShieldTimer * 10f).toInt() % 2 == 0)
        if (blinkVisible) {
            val shieldRadius = r * (1.72f + 0.08f * sin(p.thrusterPhase * 0.5f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, EmeraldShield.copy(alpha = 0.25f)),
                    center = Offset(cx, cy),
                    radius = shieldRadius
                ),
                radius = shieldRadius,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = EmeraldShield.copy(alpha = 0.85f),
                radius = shieldRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.6f * scale)
            )
            // Rotating orbital shield arc + hexagonal energy nodes
            val baseAngle = (p.thrusterPhase * 22f) % 360f
            drawArc(
                color = ElectricCyan,
                startAngle = baseAngle,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx - shieldRadius * 1.12f, cy - shieldRadius * 1.12f),
                size = Size(shieldRadius * 2.24f, shieldRadius * 2.24f),
                style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round)
            )
            for (nodeIdx in 0..5) {
                val rad = (baseAngle + nodeIdx * 60f) * (kotlin.math.PI.toFloat() / 180f)
                drawCircle(
                    color = if (nodeIdx % 2 == 0) EmeraldShield else ElectricCyan,
                    radius = (2.2f * scale).coerceAtLeast(2f),
                    center = Offset(
                        cx + cos(rad) * shieldRadius,
                        cy + sin(rad) * shieldRadius
                    )
                )
            }
        }
    }

    // Combo Overdrive Aura when combo streak >= x3
    if (engine.hudState.value.comboMultiplier >= 3) {
        val overdriveAlpha = 0.28f + 0.14f * abs(sin(p.thrusterPhase * 0.6f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NebulaViolet.copy(alpha = overdriveAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.5f
            ),
            radius = r * 1.5f,
            center = Offset(cx, cy)
        )
    }

    // Spread Shot glowing magenta wingtip emitter arcs
    if (engine.spreadShotTimer > 0f) {
        val arcSweep = 55f
        val emitterR = r * 1.42f
        drawArc(
            color = PlasmaMagenta.copy(alpha = 0.78f),
            startAngle = -28f,
            sweepAngle = arcSweep,
            useCenter = false,
            topLeft = Offset(cx - emitterR, cy - emitterR),
            size = Size(emitterR * 2f, emitterR * 2f),
            style = Stroke(width = 2.4f * scale, cap = StrokeCap.Round)
        )
        drawArc(
            color = PlasmaMagenta.copy(alpha = 0.78f),
            startAngle = 180f - 28f,
            sweepAngle = arcSweep,
            useCenter = false,
            topLeft = Offset(cx - emitterR, cy - emitterR),
            size = Size(emitterR * 2f, emitterR * 2f),
            style = Stroke(width = 2.4f * scale, cap = StrokeCap.Round)
        )
    }

    // Golden Speed Boost supersonic Mach cone + aura when active
    if (engine.speedBoostTimer > 0f) {
        val pulse = 1.48f + 0.14f * abs(sin(p.thrusterPhase * 0.7f))
        val machCone = Path().apply {
            moveTo(cx, cy - r * 1.72f)
            lineTo(cx + r * 1.38f, cy + r * 0.35f)
            moveTo(cx, cy - r * 1.72f)
            lineTo(cx - r * 1.38f, cy + r * 0.35f)
        }
        drawPath(
            path = machCone,
            color = SolarGold.copy(alpha = 0.65f),
            style = Stroke(width = (2.2f * scale).coerceAtLeast(1.8f), cap = StrokeCap.Round)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SolarGold.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * (pulse + 0.35f)
            ),
            radius = r * (pulse + 0.35f),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = SolarGold.copy(alpha = 0.72f),
            radius = r * pulse,
            center = Offset(cx, cy),
            style = Stroke(width = 2.2f * scale)
        )
    }
}

private fun DrawScope.drawEnemies(enemies: List<EnemyEntity>, scale: Float, tick: Long) {
    for (i in enemies.indices) {
        val e = enemies[i]
        val cx = e.x * scale
        val cy = e.y * scale
        val r = e.radius * scale
        val isHit = e.hitFlashTimer > 0f
        val primaryColor = if (isHit) Color.White else when (e.type) {
            EnemyType.SCOUT -> PlasmaMagenta
            EnemyType.RAIDER -> Color(0xFFFF6D00)
            EnemyType.CRUISER -> NebulaViolet
            EnemyType.STRIKER -> AlertRed
            EnemyType.BOSS -> PlasmaMagenta
        }

        // Telegraph lock-on beam for diving Striker before dive
        if (e.type == EnemyType.STRIKER && !e.isDiving && e.y >= 100f) {
            val lockPulse = 0.35f + 0.35f * abs(sin(e.age * 16f))
            drawLine(
                color = AlertRed.copy(alpha = lockPulse),
                start = Offset(cx, cy + r),
                end = Offset(cx, size.height),
                strokeWidth = (2.2f * scale).coerceAtLeast(1.8f)
            )
        }

        // Boss Mega-Beam telegraph lane or active vertical laser beam
        if (e.type == EnemyType.BOSS && e.bossBeamState == 1) {
            val pulseAlpha = 0.18f + 0.18f * abs(sin(e.age * 18f))
            val halfW = 22f * scale
            drawRect(
                color = AlertRed.copy(alpha = pulseAlpha),
                topLeft = Offset(cx - halfW, cy + r * 0.6f),
                size = Size(halfW * 2f, size.height - cy)
            )
            // Scrolling downward hazard chevrons in warning lane
            val chevronOffset = ((e.age * 240f) % 48f) * scale
            var chevY = cy + r * 0.8f + chevronOffset
            while (chevY < size.height - 20f) {
                val chev = Path().apply {
                    moveTo(cx - halfW * 0.55f, chevY)
                    lineTo(cx, chevY + halfW * 0.45f)
                    lineTo(cx + halfW * 0.55f, chevY)
                }
                drawPath(
                    path = chev,
                    color = SolarGold.copy(alpha = 0.45f),
                    style = Stroke(width = 2f * scale, cap = StrokeCap.Round)
                )
                chevY += 48f * scale
            }
            drawLine(
                color = SolarGold.copy(alpha = 0.9f),
                start = Offset(cx - halfW, cy + r * 0.6f),
                end = Offset(cx - halfW, size.height),
                strokeWidth = 2f * scale
            )
            drawLine(
                color = SolarGold.copy(alpha = 0.9f),
                start = Offset(cx + halfW, cy + r * 0.6f),
                end = Offset(cx + halfW, size.height),
                strokeWidth = 2f * scale
            )
            // Converging charge focus ring around Boss core
            val focusR = r * (1.45f - 0.55f * ((e.age * 2.5f) % 1f))
            drawCircle(
                color = SolarGold.copy(alpha = 0.75f),
                radius = focusR,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f * scale)
            )
        } else if (e.type == EnemyType.BOSS && e.bossBeamState == 2) {
            val halfW = 22f * scale
            val beamTop = cy + r * 0.45f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        PlasmaMagenta.copy(alpha = 0.85f),
                        SolarGold,
                        Color.White,
                        SolarGold,
                        PlasmaMagenta.copy(alpha = 0.85f),
                        Color.Transparent
                    ),
                    startX = cx - halfW * 1.55f,
                    endX = cx + halfW * 1.55f
                ),
                topLeft = Offset(cx - halfW * 1.55f, beamTop),
                size = Size(halfW * 3.1f, size.height - cy)
            )
            // Crackling electric arc zigzag inside the Mega-Beam
            val arcPath = Path().apply {
                moveTo(cx, beamTop)
                var yy = beamTop + 26f * scale
                var seg = 0
                while (yy < size.height) {
                    val jitter = sin((tick * 0.7f + seg * 2.3f)) * halfW * 0.72f
                    lineTo(cx + jitter, yy)
                    yy += 26f * scale
                    seg++
                }
            }
            drawPath(
                path = arcPath,
                color = ElectricCyan.copy(alpha = 0.85f),
                style = Stroke(width = (2.2f * scale).coerceAtLeast(1.8f), cap = StrokeCap.Round)
            )
            // Beam emitter muzzle flare
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, SolarGold, Color.Transparent),
                    center = Offset(cx, cy + r * 0.65f),
                    radius = halfW * 2.1f
                ),
                radius = halfW * 2.1f,
                center = Offset(cx, cy + r * 0.65f)
            )
        }

        // Impact hit flash halo behind enemy
        if (isHit) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.65f
                ),
                radius = r * 1.65f,
                center = Offset(cx, cy)
            )
        }

        withTransform({
            translate(left = cx, top = cy)
        }) {
            val thrustPulse = 0.75f + 0.25f * abs(sin(e.age * 16f))
            when (e.type) {
                EnemyType.SCOUT -> {
                    // Twin rear plasma vents
                    for (ox in listOf(-r * 0.35f, r * 0.35f)) {
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.55f * thrustPulse),
                            radius = r * 0.24f,
                            center = Offset(ox, -r * 0.68f)
                        )
                    }
                    val path = Path().apply {
                        moveTo(0f, r)
                        lineTo(r * 0.95f, -r * 0.7f)
                        lineTo(0f, -r * 0.32f)
                        lineTo(-r * 0.95f, -r * 0.7f)
                        close()
                    }
                    drawPath(path, color = if (isHit) Color.White.copy(alpha = 0.85f) else primaryColor.copy(alpha = 0.28f))
                    drawPath(path, color = primaryColor, style = Stroke(width = 2.2f * scale))
                    drawCircle(color = SolarGold, radius = r * 0.22f, center = Offset(0f, 0f))
                }
                EnemyType.RAIDER -> {
                    for (ox in listOf(-r * 0.52f, r * 0.52f)) {
                        drawCircle(
                            color = SolarGold.copy(alpha = 0.55f * thrustPulse),
                            radius = r * 0.24f,
                            center = Offset(ox, -r * 0.65f)
                        )
                    }
                    val path = Path().apply {
                        moveTo(0f, r * 1.05f)
                        lineTo(r * 0.45f, 0f)
                        lineTo(r, -r * 0.8f)
                        lineTo(r * 0.35f, -r * 0.45f)
                        lineTo(-r * 0.35f, -r * 0.45f)
                        lineTo(-r, -r * 0.8f)
                        lineTo(-r * 0.45f, 0f)
                        close()
                    }
                    drawPath(path, color = if (isHit) Color.White.copy(alpha = 0.85f) else primaryColor.copy(alpha = 0.28f))
                    drawPath(path, color = primaryColor, style = Stroke(width = 2.4f * scale))
                    drawCircle(color = PlasmaMagenta, radius = r * 0.24f)
                }
                EnemyType.CRUISER -> {
                    // Heavy reactor vents
                    for (ox in listOf(-r * 0.36f, r * 0.36f)) {
                        drawCircle(
                            color = NebulaViolet.copy(alpha = 0.65f * thrustPulse),
                            radius = r * 0.28f,
                            center = Offset(ox, -r * 0.88f)
                        )
                    }
                    val path = Path().apply {
                        moveTo(-r * 0.55f, -r * 0.85f)
                        lineTo(r * 0.55f, -r * 0.85f)
                        lineTo(r, 0f)
                        lineTo(r * 0.5f, r * 0.88f)
                        lineTo(-r * 0.5f, r * 0.88f)
                        lineTo(-r, 0f)
                        close()
                    }
                    drawPath(path, color = if (isHit) Color.White.copy(alpha = 0.85f) else primaryColor.copy(alpha = 0.32f))
                    drawPath(path, color = primaryColor, style = Stroke(width = 2.8f * scale))
                    drawCircle(color = PlasmaMagenta, radius = r * 0.36f)
                    drawCircle(color = Color.White.copy(alpha = 0.7f), radius = r * 0.14f)
                }
                EnemyType.STRIKER -> {
                    // High-intensity diving exhaust plume
                    drawOval(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, SolarGold.copy(alpha = 0.75f * thrustPulse), AlertRed),
                            startY = -r * (1.6f * thrustPulse),
                            endY = -r * 0.55f
                        ),
                        topLeft = Offset(-r * 0.22f, -r * (1.6f * thrustPulse)),
                        size = Size(r * 0.44f, r * 1.05f * thrustPulse)
                    )
                    val path = Path().apply {
                        moveTo(0f, r * 1.15f)
                        lineTo(r * 0.72f, -r * 0.9f)
                        lineTo(0f, -r * 0.5f)
                        lineTo(-r * 0.72f, -r * 0.9f)
                        close()
                    }
                    drawPath(path, color = if (isHit) Color.White.copy(alpha = 0.85f) else primaryColor.copy(alpha = 0.35f))
                    drawPath(path, color = primaryColor, style = Stroke(width = 2.4f * scale))
                }
                EnemyType.BOSS -> {
                    val bossAccent = when {
                        isHit -> Color.White
                        e.bossPhase == 3 -> AlertRed
                        e.bossPhase == 2 -> SolarGold
                        else -> PlasmaMagenta
                    }
                    // Twin dreadnought rear thruster glows
                    for (ox in listOf(-r * 0.55f, r * 0.55f)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(bossAccent.copy(alpha = 0.7f * thrustPulse), Color.Transparent),
                                center = Offset(ox, -r * 0.72f),
                                radius = r * 0.42f
                            ),
                            radius = r * 0.42f,
                            center = Offset(ox, -r * 0.72f)
                        )
                    }
                    // Outer glowing shield ring + rotating defense turret nodes
                    drawCircle(
                        color = bossAccent.copy(alpha = 0.32f),
                        radius = r * 1.2f,
                        style = Stroke(width = 3.2f * scale)
                    )
                    val turretSpin = e.age * (if (e.bossPhase >= 2) 2.6f else 1.4f)
                    for (nodeIdx in 0..3) {
                        val ang = turretSpin + nodeIdx * 1.5708f
                        val nx = cos(ang) * r * 1.2f
                        val ny = sin(ang) * r * 1.2f
                        drawCircle(
                            color = bossAccent,
                            radius = 4.2f * scale,
                            center = Offset(nx, ny)
                        )
                    }
                    val hull = Path().apply {
                        moveTo(0f, r * 0.92f)
                        lineTo(r * 0.45f, r * 0.52f)
                        lineTo(r * 1.12f, r * 0.15f)
                        lineTo(r * 0.9f, -r * 0.72f)
                        lineTo(r * 0.38f, -r * 0.48f)
                        lineTo(0f, -r * 0.85f)
                        lineTo(-r * 0.38f, -r * 0.48f)
                        lineTo(-r * 0.9f, -r * 0.72f)
                        lineTo(-r * 1.12f, r * 0.15f)
                        lineTo(-r * 0.45f, r * 0.52f)
                        close()
                    }
                    drawPath(
                        hull,
                        color = if (isHit) Color.White.copy(alpha = 0.82f) else if (e.bossPhase == 3) Color(0xFF420C1E) else Color(0xFF280E3B)
                    )
                    drawPath(hull, color = bossAccent, style = Stroke(width = 3.4f * scale))
                    // Internal glowing armor panel conduits & wing cannon pods
                    for (side in listOf(-1f, 1f)) {
                        drawLine(
                            color = bossAccent.copy(alpha = 0.6f),
                            start = Offset(side * r * 0.25f, -r * 0.22f),
                            end = Offset(side * r * 0.82f, r * 0.14f),
                            strokeWidth = 2f * scale,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = bossAccent,
                            radius = r * 0.14f,
                            center = Offset(side * r * 0.72f, r * 0.36f)
                        )
                    }
                    // Reactor core (flashes bright white/gold when charging beam)
                    drawCircle(
                        brush = Brush.radialGradient(
                            if (e.bossBeamState >= 1) {
                                listOf(Color.White, SolarGold, AlertRed, Color.Transparent)
                            } else {
                                listOf(SolarGold, bossAccent, Color.Transparent)
                            }
                        ),
                        radius = if (e.bossBeamState >= 1) r * 0.56f else r * 0.42f
                    )
                }
            }
        }

        // Mini HP bar for Cruisers & undamaged/damaged multi-hit enemies (non-boss)
        if (e.type != EnemyType.BOSS && e.hp < e.maxHp) {
            val barW = r * 1.7f
            val barH = 3.5f * scale
            val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.6f),
                topLeft = Offset(cx - barW * 0.5f, cy - r - 8f * scale),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barH * 0.5f)
            )
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(cx - barW * 0.5f, cy - r - 8f * scale),
                size = Size(barW * frac, barH),
                cornerRadius = CornerRadius(barH * 0.5f)
            )
        }
    }
}

private fun DrawScope.drawProjectiles(projectiles: List<Projectile>, scale: Float, tick: Long) {
    val spinDeg = (tick % 360L).toFloat() * 4f
    for (i in projectiles.indices) {
        val p = projectiles[i]
        val cx = p.x * scale
        val cy = p.y * scale
        val r = p.radius * scale

        if (p.isPlayer) {
            val coreColor = when {
                p.tier >= 4 -> SolarGold
                p.tier == 3 -> NebulaViolet
                p.tier == 2 -> Color(0xFF40C4FF)
                else -> ElectricCyan
            }
            // Glow aura
            drawLine(
                color = coreColor.copy(alpha = 0.42f),
                start = Offset(cx, cy - r * 2.5f),
                end = Offset(cx - p.vx * 0.018f * scale, cy + r * 3.4f),
                strokeWidth = r * 2.5f,
                cap = StrokeCap.Round
            )
            // Bright laser core
            drawLine(
                color = Color.White,
                start = Offset(cx, cy - r * 1.9f),
                end = Offset(cx - p.vx * 0.014f * scale, cy + r * 2.3f),
                strokeWidth = r * 1.1f,
                cap = StrokeCap.Round
            )
            // Upgraded plasma diamond tip on tier >= 3 bolts
            if (p.tier >= 3) {
                drawCircle(
                    color = coreColor.copy(alpha = 0.85f),
                    radius = r * 0.72f,
                    center = Offset(cx, cy - r * 1.9f)
                )
            }
        } else {
            // Directional plasma tail for enemy shots
            drawLine(
                color = PlasmaMagenta.copy(alpha = 0.42f),
                start = Offset(cx, cy),
                end = Offset(cx - p.vx * 0.036f * scale, cy - p.vy * 0.036f * scale),
                strokeWidth = r * 1.35f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = PlasmaMagenta.copy(alpha = 0.52f),
                radius = r * 1.85f,
                center = Offset(cx, cy)
            )
            // Rotating 4-point star flare core
            withTransform({
                translate(left = cx, top = cy)
                rotate(degrees = spinDeg + i * 25f, pivot = Offset.Zero)
            }) {
                drawLine(
                    color = Color.White.copy(alpha = 0.88f),
                    start = Offset(-r * 1.25f, 0f),
                    end = Offset(r * 1.25f, 0f),
                    strokeWidth = (1.6f * scale).coerceAtLeast(1.3f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.88f),
                    start = Offset(0f, -r * 1.25f),
                    end = Offset(0f, r * 1.25f),
                    strokeWidth = (1.6f * scale).coerceAtLeast(1.3f),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = Color(0xFFFFE4F2),
                radius = r * 0.82f,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun DrawScope.drawCoins(coins: List<CoinDrop>, scale: Float) {
    for (i in coins.indices) {
        val c = coins[i]
        val cx = c.x * scale
        val cy = c.y * scale
        val r = 8.5f * scale
        val widthScale = (0.35f + 0.65f * abs(cos(c.spinPhase)))

        // Outer solar glow
        drawCircle(
            color = SolarGold.copy(alpha = 0.28f),
            radius = r * 1.45f,
            center = Offset(cx, cy)
        )
        // Spinning coin disc
        drawOval(
            color = SolarGold,
            topLeft = Offset(cx - r * widthScale, cy - r),
            size = Size(r * 2f * widthScale, r * 2f)
        )
        drawOval(
            color = Color(0xFFFFF8E1),
            topLeft = Offset(cx - r * 0.45f * widthScale, cy - r * 0.45f),
            size = Size(r * 0.9f * widthScale, r * 0.9f)
        )
        // Specular star glint when coin faces camera
        if (widthScale > 0.85f) {
            val glintAlpha = ((widthScale - 0.85f) / 0.15f).coerceIn(0f, 1f) * 0.85f
            val glintX = cx + r * 0.38f
            val glintY = cy - r * 0.38f
            drawLine(
                color = Color.White.copy(alpha = glintAlpha),
                start = Offset(glintX - r * 0.32f, glintY),
                end = Offset(glintX + r * 0.32f, glintY),
                strokeWidth = 1.5f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = glintAlpha),
                start = Offset(glintX, glintY - r * 0.32f),
                end = Offset(glintX, glintY + r * 0.32f),
                strokeWidth = 1.5f * scale,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawPowerUps(powerUps: List<PowerUpDrop>, scale: Float) {
    for (i in powerUps.indices) {
        val orb = powerUps[i]
        val cx = orb.x * scale
        val cy = orb.y * scale
        val pulse = 1f + 0.12f * sin(orb.pulsePhase)
        val r = 14f * scale * pulse
        val accent = when (orb.type) {
            PowerUpType.TEMP_SHIELD -> EmeraldShield
            PowerUpType.SPREAD_SHOT -> PlasmaMagenta
            PowerUpType.SPEED_BOOST -> SolarGold
            PowerUpType.BOMB -> AlertRed
        }

        // Outer glowing halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.48f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.85f
            ),
            radius = r * 1.85f,
            center = Offset(cx, cy)
        )
        // Core capsule circle
        drawCircle(
            color = SpaceVoid.copy(alpha = 0.88f),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = accent,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (2.5f * scale).coerceAtLeast(2f))
        )
        // Rotating outer energy orbital arc
        val orbAngle = (orb.pulsePhase * 42f) % 360f
        val ringR = r * 1.36f
        drawArc(
            color = accent.copy(alpha = 0.65f),
            startAngle = orbAngle,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(cx - ringR, cy - ringR),
            size = Size(ringR * 2f, ringR * 2f),
            style = Stroke(width = (1.8f * scale).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        )
        drawArc(
            color = Color.White.copy(alpha = 0.55f),
            startAngle = (orbAngle + 180f) % 360f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(cx - ringR, cy - ringR),
            size = Size(ringR * 2f, ringR * 2f),
            style = Stroke(width = (1.6f * scale).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )

        val iconStroke = (2.4f * scale).coerceAtLeast(2f)
        when (orb.type) {
            PowerUpType.TEMP_SHIELD -> {
                // Shield crest emblem
                val shieldPath = Path().apply {
                    moveTo(cx, cy - r * 0.56f)
                    lineTo(cx + r * 0.46f, cy - r * 0.30f)
                    lineTo(cx + r * 0.36f, cy + r * 0.22f)
                    lineTo(cx, cy + r * 0.58f)
                    lineTo(cx - r * 0.36f, cy + r * 0.22f)
                    lineTo(cx - r * 0.46f, cy - r * 0.30f)
                    close()
                }
                drawPath(path = shieldPath, color = accent.copy(alpha = 0.35f))
                drawPath(path = shieldPath, color = Color.White, style = Stroke(width = iconStroke))
            }
            PowerUpType.SPREAD_SHOT -> {
                // 3-way fan spread bolts emblem
                val baseY = cy + r * 0.38f
                val tipY = cy - r * 0.44f
                drawLine(
                    color = Color.White,
                    start = Offset(cx, baseY),
                    end = Offset(cx, tipY - r * 0.08f),
                    strokeWidth = iconStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(cx, baseY),
                    end = Offset(cx - r * 0.48f, tipY + r * 0.08f),
                    strokeWidth = iconStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(cx, baseY),
                    end = Offset(cx + r * 0.48f, tipY + r * 0.08f),
                    strokeWidth = iconStroke,
                    cap = StrokeCap.Round
                )
            }
            PowerUpType.SPEED_BOOST -> {
                // Double forward speed chevrons
                val w = r * 0.44f
                for (yOff in listOf(-r * 0.16f, r * 0.24f)) {
                    val chevron = Path().apply {
                        moveTo(cx - w, cy + yOff + r * 0.12f)
                        lineTo(cx, cy + yOff - r * 0.28f)
                        lineTo(cx + w, cy + yOff + r * 0.12f)
                    }
                    drawPath(
                        path = chevron,
                        color = Color.White,
                        style = Stroke(width = iconStroke, cap = StrokeCap.Round)
                    )
                }
            }
            PowerUpType.BOMB -> {
                // Stylized sphere bomb + glowing spark fuse
                drawCircle(
                    color = SolarGold.copy(alpha = 0.35f),
                    radius = r * 0.52f,
                    center = Offset(cx, cy + r * 0.08f)
                )
                drawCircle(
                    color = Color.White,
                    radius = r * 0.38f,
                    center = Offset(cx, cy + r * 0.08f),
                    style = Stroke(width = iconStroke)
                )
                drawLine(
                    color = SolarGold,
                    start = Offset(cx + r * 0.12f, cy - r * 0.28f),
                    end = Offset(cx + r * 0.36f, cy - r * 0.52f),
                    strokeWidth = iconStroke,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = SolarGold,
                    radius = r * 0.14f,
                    center = Offset(cx + r * 0.38f, cy - r * 0.54f)
                )
            }
        }
    }
}

private fun DrawScope.drawBombShockwaves(shockwaves: List<BombShockwave>, scale: Float) {
    for (i in shockwaves.indices) {
        val sw = shockwaves[i]
        val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
        val center = Offset(sw.x * scale, sw.y * scale)
        val radiusPx = (sw.radius * scale).coerceAtLeast(8f)

        // Luminous inner blast dome gradient
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    SolarGold.copy(alpha = 0.28f * alpha),
                    ElectricCyan.copy(alpha = 0.18f * alpha),
                    Color.Transparent
                ),
                center = center,
                radius = radiusPx
            ),
            radius = radiusPx,
            center = center
        )

        // Outer golden shockwave ring
        drawCircle(
            color = SolarGold.copy(alpha = 0.85f * alpha),
            radius = radiusPx,
            center = center,
            style = Stroke(width = (10f * alpha * scale).coerceAtLeast(2.5f))
        )
        // Secondary ElectricCyan plasma ripple trailing behind
        drawCircle(
            color = ElectricCyan.copy(alpha = 0.65f * alpha),
            radius = radiusPx * 0.78f,
            center = center,
            style = Stroke(width = (5.5f * alpha * scale).coerceAtLeast(1.8f))
        )
        // Bright white core shockwave ring
        drawCircle(
            color = Color.White.copy(alpha = 0.92f * alpha),
            radius = radiusPx * 0.94f,
            center = center,
            style = Stroke(width = (3.4f * alpha * scale).coerceAtLeast(1.5f))
        )
        // Radial EMP energy rays inside expanding bomb blast dome
        for (rayIdx in 0 until 12) {
            val rayAngle = rayIdx * (kotlin.math.PI.toFloat() / 6f) + (1f - alpha) * 0.7f
            val innerR = radiusPx * 0.48f
            val outerR = radiusPx * 0.96f
            drawLine(
                color = (if (rayIdx % 2 == 0) SolarGold else ElectricCyan).copy(alpha = 0.55f * alpha),
                start = Offset(center.x + cos(rayAngle) * innerR, center.y + sin(rayAngle) * innerR),
                end = Offset(center.x + cos(rayAngle) * outerR, center.y + sin(rayAngle) * outerR),
                strokeWidth = (2.2f * scale).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawWingTrails(wingTrails: List<WingTrailPoint>, scale: Float) {
    if (wingTrails.size < 2) return
    for (i in 0 until wingTrails.size - 1) {
        val prev = wingTrails[i]
        val next = wingTrails[i + 1]
        val alpha = ((prev.life / prev.maxLife).coerceIn(0f, 1f)) * 0.48f
        val color = when {
            next.isSpeedBoost -> SolarGold
            next.isSpread -> PlasmaMagenta
            else -> ElectricCyan
        }
        val strokeW = ((1.2f + alpha * 2.2f) * scale).coerceAtLeast(1.2f)
        drawLine(
            color = color.copy(alpha = alpha),
            start = Offset(prev.leftX * scale, prev.y * scale),
            end = Offset(next.leftX * scale, next.y * scale),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color.copy(alpha = alpha),
            start = Offset(prev.rightX * scale, prev.y * scale),
            end = Offset(next.rightX * scale, next.y * scale),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawShrapnel(shards: List<ShrapnelShard>, scale: Float) {
    for (i in shards.indices) {
        val shard = shards[i]
        val alpha = (shard.life / shard.maxLife).coerceIn(0f, 1f)
        val cx = shard.x * scale
        val cy = shard.y * scale
        val halfLen = shard.length * 0.5f * scale
        val dx = cos(shard.angle) * halfLen
        val dy = sin(shard.angle) * halfLen
        val baseColor = shard.tone.toColor()
        drawLine(
            color = baseColor.copy(alpha = alpha * 0.9f),
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = (2.8f * scale).coerceAtLeast(2.2f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.75f),
            start = Offset(cx - dx * 0.45f, cy - dy * 0.45f),
            end = Offset(cx + dx * 0.45f, cy + dy * 0.45f),
            strokeWidth = (1.3f * scale).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawAfterimages(afterimages: List<ShipAfterimage>, scale: Float) {
    val r = GameEngine.PLAYER_RADIUS * scale
    for (i in afterimages.indices) {
        val ghost = afterimages[i]
        val alpha = (ghost.life / ghost.maxLife).coerceIn(0f, 1f) * 0.36f
        val tint = if (ghost.isSpeedBoost) SolarGold else ElectricCyan
        val cx = ghost.x * scale
        val cy = ghost.y * scale
        val bankRatio = (1f - abs(ghost.bankSmooth) / 90f).coerceIn(0.74f, 1f)

        withTransform({
            translate(left = cx, top = cy)
            rotate(degrees = ghost.bankSmooth * 0.55f, pivot = Offset.Zero)
            scale(scaleX = bankRatio, scaleY = 1f, pivot = Offset.Zero)
        }) {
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
            drawPath(path = hull, color = tint.copy(alpha = alpha * 0.32f))
            drawPath(
                path = hull,
                color = tint.copy(alpha = alpha),
                style = Stroke(width = (1.6f * scale).coerceAtLeast(1.2f))
            )
        }
    }
}

private fun DrawScope.drawParticles(particles: List<Particle>, scale: Float) {
    for (i in particles.indices) {
        val p = particles[i]
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val baseColor = p.tone.toColor()
        val c = baseColor.copy(alpha = alpha)
        val center = Offset(p.x * scale, p.y * scale)
        if (p.isRing) {
            // Soft glowing outer shockwave + sharp inner ring
            drawCircle(
                color = baseColor.copy(alpha = alpha * 0.38f),
                radius = p.radius * scale,
                center = center,
                style = Stroke(width = (7.5f * alpha * scale).coerceAtLeast(2f))
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.85f),
                radius = p.radius * scale,
                center = center,
                style = Stroke(width = (2.4f * alpha * scale).coerceAtLeast(1f))
            )
        } else {
            val coreR = p.radius * scale * (0.45f + 0.55f * alpha)
            if (p.isGlowing) {
                val haloR = coreR * 2.6f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(baseColor.copy(alpha = alpha * 0.65f), Color.Transparent),
                        center = center,
                        radius = haloR
                    ),
                    radius = haloR,
                    center = center
                )
            }
            // Velocity-aligned fiery streak tail for fast explosion embers
            if (abs(p.vx) + abs(p.vy) > 95f) {
                drawLine(
                    color = baseColor.copy(alpha = alpha * 0.75f),
                    start = center,
                    end = Offset(center.x - p.vx * 0.032f * scale, center.y - p.vy * 0.032f * scale),
                    strokeWidth = (coreR * 1.1f).coerceAtLeast(1.5f),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = c,
                radius = coreR,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.85f),
                radius = coreR * 0.46f,
                center = center
            )
        }
    }
}

private fun DrawScope.drawFloatingPopups(
    popups: List<FloatingText>,
    scale: Float,
    textMeasurer: TextMeasurer,
    style: TextStyle
) {
    for (i in popups.indices) {
        val ft = popups[i]
        val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
        val shadowMeasured = textMeasurer.measure(
            text = ft.text,
            style = style.copy(color = Color.Black.copy(alpha = alpha * 0.72f))
        )
        val measured = textMeasurer.measure(
            text = ft.text,
            style = style.copy(color = ft.color.copy(alpha = alpha))
        )
        val topLeft = Offset(
            x = ft.x * scale - measured.size.width * 0.5f,
            y = ft.y * scale - measured.size.height * 0.5f
        )
        drawText(
            textLayoutResult = shadowMeasured,
            topLeft = Offset(topLeft.x + 1.5f, topLeft.y + 1.5f)
        )
        drawText(
            textLayoutResult = measured,
            topLeft = topLeft
        )
    }
}
