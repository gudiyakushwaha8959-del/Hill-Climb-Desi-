package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerProgress
import com.example.game.model.VehicleType
import com.example.game.model.VehicleUpgrades
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.desiClimbDataStore by preferencesDataStore(name = "desi_climb_progress")

class ProgressRepository(private val context: Context) {

    private object Keys {
        val COINS = intPreferencesKey("coins")
        val SELECTED_MAP = stringPreferencesKey("selected_map")
        val UNLOCKED_MAPS = stringSetPreferencesKey("unlocked_maps_v2")
        val SELECTED_MODE = stringPreferencesKey("selected_mode")
        val UNLOCKED_MODES = stringSetPreferencesKey("unlocked_modes")

        val CAR_ENGINE = intPreferencesKey("car_engine")
        val CAR_BRAKES = intPreferencesKey("car_brakes")
        val CAR_SUSP = intPreferencesKey("car_susp")
        val CAR_TIRES = intPreferencesKey("car_tires")
        val CAR_FUEL = intPreferencesKey("car_fuel")

        val BEST_GAON = intPreferencesKey("best_gaon")
        val BEST_PAHADI = intPreferencesKey("best_pahadi")
        val BEST_HIMALAYAN = intPreferencesKey("best_himalayan")
        val BEST_SINGLE_TANK = intPreferencesKey("best_single_tank")
        val BEST_SPRINT_TIME = floatPreferencesKey("best_sprint_time")
        val NO_FLIP_COMPLETED = booleanPreferencesKey("no_flip_completed")
        val BEST_NO_FLIP = intPreferencesKey("best_no_flip")

        val TOTAL_FLIPS = intPreferencesKey("total_flips_landed")
        val TOTAL_UPGRADES = intPreferencesKey("total_upgrades_purchased")
        val TOTAL_COINS_EARNED = intPreferencesKey("total_coins_earned")
        val CLAIMED_TASKS = stringSetPreferencesKey("claimed_task_ids")

        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val LAST_DAILY_BONUS_DAY = longPreferencesKey("last_daily_bonus_day")
    }

    val progressFlow: Flow<PlayerProgress> = context.desiClimbDataStore.data.map { prefs ->
        val bestGaon = prefs[Keys.BEST_GAON] ?: 0
        val bestPahadi = prefs[Keys.BEST_PAHADI] ?: 0
        val bestHimalayan = prefs[Keys.BEST_HIMALAYAN] ?: 0

        val storedMapIds = prefs[Keys.UNLOCKED_MAPS] ?: setOf(GameMap.GAON_SADAK.id)
        val unlockedMaps = buildSet {
            add(GameMap.GAON_SADAK)
            storedMapIds.forEach { id ->
                GameMap.entries.find { it.id == id }?.let(::add)
            }
        }

        val rawSelectedMap = GameMap.entries.find { it.id == prefs[Keys.SELECTED_MAP] }
            ?: GameMap.GAON_SADAK
        val selectedMap = if (rawSelectedMap in unlockedMaps) rawSelectedMap else GameMap.GAON_SADAK

        val storedModeIds = prefs[Keys.UNLOCKED_MODES] ?: setOf(GameMode.ENDLESS.id)
        val unlockedModes = buildSet {
            add(GameMode.ENDLESS)
            storedModeIds.forEach { id ->
                GameMode.entries.find { it.id == id }?.let(::add)
            }
        }

        val rawSelectedMode = GameMode.entries.find { it.id == prefs[Keys.SELECTED_MODE] }
            ?: GameMode.ENDLESS
        val selectedMode = if (rawSelectedMode in unlockedModes) rawSelectedMode else GameMode.ENDLESS

        val sprintTime = prefs[Keys.BEST_SPRINT_TIME]?.takeIf { it > 0f }
        val coins = prefs[Keys.COINS] ?: 0

        PlayerProgress(
            coins = coins,
            selectedVehicle = VehicleType.DESI_CAR,
            unlockedVehicles = setOf(VehicleType.DESI_CAR),
            selectedMap = selectedMap,
            unlockedMaps = unlockedMaps,
            selectedMode = selectedMode,
            unlockedModes = unlockedModes,
            carUpgrades = VehicleUpgrades(
                engine = prefs[Keys.CAR_ENGINE] ?: 1,
                brakes = prefs[Keys.CAR_BRAKES] ?: 1,
                suspension = prefs[Keys.CAR_SUSP] ?: 1,
                tires = prefs[Keys.CAR_TIRES] ?: 1,
                fuelTank = prefs[Keys.CAR_FUEL] ?: 1
            ),
            bestGaonDistance = bestGaon,
            bestPahadiDistance = bestPahadi,
            bestHimalayanDistance = bestHimalayan,
            bestSingleTankDistance = prefs[Keys.BEST_SINGLE_TANK] ?: 0,
            bestSprintTimeSec = sprintTime,
            noFlipCompleted = prefs[Keys.NO_FLIP_COMPLETED] ?: false,
            bestNoFlipDistance = prefs[Keys.BEST_NO_FLIP] ?: 0,
            totalFlipsLanded = prefs[Keys.TOTAL_FLIPS] ?: 0,
            totalUpgradesPurchased = prefs[Keys.TOTAL_UPGRADES] ?: 0,
            totalCoinsEarned = maxOf(prefs[Keys.TOTAL_COINS_EARNED] ?: 0, coins),
            claimedTaskIds = prefs[Keys.CLAIMED_TASKS] ?: emptySet(),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            graphicsQuality = GraphicsQuality.entries.find { it.id == prefs[Keys.GRAPHICS_QUALITY] }
                ?: GraphicsQuality.HIGH,
            lastDailyBonusDay = prefs[Keys.LAST_DAILY_BONUS_DAY] ?: 0L
        )
    }

