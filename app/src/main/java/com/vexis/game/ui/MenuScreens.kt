package com.vexis.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vexis.game.data.PlayerProfile
import com.vexis.game.engine.ControlScheme
import com.vexis.game.engine.GameMode
import com.vexis.game.engine.GameTheme
import com.vexis.game.engine.Medal
import com.vexis.game.engine.RunSummary
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun HomeScreen(
    profile: PlayerProfile,
    selectedMode: GameMode,
    onSelectMode: (GameMode) -> Unit,
    onStartGame: (GameMode) -> Unit,
    onSelectTheme: (GameTheme) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectControl: (ControlScheme) -> Unit
) {
    val theme = profile.selectedTheme
    var showVault by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var ambientTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    ambientTime += ((now - last) / 1_000_000_000.0).toFloat()
                }
                last = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgDeep)
    ) {
        // Live Architectural Orbital Backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.34f
            val r = min(size.width, size.height) * 0.34f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(theme.bgSurface, theme.bgDeep),
                    center = Offset(cx, cy),
                    radius = maxOf(size.width, size.height) * 0.75f
                )
            )

            drawCircle(theme.ringTrack, radius = r, center = Offset(cx, cy), style = Stroke(2.5f))
            drawCircle(theme.ringTrack.copy(alpha = 0.7f), radius = r * 0.64f, center = Offset(cx, cy), style = Stroke(2.5f))
            drawCircle(theme.ringAccent.copy(alpha = 0.25f), radius = r * 1.18f, center = Offset(cx, cy), style = Stroke(1.2f))

            val a1 = ambientTime * 0.9f
            val a2 = -ambientTime * 1.25f
            drawCircle(
                color = theme.playerCore,
                radius = 9f,
                center = Offset(cx + cos(a1) * r, cy + sin(a1) * r)
            )
            drawCircle(
                color = theme.nodeGold,
                radius = 7f,
                center = Offset(cx + cos(a2) * r * 0.64f, cy + sin(a2) * r * 0.64f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "v1.0 • PLAY READY",
                    color = theme.textSecondary,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconButton(
                        onClick = { showVault = true },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(theme.bgCard.copy(alpha = 0.85f))
                            .border(1.dp, theme.ringTrack, CircleShape)
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = "Themes", tint = theme.ringAccent)
                    }
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(theme.bgCard.copy(alpha = 0.85f))
                            .border(1.dp, theme.ringTrack, CircleShape)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = theme.textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Title Emblem
            Text(
                text = "VEXIS",
                color = theme.textPrimary,
                fontSize = 54.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 12.sp
            )
            Text(
                text = "PHASE-SHIFT KINETIC ARCADE",
                color = theme.ringAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.5.sp
            )

            Spacer(modifier = Modifier.weight(0.65f))

            // Lifetime Stats Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(theme.bgCard.copy(alpha = 0.92f))
                    .border(1.dp, theme.ringTrack, RoundedCornerShape(18.dp))
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatChip("ARCADE BEST", profile.bestArcade.toString(), theme)
                StatChip("TODAY DAILY", profile.bestDaily.toString(), theme)
                StatChip("GRAZES", profile.totalGrazes.toString(), theme)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Mode Selector Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GameMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) theme.ringAccent.copy(alpha = 0.14f) else theme.bgCard)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) theme.ringAccent else theme.ringTrack,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = mode.title,
                                color = if (isSelected) theme.ringAccent else theme.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = mode.subtitle,
                                color = theme.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(theme.ringAccent)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Launch CTA
            Button(
                onClick = { onStartGame(selectedMode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.ringAccent,
                    contentColor = theme.bgDeep
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LAUNCH ${selectedMode.title}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.5.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        if (showVault) {
            ThemeVaultModal(
                profile = profile,
                onSelectTheme = {
                    onSelectTheme(it)
                    showVault = false
                },
                onDismiss = { showVault = false }
            )
        }

        if (showSettings) {
            SettingsModal(
                profile = profile,
                onToggleSound = onToggleSound,
                onToggleHaptics = onToggleHaptics,
                onSelectControl = onSelectControl,
                onDismiss = { showSettings = false }
            )
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, theme: GameTheme) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = theme.textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = theme.textSecondary,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp
        )
    }
}

