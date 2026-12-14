package com.example.game.model

import kotlin.math.roundToInt

enum class AppScreen {
    START,
    TITLE,
    LOADING,
    GARAGE,
    MODES,
    PLAYING
}

enum class GraphicsQuality(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    LOW(
        id = "low",
        label = "Low",
        shortLabel = "LOW",
        description = "Fast performance — crisp terrain & clean vehicle rendering"
    ),
    MEDIUM(
        id = "medium",
        label = "Medium",
        shortLabel = "MED",
        description = "Balanced — dynamic shadows, headlight beam & soil strata"
    ),
    HIGH(
        id = "high",
        label = "High",
        shortLabel = "HIGH",
        description = "Enhanced HD — metallic reflections, sunbeams & lush road details"
    ),
    ULTRA(
        id = "ultra",
        label = "Ultra",
        shortLabel = "ULTRA",
        description = "Max fidelity — volumetric glow, drifting particles & cinema lighting"
    )
}

enum class VehicleType(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val unlockCost: Int,
    val quirkDescription: String,
    val rearWheelRadius: Float,
    val frontWheelRadius: Float,
    val rearAxleX: Float,
    val frontAxleX: Float,
    val axleY: Float,
    val chassisMass: Float,
    val chassisInertia: Float,
    val baseTorque: Float,
    val baseMaxSpeed: Float,
    val baseAirTorque: Float,
    val baseSpringK: Float,
    val baseDamperC: Float,
    val baseMudTraction: Float,
    val baseFuelSeconds: Float
) {
    DESI_CAR(
        id = "desi_car",
        displayName = "Desi Hill Climber Car",
        subtitle = "Custom Rally Hatchback",
        unlockCost = 0,
        quirkDescription = "Lively spring suspension, strong disc brakes & hill-climb AWD grip built for steep Desi hills!",
        rearWheelRadius = 0.52f,
        frontWheelRadius = 0.52f,
        rearAxleX = -1.32f,
        frontAxleX = 1.32f,
        axleY = -0.14f,
        chassisMass = 1.35f,
        chassisInertia = 3.10f,
        baseTorque = 23.5f,
        baseMaxSpeed = 11.4f,
        baseAirTorque = 9.0f,
        baseSpringK = 52f,
        baseDamperC = 9.8f,
        baseMudTraction = 0.52f,
        baseFuelSeconds = 26f
    )
}

enum class GameMap(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val unlockCost: Int,
    val unlockMilestoneText: String,
    val highlights: String
) {
    GAON_SADAK(
        id = "gaon_sadak",
        displayName = "Gaon Bazaar & Steep Hills",
        subtitle = "Village Road",
        unlockCost = 0,
        unlockMilestoneText = "Unlocked from start",
        highlights = "Golden village skyline, fluttering kites, chai tapris, steep hills, mud traps & bamboo bridges"
    ),
    PAHADI_GHAAT(
        id = "pahadi_ghaat",
        displayName = "Pahadi Ghaat & Quarry",
        subtitle = "Mountain Pass",
        unlockCost = 10_000,
        unlockMilestoneText = "Unlock for 10,000 coins",
        highlights = "Misty waterfalls, terraced cliffs, mountain cableway, highway guardrails, boulders & wind zones"
    ),
    HIMALAYAN_RIDGE(
        id = "himalayan_ridge",
        displayName = "Himalayan Mountain Ridge",
        subtitle = "Extreme Terrain",
        unlockCost = 20_000,
        unlockMilestoneText = "Unlock for 20,000 coins",
        highlights = "Alpenglow aurora skies, glacier ice layers, Tibetan prayer flags, sheer cliffs & snowfall"
    )
}

