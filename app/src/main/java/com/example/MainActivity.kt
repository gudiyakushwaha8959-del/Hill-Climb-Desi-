package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.AppScreen
import com.example.game.ui.GameViewModel
import com.example.game.ui.GameplayScreen
import com.example.game.ui.GarageScreen
import com.example.game.ui.LoadingScreen
import com.example.game.ui.ModesScreen
import com.example.game.ui.SettingsDialog
import com.example.game.ui.StartScreen
import com.example.game.ui.TasksDialog
import com.example.game.ui.TitleScreen
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.DesiClimbTheme

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent {
            DesiClimbTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DeepDusk
                ) {
                    DesiClimbApp(viewModel = gameViewModel)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModel.onActivityPaused()
    }

    override fun onResume() {
        super.onResume()
        gameViewModel.onActivityResumed()
    }
}

@Composable
fun DesiClimbApp(viewModel: GameViewModel) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val hud by viewModel.hudSnapshot.collectAsStateWithLifecycle()
    val simVersion by viewModel.simulationVersion.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val showTasks by viewModel.showTasks.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        when (screen) {
            AppScreen.START -> {
                StartScreen(
                    soundEnabled = progress.soundEnabled,
                    onStartClick = viewModel::enterTitleFromStart,
                    onToggleSound = viewModel::toggleSound
                )
            }

            AppScreen.TITLE -> {
                TitleScreen(
                    progress = progress,
                    onPlayClick = viewModel::startRun,
                    onGarageClick = viewModel::openGarage,
                    onModesClick = viewModel::openModes,
                    onOpenTasks = viewModel::openTasks,
                    onSelectMap = viewModel::selectOrUnlockMap,
                    onSelectMode = viewModel::selectOrUnlockMode,
                    onPreviewHorn = { viewModel.previewHorn(progress.selectedVehicle) },
                    onClaimDailyBonus = viewModel::claimDailyLobbyBonus,
                    onOpenSettings = viewModel::openSettings,
                    onToggleMusic = viewModel::toggleMusic,
                    onToggleSound = viewModel::toggleSound
                )
            }

            AppScreen.LOADING -> {
                LoadingScreen(
                    selectedMap = progress.selectedMap,
                    selectedMode = progress.selectedMode,
                    onLoadingFinished = viewModel::finishLoadingAndPlay
                )
            }

            AppScreen.GARAGE -> {
                GarageScreen(
                    progress = progress,
                    onBack = viewModel::goHome,
                    onSelectOrUnlockVehicle = viewModel::selectOrUnlockVehicle,
                    onPurchaseUpgrade = viewModel::purchaseUpgrade,
                    onSelectOrUnlockMap = viewModel::selectOrUnlockMap,
                    onPreviewHorn = viewModel::previewHorn,
                    onDriveNow = viewModel::startRun
                )
            }

            AppScreen.MODES -> {
                ModesScreen(
                    progress = progress,
                    onBack = viewModel::goHome,
                    onSelectMode = viewModel::selectOrUnlockMode,
                    onSelectMap = viewModel::selectOrUnlockMap,
                    onPlaySelectedMode = viewModel::startRun
                )
            }

            AppScreen.PLAYING -> {
                val sim = viewModel.currentSimulation
                if (sim != null) {
                    GameplayScreen(
                        simulation = sim,
                        simulationVersion = simVersion,
                        hud = hud,
                        progress = progress,
                        onFrameTickHud = viewModel::updateHudFromSimulation,
                        onPauseToggle = viewModel::setPaused,
                        onOpenSettings = viewModel::openSettings,
                        onRetry = viewModel::retryRun,
                        onOpenGarage = viewModel::openGarage,
                        onGoHome = viewModel::goHome,
                        onToggleMusic = viewModel::toggleMusic,
                        onToggleSound = viewModel::toggleSound
                    )
                }
            }
        }

        if (showTasks) {
            TasksDialog(
                progress = progress,
                onClaimReward = viewModel::claimTaskReward,
                onDismiss = viewModel::closeTasks
            )
        }

        if (showSettings) {
            SettingsDialog(
                musicEnabled = progress.musicEnabled,
                soundEnabled = progress.soundEnabled,
                graphicsQuality = progress.graphicsQuality,
                onToggleMusic = viewModel::toggleMusic,
                onToggleSound = viewModel::toggleSound,
                onSelectGraphicsQuality = viewModel::setGraphicsQuality,
                onDismiss = viewModel::closeSettings
            )
        }
    }
}
