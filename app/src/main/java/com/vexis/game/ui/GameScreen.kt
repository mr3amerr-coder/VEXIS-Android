package com.vexis.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vexis.game.audio.HapticsEngine
import com.vexis.game.audio.SynthAudioEngine
import com.vexis.game.data.PlayerProfile
import com.vexis.game.engine.ControlScheme
import com.vexis.game.engine.GameEngine
import com.vexis.game.engine.GameMode
import com.vexis.game.engine.GameRenderer.renderArena
import com.vexis.game.engine.RunSummary
import kotlin.math.hypot

@Composable
fun GameScreen(
    mode: GameMode,
    profile: PlayerProfile,
    previousBest: Int,
    audioEngine: SynthAudioEngine,
    hapticsEngine: HapticsEngine,
    onGameOver: (RunSummary) -> Unit,
    onExitToMenu: () -> Unit
) {
    val theme = profile.selectedTheme
    var runKey by remember { mutableIntStateOf(0) }

    val engine = remember(mode, theme, runKey) {
        GameEngine(
            mode = mode,
            theme = theme,
            onEvent = { event, intensity ->
                audioEngine.play(event, intensity)
                hapticsEngine.trigger(event)
            }
        )
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var ambientTime by remember { mutableFloatStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }
    var reportedGameOver by remember(runKey) { mutableStateOf(false) }

    // Auto-pause when app goes to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, engine) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && !engine.isGameOver) {
                engine.isPaused = true
                isPaused = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        if (!engine.isGameOver) {
            isPaused = !isPaused
            engine.isPaused = isPaused
        } else {
            onExitToMenu()
        }
    }

    // 60-120fps Choreographer-synced game loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                } else {
                    val dt = ((now - lastNanos) / 1_000_000_000.0).toFloat()
                    lastNanos = now
                    ambientTime += dt
                    engine.update(dt)
                    frameTick++

                    if (engine.isGameOver && !reportedGameOver) {
                        reportedGameOver = true
                        onGameOver(engine.buildSummary(previousBest))
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgDeep)
            .pointerInput(engine, profile.controlScheme) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var swiped = false

                    if (profile.controlScheme == ControlScheme.SPLIT_SCREEN) {
                        if (startPos.x < size.width * 0.45f) {
                            engine.reverseOrbit()
                        } else {
                            engine.switchRing()
                        }
                        // Consume until release
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                    } else {
                        // One-Thumb: Swipe reverses orbit, Tap switches ring immediately on release (or fast tap)
                        do {
                            val event = awaitPointerEvent()
                            val current = event.changes.firstOrNull() ?: break
                            val dist = hypot(
                                (current.position.x - startPos.x).toDouble(),
                                (current.position.y - startPos.y).toDouble()
                            ).toFloat()
                            if (!swiped && dist > 48f) {
                                swiped = true
                                engine.reverseOrbit()
                            }
                        } while (event.changes.any { it.pressed })

                        if (!swiped) {
                            engine.switchRing()
                        }
                    }
                }
            }
    ) {
        // Main Architectural Game Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick to trigger deterministic redraw every frame
            val _tick = frameTick
            if (_tick >= 0) {
                renderArena(engine = engine, theme = theme, ambientTime = ambientTime)
            }
        }

        // Crisp Floating Callouts (GRAZE, NOVA SHATTER, PHASE UP, +SCORE)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val _calloutTick = frameTick
            if (_calloutTick >= 0 && engine.callouts.isNotEmpty()) {
                val arenaR = minOf(maxWidth.value, maxHeight.value) * 0.43f
                val cxDp = maxWidth.value * 0.5f
                val cyDp = maxHeight.value * 0.52f
                engine.callouts.toList().forEach { c ->
                    val alpha = (1f - (c.age / c.duration)).coerceIn(0f, 1f)
                    val xDp = (cxDp + c.xNorm * arenaR - 50f).dp
                    val yDp = (cyDp + c.yNorm * arenaR - 10f).dp
                    Text(
                        text = c.text,
                        color = c.color.copy(alpha = alpha),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.offset(x = xDp, y = yDp)
                    )
                }
            }
        }

        // Top HUD (Edge-to-edge safe)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (mode == GameMode.ZEN) "ZEN DRIFT" else engine.phase.label,
                        color = theme.textSecondary,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = engine.score.toString(),
                        color = theme.textPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (engine.combo > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(theme.nodeGold.copy(alpha = 0.16f))
                                .border(1.dp, theme.nodeGold.copy(alpha = 0.6f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "x${engine.combo}",
                                color = theme.nodeGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (!engine.isGameOver) {
                                isPaused = !isPaused
                                engine.isPaused = isPaused
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(theme.bgCard.copy(alpha = 0.8f))
                            .border(1.dp, theme.ringTrack, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = "Pause",
                            tint = theme.textPrimary
                        )
                    }
                }
            }

            // Nova Ready Banner
            if (engine.isNovaReady && mode != GameMode.ZEN) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(theme.novaCyan.copy(alpha = 0.18f))
                        .border(1.dp, theme.novaCyan, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "NOVA READY • SWITCH RING TO SHATTER",
                        color = theme.novaCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }

        // Bottom subtle control cue during first 6 seconds
        if (engine.survivalSeconds < 6.5f && !isPaused && !engine.isGameOver) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(bottom = 26.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.bgCard.copy(alpha = 0.72f))
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (profile.controlScheme == ControlScheme.ONE_THUMB) {
                        "TAP: SWITCH RING   •   SWIPE: REVERSE"
                    } else {
                        "LEFT: REVERSE   •   RIGHT: SWITCH RING"
                    },
                    color = theme.textSecondary,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Pause Overlay
        if (isPaused && !engine.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.bgDeep.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(theme.bgCard)
                        .border(1.dp, theme.ringTrack, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "PAUSED",
                        color = theme.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp
                    )
                    Text(
                        text = "${mode.title} • SCORE ${engine.score}",
                        color = theme.textSecondary,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            isPaused = false
                            engine.isPaused = false
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.ringAccent,
                            contentColor = theme.bgDeep
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("RESUME", fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            isPaused = false
                            runKey++
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = theme.textPrimary)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("RESTART", color = theme.textPrimary, letterSpacing = 1.5.sp)
                    }

                    if (mode == GameMode.ZEN) {
                        OutlinedButton(
                            onClick = {
                                onGameOver(engine.buildSummary(previousBest))
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("FINISH ZEN SESSION", color = theme.nodeGold, letterSpacing = 1.5.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = onExitToMenu,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = theme.textSecondary)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("MAIN MENU", color = theme.textSecondary, letterSpacing = 1.5.sp)
                    }
                }
            }
        }
    }
}