enum class GameMode(
    val id: String,
    val displayName: String,
    val tagline: String,
    val goalDescription: String,
    val rewardCoins: Int,
    val unlockCost: Int
) {
    ENDLESS(
        id = "endless",
        displayName = "Endless Desi Drive",
        tagline = "Core Climb Mode",
        goalDescription = "Conquer steep hills & bazaar roads! Hit checkpoints every 500m for +200 bonus coins.",
        rewardCoins = 200,
        unlockCost = 0
    ),
    SPRINT_500M(
        id = "sprint_500m",
        displayName = "500m Sprint",
        tagline = "Beat The Clock",
        goalDescription = "Reach 500m in under 40 seconds for a 500 coin speed bonus!",
        rewardCoins = 500,
        unlockCost = 1200
    ),
    NO_FLIP_750M(
        id = "no_flip_750m",
        displayName = "No-Flip Challenge",
        tagline = "Steady Driver",
        goalDescription = "Complete 750m without letting your car tilt past 90° for +750 coins!",
        rewardCoins = 750,
        unlockCost = 2500
    ),
    SINGLE_TANK(
        id = "single_tank",
        displayName = "Single Tank Run",
        tagline = "Zero Fuel Pickups",
        goalDescription = "No fuel cans on the road! Stretch one tank across the hills.",
        rewardCoins = 0,
        unlockCost = 4000
    )
}

enum class UpgradeStat(
    val displayName: String,
    val shortLabel: String,
    val shortEffect: String
) {
    ENGINE("Turbo Engine", "ENG", "Higher top speed, torque & steep hill punch"),
    BRAKES("Power Brakes", "BRK", "High-bite stopping power, hill-hold & crisp reverse"),
    SUSPENSION("Coil Suspension", "SUSP", "Smooth landings, low-flip control & chassis balance"),
    TIRES("Grip Tires", "TIRE", "Strong traction on mud pits, rocks & snow"),
    FUEL_TANK("Jumbo Fuel Tank", "FUEL", "+8% longer tank endurance per level")
}

enum class GameTask(
    val id: String,
    val title: String,
    val description: String,
    val targetValue: Int,
    val unitSuffix: String,
    val rewardCoins: Int
) {
    VILLAGE_WARMUP(
        id = "village_warmup",
        title = "Village Warm-Up",
        description = "Reach 400m on Village Road",
        targetValue = 400,
        unitSuffix = "m",
        rewardCoins = 500
    ),
    UNLOCK_PAHADI(
        id = "unlock_pahadi",
        title = "Pahadi Explorer",
        description = "Unlock Pahadi Ghaat for 10,000 coins",
        targetValue = 10_000,
        unitSuffix = "",
        rewardCoins = 2000
    ),
    CONQUER_PAHADI(
        id = "conquer_pahadi",
        title = "Himalayan Gatekeeper",
        description = "Unlock Himalayan Ridge for 20,000 coins",
        targetValue = 20_000,
        unitSuffix = "",
        rewardCoins = 4000
    ),
    HIMALAYAN_HERO(
        id = "himalayan_hero",
        title = "Himalayan Hero",
        description = "Climb 1,000m across Himalayan Mountain Ridge",
        targetValue = 1000,
        unitSuffix = "m",
        rewardCoins = 3500
    ),
    STUNT_ROOKIE(
        id = "stunt_rookie",
        title = "First Perfect Flip",
        description = "Land 1 Perfect Flip in mid-air",
        targetValue = 1,
        unitSuffix = "",
        rewardCoins = 450
    ),
    FLIP_MASTER(
        id = "flip_master",
        title = "Stunt Master",
        description = "Land 5 total Perfect Flips across runs",
        targetValue = 5,
        unitSuffix = "",
        rewardCoins = 1400
    ),
    GARAGE_REGULAR(
        id = "garage_regular",
        title = "Garage Regular",
        description = "Install 3 vehicle upgrades in the Garage",
        targetValue = 3,
        unitSuffix = "",
        rewardCoins = 600
    ),
    PRO_TUNER(
        id = "pro_tuner",
        title = "Pro Mechanic",
        description = "Tune your car up to 40% Car Power",
        targetValue = 40,
        unitSuffix = "%",
        rewardCoins = 1500
    ),
    UNLOCK_NEW_MODE(
        id = "unlock_new_mode",
        title = "Challenge Seeker",
        description = "Unlock any extra Game Mode",
        targetValue = 2,
        unitSuffix = " modes",
        rewardCoins = 800
    ),
    CAREER_DISTANCE(
        id = "career_distance",
        title = "Highway King",
        description = "Reach 3,500m combined best distance across maps",
        targetValue = 3500,
        unitSuffix = "m",
        rewardCoins = 3000
    ),
    GOLD_COLLECTOR(
        id = "gold_collector",
        title = "Gold Collector",
        description = "Earn 15,000 total career coins",
        targetValue = 15_000,
        unitSuffix = "",
        rewardCoins = 2500
    ),
    MODE_CHAMPION(
        id = "mode_champion",
        title = "Mode Champion",
        description = "Complete 500m Sprint or No-Flip 750m Challenge",
        targetValue = 1,
        unitSuffix = "",
        rewardCoins = 2000
    )
}

