package com.vexis.game

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.vexis.game.audio.HapticsEngine
import com.vexis.game.audio.SynthAudioEngine
import com.vexis.game.data.GameRepository
import com.vexis.game.engine.GameMode
import com.vexis.game.engine.RunSummary
import com.vexis.game.ui.GameOverScreen
import com.vexis.game.ui.GameScreen
import com.vexis.game.ui.HomeScreen
import com.vexis.game.ui.VexisTheme

private enum class ScreenState {
    HOME,
    PLAYING,
    GAME_OVER
}

class MainActivity : ComponentActivity() {

    private lateinit var repository: GameRepository
    private lateinit var audioEngine: SynthAudioEngine
    private lateinit var hapticsEngine: HapticsEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        repository = GameRepository(applicationContext)
        audioEngine = SynthAudioEngine()
        hapticsEngine = HapticsEngine(applicationContext)

        setContent {
            var profile by remember { mutableStateOf(repository.loadProfile()) }
            var selectedMode by remember { mutableStateOf(GameMode.ARCADE) }
            var screenState by remember { mutableStateOf(ScreenState.HOME) }
            var lastSummary by remember { mutableStateOf<RunSummary?>(null) }
            var sessionCounter by remember { mutableIntStateOf(0) }

            LaunchedEffect(profile.soundEnabled, profile.hapticsEnabled) {
                audioEngine.enabled = profile.soundEnabled
                hapticsEngine.enabled = profile.hapticsEnabled
            }

            LaunchedEffect(profile.selectedTheme) {
                val isLight = profile.selectedTheme.isLight
                enableEdgeToEdge(
                    statusBarStyle = if (isLight) {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isLight) {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    }
                )
            }

            VexisTheme(gameTheme = profile.selectedTheme) {
                when (screenState) {
                    ScreenState.HOME -> {
                        HomeScreen(
                            profile = profile,
                            selectedMode = selectedMode,
                            onSelectMode = { selectedMode = it },
                            onStartGame = { mode ->
                                selectedMode = mode
                                sessionCounter++
                                screenState = ScreenState.PLAYING
                            },
                            onSelectTheme = { theme ->
                                profile = repository.setTheme(theme)
                            },
                            onToggleSound = { enabled ->
                                profile = repository.setSound(enabled)
                            },
                            onToggleHaptics = { enabled ->
                                profile = repository.setHaptics(enabled)
                            },
                            onSelectControl = { scheme ->
                                profile = repository.setControlScheme(scheme)
                            }
                        )
                    }

                    ScreenState.PLAYING -> {
                        val prevBest = remember(sessionCounter, selectedMode) {
                            repository.bestScoreFor(selectedMode, profile)
                        }
                        GameScreen(
                            mode = selectedMode,
                            profile = profile,
                            previousBest = prevBest,
                            audioEngine = audioEngine,
                            hapticsEngine = hapticsEngine,
                            onGameOver = { summary ->
                                profile = repository.recordRun(summary)
                                lastSummary = summary
                                screenState = ScreenState.GAME_OVER
                            },
                            onExitToMenu = {
                                screenState = ScreenState.HOME
                            }
                        )
                    }

                    ScreenState.GAME_OVER -> {
                        val summary = lastSummary
                        if (summary != null) {
                            GameOverScreen(
                                summary = summary,
                                theme = profile.selectedTheme,
                                onRetry = {
                                    sessionCounter++
                                    screenState = ScreenState.PLAYING
                                },
                                onMainMenu = {
                                    screenState = ScreenState.HOME
                                }
                            )
                        } else {
                            screenState = ScreenState.HOME
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::audioEngine.isInitialized) {
            audioEngine.release()
        }
    }
}