    suspend fun saveProgress(progress: PlayerProgress) {
        context.desiClimbDataStore.edit { prefs ->
            prefs[Keys.COINS] = progress.coins
            prefs[Keys.SELECTED_MAP] = progress.selectedMap.id
            prefs[Keys.UNLOCKED_MAPS] = progress.effectiveUnlockedMaps().map { it.id }.toSet()
            prefs[Keys.SELECTED_MODE] = progress.selectedMode.id
            prefs[Keys.UNLOCKED_MODES] = progress.unlockedModes.map { it.id }.toSet()

            prefs[Keys.CAR_ENGINE] = progress.carUpgrades.engine
            prefs[Keys.CAR_BRAKES] = progress.carUpgrades.brakes
            prefs[Keys.CAR_SUSP] = progress.carUpgrades.suspension
            prefs[Keys.CAR_TIRES] = progress.carUpgrades.tires
            prefs[Keys.CAR_FUEL] = progress.carUpgrades.fuelTank

            prefs[Keys.BEST_GAON] = progress.bestGaonDistance
            prefs[Keys.BEST_PAHADI] = progress.bestPahadiDistance
            prefs[Keys.BEST_HIMALAYAN] = progress.bestHimalayanDistance
            prefs[Keys.BEST_SINGLE_TANK] = progress.bestSingleTankDistance
            prefs[Keys.BEST_SPRINT_TIME] = progress.bestSprintTimeSec ?: 0f
            prefs[Keys.NO_FLIP_COMPLETED] = progress.noFlipCompleted
            prefs[Keys.BEST_NO_FLIP] = progress.bestNoFlipDistance

            prefs[Keys.TOTAL_FLIPS] = progress.totalFlipsLanded
            prefs[Keys.TOTAL_UPGRADES] = progress.totalUpgradesPurchased
            prefs[Keys.TOTAL_COINS_EARNED] = progress.totalCoinsEarned
            prefs[Keys.CLAIMED_TASKS] = progress.claimedTaskIds

            prefs[Keys.SOUND_ENABLED] = progress.soundEnabled
            prefs[Keys.MUSIC_ENABLED] = progress.musicEnabled
            prefs[Keys.GRAPHICS_QUALITY] = progress.graphicsQuality.id
            prefs[Keys.LAST_DAILY_BONUS_DAY] = progress.lastDailyBonusDay
        }
    }
}
