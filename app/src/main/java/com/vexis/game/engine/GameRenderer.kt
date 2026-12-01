package com.vexis.game.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object GameRenderer {

    fun DrawScope.renderArena(
        engine: GameEngine,
        theme: GameTheme,
        ambientTime: Float
    ) {
        val w = size.width
        val h = size.height
        val arenaRadius = min(w, h) * 0.43f
        val shakeX = if (engine.screenShake > 0.1f) {
            sin(ambientTime * 95f) * engine.screenShake
        } else 0f
        val shakeY = if (engine.screenShake > 0.1f) {
            cos(ambientTime * 112f) * engine.screenShake
        } else 0f

        val cx = w * 0.5f + shakeX
        val cy = h * 0.52f + shakeY

        // 1. Architectural radial vignette background
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(theme.bgSurface, theme.bgDeep),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.72f
            )
        )

        // 2. Subtle architectural polar grid & degree ticks
        drawArchitecturalGrid(cx, cy, arenaRadius, theme, ambientTime)

        // 3. Concentric Orbit Tracks (Inner + Outer)
        val innerR = arenaRadius * GameEngine.INNER_RING_NORM
        val outerR = arenaRadius * GameEngine.OUTER_RING_NORM

        drawCircle(
            color = theme.ringTrack,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.5f)
        )
        drawCircle(
            color = theme.ringTrack,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.5f)
        )

        // Active ring subtle highlight
        val activeRingR = if (engine.targetRing == 0) innerR else outerR
        drawCircle(
            color = theme.ringAccent.copy(alpha = 0.22f),
            radius = activeRingR,
            center = Offset(cx, cy),
            style = Stroke(width = 7f)
        )

        // 4. Center Precision Core + Nova Charge Ring
        drawPrecisionCore(cx, cy, arenaRadius, engine, theme, ambientTime)

        // 5. Radial Lasers
        for (laser in engine.lasers) {
            drawRadialLaser(cx, cy, arenaRadius, laser, theme)
        }

        // 6. Hazard Arcs
        for (hazard in engine.hazards) {
            drawHazardArc(cx, cy, arenaRadius, hazard, theme)
        }

        // 7. Resonance Nodes
        for (node in engine.nodes) {
            drawResonanceNode(cx, cy, arenaRadius, node, theme)
        }

        // 8. Shockwaves
        for (sw in engine.shockwaves) {
            drawCircle(
                color = sw.color.copy(alpha = sw.alpha),
                radius = sw.radiusNorm * arenaRadius,
                center = Offset(cx, cy),
                style = Stroke(width = sw.strokeWidth)
            )
        }

        // 9. Player Velocity Trail & Luminous Shard
        if (!engine.isGameOver) {
            drawPlayerTrail(cx, cy, arenaRadius, engine, theme)
            drawPlayerShard(cx, cy, arenaRadius, engine, theme)
        }

        // 10. Particles
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size * (0.4f + 0.6f * alpha),
                center = Offset(cx + p.x * arenaRadius, cy + p.y * arenaRadius)
            )
        }

        // 11. Screen Flash (Nova / Graze / Crash)
        if (engine.flashAlpha > 0.01f) {
            drawRect(color = engine.flashColor.copy(alpha = engine.flashAlpha))
        }
    }

    private fun DrawScope.drawArchitecturalGrid(
        cx: Float,
        cy: Float,
        arenaRadius: Float,
        theme: GameTheme,
        ambientTime: Float
    ) {
        val gridColor = theme.ringTrack.copy(alpha = 0.35f)
        // Outer calibration ring
        drawCircle(
            color = gridColor,
            radius = arenaRadius * 1.02f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.2f)
        )
        // 24 architectural radial ticks around outer perimeter
        val tickCount = 24
        for (i in 0 until tickCount) {
            val angle = (i.toFloat() / tickCount) * GameEngine.TWO_PI + ambientTime * 0.02f
            val isMajor = i % 6 == 0
            val r1 = arenaRadius * (if (isMajor) 0.96f else 0.99f)
            val r2 = arenaRadius * 1.05f
            drawLine(
                color = if (isMajor) theme.ringAccent.copy(alpha = 0.35f) else gridColor,
                start = Offset(cx + cos(angle) * r1, cy + sin(angle) * r1),
                end = Offset(cx + cos(angle) * r2, cy + sin(angle) * r2),
                strokeWidth = if (isMajor) 2.2f else 1.2f
            )
        }
    }

    private fun DrawScope.drawPrecisionCore(
        cx: Float,
        cy: Float,
        arenaRadius: Float,
        engine: GameEngine,
        theme: GameTheme,
        ambientTime: Float
    ) {
        val coreR = arenaRadius * (0.19f + engine.corePulse * 0.035f)

        // Core backing disc
        drawCircle(
            color = theme.bgCard,
            radius = coreR,
            center = Offset(cx, cy)
        )

        // Nova Charge Arc
        val novaSweep = engine.novaCharge.coerceIn(0f, 1f) * 360f
        val novaColor = if (engine.isNovaReady) theme.novaCyan else theme.ringAccent
        drawArc(
            color = novaColor.copy(alpha = if (engine.isNovaReady) 0.95f else 0.7f),
            startAngle = -90f,
            sweepAngle = novaSweep,
            useCenter = false,
            topLeft = Offset(cx - coreR - 6f, cy - coreR - 6f),
            size = Size((coreR + 6f) * 2f, (coreR + 6f) * 2f),
            style = Stroke(width = if (engine.isNovaReady) 5.5f else 3.5f, cap = StrokeCap.Round)
        )

        // Rotating inner diamond monolith
        val diamondR = coreR * 0.56f
        rotate(degrees = ambientTime * 28f * engine.orbitDirection, pivot = Offset(cx, cy)) {
            val path = Path().apply {
                moveTo(cx, cy - diamondR)
                lineTo(cx + diamondR, cy)
                lineTo(cx, cy + diamondR)
                lineTo(cx - diamondR, cy)
                close()
            }
            drawPath(
                path = path,
                color = if (engine.isNovaReady) theme.novaCyan else theme.ringAccent,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = if (engine.isNovaReady) theme.novaCyan else theme.ringAccent,
                radius = diamondR * 0.24f,
                center = Offset(cx, cy)
            )
        }
    }

    private fun DrawScope.drawHazardArc(
        cx: Float,
        cy: Float,
        arenaRadius: Float,
        hazard: HazardArc,
        theme: GameTheme
    ) {
        val r = arenaRadius * (if (hazard.ringIndex == 0) GameEngine.INNER_RING_NORM else GameEngine.OUTER_RING_NORM)
        val startDeg = Math.toDegrees((hazard.centerAngleRad - hazard.sweepRad * 0.5f).toDouble()).toFloat()
        val sweepDeg = Math.toDegrees(hazard.sweepRad.toDouble()).toFloat()

        val topLeft = Offset(cx - r, cy - r)
        val arcSize = Size(r * 2f, r * 2f)

        if (!hazard.isActive) {
            val progress = (hazard.age / hazard.telegraphDuration).coerceIn(0f, 1f)
            drawArc(
                color = theme.hazardCrimson.copy(alpha = 0.18f + progress * 0.32f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 4f + progress * 6f, cap = StrokeCap.Round)
            )
        } else {
            // Subtle outer glow
            drawArc(
                color = theme.hazardCrimson.copy(alpha = 0.25f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 22f, cap = StrokeCap.Round)
            )
            // Crisp crimson core barrier
            drawArc(
                color = theme.hazardCrimson,
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 11f, cap = StrokeCap.Round)
            )
        }
    }

    private fun DrawScope.drawRadialLaser(
        cx: Float,
        cy: Float,
        arenaRadius: Float,
        laser: RadialLaser,
        theme: GameTheme
    ) {
        val rStart = arenaRadius * 0.23f
        val rEnd = arenaRadius * 1.02f
        val start = Offset(cx + cos(laser.angleRad) * rStart, cy + sin(laser.angleRad) * rStart)
        val end = Offset(cx + cos(laser.angleRad) * rEnd, cy + sin(laser.angleRad) * rEnd)

        if (!laser.isActive) {
            val progress = (laser.age / laser.telegraphDuration).coerceIn(0f, 1f)
            drawLine(
                color = theme.hazardCrimson.copy(alpha = 0.2f + progress * 0.45f),
                start = start,
                end = end,
                strokeWidth = 1.5f + progress * 2.5f
            )
        } else {
            drawLine(
                color = theme.hazardCrimson.copy(alpha = 0.35f),
                start = start,
                end = end,
                strokeWidth = 18f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = theme.playerCore,
                start = start,
                end = end,
                strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawResonanceNode(
        cx: Float,
        cy: Float,
        arenaRadius: Float,
        node: ResonanceNode,
        theme: GameTheme
    ) {
        val r = arenaRadius * (if (node.ringIndex == 0) GameEngine.INNER_RING_NORM else GameEngine.OUTER_RING_NORM)
        val nx = cx + cos(node.angleRad) * r
        val ny = cy + sin(node.angleRad) * r
        val pulse = 1f + sin(node.pulsePhase) * 0.16f
        val size = 12f * pulse

        // Halo
        drawCircle(
            color = theme.nodeGold.copy(alpha = 0.22f),
            radius = size * 1.9f,
            center = Offset(nx, ny)
        )
        // Architectural diamond node
        val path = Path().apply {
            moveTo(nx, ny - size)
            lineTo(nx + size, ny)
            lineTo(nx, ny + size)
            lineTo(nx - size, ny)
            close()
        }
        drawPath(path = path, color = theme.nodeGold)
        drawCircle(
            color = theme.playerCore,
            radius = size * 0.32f,
            center = Offset(nx, ny)
        )
    }

    private fun DrawScope.drawPlayerTrail(
        cx: Float,
        cy: Float,
        arenaRadius: Float,
        engine: GameEngine,
        theme: GameTheme
    ) {
        val trailList = engine.trail
        if (trailList.size < 2) return
        val trailColor = if (engine.isNovaReady) theme.novaCyan else theme.playerTrail

        for (i in 1 until trailList.size) {
            val prev = trailList[i - 1]
            val curr = trailList[i]
            val p1 = Offset(
                cx + cos(prev.angleRad) * prev.radiusNorm * arenaRadius,
                cy + sin(prev.angleRad) * prev.radiusNorm * arenaRadius
            )
            val p2 = Offset(
                cx + cos(curr.angleRad) * curr.radiusNorm * arenaRadius,
                cy + sin(curr.angleRad) * curr.radiusNorm * arenaRadius
            )
            drawLine(
                color = trailColor.copy(alpha = curr.alpha * 0.65f),
                start = p1,
                end = p2,
                strokeWidth = 2f + curr.alpha * 10f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawPlayerShard(
        cx: Float,
        cy: Float,
        arenaRadius: Float,
        engine: GameEngine,
        theme: GameTheme
    ) {
        val r = engine.currentRadiusNorm * arenaRadius
        val px = cx + cos(engine.playerAngleRad) * r
        val py = cy + sin(engine.playerAngleRad) * r

        // Tangent heading angle
        val tangentRad = engine.playerAngleRad + (PI.toFloat() * 0.5f * engine.orbitDirection)
        val headingDeg = Math.toDegrees(tangentRad.toDouble()).toFloat()

        // Subtle phase-dash aura
        if (engine.phaseDashTimer > 0f || engine.isNovaReady) {
            val auraColor = if (engine.isNovaReady) theme.novaCyan else theme.ringAccent
            drawCircle(
                color = auraColor.copy(alpha = 0.28f),
                radius = 24f,
                center = Offset(px, py)
            )
        }

        // Precision chevron shard
        translate(left = px, top = py) {
            rotate(degrees = headingDeg, pivot = Offset.Zero) {
                val shard = Path().apply {
                    moveTo(16f, 0f)
                    lineTo(-11f, -10f)
                    lineTo(-6f, 0f)
                    lineTo(-11f, 10f)
                    close()
                }
                drawPath(path = shard, color = theme.playerCore)
                drawPath(
                    path = shard,
                    color = if (engine.isNovaReady) theme.novaCyan else theme.ringAccent,
                    style = Stroke(width = 2.4f)
                )
            }
        }
    }
}
