package com.example

import com.example.game.model.EconomyConfig
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerProgress
import com.example.game.model.RunEndReason
import com.example.game.model.UpgradeStat
import com.example.game.model.VehicleType
import com.example.game.model.VehicleUpgrades
import com.example.game.physics.GameAudioCallback
import com.example.game.physics.GameSimulation
import com.example.game.physics.SurfaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class GameFunctionalityTest {

    private class RecordingAudioCallback : GameAudioCallback {
        var coinPickups = 0
        var flipOrMilestones = 0
        var gameOverCalls = 0
        var lastGameOverCrashed: Boolean? = null
        val voiceLines = mutableListOf<String>()

        override fun onEngineState(
            vehicle: VehicleType,
            rpmNorm: Float,
            throttle: Boolean,
            nitro: Boolean,
            pausedOrEnded: Boolean
        ) = Unit

        override fun onCoinPickup(streak: Int) {
            coinPickups++
        }

        override fun onFuelPickup(nearMiss: Boolean) = Unit
        override fun onLowFuelBeep() = Unit

        override fun onFlipOrMilestone() {
            flipOrMilestones++
        }

        override fun onHornPressed(vehicle: VehicleType, triggeredNitro: Boolean) = Unit
        override fun onSurfaceFoley(surface: SurfaceType, speed: Float) = Unit
        override fun onHardLanding() = Unit
        override fun onCrash() {
            onGameOver(crashed = true)
        }

        override fun onGameOver(crashed: Boolean) {
            gameOverCalls++
            lastGameOverCrashed = crashed
        }

        override fun onVoiceLine(line: String) {
            voiceLines.add(line)
        }
    }

    @Test
    fun `car drives forward cleanly across all three tracks with finite physics`() {
        for (map in GameMap.entries) {
            val audio = RecordingAudioCallback()
            val sim = GameSimulation(
                vehicle = VehicleType.DESI_CAR,
                map = map,
                mode = GameMode.ENDLESS,
                upgrades = VehicleUpgrades(engine = 3, suspension = 3, tires = 3, fuelTank = 3),
                initialBestMeters = 0,
                basePlayerCoins = 100,
                audioCallback = audio
            )

            sim.gasPressed = true
            repeat(180) { // 3 seconds at 60 FPS
                sim.stepFrame(1f / 60f, 1080f, 1920f)
            }

            assertFalse("chassisX NaN on $map", sim.chassisX.isNaN())
            assertFalse("chassisY NaN on $map", sim.chassisY.isNaN())
            assertFalse("chassisAngle NaN on $map", sim.chassisAngle.isNaN())
            assertTrue("Car should advance on $map (maxDistance=${sim.maxDistanceMeters}m)", sim.maxDistanceMeters >= 15)
            assertTrue("Roadside shops/props generated on $map", sim.terrain.roadsideProps.isNotEmpty())
            assertTrue("Road coins generated on $map", sim.terrain.coins.isNotEmpty())
            assertTrue("Every road coin pickup must count as 1 coin on $map", sim.terrain.coins.all { it.value == 1 })
        }
    }

    @Test
    fun `stock car climbs early village hills smoothly without flipping over under full gas`() {
        for ((map, frames, minDist) in listOf(
            Triple(GameMap.GAON_SADAK, 600, 45), // 10 seconds continuous full gas on Village Road (stock Lv1)
            Triple(GameMap.PAHADI_GHAAT, 360, 22) // 6 seconds continuous full gas on Mountain Pass (stock Lv1)
        )) {
            val audio = RecordingAudioCallback()
            val sim = GameSimulation(
                vehicle = VehicleType.DESI_CAR,
                map = map,
                mode = GameMode.ENDLESS,
                upgrades = VehicleUpgrades(), // Level 1 stock car
                initialBestMeters = 0,
                basePlayerCoins = 0,
                audioCallback = audio
            )

            sim.gasPressed = true
            repeat(frames) {
                sim.stepFrame(1f / 60f, 1080f, 1920f)
            }

            assertEquals("Stock car should not flip over on $map", RunEndReason.NONE, sim.endReason)
            assertTrue(
                "Stock car should climb hills smoothly on $map (got ${sim.maxDistanceMeters}m)",
                sim.maxDistanceMeters >= minDist
            )
        }
    }

    @Test
    fun `perfect flip awards immediate in-game coins and flying coin burst on clean landing`() {
        val audio = RecordingAudioCallback()
        val sim = GameSimulation(
            vehicle = VehicleType.DESI_CAR,
            map = GameMap.GAON_SADAK,
            mode = GameMode.ENDLESS,
            upgrades = VehicleUpgrades(),
            initialBestMeters = 0,
            basePlayerCoins = 200,
            audioCallback = audio
        )

        // Launch car high off a big ramp jump while holding GAS to intentionally pull a backflip
        val groundY = sim.terrain.getSurfaceHeightOnly(sim.chassisX)
        sim.chassisY = groundY + 12.0f
        sim.chassisVy = 6.5f
        sim.chassisVx = 4.0f
        sim.chassisAngle = 0f
        sim.chassisOmega = 4.5f
        sim.gasPressed = true

        // Step while airborne until one full backflip accumulates, then level out cleanly for landing
        var leveled = false
        for (frame in 0 until 320) {
            if (!leveled && sim.chassisVy < -1.0f && sim.flipTrailAlpha > 0f) {
                // Release gas and stabilize upright onto wheels for a clean perfect landing
                sim.gasPressed = false
                sim.chassisAngle = 0f
                sim.chassisOmega = 0f
                leveled = true
            }
            sim.stepFrame(1f / 60f, 1080f, 1920f)
            if (sim.flipCount > 0) break
        }

        assertEquals("Should count 1 perfect flip on clean landing", 1, sim.flipCount)
        assertEquals("Should award +500 coins for single perfect flip", 500, sim.flipBonusTotal)
        assertTrue("HUD display coins must immediately include flip reward", sim.snapshotHud().totalDisplayCoins >= 700)
        assertTrue("Should trigger flip fanfare audio", audio.flipOrMilestones >= 1)
        assertTrue("Should spawn flying coins toward HUD", sim.flyingCoins.any { it.active })
    }

    @Test
    fun `crashing upside down during a flip awards zero flip coins`() {
        val audio = RecordingAudioCallback()
        val sim = GameSimulation(
            vehicle = VehicleType.DESI_CAR,
            map = GameMap.GAON_SADAK,
            mode = GameMode.ENDLESS,
            upgrades = VehicleUpgrades(),
            initialBestMeters = 0,
            basePlayerCoins = 200,
            audioCallback = audio
        )

        val groundY = sim.terrain.getSurfaceHeightOnly(sim.chassisX)
        sim.chassisY = groundY + 11.0f
        sim.chassisVy = 6.0f
        sim.chassisOmega = 4.5f
        sim.gasPressed = true

        for (frame in 0 until 320) {
            if (sim.flipTrailAlpha > 0f && sim.chassisVy < -1.0f) {
                // Force upside-down crash landing
                sim.gasPressed = false
                sim.chassisAngle = PI.toFloat()
                sim.chassisOmega = 0f
            }
            sim.stepFrame(1f / 60f, 1080f, 1920f)
            if (sim.endReason != RunEndReason.NONE) break
        }

        assertEquals(RunEndReason.CRASHED, sim.endReason)
        assertEquals("Crashed flip must not count", 0, sim.flipCount)
        assertEquals("Crashed flip must award zero bonus coins", 0, sim.flipBonusTotal)
    }

    @Test
    fun `crashing stops run and triggers game-over SFX without AI voice line`() {
        val audio = RecordingAudioCallback()
        val sim = GameSimulation(
            vehicle = VehicleType.DESI_CAR,
            map = GameMap.GAON_SADAK,
            mode = GameMode.ENDLESS,
            upgrades = VehicleUpgrades(),
            initialBestMeters = 0,
            basePlayerCoins = 50,
            audioCallback = audio
        )

        // Flip upside down right into the terrain to trigger head crash
        val groundY = sim.terrain.getSurfaceHeightOnly(sim.chassisX)
        sim.chassisAngle = PI.toFloat()
        sim.chassisY = groundY + 0.55f
        sim.chassisVy = -4.0f

        repeat(90) {
            sim.stepFrame(1f / 60f, 1080f, 1920f)
        }

        assertEquals(RunEndReason.CRASHED, sim.endReason)
        assertEquals(1, audio.gameOverCalls)
        assertEquals(true, audio.lastGameOverCrashed)
        assertTrue("No AI voice line should play on crash", audio.voiceLines.isEmpty())
        assertTrue("Summary card should appear after post-crash delay", sim.showSummaryCard)
        assertNotNull("RunSummary should be finalized", sim.runSummary)
    }

    @Test
    fun `out of fuel and sprint timeout trigger game-over SFX without AI voice`() {
        val fuelAudio = RecordingAudioCallback()
        val fuelSim = GameSimulation(
            vehicle = VehicleType.DESI_CAR,
            map = GameMap.GAON_SADAK,
            mode = GameMode.SINGLE_TANK,
            upgrades = VehicleUpgrades(),
            initialBestMeters = 0,
            basePlayerCoins = 0,
            audioCallback = fuelAudio
        )
        fuelSim.fuelRemaining = 0.01f
        repeat(240) { // ~4s covers 3s out-of-fuel countdown
            fuelSim.stepFrame(1f / 60f, 1080f, 1920f)
        }
        assertEquals(RunEndReason.OUT_OF_FUEL, fuelSim.endReason)
        assertEquals(1, fuelAudio.gameOverCalls)
        assertEquals(false, fuelAudio.lastGameOverCrashed)

        val sprintAudio = RecordingAudioCallback()
        val sprintSim = GameSimulation(
            vehicle = VehicleType.DESI_CAR,
            map = GameMap.GAON_SADAK,
            mode = GameMode.SPRINT_500M,
            upgrades = VehicleUpgrades(),
            initialBestMeters = 0,
            basePlayerCoins = 0,
            audioCallback = sprintAudio
        )
        sprintSim.elapsedSeconds = 39.95f
        repeat(10) {
            sprintSim.stepFrame(1f / 60f, 1080f, 1920f)
        }
        assertEquals(RunEndReason.TIME_UP, sprintSim.endReason)
        assertEquals(1, sprintAudio.gameOverCalls)
        assertEquals(false, sprintAudio.lastGameOverCrashed)
        assertTrue("No AI voice on timeout", sprintAudio.voiceLines.isEmpty())
    }

    @Test
    fun `lobby rank, car power, daily bonus, tasks, map milestones, locked modes, and higher upgrade economy behave accurately`() {
        val rookie = PlayerProgress(coins = 500, bestGaonDistance = 120)
        assertEquals("Rookie Driver", rookie.driverRankTitle())
        assertTrue(rookie.canClaimDailyBonus(todayEpochDay = 20_000L))
        assertFalse(rookie.copy(lastDailyBonusDay = 20_000L).canClaimDailyBonus(todayEpochDay = 20_000L))

        // Maps unlock by meaningful coin milestones (10,000 and 20,000 coins), not free
        assertTrue(rookie.isMapUnlocked(GameMap.GAON_SADAK))
        assertFalse(rookie.isMapUnlocked(GameMap.PAHADI_GHAAT))
        assertFalse(rookie.isMapUnlocked(GameMap.HIMALAYAN_RIDGE))
        assertEquals("Pahadi Ghaat unlock should be 10,000 coins", 10_000, GameMap.PAHADI_GHAAT.unlockCost)
        assertEquals("Himalayan Ridge unlock should be 20,000 coins", 20_000, GameMap.HIMALAYAN_RIDGE.unlockCost)
        assertFalse("8,000 coins should NOT afford Pahadi Ghaat", rookie.copy(coins = 8_000).canAffordMap(GameMap.PAHADI_GHAAT))
        assertTrue("10,000 coins should afford Pahadi Ghaat", rookie.copy(coins = 10_000).canAffordMap(GameMap.PAHADI_GHAAT))

        val unlockedPahadi = rookie.copy(
            bestGaonDistance = 450,
            unlockedMaps = setOf(GameMap.GAON_SADAK, GameMap.PAHADI_GHAAT)
        )
        assertTrue(unlockedPahadi.isMapUnlocked(GameMap.PAHADI_GHAAT))
        assertFalse(unlockedPahadi.isMapUnlocked(GameMap.HIMALAYAN_RIDGE))
        assertFalse("15,000 coins should NOT afford Himalayan Ridge", unlockedPahadi.copy(coins = 15_000).canAffordMap(GameMap.HIMALAYAN_RIDGE))
        assertTrue("20,000 coins should afford Himalayan Ridge", unlockedPahadi.copy(coins = 20_000).canAffordMap(GameMap.HIMALAYAN_RIDGE))

        val unlockedHimalayan = unlockedPahadi.copy(
            unlockedMaps = setOf(GameMap.GAON_SADAK, GameMap.PAHADI_GHAAT, GameMap.HIMALAYAN_RIDGE)
        )
        assertTrue(unlockedHimalayan.isMapUnlocked(GameMap.HIMALAYAN_RIDGE))

        // Only Endless mode is free by default; extra modes require unlocking
        assertTrue(rookie.isModeUnlocked(GameMode.ENDLESS))
        assertFalse(rookie.isModeUnlocked(GameMode.SPRINT_500M))
        assertFalse(rookie.isModeUnlocked(GameMode.NO_FLIP_750M))
        assertFalse(rookie.isModeUnlocked(GameMode.SINGLE_TANK))
        assertTrue(GameMode.SPRINT_500M.unlockCost >= 1000)
        assertTrue(GameMode.NO_FLIP_750M.unlockCost > GameMode.SPRINT_500M.unlockCost)
        assertTrue(GameMode.SINGLE_TANK.unlockCost > GameMode.NO_FLIP_750M.unlockCost)

        // Tasks & Rewards progress & claiming
        assertTrue("Reaching 450m + unlocking Pahadi unlocks Village Warm-Up and Pahadi Explorer tasks", unlockedPahadi.unclaimedTaskCount() >= 2)
        val afterClaim = unlockedPahadi.copy(
            claimedTaskIds = unlockedPahadi.claimedTaskIds + com.example.game.model.GameTask.VILLAGE_WARMUP.id
        )
        assertTrue(afterClaim.isTaskClaimed(com.example.game.model.GameTask.VILLAGE_WARMUP))
        assertFalse(afterClaim.isTaskClaimable(com.example.game.model.GameTask.VILLAGE_WARMUP))

        // Higher upgrade costs & 5-stat vehicle tuning including Brakes
        val l1Cost = EconomyConfig.costForNextLevel(1)
        val l2Cost = EconomyConfig.costForNextLevel(2)
        assertNotNull(l1Cost)
        assertNotNull(l2Cost)
        assertTrue("Upgrade price L1->L2 should be higher (>= 500)", l1Cost!! >= 500)
        assertTrue("Upgrade price L2->L3 should scale up (>= 1200)", l2Cost!! >= 1200)
        assertEquals(null, EconomyConfig.costForNextLevel(EconomyConfig.MAX_UPGRADE_LEVEL))

        val upgraded = rookie.carUpgrades.upgraded(UpgradeStat.ENGINE).upgraded(UpgradeStat.BRAKES)
        assertEquals(2, upgraded.engine)
        assertEquals(2, upgraded.brakes)

        val legend = PlayerProgress(bestGaonDistance = 2200, bestPahadiDistance = 2100, bestHimalayanDistance = 1900)
        assertEquals("Himalayan Legend", legend.driverRankTitle())
        assertEquals(6200, legend.totalBestMeters())
    }

    @Test
    fun `vehicle starts at modest power without upgrades and scales strongly when upgraded`() {
        fun simulateClimbDistance(upgrades: VehicleUpgrades): Int {
            val sim = GameSimulation(
                vehicle = VehicleType.DESI_CAR,
                map = GameMap.GAON_SADAK,
                mode = GameMode.ENDLESS,
                upgrades = upgrades,
                initialBestMeters = 0,
                basePlayerCoins = 0,
                audioCallback = RecordingAudioCallback()
            )
            sim.gasPressed = true
            repeat(300) { sim.stepFrame(1f / 60f, 1080f, 1920f) } // 5 seconds
            return sim.maxDistanceMeters
        }

        val stockDist = simulateClimbDistance(VehicleUpgrades())
        val upgradedDist = simulateClimbDistance(VehicleUpgrades(engine = 8, brakes = 6, suspension = 8, tires = 8, fuelTank = 8))

        assertTrue("Stock car should start with punchy fun Lv1 power (got ${stockDist}m)", stockDist in 32..64)
        assertTrue(
            "Upgraded car should climb much faster and farther than stock car (upgraded=${upgradedDist}m, stock=${stockDist}m)",
            upgradedDist > stockDist + 20
        )
    }

    @Test
    fun `power brakes decelerate car rapidly and upgraded brakes stop even faster`() {
        fun measureSpeedAfterBraking(brakeLevel: Int): Float {
            val sim = GameSimulation(
                vehicle = VehicleType.DESI_CAR,
                map = GameMap.GAON_SADAK,
                mode = GameMode.ENDLESS,
                upgrades = VehicleUpgrades(engine = 4, brakes = brakeLevel),
                initialBestMeters = 0,
                basePlayerCoins = 0,
                audioCallback = RecordingAudioCallback()
            )
            // Accelerate cleanly for 1.5s, then slam brakes for 0.6s
            sim.gasPressed = true
            repeat(90) { sim.stepFrame(1f / 60f, 1080f, 1920f) }
            val speedBeforeBrake = sim.chassisVx
            assertTrue("Car should build forward speed before braking ($speedBeforeBrake)", speedBeforeBrake > 6f)

            sim.gasPressed = false
            sim.brakePressed = true
            repeat(36) { sim.stepFrame(1f / 60f, 1080f, 1920f) }
            return sim.chassisVx
        }

        val stockSpeedAfterBrake = measureSpeedAfterBraking(brakeLevel = 1)
        val upgradedSpeedAfterBrake = measureSpeedAfterBraking(brakeLevel = 8)

        assertTrue("Stock brakes should quickly drop forward speed (got $stockSpeedAfterBrake)", stockSpeedAfterBrake < 5.5f)
        assertTrue(
            "Upgraded brakes should stop/reverse faster than stock brakes (upgraded=$upgradedSpeedAfterBrake, stock=$stockSpeedAfterBrake)",
            upgradedSpeedAfterBrake < stockSpeedAfterBrake
        )
    }

    @Test
    fun `graphics quality defaults to HIGH and supports all four visual tiers`() {
        val defaultProgress = PlayerProgress()
        assertEquals(GraphicsQuality.HIGH, defaultProgress.graphicsQuality)
        assertEquals(4, GraphicsQuality.entries.size)
        assertTrue(GraphicsQuality.LOW < GraphicsQuality.MEDIUM)
        assertTrue(GraphicsQuality.MEDIUM < GraphicsQuality.HIGH)
        assertTrue(GraphicsQuality.HIGH < GraphicsQuality.ULTRA)

        val ultraProgress = defaultProgress.copy(graphicsQuality = GraphicsQuality.ULTRA)
        assertEquals(GraphicsQuality.ULTRA, ultraProgress.graphicsQuality)
        assertEquals("ULTRA", ultraProgress.graphicsQuality.shortLabel)
    }

    @Test
    fun `gas and brake pedals tilt vehicle mid-air like hill climb racing and crash clears inputs`() {
        val sim = GameSimulation(
            vehicle = VehicleType.DESI_CAR,
            map = GameMap.GAON_SADAK,
            mode = GameMode.ENDLESS,
            upgrades = VehicleUpgrades(),
            initialBestMeters = 0,
            basePlayerCoins = 0,
            audioCallback = RecordingAudioCallback()
        )
        // Ground tilt check: holding GAS lifts front nose into a visible wheelie; BRAKE dips nose down!
        sim.gasPressed = true
        repeat(24) { sim.stepFrame(1f / 60f, 1080f, 1920f) }
        assertTrue("Holding GAS on ground should visibly lift nose (angle=${sim.chassisAngle})", sim.chassisAngle > 0.14f)
        sim.gasPressed = false
        sim.brakePressed = true
        repeat(30) { sim.stepFrame(1f / 60f, 1080f, 1920f) }
        val brakeSample = com.example.game.physics.TerrainSample()
        sim.terrain.sampleTerrain(sim.chassisX, brakeSample)
        val groundSlopeAngle = kotlin.math.atan2(-brakeSample.normalX, brakeSample.normalY)
        val relativeBrakeDip = sim.chassisAngle - groundSlopeAngle
        assertTrue(
            "Holding BRAKE on ground should visibly dip nose down relative to slope (rel=$relativeBrakeDip, chassis=${sim.chassisAngle}, slope=$groundSlopeAngle)",
            relativeBrakeDip < -0.10f
        )
        sim.brakePressed = false

        // Realistic normal hill jump (~2.2m above ground) — Gas must tilt nose UP visibly!
        val groundY = sim.terrain.getSurfaceHeightOnly(sim.chassisX)
        sim.chassisAngle = 0f
        sim.chassisOmega = 0f
        sim.chassisY = groundY + 2.2f
        sim.chassisVy = 4.5f
        sim.gasPressed = true
        repeat(24) { sim.stepFrame(1f / 60f, 1080f, 1920f) }
        assertTrue("Holding GAS on a normal jump should clearly pitch nose up (angle=${sim.chassisAngle})", sim.chassisAngle > 0.30f)

        // Switching to BRAKE mid-air must quickly reverse rotation and pitch nose DOWN!
        val angleAfterGas = sim.chassisAngle
        sim.chassisY = groundY + 3.0f
        sim.chassisVy = 4.5f
        sim.gasPressed = false
        sim.brakePressed = true
        repeat(30) { sim.stepFrame(1f / 60f, 1080f, 1920f) }
        assertTrue("Holding BRAKE mid-air should reverse rotation nose down (omega=${sim.chassisOmega})", sim.chassisOmega < -1.0f)
        assertTrue("Holding BRAKE mid-air should clearly pitch nose down (before=$angleAfterGas, after=${sim.chassisAngle})", sim.chassisAngle < angleAfterGas - 0.25f)

        // Force upside-down head crash and verify inputs immediately clear
        sim.gasPressed = true
        sim.chassisAngle = PI.toFloat()
        sim.chassisY = groundY + 0.50f
        sim.chassisVy = -3.0f
        repeat(30) { sim.stepFrame(1f / 60f, 1080f, 1920f) }
        assertEquals(RunEndReason.CRASHED, sim.endReason)
        assertFalse("Gas should clear immediately on crash", sim.gasPressed)
        assertFalse("Brake should clear immediately on crash", sim.brakePressed)
    }
}
