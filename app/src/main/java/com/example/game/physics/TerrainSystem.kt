package com.example.game.physics

import com.example.game.model.GameMap
import com.example.game.model.GameMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class SurfaceType {
    DIRT,
    MUD,
    WATER,
    BAMBOO_BRIDGE,
    SPEED_BREAKER,
    ROCK,
    BOOST_RAMP
}

data class TerrainZone(
    val startX: Float,
    val endX: Float,
    val surfaceType: SurfaceType,
    val isLowGravityWind: Boolean = false,
    val bridgeIndex: Int = -1
)

class BambooBridge(
    val startX: Float,
    val endX: Float,
    val startY: Float,
    val endY: Float,
    val plankCount: Int = 11
) {
    val sagOffsets = FloatArray(plankCount)
    val sagVelocities = FloatArray(plankCount)

    fun reset() {
        sagOffsets.fill(0f)
        sagVelocities.fill(0f)
    }

    fun applyWheelLoad(worldX: Float, load: Float) {
        val t = ((worldX - startX) / (endX - startX)).coerceIn(0f, 1f)
        val idx = (t * (plankCount - 1)).toInt().coerceIn(0, plankCount - 1)
        val edgeWeight = sin(t * PI.toFloat()).coerceAtLeast(0.15f)
        sagVelocities[idx] -= load * edgeWeight
        if (idx > 0) sagVelocities[idx - 1] -= load * edgeWeight * 0.45f
        if (idx < plankCount - 1) sagVelocities[idx + 1] -= load * edgeWeight * 0.45f
    }

    fun step(dt: Float) {
        val springK = 38f
        val damping = 6.2f
        for (i in 1 until plankCount - 1) {
            val neighborAvg = 0.5f * (sagOffsets[i - 1] + sagOffsets[i + 1])
            val force = -springK * sagOffsets[i] + 24f * (neighborAvg - sagOffsets[i]) - damping * sagVelocities[i]
            sagVelocities[i] += force * dt
            sagOffsets[i] = (sagOffsets[i] + sagVelocities[i] * dt).coerceIn(-0.85f, 0.28f)
        }
        sagOffsets[0] = 0f
        sagOffsets[plankCount - 1] = 0f
    }

    fun heightAt(worldX: Float): Float {
        val t = ((worldX - startX) / (endX - startX)).coerceIn(0f, 1f)
        val baseY = startY + (endY - startY) * t
        val exact = t * (plankCount - 1)
        val i0 = exact.toInt().coerceIn(0, plankCount - 2)
        val frac = exact - i0
        val sag = sagOffsets[i0] * (1f - frac) + sagOffsets[i0 + 1] * frac
        val catenary = -0.24f * sin(t * PI.toFloat())
        return baseY + catenary + sag
    }
}

class RollingBoulder(
    val triggerX: Float,
    val spawnX: Float,
    val radius: Float = 0.72f
) {
    var x: Float = spawnX
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var angle: Float = 0f
    var active: Boolean = false
    var triggered: Boolean = false

    fun reset(terrainHeight: Float) {
        x = spawnX
        y = terrainHeight + radius
        vx = 0f
        vy = 0f
        angle = 0f
        active = false
        triggered = false
    }
}

class CoinPickup(
    var x: Float = 0f,
    var y: Float = 0f,
    var value: Int = 5,
    var collected: Boolean = false
)

class FuelPickup(
    var x: Float = 0f,
    var y: Float = 0f,
    var collected: Boolean = false
)

enum class RoadsidePropType {
    CHAI_TAPRI,
    SAMOSA_STALL,
    KIRANA_SHOP,
    PUNCTURE_SHOP,
    FRUIT_THELA,
    PAHADI_CHAI_MAGGI,
    GRAZING_COW,
    PAINTED_TRUCK,
    MILESTONE_STONE,
    QUARRY_SIGN,
    PRAYER_FLAGS
}

