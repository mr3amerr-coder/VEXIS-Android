package com.vexis.game.engine

import androidx.compose.ui.graphics.Color
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    private val mode: GameMode = GameMode.ARCADE,
    private val theme: GameTheme = GameTheme.OBSIDIAN_GOLD,
    seedOverride: Long? = null,
    private val onEvent: (GameEvent, Int) -> Unit = { _, _ -> }
) {
    companion object {
        const val INNER_RING_NORM = 0.56f
        const val OUTER_RING_NORM = 0.86f
        const val TWO_PI = (PI * 2.0).toFloat()

        fun todaySeed(): Long {
            val cal = Calendar.getInstance()
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            return y * 10000L + m * 100L + d
        }

        fun todayDateKey(): String {
            val cal = Calendar.getInstance()
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            return "%04d-%02d-%02d".format(y, m, d)
        }

        fun normalizeAngle(a: Float): Float {
            var r = a % TWO_PI
            if (r < 0f) r += TWO_PI
            return r
        }

        fun shortestAngularDistance(a: Float, b: Float): Float {
            val diff = normalizeAngle(a - b)
            return if (diff > PI.toFloat()) diff - TWO_PI else diff
        }
    }

    private val rng: Random = when {
        seedOverride != null -> Random(seedOverride)
        mode == GameMode.DAILY -> Random(todaySeed())
        else -> Random(System.nanoTime())
    }

    // Player state
    var playerAngleRad: Float = -PI.toFloat() / 2f
        private set
    var targetRing: Int = 1 // 0 = inner, 1 = outer
        private set
    var currentRadiusNorm: Float = OUTER_RING_NORM
        private set
    var orbitDirection: Int = 1 // 1 = CW, -1 = CCW
        private set
    var phaseDashTimer: Float = 0f
        private set
    var graceInvulnTimer: Float = 1.2f
        private set

    // Score & progression state
    var score: Int = 0
        private set
    var combo: Int = 1
        private set
    var maxCombo: Int = 1
        private set
    var comboDecayTimer: Float = 0f
        private set
    var novaCharge: Float = 0f // 0..1
        private set
    var phase: GamePhase = GamePhase.CALIBRATION
        private set
    var nodesCollected: Int = 0
        private set
    var grazes: Int = 0
        private set
    var survivalSeconds: Float = 0f
        private set
    var isGameOver: Boolean = false
        private set
    var isPaused: Boolean = false

    // Juice state
    var screenShake: Float = 0f
        private set
    var hitStopTimer: Float = 0f
        private set
    var flashAlpha: Float = 0f
        private set
    var flashColor: Color = theme.novaCyan
        private set
    var corePulse: Float = 0f
        private set

    // Active entities
    val trail = ArrayDeque<TrailPoint>(36)
    val nodes = mutableListOf<ResonanceNode>()
    val hazards = mutableListOf<HazardArc>()
    val lasers = mutableListOf<RadialLaser>()
    val particles = mutableListOf<Particle>()
    val shockwaves = mutableListOf<Shockwave>()
    val callouts = mutableListOf<FloatingCallout>()

    private var nextEntityId: Long = 1L
    private var hazardSpawnTimer: Float = 1.1f
    private var laserSpawnTimer: Float = 4.2f
    private var passiveScoreAccum: Float = 0f
    private var trailSampleAccum: Float = 0f

    init {
        spawnNode(preferredRing = 1)
        spawnNode(preferredRing = 0)
    }

    val isNovaReady: Boolean
        get() = novaCharge >= 1f

    val currentAngularSpeed: Float
        get() {
            val base = when (mode) {
                GameMode.ZEN -> 1.75f
                else -> 1.95f + min(survivalSeconds * 0.015f, 1.35f) + (phase.index - 1) * 0.16f
            }
            return base * orbitDirection
        }

    fun switchRing() {
        if (isGameOver || isPaused) return
        targetRing = if (targetRing == 1) 0 else 1
        phaseDashTimer = 0.14f
        corePulse = 0.45f

        val px = cos(playerAngleRad) * currentRadiusNorm
        val py = sin(playerAngleRad) * currentRadiusNorm
        spawnBurst(px, py, count = 8, color = theme.playerTrail, speed = 0.55f)

        if (isNovaReady && mode != GameMode.ZEN) {
            triggerNovaShatter()
        } else {
            onEvent(GameEvent.RING_SWITCH, combo)
        }
    }

    fun reverseOrbit() {
        if (isGameOver || isPaused) return
        orbitDirection *= -1
        phaseDashTimer = max(phaseDashTimer, 0.10f)
        val px = cos(playerAngleRad) * currentRadiusNorm
        val py = sin(playerAngleRad) * currentRadiusNorm
        spawnBurst(px, py, count = 6, color = theme.ringAccent, speed = 0.45f)
        onEvent(GameEvent.REVERSE_ORBIT, combo)
    }

    private fun triggerNovaShatter() {
        novaCharge = 0f
        graceInvulnTimer = max(graceInvulnTimer, 0.65f)
        screenShake = 14f
        hitStopTimer = 0.055f
        flashAlpha = 0.34f
        flashColor = theme.novaCyan
        corePulse = 1f

        var shattered = 0
        hazards.forEach { h ->
            val r = ringRadius(h.ringIndex)
            val hx = cos(h.centerAngleRad) * r
            val hy = sin(h.centerAngleRad) * r
            spawnBurst(hx, hy, count = 14, color = theme.novaCyan, speed = 0.95f)
            shattered++
        }
        hazards.clear()

        lasers.forEach { l ->
            val lx = cos(l.angleRad) * 0.7f
            val ly = sin(l.angleRad) * 0.7f
            spawnBurst(lx, ly, count = 10, color = theme.novaCyan, speed = 0.85f)
            shattered++
        }
        lasers.clear()

        val bonus = max(120, shattered * 75) * min(combo, 4)
        addScore(bonus)
        shockwaves.add(
            Shockwave(
                radiusNorm = 0.12f,
                maxRadiusNorm = 1.25f,
                alpha = 0.95f,
                color = theme.novaCyan,
                strokeWidth = 9f
            )
        )
        callouts.add(
            FloatingCallout(
                xNorm = 0f,
                yNorm = -0.18f,
                text = "NOVA SHATTER +$bonus",
                color = theme.novaCyan
            )
        )
        onEvent(GameEvent.NOVA_SHATTER, shattered)
    }

    fun update(rawDt: Float) {
        if (isPaused) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        // Decay juice effects even during hit-stop or game over
        screenShake = max(0f, screenShake - dt * 36f)
        flashAlpha = max(0f, flashAlpha - dt * 1.8f)
        corePulse = max(0f, corePulse - dt * 2.2f)
        updateParticles(dt)
        updateShockwaves(dt)
        updateCallouts(dt)

        if (isGameOver) return

        if (hitStopTimer > 0f) {
            hitStopTimer = max(0f, hitStopTimer - dt)
            return
        }

        survivalSeconds += dt
        if (phaseDashTimer > 0f) phaseDashTimer = max(0f, phaseDashTimer - dt)
        if (graceInvulnTimer > 0f) graceInvulnTimer = max(0f, graceInvulnTimer - dt)

        // Combo decay
        if (combo > 1) {
            comboDecayTimer -= dt
            if (comboDecayTimer <= 0f) {
                combo = max(1, combo - 1)
                comboDecayTimer = if (combo > 1) 2.2f else 0f
            }
        }

        // Smooth snap radius interpolation
        val targetRadius = ringRadius(targetRing)
        val lerpFactor = min(1f, dt * 22f)
        currentRadiusNorm += (targetRadius - currentRadiusNorm) * lerpFactor

        // Advance player orbit
        playerAngleRad = normalizeAngle(playerAngleRad + currentAngularSpeed * dt)

        // Trail sampling
        trailSampleAccum += dt
        if (trailSampleAccum >= 0.012f) {
            trailSampleAccum = 0f
            if (trail.size >= 30) trail.removeFirst()
            trail.addLast(TrailPoint(playerAngleRad, currentRadiusNorm, 1f))
        }
        for (i in trail.indices) {
            val t = trail[i]
            trail[i] = t.copy(alpha = (i.toFloat() / max(1, trail.size)).coerceIn(0.05f, 1f))
        }

        // Passive survival points
        passiveScoreAccum += dt * (if (mode == GameMode.ZEN) 4f else 10f)
        if (passiveScoreAccum >= 1f) {
            val pts = passiveScoreAccum.toInt()
            passiveScoreAccum -= pts
            addScore(pts)
        }

        // Update nodes & check collection
        val px = cos(playerAngleRad) * currentRadiusNorm
        val py = sin(playerAngleRad) * currentRadiusNorm

        val collectedIds = mutableListOf<Long>()
        for (node in nodes) {
            node.pulsePhase += dt * 4.5f
            if (node.angularVel != 0f) {
                node.angleRad = normalizeAngle(node.angleRad + node.angularVel * dt)
            }
            val nr = ringRadius(node.ringIndex)
            val angDist = abs(shortestAngularDistance(playerAngleRad, node.angleRad))
            val radDist = abs(currentRadiusNorm - nr)
            if (angDist < 0.21f && radDist < 0.14f) {
                collectedIds.add(node.id)
                onNodeCollected(node)
            }
        }
        if (collectedIds.isNotEmpty()) {
            nodes.removeAll { it.id in collectedIds }
            while (nodes.size < 2) {
                val otherRing = if (nodes.isEmpty()) (1 - targetRing) else (1 - nodes.first().ringIndex)
                spawnNode(preferredRing = otherRing)
            }
        }

        // Hazards (Arcade & Daily only)
        if (mode != GameMode.ZEN) {
            updateHazardsAndLasers(dt, px, py)
        }
    }

    private fun onNodeCollected(node: ResonanceNode) {
        nodesCollected++
        combo = min(8, combo + 1)
        if (combo > maxCombo) maxCombo = combo
        comboDecayTimer = 4.2f
        novaCharge = min(1f, novaCharge + 0.14f)
        corePulse = 0.65f

        val pts = 25 * combo
        addScore(pts)

        val nr = ringRadius(node.ringIndex)
        val nx = cos(node.angleRad) * nr
        val ny = sin(node.angleRad) * nr
        spawnBurst(nx, ny, count = 12, color = theme.nodeGold, speed = 0.7f)
        shockwaves.add(
            Shockwave(
                radiusNorm = 0.04f,
                maxRadiusNorm = 0.20f,
                alpha = 0.7f,
                color = theme.nodeGold,
                strokeWidth = 4f
            )
        )
        callouts.add(
            FloatingCallout(
                xNorm = nx * 0.85f,
                yNorm = ny * 0.85f,
                text = "+$pts",
                color = theme.nodeGold
            )
        )
        onEvent(GameEvent.NODE_COLLECT, combo)
    }

    private fun updateHazardsAndLasers(dt: Float, px: Float, py: Float) {
        // Spawn Hazard Arcs
        hazardSpawnTimer -= dt
        val maxActiveHazards = when (phase) {
            GamePhase.CALIBRATION -> 2
            GamePhase.TWIN_ARCS -> 3
            GamePhase.PULSE_WAVES -> 4
            GamePhase.SINGULARITY -> 5
        }
        if (hazardSpawnTimer <= 0f && hazards.size < maxActiveHazards) {
            spawnHazardArc()
            hazardSpawnTimer = when (phase) {
                GamePhase.CALIBRATION -> 1.85f
                GamePhase.TWIN_ARCS -> 1.45f
                GamePhase.PULSE_WAVES -> 1.25f
                GamePhase.SINGULARITY -> 1.05f
            }
        }

        // Spawn Radial Lasers from Phase III onward
        if (phase.index >= GamePhase.PULSE_WAVES.index) {
            laserSpawnTimer -= dt
            if (laserSpawnTimer <= 0f && lasers.size < 2) {
                spawnRadialLaser()
                laserSpawnTimer = if (phase == GamePhase.SINGULARITY) 2.7f else 3.6f
            }
        }

        val playerOnRing = if (abs(currentRadiusNorm - INNER_RING_NORM) < abs(currentRadiusNorm - OUTER_RING_NORM)) 0 else 1
        val isTransitioning = phaseDashTimer > 0f

        // Update Hazard Arcs
        val expiredHazards = mutableListOf<Long>()
        for (h in hazards) {
            h.age += dt
            h.centerAngleRad = normalizeAngle(h.centerAngleRad + h.angularVel * dt)

            if (h.age > 7.5f) {
                expiredHazards.add(h.id)
                continue
            }

            if (!h.isActive) continue

            val angDist = abs(shortestAngularDistance(playerAngleRad, h.centerAngleRad))
            val halfSweep = h.sweepRad * 0.5f

            if (playerOnRing == h.ringIndex && !isTransitioning) {
                if (angDist <= halfSweep + 0.055f) {
                    if (graceInvulnTimer <= 0f) {
                        triggerCrash(px, py)
                        return
                    }
                } else if (!h.grazed && angDist <= halfSweep + 0.22f) {
                    h.grazed = true
                    triggerGraze(px, py)
                }
            } else if (!h.grazed && isTransitioning && angDist <= halfSweep + 0.14f) {
                // Phase-switching right next to a hazard rewards a stylish GRAZE!
                h.grazed = true
                triggerGraze(px, py)
            }
        }
        if (expiredHazards.isNotEmpty()) {
            hazards.removeAll { it.id in expiredHazards }
        }

        // Update Radial Lasers
        val expiredLasers = mutableListOf<Long>()
        for (l in lasers) {
            l.age += dt
            if (l.isExpired) {
                expiredLasers.add(l.id)
                continue
            }
            if (l.isActive) {
                val angDist = abs(shortestAngularDistance(playerAngleRad, l.angleRad))
                if (angDist < 0.085f && !isTransitioning) {
                    if (graceInvulnTimer <= 0f) {
                        triggerCrash(px, py)
                        return
                    }
                } else if (!l.grazed && angDist < 0.24f) {
                    l.grazed = true
                    triggerGraze(px, py)
                }
            }
        }
        if (expiredLasers.isNotEmpty()) {
            lasers.removeAll { it.id in expiredLasers }
        }
    }

    private fun triggerGraze(px: Float, py: Float) {
        grazes++
        val bonus = 50 * combo
        addScore(bonus)
        novaCharge = min(1f, novaCharge + 0.25f)
        comboDecayTimer = max(comboDecayTimer, 3.6f)
        hitStopTimer = 0.045f
        screenShake = 6f
        flashAlpha = 0.16f
        flashColor = theme.novaCyan

        spawnBurst(px, py, count = 14, color = theme.novaCyan, speed = 0.85f)
        callouts.add(
            FloatingCallout(
                xNorm = px * 0.9f,
                yNorm = py * 0.9f,
                text = "GRAZE +$bonus",
                color = theme.novaCyan
            )
        )
        onEvent(GameEvent.GRAZE, grazes)
    }

    private fun triggerCrash(px: Float, py: Float) {
        isGameOver = true
        screenShake = 20f
        flashAlpha = 0.42f
        flashColor = theme.hazardCrimson
        spawnBurst(px, py, count = 28, color = theme.hazardCrimson, speed = 1.25f)
        spawnBurst(px, py, count = 14, color = theme.playerCore, speed = 0.9f)
        shockwaves.add(
            Shockwave(
                radiusNorm = 0.05f,
                maxRadiusNorm = 0.95f,
                alpha = 0.95f,
                color = theme.hazardCrimson,
                strokeWidth = 7f
            )
        )
        onEvent(GameEvent.CRASH, score)
    }

    private fun addScore(points: Int) {
        if (points <= 0) return
        score += points
        val newPhase = GamePhase.forScore(score)
        if (newPhase.index > phase.index && mode != GameMode.ZEN) {
            phase = newPhase
            flashAlpha = 0.22f
            flashColor = theme.ringAccent
            shockwaves.add(
                Shockwave(
                    radiusNorm = 0.15f,
                    maxRadiusNorm = 1.1f,
                    alpha = 0.85f,
                    color = theme.ringAccent,
                    strokeWidth = 5f
                )
            )
            callouts.add(
                FloatingCallout(
                    xNorm = 0f,
                    yNorm = -0.32f,
                    text = newPhase.label,
                    color = theme.ringAccent,
                    duration = 1.35f
                )
            )
            onEvent(GameEvent.PHASE_UP, newPhase.index)
        }
    }

    private fun spawnNode(preferredRing: Int) {
        // Spawn ahead of player so there is always a natural rhythm
        val offset = (0.85f + rng.nextFloat() * 2.4f) * orbitDirection
        val angle = normalizeAngle(playerAngleRad + offset)
        val vel = if (phase.index >= GamePhase.TWIN_ARCS.index && rng.nextFloat() < 0.35f) {
            (0.28f + rng.nextFloat() * 0.25f) * (if (rng.nextBoolean()) 1f else -1f)
        } else 0f

        nodes.add(
            ResonanceNode(
                id = nextEntityId++,
                ringIndex = preferredRing.coerceIn(0, 1),
                angleRad = angle,
                angularVel = vel
            )
        )
    }

    private fun spawnHazardArc() {
        val ring = if (rng.nextFloat() < 0.55f) targetRing else (1 - targetRing)
        // Always spawn safely away from player's immediate position
        val safeOffset = (1.6f + rng.nextFloat() * 2.8f) * orbitDirection
        val angle = normalizeAngle(playerAngleRad + safeOffset)
        val sweep = when (phase) {
            GamePhase.CALIBRATION -> 0.52f + rng.nextFloat() * 0.18f
            GamePhase.TWIN_ARCS -> 0.58f + rng.nextFloat() * 0.24f
            GamePhase.PULSE_WAVES -> 0.62f + rng.nextFloat() * 0.26f
            GamePhase.SINGULARITY -> 0.68f + rng.nextFloat() * 0.28f
        }
        val velDir = if (rng.nextBoolean()) 1f else -1f
        val speed = when (phase) {
            GamePhase.CALIBRATION -> 0.35f + rng.nextFloat() * 0.30f
            GamePhase.TWIN_ARCS -> 0.55f + rng.nextFloat() * 0.45f
            GamePhase.PULSE_WAVES -> 0.72f + rng.nextFloat() * 0.50f
            GamePhase.SINGULARITY -> 0.90f + rng.nextFloat() * 0.60f
        }

        hazards.add(
            HazardArc(
                id = nextEntityId++,
                ringIndex = ring,
                centerAngleRad = angle,
                sweepRad = sweep,
                angularVel = speed * velDir,
                telegraphDuration = if (phase == GamePhase.SINGULARITY) 0.58f else 0.74f
            )
        )
    }

    private fun spawnRadialLaser() {
        val angle = normalizeAngle(playerAngleRad + (1.3f + rng.nextFloat() * 2.5f) * orbitDirection)
        lasers.add(
            RadialLaser(
                id = nextEntityId++,
                angleRad = angle,
                telegraphDuration = if (phase == GamePhase.SINGULARITY) 0.88f else 1.08f
            )
        )
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, color: Color, speed: Float) {
        repeat(count) {
            val a = rng.nextFloat() * TWO_PI
            val s = speed * (0.35f + rng.nextFloat() * 0.85f)
            val life = 0.28f + rng.nextFloat() * 0.34f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(a) * s,
                    vy = sin(a) * s,
                    life = life,
                    maxLife = life,
                    size = 2.5f + rng.nextFloat() * 4.5f,
                    color = color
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
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= (1f - dt * 3.2f)
                p.vy *= (1f - dt * 3.2f)
            }
        }
    }

    private fun updateShockwaves(dt: Float) {
        val iter = shockwaves.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.radiusNorm += dt * 1.9f
            s.alpha = (1f - (s.radiusNorm / s.maxRadiusNorm)).coerceIn(0f, 1f)
            if (s.radiusNorm >= s.maxRadiusNorm || s.alpha <= 0.01f) {
                iter.remove()
            }
        }
    }

    private fun updateCallouts(dt: Float) {
        val iter = callouts.iterator()
        while (iter.hasNext()) {
            val c = iter.next()
            c.age += dt
            c.yNorm -= dt * 0.14f
            if (c.age >= c.duration) {
                iter.remove()
            }
        }
    }

    fun ringRadius(ringIndex: Int): Float =
        if (ringIndex == 0) INNER_RING_NORM else OUTER_RING_NORM

    fun buildSummary(previousBest: Int): RunSummary {
        val best = max(previousBest, score)
        return RunSummary(
            mode = mode,
            score = score,
            bestScore = best,
            isNewBest = score > previousBest && score > 0,
            nodesCollected = nodesCollected,
            grazes = grazes,
            maxCombo = maxCombo,
            phaseReached = phase,
            survivalSeconds = survivalSeconds,
            medal = Medal.forScore(score)
        )
    }
}
