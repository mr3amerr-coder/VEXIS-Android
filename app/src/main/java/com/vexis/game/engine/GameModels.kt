package com.vexis.game.engine

import androidx.compose.ui.graphics.Color

enum class GameMode(val title: String, val subtitle: String) {
    ARCADE("ARCADE", "Escalating phases • Endless score chase"),
    DAILY("DAILY TRIAL", "Today's seeded pattern • Medal targets"),
    ZEN("ZEN DRIFT", "Zero hazards • Pure harmonic flow")
}

enum class ControlScheme(val label: String, val description: String) {
    ONE_THUMB("One-Thumb", "Tap to switch ring • Swipe to reverse orbit"),
    SPLIT_SCREEN("Split Touch", "Right side switches ring • Left side reverses")
}

enum class GamePhase(val index: Int, val label: String, val minScore: Int) {
    CALIBRATION(1, "PHASE I // CALIBRATION", 0),
    TWIN_ARCS(2, "PHASE II // TWIN ARCS", 450),
    PULSE_WAVES(3, "PHASE III // PULSE WAVES", 1200),
    SINGULARITY(4, "PHASE IV // SINGULARITY", 2500);

    companion object {
        fun forScore(score: Int): GamePhase = when {
            score >= SINGULARITY.minScore -> SINGULARITY
            score >= PULSE_WAVES.minScore -> PULSE_WAVES
            score >= TWIN_ARCS.minScore -> TWIN_ARCS
            else -> CALIBRATION
        }
    }
}

enum class Medal(val label: String, val threshold: Int) {
    NONE("NO MEDAL", 0),
    BRONZE("BRONZE", 400),
    SILVER("SILVER", 1000),
    GOLD("GOLD", 2000),
    OBSIDIAN("OBSIDIAN", 3500);

    companion object {
        fun forScore(score: Int): Medal = when {
            score >= OBSIDIAN.threshold -> OBSIDIAN
            score >= GOLD.threshold -> GOLD
            score >= SILVER.threshold -> SILVER
            score >= BRONZE.threshold -> BRONZE
            else -> NONE
        }
    }
}

