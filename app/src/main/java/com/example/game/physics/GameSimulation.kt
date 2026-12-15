package com.example.game.physics

import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.HudSnapshot
import com.example.game.model.RunEndReason
import com.example.game.model.RunSummary
import com.example.game.model.VehicleType
import com.example.game.model.VehicleUpgrades
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class ParticleKind {
    SMOKE,
    DUST,
    MUD,
    WATER,
    SPARK,
    COIN_SPARKLE,
    STEAM,
    NITRO_FLAME
}

class Particle {
    var active: Boolean = false
    var kind: ParticleKind = ParticleKind.DUST
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var size: Float = 0.2f
    var age: Float = 0f
    var maxAge: Float = 0.6f
    var alpha: Float = 1f
}

class FlyingCoin {
    var active: Boolean = false
    var startScreenX: Float = 0f
    var startScreenY: Float = 0f
    var progress: Float = 0f
    var value: Int = 5
}

class FloatingPopup {
    var active: Boolean = false
    var worldX: Float = 0f
    var worldY: Float = 0f
    var text: String = ""
    var isPositive: Boolean = true
    var isGold: Boolean = false
    var age: Float = 0f
    var maxAge: Float = 1.25f
}

interface GameAudioCallback {
    fun onEngineState(vehicle: VehicleType, rpmNorm: Float, throttle: Boolean, nitro: Boolean, pausedOrEnded: Boolean)
    fun onCoinPickup(streak: Int)
    fun onFuelPickup(nearMiss: Boolean)
    fun onLowFuelBeep()
    fun onFlipOrMilestone()
    fun onHornPressed(vehicle: VehicleType, triggeredNitro: Boolean)
    fun onSurfaceFoley(surface: SurfaceType, speed: Float)
    fun onHardLanding()
    fun onCrash()
    fun onGameOver(crashed: Boolean)
    fun onVoiceLine(line: String)
}

/**
 * Authentic Hill Climb Racing 2D Rigid-Body + Independent Wheel-Joint Physics Simulation.
 * - Multi-point circular wheel-to-terrain contact resolution for accurate steep-slope climbing
 * - Asymmetric compression/rebound spring-damper struts with realistic weight transfer
 * - Authentic HCR pedal dynamics: GAS drives forward & pitches nose UP (wheelie/backflip);
 *   BRAKE reverses/brakes & pitches nose DOWN (stabilize crests / frontflip)
 * - Front/rear bumper collision with ground sparks & sensitive driver head crash collider
 */
