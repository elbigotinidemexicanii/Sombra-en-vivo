package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.HouseGlRenderer
import com.example.localization.GameStrings
import com.example.model.AppScreen
import com.example.ui.components.CrtOverlay
import com.example.ui.components.RetroPrimaryButton
import com.example.ui.components.RetroSecondaryButton
import com.example.ui.hud.GameHudOverlay
import com.example.ui.hud.TouchControlsOverlay
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.NightResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UpgradesScreen
import com.example.ui.theme.CrtCharcoal
import com.example.ui.theme.CrtCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PaperText
import com.example.ui.theme.SombraEnVivoTheme
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        setContent {
            SombraEnVivoTheme {
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val save by viewModel.saveFlow.collectAsStateWithLifecycle()
                val result by viewModel.nightResult.collectAsStateWithLifecycle()
                val pads by viewModel.connectedGamepads.collectAsStateWithLifecycle()

                // Persistent 3D OpenGL PS1 engine instance mounted when playing/paused
                val is3DActive = screen == AppScreen.PLAYING || screen == AppScreen.PAUSED
                Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
                    if (is3DActive) {
                        val perf60 = settings.performanceMode60Fps
                        val renderer = remember {
                            HouseGlRenderer(
                                simulation = viewModel.simulation,
                                settingsProvider = { viewModel.settings.value },
                                onFrameTick = { dt, fps -> viewModel.onGlFrameTick(dt, fps) }
                            )
                        }
                        AndroidView(
                            factory = { ctx ->
                                GLSurfaceView(ctx).apply {
                                    setEGLContextClientVersion(2)
                                    setRenderer(renderer)
                                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                                    // Authentic retro PS1 pixel buffer scaling for locked 60 FPS!
                                    if (perf60) holder.setFixedSize(640, 360) else holder.setFixedSize(960, 540)
                                }
                            },
                            update = { glView ->
                                if (perf60) glView.holder.setFixedSize(640, 360) else glView.holder.setFixedSize(960, 540)
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        CrtOverlay(
                            scanlinesEnabled = settings.crtScanlines,
                            horrorIntensity = hud.horrorIntensity
                        )

                        if (screen == AppScreen.PLAYING) {
                            TouchControlsOverlay(
                                hud = hud,
                                language = settings.language,
                                input1 = viewModel.simulation.input1,
                                input2 = viewModel.simulation.input2
                            )
                            GameHudOverlay(
                                hud = hud,
                                language = settings.language,
                                onPause = { viewModel.pauseGame() },
                                onFinishTutorial = { viewModel.startNewGame(coop = false) }
                            )
                            BackHandler { viewModel.pauseGame() }
                        }
                    }

                    when (screen) {
                        AppScreen.MENU -> {
                            MenuScreen(
                                language = settings.language,
                                scanlinesEnabled = settings.crtScanlines,
                                save = save,
                                gamepadsConnected = pads,
                                onContinue = { viewModel.startContinueGame() },
                                onNewGame = { viewModel.startNewGame(coop = false) },
                                onCoopLocal = { viewModel.startNewGame(coop = true) },
                                onTutorial = { viewModel.startTutorial() },
                                onUpgrades = { viewModel.openUpgrades() },
                                onSettings = { viewModel.openSettings() },
                                onToggleLanguage = { viewModel.toggleLanguage() }
                            )
                        }

                        AppScreen.PAUSED -> {
                            BackHandler { viewModel.resumeGame() }
                            PauseDialogOverlay(
                                language = settings.language,
                                onResume = { viewModel.resumeGame() },
                                onRestart = { viewModel.restartCurrentNight() },
                                onSettings = { viewModel.openSettings() },
                                onMenu = { viewModel.goToMenu() }
                            )
                        }

                        AppScreen.UPGRADES -> {
                            BackHandler { viewModel.goToMenu() }
                            UpgradesScreen(
                                language = settings.language,
                                scanlinesEnabled = settings.crtScanlines,
                                save = save,
                                onBuy = { viewModel.buyUpgrade(it) },
                                onBack = { viewModel.goToMenu() }
                            )
                        }

                        AppScreen.SETTINGS -> {
                            BackHandler { viewModel.closeSettings() }
                            SettingsScreen(
                                settings = settings,
                                gamepadsConnected = pads,
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onClearSave = { viewModel.clearLocalSave() },
                                onBack = { viewModel.closeSettings() }
                            )
                        }

                        AppScreen.NIGHT_RESULT -> {
                            BackHandler { viewModel.goToMenu() }
                            NightResultScreen(
                                language = settings.language,
                                scanlinesEnabled = settings.crtScanlines,
                                result = result,
                                onNextOrRetry = { viewModel.startNextNight() },
                                onUpgrades = { viewModel.openUpgrades() },
                                onMenu = { viewModel.goToMenu() }
                            )
                        }

                        AppScreen.PLAYING -> Unit
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        viewModel.onHostResume()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onHostPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (viewModel.handleKeyEvent(event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (viewModel.handleMotionEvent(event)) return true
        return super.dispatchGenericMotionEvent(event)
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun PauseDialogOverlay(
    language: com.example.data.AppLanguage,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onMenu: () -> Unit
) {
    val s = GameStrings.of(language)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CrtCharcoal.copy(alpha = 0.96f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.5.dp, LiveCrimson),
            modifier = Modifier.widthIn(min = 290.dp, max = 360.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(s.pauseTitle, style = MaterialTheme.typography.headlineMedium, color = PaperText)
                RetroPrimaryButton(
                    text = s.resume,
                    icon = Icons.Default.PlayArrow,
                    onClick = onResume,
                    testTag = "pause_resume_btn",
                    accentColor = CrtCyan
                )
                RetroSecondaryButton(
                    text = s.restartNight,
                    icon = Icons.Default.Refresh,
                    onClick = onRestart,
                    testTag = "pause_restart_btn"
                )
                RetroSecondaryButton(
                    text = s.settings,
                    icon = Icons.Default.Settings,
                    onClick = onSettings,
                    testTag = "pause_settings_btn"
                )
                RetroSecondaryButton(
                    text = s.mainMenu,
                    icon = Icons.Default.Home,
                    onClick = onMenu,
                    testTag = "pause_menu_btn"
                )
            }
        }
    }
}