data class RoadsideProp(
    val x: Float,
    val type: RoadsidePropType,
    val label: String = ""
)

class TerrainSample {
    var height: Float = 0f
    var slope: Float = 0f
    var normalX: Float = 0f
    var normalY: Float = 1f
    var surfaceType: SurfaceType = SurfaceType.DIRT
    var inWindZone: Boolean = false
    var bridgeIndex: Int = -1
}

class TerrainSystem(
    val map: GameMap,
    val mode: GameMode
) {
    val zones = ArrayList<TerrainZone>(128)
    val bridges = ArrayList<BambooBridge>(24)
    val boulders = ArrayList<RollingBoulder>(28)
    val coins = ArrayList<CoinPickup>(900)
    val fuelPickups = ArrayList<FuelPickup>(64)
    val roadsideProps = ArrayList<RoadsideProp>(160)

    private var generatedUpToX = 0f
    private var nextFuelX = 122f
    private var nextFeatureX = 36f
    private var nextCoinClusterX = 16f
    private var nextPropX = 14f
    private var nextMilestoneM = 500
    private var featureCounter = 0
    private var shopCounter = 0

    init {
        reset()
    }

    fun reset() {
        zones.clear()
        bridges.clear()
        boulders.clear()
        coins.clear()
        fuelPickups.clear()
        roadsideProps.clear()

        generatedUpToX = 0f
        nextFuelX = 122f
        nextFeatureX = 36f
        nextCoinClusterX = 16f
        nextPropX = 16f
        nextMilestoneM = 500
        featureCounter = 0
        shopCounter = 0

        // Lively start area tailored to the selected track biome!
        when (map) {
            GameMap.GAON_SADAK -> {
                roadsideProps.add(RoadsideProp(2.6f, RoadsidePropType.CHAI_TAPRI, "SHARMA CHAI"))
                roadsideProps.add(RoadsideProp(11.5f, RoadsidePropType.SAMOSA_STALL, "SAMOSA"))
                roadsideProps.add(RoadsideProp(20.5f, RoadsidePropType.KIRANA_SHOP, "KIRANA"))
                roadsideProps.add(RoadsideProp(31.0f, RoadsidePropType.FRUIT_THELA, "TAZA PHAL"))
            }
            GameMap.PAHADI_GHAAT -> {
                roadsideProps.add(RoadsideProp(3.2f, RoadsidePropType.PAHADI_CHAI_MAGGI, "CHAI MAGGI"))
                roadsideProps.add(RoadsideProp(13.0f, RoadsidePropType.QUARRY_SIGN, "DANGER"))
                roadsideProps.add(RoadsideProp(22.0f, RoadsidePropType.PRAYER_FLAGS))
            }
            GameMap.HIMALAYAN_RIDGE -> {
                roadsideProps.add(RoadsideProp(3.0f, RoadsidePropType.PAHADI_CHAI_MAGGI, "HIMALAYA CHAI"))
                roadsideProps.add(RoadsideProp(12.0f, RoadsidePropType.PRAYER_FLAGS))
                roadsideProps.add(RoadsideProp(21.5f, RoadsidePropType.QUARRY_SIGN, "4500m PASS"))
            }
        }

        ensureGenerated(440f)
    }

    fun ensureGenerated(targetX: Float) {
        if (targetX <= generatedUpToX) return
        val endGen = targetX + 190f

        // Generate challenging obstacles closely spaced so tracks demand real skill!
        while (nextFeatureX < endGen) {
            generateFeatureAt(nextFeatureX)
            featureCounter++
            nextFeatureX += when (map) {
                GameMap.GAON_SADAK -> 29f + (featureCounter % 3) * 9f
                GameMap.PAHADI_GHAAT -> 31f + (featureCounter % 3) * 9f
                GameMap.HIMALAYAN_RIDGE -> 30f + (featureCounter % 3) * 8f
            }
        }

        // Fuel jerricans spaced dynamically (stretching steadily so fuel tank upgrades matter!)
        if (mode != GameMode.SINGLE_TANK) {
            while (nextFuelX < endGen) {
                val fy = getSurfaceHeightOnly(nextFuelX) + 0.90f
                fuelPickups.add(FuelPickup(nextFuelX, fy, false))
                val distScale = min(56f, (nextFuelX / 1150f) * 42f)
                val jitter = ((nextFuelX.toInt() * 37) % 24).toFloat()
                nextFuelX += 126f + distScale + jitter
            }
        }

        // Coin arcs placed on hill crests, jumps, and risky climbs
        while (nextCoinClusterX < endGen) {
            val count = 5 + ((nextCoinClusterX.toInt() / 17) % 3)
            val spacing = 2.0f
            val baseVal = when {
                nextCoinClusterX > 550f && (nextCoinClusterX.toInt() % 3 == 0) -> 100
                nextCoinClusterX > 180f && (nextCoinClusterX.toInt() % 2 == 0) -> 25
                else -> 5
            }
            val arcLift = if ((nextCoinClusterX.toInt() / 23) % 2 == 0) 1.45f else 0f
            for (i in 0 until count) {
                val cx = nextCoinClusterX + i * spacing
                val t = i.toFloat() / max(1, count - 1)
                val lift = 0.78f + arcLift * sin(t * PI.toFloat())
                val cy = getSurfaceHeightOnly(cx) + lift
                val coinVal = if (i == count / 2 && baseVal == 5 && nextCoinClusterX > 80f) 25 else baseVal
                coins.add(CoinPickup(cx, cy, coinVal, false))
            }
            nextCoinClusterX += 22f + ((nextCoinClusterX.toInt() * 13) % 12)
        }

        // Milestone stones every 500m
        while (6f + nextMilestoneM < endGen) {
            roadsideProps.add(
                RoadsideProp(
                    x = 6f + nextMilestoneM,
                    type = RoadsidePropType.MILESTONE_STONE,
                    label = "${nextMilestoneM}m"
                )
            )
            nextMilestoneM += 500
        }

        // Rich roadside Chai Shops, Street Shops, Fruit Carts, Puncture Shops & Village Life!
        while (nextPropX < endGen) {
            nextPropX += if (map == GameMap.GAON_SADAK) {
                20f + ((nextPropX.toInt() * 17) % 18)
            } else {
                28f + ((nextPropX.toInt() * 19) % 22)
            }

            // Avoid placing shops directly in the middle of a bamboo bridge gully or water stream
            if (isUnsafeForShop(nextPropX)) continue

            shopCounter++
            when (map) {
                GameMap.GAON_SADAK -> {
                    val prop = when (shopCounter % 8) {
                        0 -> RoadsideProp(nextPropX, RoadsidePropType.CHAI_TAPRI, "GARAM CHAI")
                        1 -> RoadsideProp(nextPropX, RoadsidePropType.SAMOSA_STALL, "SAMOSA")
                        2 -> RoadsideProp(nextPropX, RoadsidePropType.KIRANA_SHOP, "KIRANA")
                        3 -> RoadsideProp(nextPropX, RoadsidePropType.FRUIT_THELA, "SABZI")
                        4 -> RoadsideProp(nextPropX, RoadsidePropType.PUNCTURE_SHOP, "TYRE SHOP")
                        5 -> RoadsideProp(nextPropX, RoadsidePropType.CHAI_TAPRI, "CHAI TAPRI")
                        6 -> RoadsideProp(nextPropX, RoadsidePropType.PAINTED_TRUCK, "HORN OK")
                        else -> RoadsideProp(nextPropX, RoadsidePropType.GRAZING_COW)
                    }
                    roadsideProps.add(prop)
                }
                GameMap.PAHADI_GHAAT -> {
                    val prop = when (shopCounter % 5) {
                        0 -> RoadsideProp(nextPropX, RoadsidePropType.PAHADI_CHAI_MAGGI, "CHAI MAGGI")
                        1 -> RoadsideProp(nextPropX, RoadsidePropType.PRAYER_FLAGS)
                        2 -> RoadsideProp(nextPropX, RoadsidePropType.CHAI_TAPRI, "PAHADI CHAI")
                        3 -> RoadsideProp(nextPropX, RoadsidePropType.QUARRY_SIGN, "STEEP!")
                        else -> RoadsideProp(nextPropX, RoadsidePropType.PUNCTURE_SHOP, "AIR & TYRE")
                    }
                    roadsideProps.add(prop)
                }
                GameMap.HIMALAYAN_RIDGE -> {
                    val prop = when (shopCounter % 5) {
                        0 -> RoadsideProp(nextPropX, RoadsidePropType.PRAYER_FLAGS)
                        1 -> RoadsideProp(nextPropX, RoadsidePropType.PAHADI_CHAI_MAGGI, "SNOW CHAI")
                        2 -> RoadsideProp(nextPropX, RoadsidePropType.QUARRY_SIGN, "CLIFF!")
                        3 -> RoadsideProp(nextPropX, RoadsidePropType.PRAYER_FLAGS)
                        else -> RoadsideProp(nextPropX, RoadsidePropType.PUNCTURE_SHOP, "BASE CAMP")
                    }
                    roadsideProps.add(prop)
                }
            }
        }

        generatedUpToX = endGen
    }

    private fun isUnsafeForShop(x: Float): Boolean {
        for (i in zones.indices) {
            val z = zones[i]
            if (x in (z.startX - 1.5f)..(z.endX + 1.5f) &&
                (z.surfaceType == SurfaceType.BAMBOO_BRIDGE || z.surfaceType == SurfaceType.WATER || z.surfaceType == SurfaceType.BOOST_RAMP)
            ) {
                return true
            }
        }
        return false
    }

    private fun generateFeatureAt(startX: Float) {
        when (map) {
            GameMap.GAON_SADAK -> {
                when (featureCounter % 4) {
                    0 -> zones.add(TerrainZone(startX, startX + 6.4f, SurfaceType.SPEED_BREAKER))
                    1 -> zones.add(TerrainZone(startX, startX + 14.5f, SurfaceType.MUD))
                    2 -> zones.add(TerrainZone(startX, startX + 11.5f, SurfaceType.WATER))
                    3 -> {
                        val endX = startX + 15.5f
                        val y0 = rawBaseTerrain(startX)
                        val y1 = rawBaseTerrain(endX)
                        val bridgeIdx = bridges.size
                        bridges.add(BambooBridge(startX, endX, y0, y1, plankCount = 11))
                        zones.add(TerrainZone(startX, endX, SurfaceType.BAMBOO_BRIDGE, bridgeIndex = bridgeIdx))
                    }
                }
            }
            GameMap.PAHADI_GHAAT -> {
                when (featureCounter % 4) {
                    0 -> zones.add(TerrainZone(startX, startX + 13.0f, SurfaceType.MUD))
                    1 -> zones.add(TerrainZone(startX, startX + 8.8f, SurfaceType.BOOST_RAMP))
                    2 -> {
                        val spawnX = startX + 24f
                        val b = RollingBoulder(triggerX = startX - 5f, spawnX = spawnX, radius = 0.76f)
                        b.reset(rawBaseTerrain(spawnX))
                        boulders.add(b)
                    }
                    3 -> zones.add(TerrainZone(startX, startX + 24.0f, SurfaceType.ROCK, isLowGravityWind = true))
                }
            }
            GameMap.HIMALAYAN_RIDGE -> {
                // Combines rocky gorge bridges, turbo cliff launches, heavy avalanche boulders & high-altitude wind!
                when (featureCounter % 4) {
                    0 -> zones.add(TerrainZone(startX, startX + 9.0f, SurfaceType.BOOST_RAMP))
                    1 -> {
                        val spawnX = startX + 23f
                        val b = RollingBoulder(triggerX = startX - 6f, spawnX = spawnX, radius = 0.84f)
                        b.reset(rawBaseTerrain(spawnX))
                        boulders.add(b)
                    }
                    2 -> zones.add(TerrainZone(startX, startX + 26.0f, SurfaceType.ROCK, isLowGravityWind = true))
                    3 -> {
                        val endX = startX + 16.0f
                        val y0 = rawBaseTerrain(startX)
                        val y1 = rawBaseTerrain(endX)
                        val bridgeIdx = bridges.size
                        bridges.add(BambooBridge(startX, endX, y0, y1, plankCount = 11))
                        zones.add(TerrainZone(startX, endX, SurfaceType.BAMBOO_BRIDGE, bridgeIndex = bridgeIdx))
                    }
                }
            }
        }
    }

    fun stepDynamicElements(dt: Float, vehicleX: Float) {
        for (i in bridges.indices) {
            bridges[i].step(dt)
        }
        val sample = TerrainSample()
        for (i in boulders.indices) {
            val b = boulders[i]
            if (!b.triggered && vehicleX >= b.triggerX) {
                b.triggered = true
                b.active = true
                b.vx = -6.5f
            }
            if (b.active) {
                if (abs(b.x - vehicleX) > 75f) {
                    b.active = false
                    continue
                }
                b.vy -= 20.5f * dt
                b.x += b.vx * dt
                b.y += b.vy * dt
                sampleTerrain(b.x, sample)
                val minY = sample.height + b.radius
                if (b.y < minY) {
                    b.y = minY
                    if (b.vy < 0f) b.vy = -b.vy * 0.34f
                    val slopeAccel = -18.0f * sample.slope - 3.6f
                    b.vx = (b.vx + slopeAccel * dt).coerceIn(-15.5f, 6.5f)
                }
                b.angle -= (b.vx / b.radius) * dt
            }
        }
    }

    /**
     * Challenging Hill Climb Racing-style elevation profile!
     * Features real rhythm: punchy rollers, sudden steep 42–52° climbs, sharp jump crests,
     * double-dip valleys, and escalating mountain difficulty every 150m!
     */
    fun rawBaseTerrain(x: Float): Float {
        if (x <= 0f) return 0f
        // Brief flat start zone for first 14m, then smoothly ramps into medium-challenging hills!
        val introBlend = ((x - 8f) / 18f).coerceIn(0f, 1f)
        // Escalating medium-to-hard challenge multiplier (reaches ~2.45x on deep runs!)
        val difficulty = 1.08f + min(1.38f, x / 620f)

        return when (map) {
            GameMap.GAON_SADAK -> {
                val bigHills = sin(x * 0.066f) * 2.25f * difficulty
                val sharpCrests = sin(x * 0.165f + 0.9f) * 0.90f * difficulty
                val valleyWaves = cos(x * 0.032f - 0.6f) * 2.65f * difficulty
                val bumpyRuts = sin(x * 0.38f) * 0.22f * min(1.45f, difficulty)
                val challengeHillPhase = sin(x * 0.062f - 1.2f)
                val steepPeak = if (challengeHillPhase > 0.36f) {
                    val u = (challengeHillPhase - 0.36f) / 0.64f
                    u * u * 2.35f * min(1.48f, difficulty)
                } else 0f

                introBlend * (bigHills + sharpCrests + valleyWaves + bumpyRuts + steepPeak)
            }
            GameMap.PAHADI_GHAAT -> {
                val netClimb = x * 0.068f
                val majorPeaks = sin(x * 0.072f) * 3.05f * difficulty
                val jaggedCrags = sin(x * 0.178f + 0.5f) * 1.42f * difficulty
                val rockBumps = cos(x * 0.40f + 1.8f) * 0.36f * min(1.50f, difficulty)
                val chasmDrop = sin(x * 0.028f) * 4.0f
                val ledge = sin(x * 0.115f) * cos(x * 0.23f) * 1.15f * difficulty
                introBlend * (netClimb + majorPeaks + jaggedCrags + rockBumps + chasmDrop + ledge)
            }
            GameMap.HIMALAYAN_RIDGE -> {
                // High-altitude extreme terrain: sharp twin-ridge climbs, rocky ledges & glacial plunges!
                val alpineAscent = x * 0.082f
                val summitWaves = sin(x * 0.062f + 0.4f) * 3.45f * difficulty
                val sharpRidges = cos(x * 0.175f - 0.7f) * 1.56f * difficulty
                val screeBumps = sin(x * 0.42f + 1.1f) * 0.40f * min(1.55f, difficulty)
                val glacierDip = cos(x * 0.030f) * 4.2f
                val rockStep = sin(x * 0.130f) * sin(x * 0.26f) * 1.35f * difficulty
                introBlend * (alpineAscent + summitWaves + sharpRidges + screeBumps + glacierDip + rockStep)
            }
        }
    }

    fun rawGroundHeight(x: Float): Float {
        var h = rawBaseTerrain(x)
        for (i in zones.indices) {
            val z = zones[i]
            if (x < z.startX || x > z.endX) continue
            val t = (x - z.startX) / (z.endX - z.startX)
            when (z.surfaceType) {
                SurfaceType.SPEED_BREAKER -> {
                    val wave = sin(t * 3f * PI.toFloat())
                    if (wave > 0f) {
                        h += wave * wave * 0.30f
                    }
                }
                SurfaceType.WATER -> {
                    h -= sin(t * PI.toFloat()) * 0.72f
                }
                SurfaceType.MUD -> {
                    h -= sin(t * PI.toFloat()) * 0.38f
                }
                SurfaceType.BAMBOO_BRIDGE -> {
                    h -= sin(t * PI.toFloat()) * 3.1f
                }
                SurfaceType.BOOST_RAMP -> {
                    val rampRise = if (t < 0.86f) {
                        val u = t / 0.86f
                        u * u * 2.55f
                    } else {
                        val u = (1f - t) / 0.14f
                        u * 2.55f
                    }
                    h += rampRise
                }
                else -> Unit
            }
        }
        return h
    }

    fun getSurfaceHeightOnly(x: Float): Float {
        for (i in zones.indices) {
            val z = zones[i]
            if (z.surfaceType == SurfaceType.BAMBOO_BRIDGE && x >= z.startX && x <= z.endX && z.bridgeIndex >= 0) {
                return bridges[z.bridgeIndex].heightAt(x)
            }
        }
        return rawGroundHeight(x)
    }

    fun sampleTerrain(x: Float, out: TerrainSample) {
        var surface = if (map == GameMap.GAON_SADAK) SurfaceType.DIRT else SurfaceType.ROCK
        var inWind = false
        var bridgeIdx = -1

        for (i in zones.indices) {
            val z = zones[i]
            if (x >= z.startX && x <= z.endX) {
                if (z.isLowGravityWind) {
                    inWind = true
                } else {
                    surface = z.surfaceType
                    bridgeIdx = z.bridgeIndex
                }
            }
        }

        val dx = 0.16f
        val yLeft = getSurfaceHeightOnly(x - dx)
        val yMid = getSurfaceHeightOnly(x)
        val yRight = getSurfaceHeightOnly(x + dx)
        val slope = (yRight - yLeft) / (2f * dx)
        val invLen = 1f / sqrt(1f + slope * slope)

        out.height = yMid
        out.slope = slope
        out.normalX = -slope * invLen
        out.normalY = invLen
        out.surfaceType = surface
        out.inWindZone = inWind
        out.bridgeIndex = bridgeIdx
    }
}