class GameSimulation(
    val vehicle: VehicleType,
    val map: GameMap,
    val mode: GameMode,
    val upgrades: VehicleUpgrades,
    private val initialBestMeters: Int,
    private val basePlayerCoins: Int,
    private val audioCallback: GameAudioCallback? = null
) {
    val terrain = TerrainSystem(map, mode)

    // Chassis rigid body state (meters, radians)
    var chassisX: Float = 6f
    var chassisY: Float = 2.0f
    var chassisVx: Float = 0f
    var chassisVy: Float = 0f
    var chassisAngle: Float = 0f      // +CCW (nose UP / backflip), -CW (nose DOWN / frontflip)
    var chassisOmega: Float = 0f

    // Independent wheel states with real suspension travel & angular velocity
    var rearWheelX: Float = 0f
    var rearWheelY: Float = 0f
    var rearWheelAngle: Float = 0f
    var rearWheelRpm: Float = 0f
    var rearComp: Float = 0f
    var rearGrounded: Boolean = false
    var rearSurface: SurfaceType = SurfaceType.DIRT
    var rearSquash: Float = 1f

    var frontWheelX: Float = 0f
    var frontWheelY: Float = 0f
    var frontWheelAngle: Float = 0f
    var frontWheelRpm: Float = 0f
    var frontComp: Float = 0f
    var frontGrounded: Boolean = false
    var frontSurface: SurfaceType = SurfaceType.DIRT
    var frontSquash: Float = 1f

    // Driver secondary inertia & scarf cloth trail
    var headWorldX: Float = 0f
    var headWorldY: Float = 0f
    var headLagX: Float = 0f
    var headLagY: Float = 0f
    var headLagVx: Float = 0f
    var headLagVy: Float = 0f
    val scarfX = FloatArray(5)
    val scarfY = FloatArray(5)

    // Vehicle visual engine vibration & low-fuel stutter
    var idleVibePhase: Float = 0f
    var lowFuelStutterTimer: Float = 0f

    // Inputs (zero-delay multi-touch flags: authentic Hill Climb Racing Gas = Drive/Nose Up, Brake = Reverse/Nose Down)
    var gasPressed: Boolean = false
    var brakePressed: Boolean = false
    var hornPressed: Boolean = false

    fun clearInputs() {
        gasPressed = false
        brakePressed = false
        hornPressed = false
    }

    // Camera state
    var cameraX: Float = 6f
    var cameraY: Float = 1.6f
    var cameraZoom: Float = 1f
    var cameraShakeFrames: Int = 0
    var cameraShakeX: Float = 0f
    var cameraShakeY: Float = 0f

    // Fuel & Nitro Boost
    private val maxFuelSeconds: Float =
        vehicle.baseFuelSeconds * (1f + 0.115f * (upgrades.fuelTank - 1))
    var fuelRemaining: Float = maxFuelSeconds
    var outOfFuelTimer: Float = 0f
    var isOutOfFuelCountdown: Boolean = false
    var fuelGreenPulse: Float = 0f
    private var lowFuelBeepTimer: Float = 0f

    var boostMeter: Float = 0.25f
    var nitroTimeLeft: Float = 0f

    // Run progress & stunts
    var maxDistanceMeters: Int = 0
    var elapsedSeconds: Float = 0f
    var runCoinsCollected: Int = 0
    var flipCount: Int = 0
    var flipBonusTotal: Int = 0
    var airtimeBonusTotal: Int = 0
    var milestoneBonusTotal: Int = 0
    var challengeBonusTotal: Int = 0
    private var nextMilestoneM: Int = 500
    private var coinStreak: Int = 0
    private var coinStreakTimer: Float = 0f

    var airTime: Float = 0f
    var airRotationAccum: Float = 0f
    var flipTrailAlpha: Float = 0f
    var flipTrailDirection: Float = 1f
    private var pendingFlips: Int = 0
    private var pendingFlipBackflip: Boolean = true
    private var lastViewportW: Float = 1080f
    private var lastViewportH: Float = 720f
    private var wasAirborne: Boolean = false
    private var airVoiceTriggered: Boolean = false
    private var wheelieTimer: Float = 0f
    private var lastVoiceTimestamp: Float = -10f
    private var lastFoleyTimer: Float = 0f
    private var exhaustEmitTimer: Float = 0f
    private var steamEmitTimer: Float = 0f
    private var dustEmitTimer: Float = 0f
    private var bumperSparkCooldown: Float = 0f

    // Crash / Hit-stop / End state
    var endReason: RunEndReason = RunEndReason.NONE
    var hitStopTimer: Float = 0f
    var postEndDelayTimer: Float = 0f
    var crashStarPhase: Float = 0f
    var showSummaryCard: Boolean = false
    var isPaused: Boolean = false
    var runSummary: RunSummary? = null

    // Transient HUD banners
    var milestoneBannerText: String? = null
    var milestoneBannerTimer: Float = 0f
    var voiceLineText: String? = null
    var voiceLineTimer: Float = 0f
    var inWindZone: Boolean = false
    var animTime: Float = 0f

    // Pre-allocated object pools (zero per-frame GC pressure)
    val particles = Array(180) { Particle() }
    val popups = Array(16) { FloatingPopup() }
    val flyingCoins = Array(16) { FlyingCoin() }

    private var particleCursor = 0
    private var popupCursor = 0
    private var flyingCoinCursor = 0
    private var accumulator = 0f
    private val sampleRear = TerrainSample()
    private val sampleFront = TerrainSample()
    private val sampleChassis = TerrainSample()
    private val sampleProbe = TerrainSample()
    private val rng = Random(42)

    // Upgraded HCR Car physics parameters: lively punchy power at Lv 1 that scales strongly to Lv 10!
    private val engineTorque: Float = vehicle.baseTorque * (1f + 0.18f * (upgrades.engine - 1))
    private val maxForwardSpeed: Float = vehicle.baseMaxSpeed * (1f + 0.15f * (upgrades.engine - 1))
    private val brakePowerMultiplier: Float = 0.68f + 0.20f * (upgrades.brakes - 1)
    private val springK: Float = vehicle.baseSpringK * (1f + 0.105f * (upgrades.suspension - 1))
    private val damperC: Float = vehicle.baseDamperC * (1f + 0.14f * (upgrades.suspension - 1))
    private val tireGripBonus: Float = 0.92f + 0.11f * (upgrades.tires - 1)
    private val mudTractionFactor: Float =
        (vehicle.baseMudTraction + 0.050f * (upgrades.tires - 1)).coerceAtMost(0.97f)
    private val airTorque: Float = vehicle.baseAirTorque * (1f + 0.05f * (upgrades.suspension - 1))

    init {
        resetPosition()
    }

    private fun resetPosition() {
        val startGround = terrain.getSurfaceHeightOnly(6f)
        chassisX = 6f
        chassisY = startGround + 1.05f
        chassisVx = 0f
        chassisVy = 0f
        chassisAngle = 0f
        chassisOmega = 0f
        updateWheelAndHeadWorldPositions()
        for (i in scarfX.indices) {
            scarfX[i] = headWorldX - i * 0.15f
            scarfY[i] = headWorldY - 0.12f
        }
        cameraX = chassisX + 2.4f
        cameraY = chassisY + 0.6f
    }

    fun triggerHornOrNitro() {
        if (isPaused || endReason != RunEndReason.NONE) return
        val canNitro = boostMeter >= 0.98f && nitroTimeLeft <= 0f
        if (canNitro) {
            boostMeter = 0f
            nitroTimeLeft = 2.3f
            cameraShakeFrames = 4
            spawnPopup(chassisX, chassisY + 1.65f, "NITRO BOOST!", isPositive = true, isGold = true)
            triggerVoiceLine(if (rng.nextBoolean()) "Full speed chacha!" else "Chak de!", force = true)
        }
        audioCallback?.onHornPressed(vehicle, canNitro)
    }

    fun stepFrame(rawDt: Float, viewportWidthPx: Float, viewportHeightPx: Float) {
        if (viewportWidthPx > 0f) lastViewportW = viewportWidthPx
        if (viewportHeightPx > 0f) lastViewportH = viewportHeightPx
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (isPaused) {
            audioCallback?.onEngineState(vehicle, 0f, throttle = false, nitro = false, pausedOrEnded = true)
            return
        }

        animTime += dt
        idleVibePhase += dt * (if (gasPressed) 48f else 24f)

        if (hitStopTimer > 0f) {
            hitStopTimer = (hitStopTimer - dt).coerceAtLeast(0f)
            crashStarPhase += dt * 7f
            cameraZoom += (1.30f - cameraZoom) * min(1f, dt * 10f)
            updateCameraShake()
            return
        }

        if (milestoneBannerTimer > 0f) {
            milestoneBannerTimer = (milestoneBannerTimer - dt).coerceAtLeast(0f)
            if (milestoneBannerTimer == 0f) milestoneBannerText = null
        }
        if (voiceLineTimer > 0f) {
            voiceLineTimer = (voiceLineTimer - dt).coerceAtLeast(0f)
            if (voiceLineTimer == 0f) voiceLineText = null
        }
        if (fuelGreenPulse > 0f) {
            fuelGreenPulse = (fuelGreenPulse - dt * 1.8f).coerceAtLeast(0f)
        }
        if (coinStreakTimer > 0f) {
            coinStreakTimer = (coinStreakTimer - dt).coerceAtLeast(0f)
            if (coinStreakTimer == 0f) coinStreak = 0
        }
        if (flipTrailAlpha > 0f) {
            flipTrailAlpha = (flipTrailAlpha - dt * 1.4f).coerceAtLeast(0f)
        }
        if (bumperSparkCooldown > 0f) {
            bumperSparkCooldown = (bumperSparkCooldown - dt).coerceAtLeast(0f)
        }

        if (endReason != RunEndReason.NONE) {
            crashStarPhase += dt * 6.5f
            cameraZoom += (1.28f - cameraZoom) * min(1f, dt * 4.5f)
            stepParticlesAndPopups(dt)
            updateCameraShake()
            audioCallback?.onEngineState(vehicle, 0f, throttle = false, nitro = false, pausedOrEnded = true)
            if (!showSummaryCard) {
                postEndDelayTimer += dt
                val waitSec = if (endReason == RunEndReason.CRASHED) 0.95f else 0.65f
                if (postEndDelayTimer >= waitSec) {
                    finalizeRunSummary()
                    showSummaryCard = true
                }
            }
            return
        }

        elapsedSeconds += dt
        terrain.ensureGenerated(chassisX + 280f)

        // 240Hz fixed-timestep substeps for rock-solid HCR suspension stability
        accumulator += dt
        val fixedDt = 1f / 240f
        var steps = 0
        while (accumulator >= fixedDt && steps < 10) {
            stepPhysics(fixedDt)
            accumulator -= fixedDt
            steps++
        }

        checkPickups(viewportWidthPx, viewportHeightPx)
        updateFuelAndModes(dt)
        updateVfxEmitters(dt)
        stepParticlesAndPopups(dt)

        // Smooth HCR-style dynamic camera with speed look-ahead & elevation follow
        val lookAheadX = (chassisVx * 0.28f + 1.5f).coerceIn(1.2f, 6.2f)
        val targetCamX = chassisX + lookAheadX
        val targetCamY = chassisY + 0.50f + (chassisVy * 0.08f).coerceIn(-1.0f, 1.8f)
        cameraX += (targetCamX - cameraX) * min(1f, dt * 7.8f)
        cameraY += (targetCamY - cameraY) * min(1f, dt * 5.6f)

        val speedNorm = (abs(chassisVx) / maxForwardSpeed).coerceIn(0f, 1.3f)
        val airZoomOut = if (!rearGrounded && !frontGrounded) 0.11f else 0f
        val targetZoom = (1.00f - speedNorm * 0.16f - airZoomOut).coerceIn(0.76f, 1.04f)
        cameraZoom += (targetZoom - cameraZoom) * min(1f, dt * 3.8f)
        updateCameraShake()

        val throttleActive = gasPressed && !isOutOfFuelCountdown
        val wheelRpmAvg = (abs(rearWheelRpm) + abs(frontWheelRpm)) * 0.5f
        val rpmNorm = ((wheelRpmAvg * 0.042f) + if (throttleActive) 0.30f else 0f).coerceIn(0f, 1f)
        audioCallback?.onEngineState(
            vehicle = vehicle,
            rpmNorm = rpmNorm,
            throttle = throttleActive,
            nitro = nitroTimeLeft > 0f,
            pausedOrEnded = false
        )
    }

    private fun stepPhysics(dt: Float) {
        terrain.stepDynamicElements(dt, chassisX)

        val cosA = cos(chassisAngle)
        val sinA = sin(chassisAngle)

        terrain.sampleTerrain(chassisX, sampleChassis)
        inWindZone = sampleChassis.inWindZone
        // Authentic Hill Climb Racing gravity (snappy arcade bounce & weighty arcs)
        val gravity = if (inWindZone) -11.8f else -18.8f

        var fx = 0f
        var fy = vehicle.chassisMass * gravity
        var torque = 0f

        // Nitro boost forward thrust aligned with chassis
        val nitroActive = nitroTimeLeft > 0f
        if (nitroActive) {
            nitroTimeLeft = (nitroTimeLeft - dt).coerceAtLeast(0f)
            fx += cosA * 25.5f * vehicle.chassisMass
            fy += sinA * 18.5f * vehicle.chassisMass
            boostMeter = (nitroTimeLeft / 2.3f).coerceAtMost(1f)
        }

        // Low-fuel engine sputter
        val isLowFuel = (fuelRemaining / maxFuelSeconds) < 0.20f
        var engineCut = false
        if (isLowFuel && !isOutOfFuelCountdown) {
            lowFuelStutterTimer += dt
            if ((lowFuelStutterTimer % 1.05f) > 0.90f) {
                engineCut = true
            }
        }
        val canDrive = !isOutOfFuelCountdown && !engineCut

        val prevBothAirborne = !rearGrounded && !frontGrounded
        val impactVy = -chassisVy

        // Solve Rear Wheel with multi-point circular rim terrain contact
        val rearRes = solveCarWheel(
            dt = dt,
            localAxleX = vehicle.rearAxleX,
            localAxleY = vehicle.axleY,
            wheelRadius = vehicle.rearWheelRadius,
            driveShare = 0.62f, // Balanced AWD traction so steep hills climb cleanly without flipping backwards
            canDrive = canDrive,
            sampleOut = sampleRear,
            prevComp = rearComp,
            prevRpm = rearWheelRpm
        )
        rearWheelX = rearRes.wx
        rearWheelY = rearRes.wy
        rearComp = rearRes.comp
        rearGrounded = rearRes.grounded
        rearSurface = sampleRear.surfaceType
        rearWheelRpm = rearRes.rpm
        rearWheelAngle -= rearWheelRpm * dt
        fx += rearRes.fx
        fy += rearRes.fy
        torque += rearRes.torque

        // Solve Front Wheel with multi-point circular rim terrain contact
        val frontRes = solveCarWheel(
            dt = dt,
            localAxleX = vehicle.frontAxleX,
            localAxleY = vehicle.axleY,
            wheelRadius = vehicle.frontWheelRadius,
            driveShare = 0.62f, // Equal front pull keeps the nose biting into steep hills!
            canDrive = canDrive,
            sampleOut = sampleFront,
            prevComp = frontComp,
            prevRpm = frontWheelRpm
        )
        frontWheelX = frontRes.wx
        frontWheelY = frontRes.wy
        frontComp = frontRes.comp
        frontGrounded = frontRes.grounded
        frontSurface = sampleFront.surfaceType
        frontWheelRpm = frontRes.rpm
        frontWheelAngle -= frontWheelRpm * dt
        fx += frontRes.fx
        fy += frontRes.fy
        torque += frontRes.torque

        // Aerodynamic drag & authentic Hill Climb Racing pitch/tilt control via GAS (Nose Up) and BRAKE (Nose Down)
        val airborne = !rearGrounded && !frontGrounded
        val altitudeAboveGround = (chassisY - sampleChassis.height).coerceAtLeast(0f)
        val groundAngle = atan2(-sampleChassis.normalX, sampleChassis.normalY)
        val angleErr = atan2(sin(chassisAngle - groundAngle), cos(chassisAngle - groundAngle))
        val bigAirFactor = if (airborne) ((altitudeAboveGround - 1.6f) / 1.8f).coerceIn(0f, 1f) else 0f

        fx -= chassisVx * (if (airborne) 0.06f else 0.14f)
        fy -= chassisVy * 0.08f

        if (!airborne) {
            // Natural suspension-driven ground balance so wheelies & nose dips visibly respond to GAS and BRAKE!
            val oneWheelOnly = rearGrounded != frontGrounded
            torque -= chassisOmega * (if (oneWheelOnly) 3.4f else 4.8f)
            torque -= sin(angleErr) * (if (oneWheelOnly) 2.2f else 3.2f)

            // GAS lifts the front nose into a lively HCR wheelie (~14-24°), soft-capped so uphill climbs stay controllable
            if (gasPressed && canDrive) {
                val wheelieAuthority = ((0.52f - angleErr) / 0.52f).coerceIn(0f, 1f)
                torque += (22.0f + 6.5f * (upgrades.engine - 1) / 9f) * wheelieAuthority
                if (angleErr > 0.54f) {
                    torque -= (angleErr - 0.54f) * 28f
                }
            }
            // BRAKE clearly dips the nose down & plants the front wheels on steep crests
            if (brakePressed) {
                val noseDownAuthority = ((0.50f + angleErr) / 0.50f).coerceIn(0.15f, 1f)
                torque -= (35.0f * brakePowerMultiplier.coerceIn(1.0f, 1.35f)) * noseDownAuthority
                if (angleErr < -0.52f) {
                    torque += (-0.52f - angleErr) * 24f
                }
            }

            // Controllable downhill speed damping so steep descents remain fun and manageable
            val slopeDownhill = sin(groundAngle) < -0.14f
            if (slopeDownhill && chassisVx > maxForwardSpeed * 0.86f && !nitroActive) {
                val excess = chassisVx - maxForwardSpeed * 0.86f
                fx -= excess * vehicle.chassisMass * 2.1f
            }
        } else {
            // Authentic Hill Climb Racing mid-air pitch control on EVERY jump:
            // GAS tilts nose UP (backflip), BRAKE tilts nose DOWN (frontflip) with snappy counter-spin reversal!
            val activeAirInput = gasPressed || brakePressed
            val airDamping = if (activeAirInput) 0.85f else 2.2f
            torque -= chassisOmega * airDamping

            val liftFactor = ((altitudeAboveGround - 0.05f) / 0.65f).coerceIn(0.65f, 1f)
            val effectiveAirTorque = airTorque * (3.6f + 1.0f * bigAirFactor) * liftFactor
            if (gasPressed) {
                val counterBoost = if (chassisOmega < 0f) 2.15f else 1.0f
                torque += effectiveAirTorque * counterBoost
            }
            if (brakePressed) {
                val counterBoost = if (chassisOmega > 0f) 2.15f else 1.0f
                torque -= effectiveAirTorque * counterBoost
            }
            // Only apply subtle stabilization when player is NOT pressing either pedal
            if (!activeAirInput) {
                torque -= sin(angleErr) * (if (bigAirFactor < 0.25f) 2.4f else 1.1f)
            }
        }

        // Integrate rigid-body chassis
        val ax = fx / vehicle.chassisMass
        val ay = fy / vehicle.chassisMass
        val topSpeedCap = maxForwardSpeed * (if (nitroActive) 1.42f else 1.0f)
        chassisVx = (chassisVx + ax * dt).coerceIn(-12.5f, topSpeedCap)
        chassisVy = (chassisVy + ay * dt).coerceIn(-28f, 24f)
        chassisX = max(2.2f, chassisX + chassisVx * dt)
        chassisY += chassisVy * dt
        val maxOmega = if (airborne) (6.2f + 1.6f * bigAirFactor) else 4.6f
        chassisOmega = (chassisOmega + (torque / vehicle.chassisInertia) * dt).coerceIn(-maxOmega, maxOmega)
        chassisAngle += chassisOmega * dt

        // Bumper & belly contact solver (prevents nose/tail clipping into steep hills + emits sparks!)
        resolveChassisBumperContact(localX = 1.62f, localY = -0.10f)
        resolveChassisBumperContact(localX = -1.58f, localY = -0.06f)
        resolveChassisBumperContact(localX = 0f, localY = -0.30f)

        // Decay tire squash back to 1.0
        rearSquash += (1f - rearSquash) * min(1f, dt * 15f)
        frontSquash += (1f - frontSquash) * min(1f, dt * 15f)

        // Hard landing juice -> camera shake, tire squash, sparks + dust burst!
        if (prevBothAirborne && !airborne && impactVy > 5.8f) {
            rearSquash = 0.75f
            frontSquash = 0.75f
            cameraShakeFrames = 6
            spawnHardLandingBurst((rearWheelX + frontWheelX) * 0.5f, min(rearWheelY, frontWheelY) - 0.35f)
            audioCallback?.onHardLanding()
        }

        // Stunt tracking (Airtime, Perfect Flips, Wheelies)
        var landedThisStep = false
        val landedAirTime = airTime
        val landedAirRotation = airRotationAccum
        val landedPendingFlips = pendingFlips
        val landedBackflip = pendingFlipBackflip

        if (airborne) {
            airTime += dt
            airRotationAccum += chassisOmega * dt
            if (airTime > 1.45f && !airVoiceTriggered) {
                airVoiceTriggered = true
                triggerVoiceLine(if (rng.nextBoolean()) "Udta Punjab!" else "Hawa mein!")
            }
            val flipThreshold = (PI * 1.72).toFloat()
            if (abs(airRotationAccum) >= flipThreshold) {
                val isBackflip = airRotationAccum > 0f
                airRotationAccum -= if (isBackflip) (2f * PI.toFloat()) else -(2f * PI.toFloat())
                pendingFlips++
                pendingFlipBackflip = isBackflip
                flipTrailAlpha = 1f
                flipTrailDirection = if (isBackflip) 1f else -1f
                val midAirLabel = when {
                    pendingFlips >= 2 -> "${pendingFlips}x FLIP! LAND IT!"
                    isBackflip -> "BACKFLIP! LAND IT!"
                    else -> "FRONTFLIP! LAND IT!"
                }
                spawnPopup(chassisX, chassisY + 1.85f, midAirLabel, isPositive = true, isGold = true)
            }
        } else {
            if (wasAirborne) {
                landedThisStep = true
            }
            airTime = 0f
            airRotationAccum = 0f
            pendingFlips = 0
            airVoiceTriggered = false
        }
        wasAirborne = airborne

        // Wheelie bonus & boost recharge
        if (rearGrounded && !frontGrounded && chassisVx > 2.4f) {
            wheelieTimer += dt
            boostMeter = (boostMeter + dt * 0.085f).coerceAtMost(1f)
            if (wheelieTimer >= 2.0f) {
                wheelieTimer = 0f
                airtimeBonusTotal += 50
                spawnFlyingCoinBurst(2, 25)
                spawnPopup(chassisX, chassisY + 1.45f, "+50 COINS WHEELIE!", isPositive = true, isGold = true)
            }
        } else {
            wheelieTimer = 0f
        }
        if (chassisVx > 3f && !nitroActive) {
            boostMeter = (boostMeter + dt * 0.032f).coerceAtMost(1f)
        }

        updateSecondaryMotion(dt, ax, ay)
        checkCrashConditions()

        // Award Perfect Flip & Big Air coins ONLY on a clean upright landing (no crash!)
        if (landedThisStep && endReason == RunEndReason.NONE) {
            val extraFinalFlip = if (abs(landedAirRotation) >= (PI * 1.52f)) 1 else 0
            val totalCompletedFlips = landedPendingFlips + extraFinalFlip
            val finalIsBackflip = if (landedPendingFlips > 0) landedBackflip else landedAirRotation > 0f
            if (totalCompletedFlips > 0) {
                terrain.sampleTerrain(chassisX, sampleChassis)
                val groundAngle = atan2(-sampleChassis.normalX, sampleChassis.normalY)
                val landingDiff = abs(atan2(sin(chassisAngle - groundAngle), cos(chassisAngle - groundAngle)))
                if (landingDiff < 0.98f) {
                    val flipReward = when (totalCompletedFlips) {
                        1 -> 500
                        2 -> 1200
                        else -> totalCompletedFlips * 500 + (totalCompletedFlips - 1) * 300
                    }
                    flipCount += totalCompletedFlips
                    flipBonusTotal += flipReward
                    boostMeter = (boostMeter + 0.48f * totalCompletedFlips).coerceAtMost(1f)
                    val flipTitle = when {
                        totalCompletedFlips == 2 -> "DOUBLE PERFECT FLIP!"
                        totalCompletedFlips >= 3 -> "${totalCompletedFlips}x PERFECT FLIP!"
                        finalIsBackflip -> "PERFECT BACKFLIP!"
                        else -> "PERFECT FRONTFLIP!"
                    }
                    spawnPopup(
                        chassisX,
                        chassisY + 2.05f,
                        "+$flipReward COINS $flipTitle",
                        isPositive = true,
                        isGold = true
                    )
                    milestoneBannerText = "$flipTitle +$flipReward COINS"
                    milestoneBannerTimer = 2.1f
                    spawnFlyingCoinBurst(count = (5 + landedPendingFlips * 2).coerceAtMost(10), valuePerCoin = 100)
                    for (k in 0 until 14) {
                        val ang = rng.nextFloat() * 2f * PI.toFloat()
                        val spd = 2.6f + rng.nextFloat() * 4.8f
                        spawnParticle(
                            kind = ParticleKind.COIN_SPARKLE,
                            x = chassisX,
                            y = chassisY + 0.4f,
                            vx = cos(ang) * spd,
                            vy = sin(ang) * spd + 1.5f,
                            size = 0.16f + rng.nextFloat() * 0.12f,
                            maxAge = 0.52f
                        )
                    }
                    audioCallback?.onFlipOrMilestone()
                    audioCallback?.onCoinPickup(10)
                }
            }
            if (landedAirTime > 1.45f) {
                airtimeBonusTotal += 100
                boostMeter = (boostMeter + 0.25f).coerceAtMost(1f)
                spawnFlyingCoinBurst(count = 3, valuePerCoin = 25)
                spawnPopup(chassisX, chassisY + 1.55f, "+100 COINS BIG AIR!", isPositive = true, isGold = true)
            }
        }

        val distM = max(0, (chassisX - 6f).toInt())
        if (distM > maxDistanceMeters) {
            maxDistanceMeters = distM
            if (mode == GameMode.ENDLESS && maxDistanceMeters >= nextMilestoneM) {
                milestoneBonusTotal += 200
                milestoneBannerText = "${nextMilestoneM}m CHECKPOINT! +200 COINS"
                milestoneBannerTimer = 2.6f
                spawnFlyingCoinBurst(count = 4, valuePerCoin = 50)
                audioCallback?.onFlipOrMilestone()
                nextMilestoneM += 500
            }
        }
    }

    private fun resolveChassisBumperContact(localX: Float, localY: Float) {
        val cosA = cos(chassisAngle)
        val sinA = sin(chassisAngle)
        val wx = chassisX + localX * cosA - localY * sinA
        val wy = chassisY + localX * sinA + localY * cosA
        val groundY = terrain.getSurfaceHeightOnly(wx)
        if (wy < groundY) {
            val pen = groundY - wy
            chassisY += pen * 0.65f
            val rx = wx - chassisX
            val ry = wy - chassisY
            // Gentle angular push away from nose/tail scrape (never catapults car into a flip)
            chassisOmega += (rx * pen * 0.45f).coerceIn(-0.45f, 0.45f)
            if (chassisVy < -1.5f) {
                chassisVy *= -0.10f
            }
            chassisVx *= 0.988f
            if (bumperSparkCooldown <= 0f && abs(chassisVx) > 3.5f) {
                bumperSparkCooldown = 0.14f
                for (k in 0 until 4) {
                    spawnParticle(
                        kind = ParticleKind.SPARK,
                        x = wx,
                        y = groundY + 0.05f,
                        vx = -chassisVx * 0.35f + (rng.nextFloat() - 0.5f) * 2.5f,
                        vy = 1.6f + rng.nextFloat() * 2.2f,
                        size = 0.10f,
                        maxAge = 0.28f
                    )
                }
            }
        }
    }

    private data class WheelSolveResult(
        val wx: Float,
        val wy: Float,
        val comp: Float,
        val grounded: Boolean,
        val rpm: Float,
        val fx: Float,
        val fy: Float,
        val torque: Float
    )

    /**
     * Multi-point circular wheel rim contact solver for authentic Hill Climb Racing steep-slope physics.
     */
    private fun solveCarWheel(
        dt: Float,
        localAxleX: Float,
        localAxleY: Float,
        wheelRadius: Float,
        driveShare: Float,
        canDrive: Boolean,
        sampleOut: TerrainSample,
        prevComp: Float,
        prevRpm: Float
    ): WheelSolveResult {
        val cosA = cos(chassisAngle)
        val sinA = sin(chassisAngle)

        // Strut mount on chassis in world space
        val anchorX = chassisX + localAxleX * cosA - localAxleY * sinA
        val anchorY = chassisY + localAxleX * sinA + localAxleY * cosA

        // Generous HCR suspension drop along chassis local -Y axis
        val restDrop = 0.50f
        val downX = sinA
        val downY = -cosA

        val restWheelX = anchorX + downX * restDrop
        val restWheelY = anchorY + downY * restDrop

        // Probe 5 horizontal offsets across the wheel tire width to capture steep hill faces & bumps!
        var maxPen = -999f
        var bestNormalX = 0f
        var bestNormalY = 1f
        var bestContactX = restWheelX
        var bestSurface = SurfaceType.DIRT
        var bestBridgeIdx = -1

        for (p in -2..2) {
            val offsetX = p * wheelRadius * 0.36f
            val probeX = restWheelX + offsetX
            val rimChordY = sqrt((wheelRadius * wheelRadius - offsetX * offsetX).coerceAtLeast(0.0001f))
            val wheelBottomY = restWheelY - rimChordY
            terrain.sampleTerrain(probeX, sampleProbe)
            val pen = sampleProbe.height - wheelBottomY
            if (pen > maxPen) {
                maxPen = pen
                bestNormalX = sampleProbe.normalX
                bestNormalY = sampleProbe.normalY
                bestContactX = probeX
                bestSurface = sampleProbe.surfaceType
                bestBridgeIdx = sampleProbe.bridgeIndex
            }
        }

        // Write winning contact into sampleOut
        sampleOut.surfaceType = bestSurface
        sampleOut.normalX = bestNormalX
        sampleOut.normalY = bestNormalY
        sampleOut.bridgeIndex = bestBridgeIdx

        if (maxPen <= 0f) {
            // Wheel is airborne: spin freely with engine throttle/brake inertia!
            val targetRpm = when {
                canDrive && gasPressed -> 26f
                canDrive && brakePressed -> -18f
                else -> prevRpm * 0.985f
            }
            val newRpm = prevRpm + (targetRpm - prevRpm) * min(1f, dt * 16f)
            return WheelSolveResult(
                wx = restWheelX,
                wy = restWheelY,
                comp = 0f,
                grounded = false,
                rpm = newRpm,
                fx = 0f,
                fy = 0f,
                torque = 0f
            )
        }

        // Wheel contacts terrain! Compute suspension compression along strut
        val maxComp = 0.62f
        val comp = maxPen.coerceIn(0f, maxComp)
        val compVel = (comp - prevComp) / dt

        val actualDrop = (restDrop - comp).coerceAtLeast(-0.14f)
        val wheelX = anchorX + downX * actualDrop
        val wheelY = anchorY + downY * actualDrop

        // Dynamic sagging bamboo bridge deflection
        if (bestSurface == SurfaceType.BAMBOO_BRIDGE && bestBridgeIdx >= 0) {
            terrain.bridges[bestBridgeIdx].applyWheelLoad(bestContactX, vehicle.chassisMass * 13f * dt)
        }

        // Progressive HCR spring + strong compression damping capped to absorb hill transitions without catapulting
        val progressiveSpring = springK * comp * (1f + 0.50f * comp)
        val dampFactor = if (compVel > 0f) damperC * 1.55f else damperC * 0.90f
        val normalForce = max(0f, progressiveSpring + dampFactor * compVel).coerceAtMost(95f)

        var fx = bestNormalX * normalForce
        var fy = bestNormalY * normalForce

        // Forward tangent vector along contact surface
        val tanX = bestNormalY
        val tanY = -bestNormalX

        // Velocity of this wheel hub (including chassis rotation omega x r!)
        val rx = wheelX - chassisX
        val ry = wheelY - chassisY
        val wheelVx = chassisVx - chassisOmega * ry
        val wheelVy = chassisVy + chassisOmega * rx
        val vTan = wheelVx * tanX + wheelVy * tanY

        val surfaceGrip = when (bestSurface) {
            SurfaceType.MUD -> mudTractionFactor
            SurfaceType.WATER -> 0.80f * tireGripBonus
            SurfaceType.BAMBOO_BRIDGE -> 0.86f * tireGripBonus
            SurfaceType.SPEED_BREAKER -> 0.94f * tireGripBonus
            SurfaceType.BOOST_RAMP -> 1.40f * tireGripBonus
            else -> 1.04f * tireGripBonus
        }

        var driveForce = 0f
        var rpm = vTan / wheelRadius

        if (canDrive) {
            if (gasPressed) {
                val speedFactor = (1f - (vTan / (maxForwardSpeed * 1.12f)).coerceIn(0f, 0.85f))
                driveForce += engineTorque * driveShare * (0.48f + 0.52f * speedFactor) * surfaceGrip
                rpm += 6.5f * (1f / surfaceGrip.coerceAtLeast(0.5f))
            }
            if (brakePressed) {
                if (vTan > 0.35f) {
                    // Softer stock braking at Lv 1 that scales sharply as Power Brakes are upgraded
                    val baseBrakeForce = max(30f, engineTorque) * 1.85f
                    driveForce -= (baseBrakeForce * brakePowerMultiplier + vTan * 9.5f * brakePowerMultiplier) * surfaceGrip
                    rpm *= 0.32f
                } else {
                    // Controlled hill-hold and reverse power scaling with Brakes upgrade
                    val revCap = 8.8f * (1f + 0.06f * (upgrades.brakes - 1))
                    val revScale = (1f - (abs(vTan) / revCap).coerceIn(0f, 0.85f))
                    val baseRevForce = max(24f, engineTorque) * 0.86f
                    driveForce -= baseRevForce * brakePowerMultiplier * (0.45f + 0.55f * revScale) * surfaceGrip
                    rpm -= 5.2f
                }
            }
        }

        // Turbo boost ramp surge
        if (bestSurface == SurfaceType.BOOST_RAMP && vTan > 1.2f) {
            driveForce += 30f * vehicle.chassisMass
            boostMeter = (boostMeter + dt * 0.34f).coerceAtMost(1f)
        }

        // Surface rolling resistance (mud & water challenge stock tires until upgraded!)
        when (bestSurface) {
            SurfaceType.MUD -> driveForce -= vTan * (3.25f / tireGripBonus)
            SurfaceType.WATER -> driveForce -= vTan * (1.35f / tireGripBonus.coerceAtMost(1.25f))
            else -> driveForce -= vTan * 0.16f
        }

        // Traction circle clamp proportional to normal load + tire grip (brake bite scales up strongly with upgrades)
        val brakeTractionBoost = if (brakePressed && vTan > 0.35f) 1.06f + 0.09f * (upgrades.brakes - 1) else 1f
        val maxTraction = max(28f, normalForce * 2.35f) * surfaceGrip * brakeTractionBoost
        driveForce = driveForce.coerceIn(-maxTraction, maxTraction)

        val driveFx = tanX * driveForce
        val driveFy = tanY * driveForce
        val normalTorque = (rx * fy - ry * fx).coerceIn(-16f, 16f)
        // Minimal drive-force pitch leverage (0.04x) so accelerating pulls the car UP hills instead of flipping backwards!
        val driveTorque = (rx * driveFy - ry * driveFx) * 0.04f

        fx += driveFx
        fy += driveFy

        val wheelTorque = normalTorque + driveTorque

        // Surface foley SFX
        if (abs(vTan) > 2.0f && bestSurface != SurfaceType.DIRT && bestSurface != SurfaceType.ROCK) {
            lastFoleyTimer -= dt
            if (lastFoleyTimer <= 0f) {
                lastFoleyTimer = 0.50f
                audioCallback?.onSurfaceFoley(bestSurface, abs(vTan))
                if (bestSurface == SurfaceType.MUD && rng.nextFloat() < 0.25f) {
                    triggerVoiceLine("Chhapaak!")
                }
            }
        }

        return WheelSolveResult(
            wx = wheelX,
            wy = wheelY,
            comp = comp,
            grounded = true,
            rpm = rpm,
            fx = fx,
            fy = fy,
            torque = wheelTorque
        )
    }

    private fun updateSecondaryMotion(dt: Float, chassisAx: Float, chassisAy: Float) {
        val headK = 68f
        val headC = 7.2f
        val targetLagX = (-chassisAx * 0.013f).coerceIn(-0.19f, 0.19f)
        val targetLagY = (-(chassisAy + 18.8f) * 0.008f).coerceIn(-0.14f, 0.14f)
        headLagVx += ((targetLagX - headLagX) * headK - headLagVx * headC) * dt
        headLagVy += ((targetLagY - headLagY) * headK - headLagVy * headC) * dt
        headLagX = (headLagX + headLagVx * dt).coerceIn(-0.22f, 0.22f)
        headLagY = (headLagY + headLagVy * dt).coerceIn(-0.18f, 0.18f)

        updateWheelAndHeadWorldPositions()

        scarfX[0] = headWorldX - cos(chassisAngle) * 0.14f
        scarfY[0] = headWorldY - 0.16f
        val windX = -max(1.8f, chassisVx * 0.45f) - (if (inWindZone) 5.0f else 0f)
        for (i in 1 until scarfX.size) {
            val prevX = scarfX[i - 1]
            val prevY = scarfY[i - 1]
            val flutter = sin(animTime * 16f + i * 1.4f) * 0.05f
            val tx = prevX + windX * 0.045f
            val ty = prevY + flutter - 0.02f
            scarfX[i] += (tx - scarfX[i]) * min(1f, dt * 18f)
            scarfY[i] += (ty - scarfY[i]) * min(1f, dt * 18f)
        }
    }

    private fun updateWheelAndHeadWorldPositions() {
        val cosA = cos(chassisAngle)
        val sinA = sin(chassisAngle)
        val localHeadX = -0.18f
        val localHeadY = 1.08f
        headWorldX = chassisX + (localHeadX + headLagX) * cosA - (localHeadY + headLagY) * sinA
        headWorldY = chassisY + (localHeadX + headLagX) * sinA + (localHeadY + headLagY) * cosA
    }

    private fun checkCrashConditions() {
        val normAngle = atan2(sin(chassisAngle), cos(chassisAngle))
        val tiltDeg = abs(normAngle * 180f / PI.toFloat())

        if (mode == GameMode.NO_FLIP_750M && tiltDeg > 90f) {
            triggerCrash(RunEndReason.TILT_FAILED)
            return
        }

        // Authentic HCR driver head collider against terrain (rolled past 98° or pinned upside down on ground)
        val headRadius = 0.28f
        val groundAtHead = terrain.getSurfaceHeightOnly(headWorldX)
        val groundAtChassis = terrain.getSurfaceHeightOnly(chassisX)
        val headHitGround = headWorldY - headRadius < groundAtHead && tiltDeg > 98f
        val pinnedUpsideDown = tiltDeg > 142f && (chassisY - groundAtChassis) < 1.12f && abs(chassisVy) < 1.8f
        if (headHitGround || pinnedUpsideDown) {
            triggerCrash(RunEndReason.CRASHED)
            return
        }

        // Rolling boulder collisions on Pahadi Ghaat
        for (i in terrain.boulders.indices) {
            val b = terrain.boulders[i]
            if (!b.active) continue
            val dxHead = headWorldX - b.x
            val dyHead = headWorldY - b.y
            if (dxHead * dxHead + dyHead * dyHead < (headRadius + b.radius) * (headRadius + b.radius)) {
                triggerCrash(RunEndReason.CRASHED)
                return
            }
            val dxBody = chassisX - b.x
            val dyBody = chassisY - b.y
            val bodyDistSq = dxBody * dxBody + dyBody * dyBody
            val minBodyDist = 1.18f + b.radius
            if (bodyDistSq < minBodyDist * minBodyDist && bodyDistSq > 0.001f) {
                val dist = sqrt(bodyDistSq)
                val nx = dxBody / dist
                val ny = dyBody / dist
                chassisVx += nx * 5.2f
                chassisVy += max(2.6f, ny * 5.6f)
                chassisOmega += 2.2f
                b.vx = -b.vx * 0.5f + 4.0f
                cameraShakeFrames = 6
                audioCallback?.onHardLanding()
            }
        }
    }

    private fun triggerCrash(reason: RunEndReason) {
        if (endReason != RunEndReason.NONE) return
        clearInputs()
        pendingFlips = 0
        endReason = reason
        hitStopTimer = 0.25f
        cameraShakeFrames = 8
        audioCallback?.onGameOver(crashed = true)
    }

    private fun checkPickups(viewportW: Float, viewportH: Float) {
        val pickupRadiusSq = 1.50f * 1.50f
        val ppm = computePixelsPerMeter(viewportW, viewportH)

        for (i in terrain.coins.indices) {
            val c = terrain.coins[i]
            if (c.collected) continue
            if (abs(c.x - chassisX) > 3.2f) continue
            val dx = c.x - chassisX
            val dy = c.y - chassisY
            if (dx * dx + dy * dy <= pickupRadiusSq) {
                c.collected = true
                runCoinsCollected += c.value
                coinStreak = (coinStreak + 1).coerceAtMost(12)
                coinStreakTimer = 1.1f
                boostMeter = (boostMeter + 0.03f).coerceAtMost(1f)
                audioCallback?.onCoinPickup(coinStreak)

                for (k in 0 until 6) {
                    val ang = rng.nextFloat() * 2f * PI.toFloat()
                    val spd = 2.0f + rng.nextFloat() * 3.5f
                    spawnParticle(
                        kind = ParticleKind.COIN_SPARKLE,
                        x = c.x,
                        y = c.y,
                        vx = cos(ang) * spd,
                        vy = sin(ang) * spd,
                        size = 0.14f + rng.nextFloat() * 0.1f,
                        maxAge = 0.42f
                    )
                }

                val fc = flyingCoins[flyingCoinCursor]
                flyingCoinCursor = (flyingCoinCursor + 1) % flyingCoins.size
                fc.active = true
                fc.value = c.value
                fc.progress = 0f
                fc.startScreenX = viewportW * 0.30f + (c.x - cameraX) * ppm
                fc.startScreenY = viewportH * 0.56f - (c.y - cameraY) * ppm
                spawnPopup(c.x, c.y + 0.65f, "+${c.value}", isPositive = true, isGold = true)
            }
        }

        for (i in terrain.fuelPickups.indices) {
            val f = terrain.fuelPickups[i]
            if (f.collected) continue
            if (abs(f.x - chassisX) > 3.2f) continue
            val dx = f.x - chassisX
            val dy = f.y - chassisY
            if (dx * dx + dy * dy <= 1.65f * 1.65f) {
                f.collected = true
                val fuelFrac = fuelRemaining / maxFuelSeconds
                val isNearMiss = fuelFrac < 0.05f || isOutOfFuelCountdown
                fuelRemaining = maxFuelSeconds
                isOutOfFuelCountdown = false
                outOfFuelTimer = 0f
                fuelGreenPulse = 1f
                audioCallback?.onFuelPickup(isNearMiss)
                spawnPopup(f.x, f.y + 1.1f, "FUEL FULL!", isPositive = true, isGold = false)
                if (isNearMiss) {
                    triggerVoiceLine("Bach gaye guru!", force = true)
                    airtimeBonusTotal += 75
                    spawnFlyingCoinBurst(count = 2, valuePerCoin = 25)
                    spawnPopup(chassisX, chassisY + 1.8f, "+75 COINS CLOSE SAVE!", isPositive = true, isGold = true)
                }
            }
        }
    }

    private fun updateFuelAndModes(dt: Float) {
        when (mode) {
            GameMode.SPRINT_500M -> {
                if (maxDistanceMeters >= 500) {
                    challengeBonusTotal = mode.rewardCoins
                    endReason = RunEndReason.CHALLENGE_COMPLETE
                    milestoneBannerText = "500m SPRINT WON! +500 COINS"
                    milestoneBannerTimer = 2.5f
                    audioCallback?.onFlipOrMilestone()
                    triggerVoiceLine("Chak de! Jeet gaye!", force = true)
                    return
                }
                if (elapsedSeconds >= 40f) {
                    endReason = RunEndReason.TIME_UP
                    audioCallback?.onGameOver(crashed = false)
                    return
                }
            }
            GameMode.NO_FLIP_750M -> {
                if (maxDistanceMeters >= 750) {
                    challengeBonusTotal = mode.rewardCoins
                    endReason = RunEndReason.CHALLENGE_COMPLETE
                    milestoneBannerText = "750m NO-FLIP WON! +750 COINS"
                    milestoneBannerTimer = 2.5f
                    audioCallback?.onFlipOrMilestone()
                    triggerVoiceLine("Kya balance hai guru!", force = true)
                    return
                }
            }
            else -> Unit
        }

        val drainRate = 0.82f + if (gasPressed) 0.64f else 0f
        if (!isOutOfFuelCountdown) {
            fuelRemaining = (fuelRemaining - drainRate * dt).coerceAtLeast(0f)
            val frac = fuelRemaining / maxFuelSeconds
            if (frac < 0.20f && frac > 0f) {
                lowFuelBeepTimer -= dt
                if (lowFuelBeepTimer <= 0f) {
                    lowFuelBeepTimer = 0.65f
                    audioCallback?.onLowFuelBeep()
                }
            }
            if (fuelRemaining <= 0f) {
                isOutOfFuelCountdown = true
                outOfFuelTimer = 3.0f
                triggerVoiceLine("Petrol khatam!", force = true)
            }
        } else {
            outOfFuelTimer = (outOfFuelTimer - dt).coerceAtLeast(0f)
            val cameToStop = (rearGrounded || frontGrounded) && abs(chassisVx) < 0.35f && abs(chassisVy) < 0.45f && outOfFuelTimer < 2.15f
            if (outOfFuelTimer <= 0f || cameToStop) {
                clearInputs()
                endReason = RunEndReason.OUT_OF_FUEL
                audioCallback?.onGameOver(crashed = false)
            }
        }
    }

    private fun updateVfxEmitters(dt: Float) {
        val cosA = cos(chassisAngle)
        val sinA = sin(chassisAngle)

        // Rear car tailpipe exhaust smoke / nitro flames
        exhaustEmitTimer -= dt
        val smokeInterval = if (gasPressed) 0.06f else 0.24f
        if (exhaustEmitTimer <= 0f && !isOutOfFuelCountdown) {
            exhaustEmitTimer = smokeInterval
            val localExX = -1.62f
            val localExY = -0.14f
            val exX = chassisX + localExX * cosA - localExY * sinA
            val exY = chassisY + localExX * sinA + localExY * cosA
            if (nitroTimeLeft > 0f) {
                spawnParticle(
                    kind = ParticleKind.NITRO_FLAME,
                    x = exX,
                    y = exY,
                    vx = chassisVx * 0.2f - cosA * 7.2f,
                    vy = chassisVy * 0.2f - sinA * 7.2f + (rng.nextFloat() - 0.5f) * 1.4f,
                    size = 0.34f,
                    maxAge = 0.22f
                )
            } else {
                spawnParticle(
                    kind = ParticleKind.SMOKE,
                    x = exX,
                    y = exY,
                    vx = chassisVx * 0.15f - cosA * (if (gasPressed) 2.2f else 0.9f),
                    vy = 0.65f + (if (gasPressed) 0.7f else 0f),
                    size = if (gasPressed) 0.18f else 0.11f,
                    maxAge = 0.52f
                )
            }
        }

        // Low fuel (<20%) hood steam
        if ((fuelRemaining / maxFuelSeconds) < 0.20f) {
            steamEmitTimer -= dt
            if (steamEmitTimer <= 0f) {
                steamEmitTimer = 0.11f
                val hoodX = chassisX + 1.05f * cosA - 0.44f * sinA
                val hoodY = chassisY + 1.05f * sinA + 0.44f * cosA
                spawnParticle(
                    kind = ParticleKind.STEAM,
                    x = hoodX,
                    y = hoodY,
                    vx = chassisVx * 0.25f + (rng.nextFloat() - 0.5f) * 0.7f,
                    vy = 1.9f + rng.nextFloat() * 0.8f,
                    size = 0.20f,
                    maxAge = 0.55f
                )
            }
        }

        // Wheel spray particles (dirt, water, mud)
        dustEmitTimer -= dt
        val speedAbs = abs(chassisVx)
        if (dustEmitTimer <= 0f && (speedAbs > 1.4f || (gasPressed && (rearGrounded || frontGrounded)))) {
            dustEmitTimer = (0.13f / max(1f, speedAbs * 0.35f)).coerceIn(0.025f, 0.11f)
            if (rearGrounded) emitWheelParticle(rearWheelX, rearWheelY - vehicle.rearWheelRadius, rearSurface, rearWheelRpm)
            if (frontGrounded) emitWheelParticle(frontWheelX, frontWheelY - vehicle.frontWheelRadius, frontSurface, frontWheelRpm)
        }
    }

    private fun emitWheelParticle(wx: Float, wy: Float, surface: SurfaceType, rpm: Float) {
        val kind = when (surface) {
            SurfaceType.MUD -> ParticleKind.MUD
            SurfaceType.WATER -> ParticleKind.WATER
            else -> ParticleKind.DUST
        }
        val kickBack = -rpm * 0.26f
        spawnParticle(
            kind = kind,
            x = wx - 0.15f,
            y = wy + 0.06f,
            vx = kickBack + (rng.nextFloat() - 0.5f) * 1.7f,
            vy = (if (kind == ParticleKind.WATER) 3.5f else 1.8f) + rng.nextFloat() * 2.0f,
            size = when (kind) {
                ParticleKind.MUD -> 0.18f + rng.nextFloat() * 0.12f
                ParticleKind.WATER -> 0.13f + rng.nextFloat() * 0.08f
                else -> 0.22f + rng.nextFloat() * 0.16f
            },
            maxAge = if (kind == ParticleKind.WATER) 0.42f else 0.55f
        )
    }

    private fun spawnHardLandingBurst(cx: Float, cy: Float) {
        for (i in 0 until 14) {
            val ang = (i.toFloat() / 14f) * PI.toFloat()
            val spd = 2.6f + rng.nextFloat() * 4.5f
            val isSpark = i % 3 == 0
            spawnParticle(
                kind = if (isSpark) ParticleKind.SPARK else ParticleKind.DUST,
                x = cx + (rng.nextFloat() - 0.5f) * 1.2f,
                y = cy + 0.1f,
                vx = cos(ang) * spd,
                vy = sin(ang) * spd + 1.0f,
                size = if (isSpark) 0.12f else 0.25f,
                maxAge = if (isSpark) 0.35f else 0.55f
            )
        }
    }

    private fun spawnParticle(
        kind: ParticleKind,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        size: Float,
        maxAge: Float
    ) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        p.active = true
        p.kind = kind
        p.x = x
        p.y = y
        p.vx = vx
        p.vy = vy
        p.size = size
        p.age = 0f
        p.maxAge = maxAge
        p.alpha = 1f
    }

    private fun spawnPopup(x: Float, y: Float, text: String, isPositive: Boolean, isGold: Boolean) {
        val pop = popups[popupCursor]
        popupCursor = (popupCursor + 1) % popups.size
        pop.active = true
        pop.worldX = x
        pop.worldY = y
        pop.text = text
        pop.isPositive = isPositive
        pop.isGold = isGold
        pop.age = 0f
        pop.maxAge = 1.25f
    }

    private fun spawnFlyingCoinBurst(count: Int, valuePerCoin: Int) {
        val ppm = computePixelsPerMeter(lastViewportW, lastViewportH)
        val baseX = lastViewportW * 0.30f + (chassisX - cameraX) * ppm
        val baseY = lastViewportH * 0.56f - (chassisY + 0.8f - cameraY) * ppm
        for (i in 0 until count) {
            val fc = flyingCoins[flyingCoinCursor]
            flyingCoinCursor = (flyingCoinCursor + 1) % flyingCoins.size
            fc.active = true
            fc.value = valuePerCoin
            fc.progress = -(i * 0.06f)
            fc.startScreenX = baseX + (rng.nextFloat() - 0.5f) * 90f
            fc.startScreenY = baseY + (rng.nextFloat() - 0.5f) * 60f
        }
    }

    private fun triggerVoiceLine(line: String, force: Boolean = false) {
        if (!force && (elapsedSeconds - lastVoiceTimestamp) < 5.5f) return
        lastVoiceTimestamp = elapsedSeconds
        voiceLineText = line
        voiceLineTimer = 2.2f
        audioCallback?.onVoiceLine(line)
    }

    private fun stepParticlesAndPopups(dt: Float) {
        for (i in particles.indices) {
            val p = particles[i]
            if (!p.active) continue
            p.age += dt
            if (p.age >= p.maxAge) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            when (p.kind) {
                ParticleKind.SMOKE, ParticleKind.STEAM -> {
                    p.size += dt * 0.44f
                    p.vx *= 0.96f
                }
                ParticleKind.MUD, ParticleKind.WATER, ParticleKind.SPARK -> {
                    p.vy -= 14.5f * dt
                }
                ParticleKind.DUST -> {
                    p.size += dt * 0.35f
                    p.vy -= 2.2f * dt
                }
                else -> Unit
            }
            p.alpha = (1f - p.age / p.maxAge).coerceIn(0f, 1f)
        }

        for (i in popups.indices) {
            val pop = popups[i]
            if (!pop.active) continue
            pop.age += dt
            pop.worldY += dt * 1.45f
            if (pop.age >= pop.maxAge) pop.active = false
        }

        for (i in flyingCoins.indices) {
            val fc = flyingCoins[i]
            if (!fc.active) continue
            fc.progress += dt * 2.3f
            if (fc.progress >= 1f) fc.active = false
        }
    }

    private fun updateCameraShake() {
        if (cameraShakeFrames > 0) {
            cameraShakeFrames--
            val mag = 0.22f * (cameraShakeFrames / 6f).coerceAtLeast(0.25f)
            cameraShakeX = (rng.nextFloat() - 0.5f) * 2f * mag
            cameraShakeY = (rng.nextFloat() - 0.5f) * 2f * mag
        } else {
            cameraShakeX = 0f
            cameraShakeY = 0f
        }
    }

    private fun finalizeRunSummary() {
        if (runSummary != null) return
        val distanceBonus = (maxDistanceMeters * 0.45f).toInt().coerceAtLeast(if (maxDistanceMeters > 15) 45 else 15)
        val total = runCoinsCollected + distanceBonus + flipBonusTotal + airtimeBonusTotal + milestoneBonusTotal + challengeBonusTotal
        val isNewBest = when (mode) {
            GameMode.ENDLESS, GameMode.SINGLE_TANK, GameMode.NO_FLIP_750M -> maxDistanceMeters > initialBestMeters
            GameMode.SPRINT_500M -> endReason == RunEndReason.CHALLENGE_COMPLETE
        }
        runSummary = RunSummary(
            distanceMeters = maxDistanceMeters,
            isNewBest = isNewBest,
            coinsCollected = runCoinsCollected + distanceBonus,
            flipCount = flipCount,
            flipBonus = flipBonusTotal,
            airtimeBonus = airtimeBonusTotal,
            milestoneBonus = milestoneBonusTotal,
            challengeBonus = challengeBonusTotal,
            totalEarned = total,
            endReason = endReason,
            elapsedSeconds = elapsedSeconds,
            mode = mode,
            map = map
        )
    }

    fun computePixelsPerMeter(viewportW: Float, viewportH: Float): Float {
        val baseSpanMeters = if (viewportW > viewportH) 22.0f else 13.8f
        return (viewportW / baseSpanMeters) * cameraZoom
    }

    fun snapshotHud(): HudSnapshot {
        val normAngle = atan2(sin(chassisAngle), cos(chassisAngle))
        val tiltDeg = normAngle * 180f / PI.toFloat()
        val fuelFrac = (fuelRemaining / maxFuelSeconds).coerceIn(0f, 1f)
        val earnedInRun = runCoinsCollected + flipBonusTotal + airtimeBonusTotal + milestoneBonusTotal + challengeBonusTotal
        return HudSnapshot(
            distanceMeters = maxDistanceMeters,
            bestMeters = max(initialBestMeters, maxDistanceMeters),
            fuelFraction = fuelFrac,
            isLowFuel = fuelFrac < 0.20f,
            outOfFuelCountdown = if (isOutOfFuelCountdown) outOfFuelTimer else 0f,
            runCoins = earnedInRun,
            totalDisplayCoins = basePlayerCoins + earnedInRun,
            boostFraction = boostMeter,
            isNitroActive = nitroTimeLeft > 0f,
            speedKmh = (abs(chassisVx) * 3.6f).toInt(),
            tiltDegrees = tiltDeg,
            elapsedSeconds = elapsedSeconds,
            sprintRemainingSeconds = (40f - elapsedSeconds).coerceAtLeast(0f),
            milestoneBannerText = milestoneBannerText,
            voiceLineText = voiceLineText,
            isCrashed = endReason == RunEndReason.CRASHED,
            isPaused = isPaused,
            runSummary = if (showSummaryCard) runSummary else null
        )
    }
}