object EconomyConfig {
    const val MAX_UPGRADE_LEVEL = 10

    // High-value upgrade economy for meaningful low-to-high car progression
    private val UPGRADE_COSTS = intArrayOf(
        500,    // L1 -> L2
        1200,   // L2 -> L3
        2400,   // L3 -> L4
        4200,   // L4 -> L5
        6800,   // L5 -> L6
        10500,  // L6 -> L7
        15000,  // L7 -> L8
        21000,  // L8 -> L9
        29000   // L9 -> L10
    )

    fun costForNextLevel(currentLevel: Int): Int? {
        if (currentLevel >= MAX_UPGRADE_LEVEL) return null
        val index = (currentLevel - 1).coerceIn(0, UPGRADE_COSTS.lastIndex)
        return UPGRADE_COSTS[index]
    }

    fun statMetricText(stat: UpgradeStat, level: Int): String {
        val lv = level.coerceIn(1, MAX_UPGRADE_LEVEL)
        return when (stat) {
            UpgradeStat.ENGINE -> {
                val kmh = (VehicleType.DESI_CAR.baseMaxSpeed * (1f + 0.17f * (lv - 1)) * 3.6f).roundToInt()
                "$kmh km/h Top"
            }
            UpgradeStat.BRAKES -> {
                val pct = 100 + (lv - 1) * 16
                "$pct% Bite"
            }
            UpgradeStat.SUSPENSION -> {
                val pct = 100 + (lv - 1) * 14
                "$pct% Damp"
            }
            UpgradeStat.TIRES -> {
                val pct = ((VehicleType.DESI_CAR.baseMudTraction + 0.059f * (lv - 1)).coerceAtMost(0.97f) * 100f).roundToInt()
                "$pct% Grip"
            }
            UpgradeStat.FUEL_TANK -> {
                val sec = (VehicleType.DESI_CAR.baseFuelSeconds * (1f + 0.115f * (lv - 1))).roundToInt()
                "${sec}s Tank"
            }
        }
    }

    fun nextLevelGainText(stat: UpgradeStat, level: Int): String? {
        if (level >= MAX_UPGRADE_LEVEL) return null
        return when (stat) {
            UpgradeStat.ENGINE -> "+21% Power"
            UpgradeStat.BRAKES -> "+16% Brake"
            UpgradeStat.SUSPENSION -> "+14% Stability"
            UpgradeStat.TIRES -> "+12% Traction"
            UpgradeStat.FUEL_TANK -> "+3s Fuel"
        }
    }
}