enum class GameTheme(
    val id: String,
    val displayName: String,
    val unlockHint: String,
    val isLight: Boolean,
    val bgDeep: Color,
    val bgSurface: Color,
    val bgCard: Color,
    val ringTrack: Color,
    val ringAccent: Color,
    val playerCore: Color,
    val playerTrail: Color,
    val nodeGold: Color,
    val hazardCrimson: Color,
    val novaCyan: Color,
    val textPrimary: Color,
    val textSecondary: Color
) {
    OBSIDIAN_GOLD(
        id = "obsidian_gold",
        displayName = "Obsidian Gold",
        unlockHint = "Default architectural palette",
        isLight = false,
        bgDeep = Color(0xFF0A0C12),
        bgSurface = Color(0xFF121621),
        bgCard = Color(0xFF181D2B),
        ringTrack = Color(0xFF283044),
        ringAccent = Color(0xFFE8B85A),
        playerCore = Color(0xFFFDFBF7),
        playerTrail = Color(0xFFE8B85A),
        nodeGold = Color(0xFFF2C15A),
        hazardCrimson = Color(0xFFFF3B5C),
        novaCyan = Color(0xFF4DE8FF),
        textPrimary = Color(0xFFF5F3EE),
        textSecondary = Color(0xFF8D97AB)
    ),
    ALABASTER_INK(
        id = "alabaster_ink",
        displayName = "Alabaster Ink",
        unlockHint = "Score 800+ in Arcade",
        isLight = true,
        bgDeep = Color(0xFFF4F1EA),
        bgSurface = Color(0xFFEAE5DA),
        bgCard = Color(0xFFFFFFFF),
        ringTrack = Color(0xFFD0C9BA),
        ringAccent = Color(0xFF191C22),
        playerCore = Color(0xFF14161B),
        playerTrail = Color(0xFF2B59FF),
        nodeGold = Color(0xFFD9820B),
        hazardCrimson = Color(0xFFD62839),
        novaCyan = Color(0xFF0077B6),
        textPrimary = Color(0xFF14161B),
        textSecondary = Color(0xFF666B75)
    ),
    COBALT_DUSK(
        id = "cobalt_dusk",
        displayName = "Cobalt Dusk",
        unlockHint = "Trigger 15 lifetime Grazes",
        isLight = false,
        bgDeep = Color(0xFF07111F),
        bgSurface = Color(0xFF0D1B2E),
        bgCard = Color(0xFF13253E),
        ringTrack = Color(0xFF1F3B5C),
        ringAccent = Color(0xFF38E8FF),
        playerCore = Color(0xFFFFFFFF),
        playerTrail = Color(0xFF38E8FF),
        nodeGold = Color(0xFFFFB74D),
        hazardCrimson = Color(0xFFFF5263),
        novaCyan = Color(0xFF72F5FF),
        textPrimary = Color(0xFFEDF6FF),
        textSecondary = Color(0xFF7FA1C3)
    ),
    MONOLITH_VIOLET(
        id = "monolith_violet",
        displayName = "Monolith Violet",
        unlockHint = "Collect 100 lifetime Nodes",
        isLight = false,
        bgDeep = Color(0xFF0E0916),
        bgSurface = Color(0xFF170F24),
        bgCard = Color(0xFF211633),
        ringTrack = Color(0xFF382754),
        ringAccent = Color(0xFFC94BFF),
        playerCore = Color(0xFFFFF8FF),
        playerTrail = Color(0xFFC94BFF),
        nodeGold = Color(0xFFF0C66B),
        hazardCrimson = Color(0xFFFF2E63),
        novaCyan = Color(0xFF5CE1E6),
        textPrimary = Color(0xFFF7F2FF),
        textSecondary = Color(0xFFA08DBA)
    );

    companion object {
        fun fromId(id: String?): GameTheme =
            entries.firstOrNull { it.id == id } ?: OBSIDIAN_GOLD
    }
}

data class TrailPoint(
    val angleRad: Float,
    val radiusNorm: Float,
    val alpha: Float
)

data class ResonanceNode(
    val id: Long,
    val ringIndex: Int, // 0 = inner, 1 = outer
    var angleRad: Float,
    val angularVel: Float = 0f,
    var pulsePhase: Float = 0f
)

data class HazardArc(
    val id: Long,
    val ringIndex: Int, // 0 = inner, 1 = outer
    var centerAngleRad: Float,
    val sweepRad: Float,
    val angularVel: Float,
    var age: Float = 0f,
    val telegraphDuration: Float = 0.72f,
    var grazed: Boolean = false
) {
    val isActive: Boolean get() = age >= telegraphDuration
}

data class RadialLaser(
    val id: Long,
    val angleRad: Float,
    var age: Float = 0f,
    val telegraphDuration: Float = 1.05f,
    val activeDuration: Float = 0.28f,
    var grazed: Boolean = false
) {
    val isActive: Boolean get() = age >= telegraphDuration && age < (telegraphDuration + activeDuration)
    val isExpired: Boolean get() = age >= (telegraphDuration + activeDuration)
}

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color
)

data class Shockwave(
    var radiusNorm: Float,
    val maxRadiusNorm: Float,
    var alpha: Float,
    val color: Color,
    val strokeWidth: Float = 6f
)

data class FloatingCallout(
    var xNorm: Float,
    var yNorm: Float,
    val text: String,
    val color: Color,
    var age: Float = 0f,
    val duration: Float = 0.75f
)

enum class GameEvent {
    RING_SWITCH,
    REVERSE_ORBIT,
    NODE_COLLECT,
    GRAZE,
    NOVA_SHATTER,
    PHASE_UP,
    CRASH
}

data class RunSummary(
    val mode: GameMode,
    val score: Int,
    val bestScore: Int,
    val isNewBest: Boolean,
    val nodesCollected: Int,
    val grazes: Int,
    val maxCombo: Int,
    val phaseReached: GamePhase,
    val survivalSeconds: Float,
    val medal: Medal
)
