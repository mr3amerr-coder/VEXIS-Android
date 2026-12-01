package com.vexis.game.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.vexis.game.engine.GameTheme

@Composable
fun VexisTheme(
    gameTheme: GameTheme,
    content: @Composable () -> Unit
) {
    val scheme = if (gameTheme.isLight) {
        lightColorScheme(
            primary = gameTheme.ringAccent,
            secondary = gameTheme.nodeGold,
            tertiary = gameTheme.novaCyan,
            background = gameTheme.bgDeep,
            surface = gameTheme.bgSurface,
            onPrimary = gameTheme.bgDeep,
            onBackground = gameTheme.textPrimary,
            onSurface = gameTheme.textPrimary,
            error = gameTheme.hazardCrimson
        )
    } else {
        darkColorScheme(
            primary = gameTheme.ringAccent,
            secondary = gameTheme.nodeGold,
            tertiary = gameTheme.novaCyan,
            background = gameTheme.bgDeep,
            surface = gameTheme.bgSurface,
            onPrimary = gameTheme.bgDeep,
            onBackground = gameTheme.textPrimary,
            onSurface = gameTheme.textPrimary,
            error = gameTheme.hazardCrimson
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