@Composable
fun GameOverScreen(
    summary: RunSummary,
    theme: GameTheme,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgDeep.copy(alpha = 0.94f))
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(theme.bgCard)
                .border(1.dp, theme.ringTrack, RoundedCornerShape(26.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (summary.isNewBest) "NEW RECORD" else "SIGNAL LOST",
                color = if (summary.isNewBest) theme.nodeGold else theme.hazardCrimson,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = summary.score.toString(),
                color = theme.textPrimary,
                fontSize = 56.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                text = "${summary.mode.title}  •  BEST ${summary.bestScore}",
                color = theme.textSecondary,
                fontSize = 12.sp,
                letterSpacing = 1.6.sp
            )

            if (summary.medal != Medal.NONE) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(theme.nodeGold.copy(alpha = 0.15f))
                        .border(1.dp, theme.nodeGold, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${summary.medal.label} MEDAL EARNED",
                        color = theme.nodeGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.bgSurface)
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatChip("NODES", summary.nodesCollected.toString(), theme)
                StatChip("GRAZES", summary.grazes.toString(), theme)
                StatChip("MAX COMBO", "x${summary.maxCombo}", theme)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.ringAccent,
                    contentColor = theme.bgDeep
                )
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("PLAY AGAIN", fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onMainMenu,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = theme.textSecondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("MAIN MENU", color = theme.textSecondary, letterSpacing = 1.8.sp)
            }
        }
    }
}

@Composable
private fun ThemeVaultModal(
    profile: PlayerProfile,
    onSelectTheme: (GameTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val active = profile.selectedTheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(active.bgDeep.copy(alpha = 0.88f))
            .clickable { onDismiss() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(active.bgCard)
                .border(1.dp, active.ringTrack, RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "THEME VAULT",
                    color = active.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.5.sp
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = active.textSecondary)
                }
            }

            GameTheme.entries.forEach { t ->
                val unlocked = profile.isThemeUnlocked(t)
                val selected = t == active
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(t.bgDeep)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) t.ringAccent else t.ringTrack,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = unlocked) { onSelectTheme(t) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(t.ringAccent)
                                .border(3.dp, t.hazardCrimson, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = t.displayName,
                                color = t.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (unlocked) "Unlocked" else t.unlockHint,
                                color = t.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = if (!unlocked) Icons.Rounded.Lock else if (selected) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (unlocked) t.ringAccent else t.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsModal(
    profile: PlayerProfile,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectControl: (ControlScheme) -> Unit,
    onDismiss: () -> Unit
) {
    val theme = profile.selectedTheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgDeep.copy(alpha = 0.88f))
            .clickable { onDismiss() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(theme.bgCard)
                .border(1.dp, theme.ringTrack, RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SETTINGS & PRIVACY",
                    color = theme.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = theme.textSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Synthesized Audio", color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Procedural pentatonic sound effects", color = theme.textSecondary, fontSize = 12.sp)
                }
                Switch(checked = profile.soundEnabled, onCheckedChange = onToggleSound)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Tactile Haptics", color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Micro-vibrations on switch, graze & nova", color = theme.textSecondary, fontSize = 12.sp)
                }
                Switch(checked = profile.hapticsEnabled, onCheckedChange = onToggleHaptics)
            }

            Text(
                text = "CONTROL SCHEME",
                color = theme.textSecondary,
                fontSize = 11.sp,
                letterSpacing = 1.8.sp,
                fontWeight = FontWeight.Bold
            )

            ControlScheme.entries.forEach { scheme ->
                val selected = scheme == profile.controlScheme
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) theme.ringAccent.copy(alpha = 0.14f) else theme.bgSurface)
                        .border(1.dp, if (selected) theme.ringAccent else theme.ringTrack, RoundedCornerShape(14.dp))
                        .clickable { onSelectControl(scheme) }
                        .padding(12.dp)
                ) {
                    Text(
                        text = scheme.label,
                        color = if (selected) theme.ringAccent else theme.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = scheme.description,
                        color = theme.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.bgSurface)
                    .padding(12.dp)
            ) {
                Text(
                    text = "PRIVACY & DATA SAFETY",
                    color = theme.ringAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "VEXIS runs 100% offline. We collect zero personal data, use zero ad trackers, and store your scores locally on your device only.",
                    color = theme.textSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
