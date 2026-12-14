package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.DesiAudioEngine
import com.example.game.data.ProgressRepository
import com.example.game.model.AppScreen
import com.example.game.model.EconomyConfig
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.GameTask
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.PlayerProgress
import com.example.game.model.RunEndReason
import com.example.game.model.RunSummary
import com.example.game.model.UpgradeStat
import com.example.game.model.VehicleType
import com.example.game.physics.GameSimulation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProgressRepository(application.applicationContext)
    val audioEngine = DesiAudioEngine(application.applicationContext)

    private val _progress = MutableStateFlow(PlayerProgress())
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private val _screen = MutableStateFlow(AppScreen.START)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _simulationVersion = MutableStateFlow(0)
    val simulationVersion: StateFlow<Int> = _simulationVersion.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showTasks = MutableStateFlow(false)
    val showTasks: StateFlow<Boolean> = _showTasks.asStateFlow()

    var currentSimulation: GameSimulation? = null
        private set

    private var summaryCommittedForRun = false

    init {
        viewModelScope.launch {
            repository.progressFlow.collect { loaded ->
                _progress.value = loaded
                audioEngine.soundEnabled = loaded.soundEnabled
                audioEngine.musicEnabled = loaded.musicEnabled
            }
        }
    }

    private fun updateAndSave(transform: (PlayerProgress) -> PlayerProgress) {
        val updated = transform(_progress.value)
        _progress.value = updated
        audioEngine.soundEnabled = updated.soundEnabled
        audioEngine.musicEnabled = updated.musicEnabled
        viewModelScope.launch {
            repository.saveProgress(updated)
        }
    }

    fun toggleSound() {
        val newEnabled = !_progress.value.soundEnabled
        updateAndSave { it.copy(soundEnabled = newEnabled) }
        if (newEnabled) {
            audioEngine.playUiClick()
        }
    }

    private fun isLobbyScreen(screen: AppScreen): Boolean =
        screen == AppScreen.TITLE || screen == AppScreen.GARAGE || screen == AppScreen.MODES

    fun toggleMusic() {
        val newEnabled = !_progress.value.musicEnabled
        updateAndSave { it.copy(musicEnabled = newEnabled) }
        audioEngine.playUiClick()
        if (!newEnabled) {
            audioEngine.stopGameplayMusic(resetToStart = false)
            audioEngine.stopLobbyMusic(resetToStart = false)
        } else if (!_showSettings.value) {
            val sim = currentSimulation
            if (_screen.value == AppScreen.PLAYING && sim != null && !sim.isPaused && sim.endReason == RunEndReason.NONE) {
                audioEngine.startGameplayMusic(restart = false)
            } else if (isLobbyScreen(_screen.value)) {
                audioEngine.startLobbyMusic(restart = false)
            }
        }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        if (_progress.value.graphicsQuality == quality) return
        audioEngine.playUiClick()
        updateAndSave { it.copy(graphicsQuality = quality) }
    }

    fun openSettings() {
        audioEngine.stopGameplayMusic(resetToStart = false)
        audioEngine.stopLobbyMusic(resetToStart = false)
        audioEngine.stopEngineLoop()
        audioEngine.playUiClick()
        if (_screen.value == AppScreen.PLAYING) {
            val sim = currentSimulation
            if (sim != null && sim.endReason == RunEndReason.NONE && !sim.isPaused) {
                sim.isPaused = true
                sim.clearInputs()
                _hudSnapshot.value = sim.snapshotHud()
            }
        }
        _showSettings.value = true
    }

    fun closeSettings() {
        audioEngine.playUiClick()
        _showSettings.value = false
        val sim = currentSimulation
        if (isLobbyScreen(_screen.value)) {
            audioEngine.startLobbyMusic(restart = false)
        } else if (_screen.value == AppScreen.PLAYING && sim != null && !sim.isPaused && sim.endReason == RunEndReason.NONE) {
            audioEngine.startGameplayMusic(restart = false)
        }
    }

    fun openTasks() {
        audioEngine.playUiClick()
        _showTasks.value = true
    }

    fun closeTasks() {
        audioEngine.playUiClick()
        _showTasks.value = false
    }

    fun claimTaskReward(task: GameTask) {
        val p = _progress.value
        if (!p.isTaskClaimable(task)) return
        audioEngine.onCoinPickup(10)
        audioEngine.playWrenchUpgrade()
        updateAndSave { state ->
            state.copy(
                coins = state.coins + task.rewardCoins,
                totalCoinsEarned = state.totalCoinsEarned + task.rewardCoins,
                claimedTaskIds = state.claimedTaskIds + task.id
            )
        }
    }

    fun enterTitleFromStart() {
        audioEngine.playUiClick()
        _screen.value = AppScreen.TITLE
        if (!_showSettings.value) {
            audioEngine.startLobbyMusic(restart = false)
        }
    }

    fun openGarage() {
        audioEngine.stopEngineLoop()
        audioEngine.stopGameplayMusic(resetToStart = true)
        audioEngine.playUiClick()
        _screen.value = AppScreen.GARAGE
        if (!_showSettings.value) {
            audioEngine.startLobbyMusic(restart = false)
        }
    }

    fun openModes() {
        audioEngine.stopEngineLoop()
        audioEngine.stopGameplayMusic(resetToStart = true)
        audioEngine.playUiClick()
        _screen.value = AppScreen.MODES
        if (!_showSettings.value) {
            audioEngine.startLobbyMusic(restart = false)
        }
    }

    fun goHome() {
        audioEngine.stopEngineLoop()
        audioEngine.stopGameplayMusic(resetToStart = true)
        audioEngine.playUiClick()
        currentSimulation = null
        _screen.value = AppScreen.TITLE
        if (!_showSettings.value) {
            audioEngine.startLobbyMusic(restart = false)
        }
    }

    fun startRun() {
        val p = _progress.value
        if (!p.isMapUnlocked(p.selectedMap) || !p.isModeUnlocked(p.selectedMode)) {
            updateAndSave { state ->
                state.copy(
                    selectedMap = if (state.isMapUnlocked(state.selectedMap)) state.selectedMap else GameMap.GAON_SADAK,
                    selectedMode = if (state.isModeUnlocked(state.selectedMode)) state.selectedMode else GameMode.ENDLESS
                )
            }
        }
        audioEngine.stopEngineLoop()
        audioEngine.stopGameplayMusic(resetToStart = true)
        audioEngine.stopLobbyMusic(resetToStart = false)
        audioEngine.playUiClick()
        createNewSimulation()
        _screen.value = AppScreen.LOADING
    }

    fun finishLoadingAndPlay() {
        if (_screen.value == AppScreen.LOADING) {
            if (currentSimulation == null) createNewSimulation()
            audioEngine.stopLobbyMusic(resetToStart = false)
            _screen.value = AppScreen.PLAYING
            if (!_showSettings.value) {
                audioEngine.startGameplayMusic(restart = true)
            }
        }
    }

    fun retryRun() {
        audioEngine.stopEngineLoop()
        audioEngine.stopGameplayMusic(resetToStart = true)
        audioEngine.stopLobbyMusic(resetToStart = false)
        audioEngine.playUiClick()
        createNewSimulation()
        _screen.value = AppScreen.PLAYING
        if (!_showSettings.value) {
            audioEngine.startGameplayMusic(restart = true)
        }
    }

    fun claimDailyLobbyBonus() {
        val today = System.currentTimeMillis() / 86_400_000L
        if (!_progress.value.canClaimDailyBonus(today)) return
        audioEngine.onCoinPickup(8)
        audioEngine.playWrenchUpgrade()
        updateAndSave { p ->
            p.copy(
                coins = p.coins + 250,
                totalCoinsEarned = p.totalCoinsEarned + 250,
                lastDailyBonusDay = today
            )
        }
    }

    private fun createNewSimulation() {
        val prog = _progress.value
        summaryCommittedForRun = false
        val sim = GameSimulation(
            vehicle = prog.selectedVehicle,
            map = prog.selectedMap,
            mode = prog.selectedMode,
            upgrades = prog.upgradesFor(prog.selectedVehicle),
            initialBestMeters = prog.bestDistanceForCurrentSelection(),
            basePlayerCoins = prog.coins,
            audioCallback = audioEngine
        )
        currentSimulation = sim
        _hudSnapshot.value = sim.snapshotHud()
        _simulationVersion.value += 1
    }

    fun updateHudFromSimulation() {
        val sim = currentSimulation ?: return
        val snap = sim.snapshotHud()

        if (sim.endReason != RunEndReason.NONE) {
            audioEngine.stopGameplayMusic(resetToStart = true)
        }

        val summary = snap.runSummary
        if (summary != null && !summaryCommittedForRun) {
            summaryCommittedForRun = true
            val newlyUnlocked = commitRunSummary(summary)
            if (newlyUnlocked != null) {
                _hudSnapshot.value = snap.copy(runSummary = summary.copy(newlyUnlockedMap = newlyUnlocked))
                return
            }
        }
        _hudSnapshot.value = snap
    }

    private fun commitRunSummary(summary: RunSummary): GameMap? {
        var unlockedThisRun: GameMap? = null
        updateAndSave { p ->
            val previouslyUnlockedMaps = p.effectiveUnlockedMaps()
            var bestGaon = p.bestGaonDistance
            var bestPahadi = p.bestPahadiDistance
            var bestHimalayan = p.bestHimalayanDistance
            var bestSingleTank = p.bestSingleTankDistance
            var bestSprint = p.bestSprintTimeSec
            var noFlipDone = p.noFlipCompleted
            var bestNoFlip = p.bestNoFlipDistance

            // Always update map personal best across runs so milestone unlocks feel responsive in any mode
            when (summary.map) {
                GameMap.GAON_SADAK -> bestGaon = maxOf(bestGaon, summary.distanceMeters)
                GameMap.PAHADI_GHAAT -> bestPahadi = maxOf(bestPahadi, summary.distanceMeters)
                GameMap.HIMALAYAN_RIDGE -> bestHimalayan = maxOf(bestHimalayan, summary.distanceMeters)
            }

            when (summary.mode) {
                GameMode.ENDLESS -> Unit
                GameMode.SINGLE_TANK -> {
                    bestSingleTank = maxOf(bestSingleTank, summary.distanceMeters)
                }
                GameMode.SPRINT_500M -> {
                    if (summary.endReason == RunEndReason.CHALLENGE_COMPLETE) {
                        bestSprint = if (bestSprint == null) summary.elapsedSeconds else minOf(bestSprint, summary.elapsedSeconds)
                    }
                }
                GameMode.NO_FLIP_750M -> {
                    bestNoFlip = maxOf(bestNoFlip, summary.distanceMeters)
                    if (summary.endReason == RunEndReason.CHALLENGE_COMPLETE) {
                        noFlipDone = true
                    }
                }
            }

            p.copy(
                coins = p.coins + summary.totalEarned,
                totalCoinsEarned = p.totalCoinsEarned + summary.totalEarned,
                totalFlipsLanded = p.totalFlipsLanded + summary.flipCount,
                unlockedMaps = previouslyUnlockedMaps,
                bestGaonDistance = bestGaon,
                bestPahadiDistance = bestPahadi,
                bestHimalayanDistance = bestHimalayan,
                bestSingleTankDistance = bestSingleTank,
                bestSprintTimeSec = bestSprint,
                noFlipCompleted = noFlipDone,
                bestNoFlipDistance = bestNoFlip
            )
        }
        return unlockedThisRun
    }

    fun setPaused(paused: Boolean) {
        val sim = currentSimulation ?: return
        if (sim.endReason != RunEndReason.NONE) return
        sim.isPaused = paused
        if (paused) {
            sim.clearInputs()
            audioEngine.stopEngineLoop()
            audioEngine.stopGameplayMusic(resetToStart = false)
        } else if (_screen.value == AppScreen.PLAYING && !_showSettings.value) {
            audioEngine.startGameplayMusic(restart = false)
        }
        _hudSnapshot.value = sim.snapshotHud()
    }

    fun selectOrUnlockVehicle(vehicle: VehicleType) {
        val p = _progress.value
        if (vehicle in p.unlockedVehicles) {
            audioEngine.playUiClick()
            updateAndSave { it.copy(selectedVehicle = vehicle) }
        } else if (p.coins >= vehicle.unlockCost) {
            audioEngine.playWrenchUpgrade()
            updateAndSave {
                it.copy(
                    coins = it.coins - vehicle.unlockCost,
                    unlockedVehicles = it.unlockedVehicles + vehicle,
                    selectedVehicle = vehicle
                )
            }
        }
    }

    fun selectOrUnlockMap(map: GameMap) {
        val p = _progress.value
        if (p.isMapUnlocked(map)) {
            audioEngine.playUiClick()
            updateAndSave { it.copy(selectedMap = map, unlockedMaps = it.effectiveUnlockedMaps() + map) }
        } else if (p.coins >= map.unlockCost) {
            audioEngine.playWrenchUpgrade()
            audioEngine.onCoinPickup(8)
            updateAndSave {
                it.copy(
                    coins = it.coins - map.unlockCost,
                    unlockedMaps = it.effectiveUnlockedMaps() + map,
                    selectedMap = map
                )
            }
        }
    }

    fun selectOrUnlockMode(mode: GameMode) {
        val p = _progress.value
        if (p.isModeUnlocked(mode)) {
            audioEngine.playUiClick()
            updateAndSave { it.copy(selectedMode = mode) }
        } else if (p.coins >= mode.unlockCost) {
            audioEngine.playWrenchUpgrade()
            audioEngine.onCoinPickup(6)
            updateAndSave {
                it.copy(
                    coins = it.coins - mode.unlockCost,
                    unlockedModes = it.unlockedModes + mode,
                    selectedMode = mode
                )
            }
        }
    }

    fun purchaseUpgrade(vehicle: VehicleType, stat: UpgradeStat) {
        val p = _progress.value
        if (vehicle !in p.unlockedVehicles) return
        val currentUpgrades = p.upgradesFor(vehicle)
        val currentLevel = currentUpgrades.levelFor(stat)
        val cost = EconomyConfig.costForNextLevel(currentLevel) ?: return
        if (p.coins < cost) return

        audioEngine.playWrenchUpgrade()
        updateAndSave { state ->
            val newUpgrades = state.carUpgrades.upgraded(stat)
            state.copy(
                coins = state.coins - cost,
                carUpgrades = newUpgrades,
                totalUpgradesPurchased = state.totalUpgradesPurchased + 1
            )
        }
    }

    fun previewHorn(vehicle: VehicleType) {
        audioEngine.playHornPreview(vehicle)
    }

    fun onActivityPaused() {
        audioEngine.stopEngineLoop()
        audioEngine.stopGameplayMusic(resetToStart = false)
        audioEngine.stopLobbyMusic(resetToStart = false)
        if (_screen.value == AppScreen.PLAYING) {
            setPaused(true)
        }
    }

    fun onActivityResumed() {
        if (!_showSettings.value && isLobbyScreen(_screen.value)) {
            audioEngine.startLobbyMusic(restart = false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