data class VehicleUpgrades(
    val engine: Int = 1,
    val brakes: Int = 1,
    val suspension: Int = 1,
    val tires: Int = 1,
    val fuelTank: Int = 1
) {
    fun levelFor(stat: UpgradeStat): Int = when (stat) {
        UpgradeStat.ENGINE -> engine
        UpgradeStat.BRAKES -> brakes
        UpgradeStat.SUSPENSION -> suspension
        UpgradeStat.TIRES -> tires
        UpgradeStat.FUEL_TANK -> fuelTank
    }

    fun upgraded(stat: UpgradeStat): VehicleUpgrades = when (stat) {
        UpgradeStat.ENGINE -> copy(engine = (engine + 1).coerceAtMost(EconomyConfig.MAX_UPGRADE_LEVEL))
        UpgradeStat.BRAKES -> copy(brakes = (brakes + 1).coerceAtMost(EconomyConfig.MAX_UPGRADE_LEVEL))
        UpgradeStat.SUSPENSION -> copy(suspension = (suspension + 1).coerceAtMost(EconomyConfig.MAX_UPGRADE_LEVEL))
        UpgradeStat.TIRES -> copy(tires = (tires + 1).coerceAtMost(EconomyConfig.MAX_UPGRADE_LEVEL))
        UpgradeStat.FUEL_TANK -> copy(fuelTank = (fuelTank + 1).coerceAtMost(EconomyConfig.MAX_UPGRADE_LEVEL))
    }

    fun canAffordAnyUpgrade(coins: Int): Boolean {
        return UpgradeStat.entries.any { stat ->
            val cost = EconomyConfig.costForNextLevel(levelFor(stat))
            cost != null && coins >= cost
        }
    }
}

data class PlayerProgress(
    val coins: Int = 0,
    val selectedVehicle: VehicleType = VehicleType.DESI_CAR,
    val unlockedVehicles: Set<VehicleType> = setOf(VehicleType.DESI_CAR),
    val selectedMap: GameMap = GameMap.GAON_SADAK,
    val unlockedMaps: Set<GameMap> = setOf(GameMap.GAON_SADAK),
    val selectedMode: GameMode = GameMode.ENDLESS,
    val unlockedModes: Set<GameMode> = setOf(GameMode.ENDLESS),
    val carUpgrades: VehicleUpgrades = VehicleUpgrades(),
    val bestGaonDistance: Int = 0,
    val bestPahadiDistance: Int = 0,
    val bestHimalayanDistance: Int = 0,
    val bestSingleTankDistance: Int = 0,
    val bestSprintTimeSec: Float? = null,
    val noFlipCompleted: Boolean = false,
    val bestNoFlipDistance: Int = 0,
    val totalFlipsLanded: Int = 0,
    val totalUpgradesPurchased: Int = 0,
    val totalCoinsEarned: Int = 0,
    val claimedTaskIds: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val lastDailyBonusDay: Long = 0L
) {
    fun upgradesFor(vehicle: VehicleType = selectedVehicle): VehicleUpgrades = carUpgrades

    fun bestDistanceForMap(map: GameMap): Int = when (map) {
        GameMap.GAON_SADAK -> bestGaonDistance
        GameMap.PAHADI_GHAAT -> bestPahadiDistance
        GameMap.HIMALAYAN_RIDGE -> bestHimalayanDistance
    }

    fun mapMilestoneProgress(map: GameMap): Int {
        if (isMapUnlocked(map)) return map.unlockCost
        return coins.coerceAtMost(map.unlockCost)
    }

    fun isMapUnlocked(map: GameMap): Boolean {
        return map == GameMap.GAON_SADAK || map in unlockedMaps
    }

    fun canAffordMap(map: GameMap): Boolean {
        return !isMapUnlocked(map) && coins >= map.unlockCost
    }

    fun isModeUnlocked(mode: GameMode): Boolean {
        return mode == GameMode.ENDLESS || mode in unlockedModes
    }

    fun effectiveUnlockedMaps(): Set<GameMap> = GameMap.entries.filter { isMapUnlocked(it) }.toSet()

    fun totalBestMeters(): Int = bestGaonDistance + bestPahadiDistance + bestHimalayanDistance

    fun driverRankTitle(): String {
        val total = totalBestMeters()
        return when {
            total >= 6000 -> "Himalayan Legend"
            total >= 3500 -> "Hill Champion"
            total >= 1800 -> "Ghaat Climber"
            total >= 600 -> "Bazaar Racer"
            else -> "Rookie Driver"
        }
    }

    fun carPowerPercent(): Int {
        val totalLevels = carUpgrades.engine +
            carUpgrades.brakes +
            carUpgrades.suspension +
            carUpgrades.tires +
            carUpgrades.fuelTank
        val maxLevels = EconomyConfig.MAX_UPGRADE_LEVEL * 5
        return ((totalLevels.toFloat() / maxLevels.toFloat()) * 100f).toInt().coerceIn(5, 100)
    }

    fun canClaimDailyBonus(todayEpochDay: Long): Boolean = lastDailyBonusDay < todayEpochDay

    fun taskCurrentValue(task: GameTask): Int = when (task) {
        GameTask.VILLAGE_WARMUP -> bestGaonDistance
        GameTask.UNLOCK_PAHADI -> if (isMapUnlocked(GameMap.PAHADI_GHAAT)) GameMap.PAHADI_GHAAT.unlockCost else coins.coerceAtMost(GameMap.PAHADI_GHAAT.unlockCost - 1)
        GameTask.CONQUER_PAHADI -> if (isMapUnlocked(GameMap.HIMALAYAN_RIDGE)) GameMap.HIMALAYAN_RIDGE.unlockCost else coins.coerceAtMost(GameMap.HIMALAYAN_RIDGE.unlockCost - 1)
        GameTask.HIMALAYAN_HERO -> bestHimalayanDistance
        GameTask.STUNT_ROOKIE -> totalFlipsLanded
        GameTask.FLIP_MASTER -> totalFlipsLanded
        GameTask.GARAGE_REGULAR -> totalUpgradesPurchased
        GameTask.PRO_TUNER -> carPowerPercent()
        GameTask.UNLOCK_NEW_MODE -> unlockedModes.size
        GameTask.CAREER_DISTANCE -> totalBestMeters()
        GameTask.GOLD_COLLECTOR -> maxOf(totalCoinsEarned, coins)
        GameTask.MODE_CHAMPION -> if (bestSprintTimeSec != null || noFlipCompleted) 1 else 0
    }

    fun isTaskCompleted(task: GameTask): Boolean = taskCurrentValue(task) >= task.targetValue

    fun isTaskClaimed(task: GameTask): Boolean = task.id in claimedTaskIds

    fun isTaskClaimable(task: GameTask): Boolean = isTaskCompleted(task) && !isTaskClaimed(task)

    fun unclaimedTaskCount(): Int = GameTask.entries.count { isTaskClaimable(it) }

    fun bestDistanceForCurrentSelection(): Int = when (selectedMode) {
        GameMode.ENDLESS -> bestDistanceForMap(selectedMap)
        GameMode.SPRINT_500M -> 500
        GameMode.NO_FLIP_750M -> bestNoFlipDistance
        GameMode.SINGLE_TANK -> bestSingleTankDistance
    }
}

