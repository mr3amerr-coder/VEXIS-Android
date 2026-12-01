package com.vexis.game.data

import android.content.Context
import com.vexis.game.engine.ControlScheme
import com.vexis.game.engine.GameEngine
import com.vexis.game.engine.GameMode
import com.vexis.game.engine.GameTheme
import com.vexis.game.engine.RunSummary
import kotlin.math.max

data class PlayerProfile(
    val bestArcade: Int = 0,
    val bestDaily: Int = 0,
    val dailyDateKey: String = "",
    val bestZen: Int = 0,
    val totalNodes: Int = 0,
    val totalGrazes: Int = 0,
    val gamesPlayed: Int = 0,
    val selectedTheme: GameTheme = GameTheme.OBSIDIAN_GOLD,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val controlScheme: ControlScheme = ControlScheme.ONE_THUMB
) {
    fun isThemeUnlocked(theme: GameTheme): Boolean = when (theme) {
        GameTheme.OBSIDIAN_GOLD -> true
        GameTheme.ALABASTER_INK -> bestArcade >= 800
        GameTheme.COBALT_DUSK -> totalGrazes >= 15
        GameTheme.MONOLITH_VIOLET -> totalNodes >= 100
    }
}

class GameRepository(context: Context) {

    private val prefs = context.getSharedPreferences("vexis_prefs", Context.MODE_PRIVATE)

    fun loadProfile(): PlayerProfile {
        val today = GameEngine.todayDateKey()
        val savedDate = prefs.getString("daily_date", "") ?: ""
        val dailyBest = if (savedDate == today) prefs.getInt("best_daily", 0) else 0

        return PlayerProfile(
            bestArcade = prefs.getInt("best_arcade", 0),
            bestDaily = dailyBest,
            dailyDateKey = today,
            bestZen = prefs.getInt("best_zen", 0),
            totalNodes = prefs.getInt("total_nodes", 0),
            totalGrazes = prefs.getInt("total_grazes", 0),
            gamesPlayed = prefs.getInt("games_played", 0),
            selectedTheme = GameTheme.fromId(prefs.getString("theme_id", GameTheme.OBSIDIAN_GOLD.id)),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            controlScheme = if (prefs.getString("control_scheme", ControlScheme.ONE_THUMB.name) == ControlScheme.SPLIT_SCREEN.name) {
                ControlScheme.SPLIT_SCREEN
            } else {
                ControlScheme.ONE_THUMB
            }
        )
    }

    fun bestScoreFor(mode: GameMode, profile: PlayerProfile): Int = when (mode) {
        GameMode.ARCADE -> profile.bestArcade
        GameMode.DAILY -> profile.bestDaily
        GameMode.ZEN -> profile.bestZen
    }

    fun recordRun(summary: RunSummary): PlayerProfile {
        val current = loadProfile()
        val today = GameEngine.todayDateKey()
        val editor = prefs.edit()

        when (summary.mode) {
            GameMode.ARCADE -> editor.putInt("best_arcade", max(current.bestArcade, summary.score))
            GameMode.DAILY -> {
                editor.putString("daily_date", today)
                editor.putInt("best_daily", max(current.bestDaily, summary.score))
            }
            GameMode.ZEN -> editor.putInt("best_zen", max(current.bestZen, summary.score))
        }

        editor.putInt("total_nodes", current.totalNodes + summary.nodesCollected)
        editor.putInt("total_grazes", current.totalGrazes + summary.grazes)
        editor.putInt("games_played", current.gamesPlayed + 1)
        editor.apply()

        return loadProfile()
    }

    fun setTheme(theme: GameTheme): PlayerProfile {
        prefs.edit().putString("theme_id", theme.id).apply()
        return loadProfile()
    }

    fun setSound(enabled: Boolean): PlayerProfile {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
        return loadProfile()
    }

    fun setHaptics(enabled: Boolean): PlayerProfile {
        prefs.edit().putBoolean("haptics_enabled", enabled).apply()
        return loadProfile()
    }

    fun setControlScheme(scheme: ControlScheme): PlayerProfile {
        prefs.edit().putString("control_scheme", scheme.name).apply()
        return loadProfile()
    }
}