enum class RunEndReason {
    NONE,
    CRASHED,
    OUT_OF_FUEL,
    TILT_FAILED,
    TIME_UP,
    CHALLENGE_COMPLETE
}

data class RunSummary(
    val distanceMeters: Int,
    val isNewBest: Boolean,
    val coinsCollected: Int,
    val flipCount: Int,
    val flipBonus: Int,
    val airtimeBonus: Int,
    val milestoneBonus: Int,
    val challengeBonus: Int,
    val totalEarned: Int,
    val endReason: RunEndReason,
    val elapsedSeconds: Float,
    val mode: GameMode,
    val map: GameMap,
    val newlyUnlockedMap: GameMap? = null
)

data class HudSnapshot(
    val distanceMeters: Int = 0,
    val bestMeters: Int = 0,
    val fuelFraction: Float = 1f,
    val isLowFuel: Boolean = false,
    val outOfFuelCountdown: Float = 0f,
    val runCoins: Int = 0,
    val totalDisplayCoins: Int = 0,
    val boostFraction: Float = 0f,
    val isNitroActive: Boolean = false,
    val speedKmh: Int = 0,
    val tiltDegrees: Float = 0f,
    val elapsedSeconds: Float = 0f,
    val sprintRemainingSeconds: Float = 40f,
    val milestoneBannerText: String? = null,
    val voiceLineText: String? = null,
    val isCrashed: Boolean = false,
    val isPaused: Boolean = false,
    val runSummary: RunSummary? = null
)
