package com.example.game.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.model.GameMap
import com.example.game.model.GraphicsQuality
import com.example.game.model.VehicleType
import com.example.game.physics.GameSimulation
import com.example.game.physics.ParticleKind
import com.example.game.physics.RoadsideProp
import com.example.game.physics.RoadsidePropType
import com.example.game.physics.SurfaceType
import com.example.game.render.VehicleRenderer.drawPreviewVehicle
import com.example.game.render.VehicleRenderer.drawSimulationVehicle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

object WorldRenderer {

    private val popupStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7f
        color = android.graphics.Color.rgb(24, 18, 14)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val popupFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val signTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    /**
     * Pure shiny metallic golden coin (zero bank/building emblem).
     */
    fun DrawScope.drawPureGoldenCoin(
        center: Offset,
        radius: Float,
        shimmerPhase: Float = 0f,
        isHighValue: Boolean = false
    ) {
        if (radius <= 1f) return
        val glowColor = if (isHighValue) Color(0x66FF9F1C) else Color(0x44FFD166)
        drawCircle(color = glowColor, radius = radius * 1.28f, center = center)

        // Outer metallic gold rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF3B0), Color(0xFFD48806), Color(0xFF8C4A00)),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius)
            ),
            radius = radius,
            center = center
        )

        // Main glossy golden coin face
        val innerR = radius * 0.84f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFCE0),
                    Color(0xFFFFD84D),
                    Color(0xFFF5A623),
                    Color(0xFFC67100)
                ),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.28f),
                radius = radius * 1.35f
            ),
            radius = innerR,
            center = center
        )

        // Subtle embossed inner ring (pure classic coin bezel)
        drawCircle(
            color = Color(0xAA9E5800),
            radius = radius * 0.68f,
            center = center,
            style = Stroke(width = (radius * 0.09f).coerceAtLeast(1.1f))
        )
        drawCircle(
            color = Color(0xAAFFF7C2),
            radius = radius * 0.63f,
            center = Offset(center.x - radius * 0.03f, center.y - radius * 0.03f),
            style = Stroke(width = (radius * 0.055f).coerceAtLeast(0.8f))
        )

        // Pure metallic specular highlight & tiny 4-point star glint
        drawCircle(
            color = Color(0xCCFFFFFF),
            radius = radius * 0.22f,
            center = Offset(center.x - radius * 0.26f, center.y - radius * 0.26f)
        )
        val starScale = 0.72f + 0.28f * sin(shimmerPhase)
        val starR = radius * 0.30f * starScale
        val sx = center.x + radius * 0.22f
        val sy = center.y - radius * 0.20f
        drawLine(
            color = Color(0xEEFFFDF0),
            start = Offset(sx - starR, sy),
            end = Offset(sx + starR, sy),
            strokeWidth = (radius * 0.09f).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xEEFFFDF0),
            start = Offset(sx, sy - starR),
            end = Offset(sx, sy + starR),
            strokeWidth = (radius * 0.09f).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )
    }

    fun DrawScope.drawGameWorld(
        sim: GameSimulation,
        quality: GraphicsQuality = GraphicsQuality.HIGH
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return

        val ppm = sim.computePixelsPerMeter(w, h)
        val anchorScreenX = w * 0.30f
        val anchorScreenY = h * 0.57f
        val camX = sim.cameraX + sim.cameraShakeX
        val camY = sim.cameraY + sim.cameraShakeY

        val worldToScreen: (Float, Float) -> Offset = { wx, wy ->
            Offset(
                x = anchorScreenX + (wx - camX) * ppm,
                y = anchorScreenY - (wy - camY) * ppm
            )
        }

        // 1. 4-Layer Parallax Background (featuring distant bazaar & street shops!)
        drawParallaxBackground(sim.map, camX, sim.animTime, quality)

        // 2. Wind / Low-Gravity zone ribbons
        drawWindZones(sim, worldToScreen, ppm)

        // 3. Roadside Chai Shops, Samosa Stalls, Kirana Stores, Tyre Shops, Fruit Thelas & Props
        val minVisX = camX - (anchorScreenX / ppm) - 7f
        val maxVisX = camX + ((w - anchorScreenX) / ppm) + 7f
        for (i in sim.terrain.roadsideProps.indices) {
            val prop = sim.terrain.roadsideProps[i]
            if (prop.x in minVisX..maxVisX) {
                val gy = sim.terrain.rawGroundHeight(prop.x)
                drawRoadsideProp(prop, worldToScreen(prop.x, gy), ppm, sim.animTime)
            }
        }

        // 4. Challenging Terrain, Speed-Breakers, Mud Pits, Streams, Boost Ramps & Sagging Bamboo Bridges
        drawTerrainAndObstacles(sim, minVisX, maxVisX, worldToScreen, ppm, quality)

        // 5. Rolling Quarry Boulders
        for (i in sim.terrain.boulders.indices) {
            val b = sim.terrain.boulders[i]
            if (b.x in (minVisX - 2f)..(maxVisX + 2f)) {
                drawRollingBoulder(worldToScreen(b.x, b.y), b.radius * ppm, b.angle)
            }
        }

        // 6. Spinning Coins & Red Fuel Jerricans
        drawCollectibles(sim, minVisX, maxVisX, worldToScreen, ppm)

        // 7. Flip glowing circular trail arc
        if (sim.flipTrailAlpha > 0.02f) {
            val vCenter = worldToScreen(sim.chassisX, sim.chassisY)
            drawArc(
                color = Color(0xFFFFD166).copy(alpha = sim.flipTrailAlpha * 0.85f),
                startAngle = (sim.animTime * 280f * sim.flipTrailDirection) % 360f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(vCenter.x - 1.9f * ppm, vCenter.y - 1.9f * ppm),
                size = Size(3.8f * ppm, 3.8f * ppm),
                style = Stroke(width = ppm * 0.14f, cap = StrokeCap.Round)
            )
        }

        // 8. Desi Hill Car + Suspension + Driver
        drawSimulationVehicle(sim, worldToScreen, ppm, quality)

        // 9. Pooled Particles
        drawParticles(sim, worldToScreen, ppm)

        // 9b. Atmospheric foreground drifting motes / mist / extra shine on HIGH & ULTRA
        if (quality >= GraphicsQuality.HIGH) {
            drawAtmosphericForeground(sim.map, camX, sim.animTime, quality)
        }

        // 10. Floating World Popups
        drawFloatingPopups(sim, worldToScreen, ppm)

        // 11. Screen-space Juice Overlays
        if (sim.airTime > 1.45f || sim.nitroTimeLeft > 0f) {
            drawSpeedLines(sim.animTime, isNitro = sim.nitroTimeLeft > 0f)
        }
        if (sim.fuelGreenPulse > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF2EC4B6).copy(alpha = sim.fuelGreenPulse * 0.42f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = max(w, h) * 0.72f
                )
            )
        }
        if (quality == GraphicsQuality.ULTRA) {
            drawUltraCinematicGrade(sim.map)
        }
        val hudCoinTarget = Offset(w - 92f, 128f)
        for (i in sim.flyingCoins.indices) {
            val fc = sim.flyingCoins[i]
            if (!fc.active || fc.progress < 0f) continue
            val t = fc.progress.coerceIn(0f, 1f)
            val ease = 1f - (1f - t) * (1f - t)
            val cx = fc.startScreenX + (hudCoinTarget.x - fc.startScreenX) * ease
            val cy = fc.startScreenY + (hudCoinTarget.y - fc.startScreenY) * ease - sin(t * PI.toFloat()) * 65f
            drawPureGoldenCoin(
                center = Offset(cx, cy),
                radius = 14f,
                shimmerPhase = sim.animTime * 8f + i,
                isHighValue = fc.value >= 50
            )
        }
    }

    /**
     * Animated live diorama for the Title Screen that previews the selected track biome!
     */
    fun DrawScope.drawTitleDiorama(
        selectedVehicle: VehicleType,
        selectedMap: GameMap = GameMap.GAON_SADAK,
        animTime: Float,
        quality: GraphicsQuality = GraphicsQuality.HIGH
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return

        drawParallaxBackground(selectedMap, camX = animTime * 1.4f, animTime = animTime, quality = quality)

        val isLandscape = w > h
        val groundY = if (isLandscape) h * 0.81f else h * 0.78f
        val ppm = if (isLandscape) {
            (h / 5.7f).coerceIn(34f, 68f)
        } else {
            (w / 11.5f).coerceIn(32f, 74f)
        }

        val roadPath = Path().apply {
            moveTo(0f, groundY)
            quadraticTo(w * 0.30f, groundY - ppm * 0.28f, w * 0.62f, groundY - ppm * 0.04f)
            quadraticTo(w * 0.85f, groundY + ppm * 0.14f, w, groundY - ppm * 0.10f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        val groundColors = when (selectedMap) {
            GameMap.GAON_SADAK -> listOf(Color(0xFFD0813D), Color(0xFF8A4B1F), Color(0xFF3E200D))
            GameMap.PAHADI_GHAAT -> listOf(Color(0xFF727A66), Color(0xFF474E47), Color(0xFF202424))
            GameMap.HIMALAYAN_RIDGE -> listOf(Color(0xFF6B92AE), Color(0xFF344A5E), Color(0xFF15202B))
        }
        val rimColor = when (selectedMap) {
            GameMap.GAON_SADAK -> Color(0xFF68B638)
            GameMap.PAHADI_GHAAT -> Color(0xFFA7B0A7)
            GameMap.HIMALAYAN_RIDGE -> Color(0xFFF3FAFF)
        }
        drawPath(
            roadPath,
            brush = Brush.verticalGradient(
                colors = groundColors,
                startY = groundY - ppm * 0.3f,
                endY = h
            )
        )

        // Subsurface HCR2 strata ribbon on Lobby hillcrest (MEDIUM+)
        if (quality >= GraphicsQuality.MEDIUM) {
            val strataPath = Path().apply {
                moveTo(0f, groundY + ppm * 0.42f)
                quadraticTo(w * 0.32f, groundY + ppm * 0.22f, w * 0.65f, groundY + ppm * 0.48f)
                quadraticTo(w * 0.85f, groundY + ppm * 0.58f, w, groundY + ppm * 0.36f)
            }
            val strataColor = when (selectedMap) {
                GameMap.GAON_SADAK -> Color(0x5558290E)
                GameMap.PAHADI_GHAAT -> Color(0x55242929)
                GameMap.HIMALAYAN_RIDGE -> Color(0x5590E0EF)
            }
            drawPath(strataPath, color = strataColor, style = Stroke(width = ppm * 0.28f, cap = StrokeCap.Round))
        }

        // Crisp rim shadow + biome surface crust
        val rimCurve = Path().apply {
            moveTo(0f, groundY)
            quadraticTo(w * 0.30f, groundY - ppm * 0.28f, w * 0.62f, groundY - ppm * 0.04f)
            quadraticTo(w * 0.85f, groundY + ppm * 0.14f, w, groundY - ppm * 0.10f)
        }
        drawPath(rimCurve, color = Color(0x55180C06), style = Stroke(width = ppm * 0.28f, cap = StrokeCap.Round))
        if (selectedMap == GameMap.HIMALAYAN_RIDGE) {
            drawPath(rimCurve, color = Color(0xFF90E0EF), style = Stroke(width = ppm * 0.24f, cap = StrokeCap.Round))
        }
        drawPath(rimCurve, color = rimColor, style = Stroke(width = ppm * 0.16f, cap = StrokeCap.Round))

        // Lush foreground grass blades / highway dashes / snow sparkles on HIGH+
        if (quality >= GraphicsQuality.HIGH) {
            val count = if (quality == GraphicsQuality.ULTRA) 18 else 11
            for (g in 0 until count) {
                val gx = (g + 0.4f) * (w / count)
                val gy = groundY - sin((gx / w) * PI.toFloat()) * ppm * 0.12f
                when (selectedMap) {
                    GameMap.GAON_SADAK -> {
                        drawLine(Color(0xFF8AC926), Offset(gx, gy), Offset(gx - 4f, gy - ppm * 0.22f), 3.2f, StrokeCap.Round)
                        drawLine(Color(0xFF5A9E2B), Offset(gx, gy), Offset(gx + 5f, gy - ppm * 0.18f), 3.0f, StrokeCap.Round)
                    }
                    GameMap.PAHADI_GHAAT -> {
                        if (g % 2 == 0) {
                            drawLine(Color(0xCCFFD166), Offset(gx - 10f, gy), Offset(gx + 10f, gy), 3.5f, StrokeCap.Round)
                        }
                    }
                    GameMap.HIMALAYAN_RIDGE -> {
                        drawCircle(Color(0xDDFFFFFF), 3.5f, Offset(gx, gy - 2f))
                    }
                }
            }
        }

        val propLeftX = if (isLandscape) w * 0.09f else w * 0.16f
        val propRightX = if (isLandscape) w * 0.46f else w * 0.81f

        if (selectedMap == GameMap.GAON_SADAK) {
            drawRoadsideProp(
                prop = RoadsideProp(0f, RoadsidePropType.SAMOSA_STALL, "SAMOSA"),
                basePos = Offset(propLeftX, groundY - ppm * 0.10f),
                ppm = ppm * 0.88f,
                animTime = animTime
            )
            drawRoadsideProp(
                prop = RoadsideProp(0f, RoadsidePropType.CHAI_TAPRI, "CHAI TAPRI"),
                basePos = Offset(propRightX, groundY - ppm * 0.10f),
                ppm = ppm * 0.94f,
                animTime = animTime
            )
        } else {
            drawRoadsideProp(
                prop = RoadsideProp(0f, RoadsidePropType.PRAYER_FLAGS),
                basePos = Offset(propLeftX, groundY - ppm * 0.10f),
                ppm = ppm * 0.92f,
                animTime = animTime
            )
            drawRoadsideProp(
                prop = RoadsideProp(
                    0f,
                    RoadsidePropType.PAHADI_CHAI_MAGGI,
                    if (selectedMap == GameMap.HIMALAYAN_RIDGE) "SNOW CHAI" else "CHAI MAGGI"
                ),
                basePos = Offset(propRightX, groundY - ppm * 0.10f),
                ppm = ppm * 0.94f,
                animTime = animTime
            )
        }

        // Idling shiny red Desi Hill Climber Car cleanly showcased on hero left-center hillcrest
        val vehBase = Offset(if (isLandscape) w * 0.275f else w * 0.44f, groundY - ppm * 0.12f)
        drawPreviewVehicle(
            vehicle = selectedVehicle,
            groundCenter = vehBase,
            ppm = ppm * 1.12f,
            animTime = animTime,
            quality = quality
        )

        // Subtle idling exhaust smoke puffs from car tailpipe
        val exOrigin = Offset(vehBase.x - ppm * 1.92f, vehBase.y - ppm * 0.86f)
        val puffCount = if (quality == GraphicsQuality.LOW) 2 else 4
        for (i in 0 until puffCount) {
            val phase = (animTime * 0.95f + i * (1f / puffCount)) % 1f
            val sx = exOrigin.x - phase * ppm * 0.85f
            val sy = exOrigin.y - phase * ppm * 0.65f + sin(phase * 6f) * ppm * 0.08f
            val r = ppm * (0.10f + phase * 0.26f)
            drawCircle(
                color = Color(0xFF5C636A).copy(alpha = (1f - phase) * 0.46f),
                radius = r,
                center = Offset(sx, sy)
            )
        }

        if (quality >= GraphicsQuality.HIGH) {
            drawAtmosphericForeground(selectedMap, camX = animTime * 1.4f, animTime = animTime, quality = quality)
        }
        if (quality == GraphicsQuality.ULTRA) {
            drawUltraCinematicGrade(selectedMap)
        }
    }

    private fun DrawScope.drawParallaxBackground(
        map: GameMap,
        camX: Float,
        animTime: Float,
        quality: GraphicsQuality
    ) {
        val w = size.width
        val h = size.height

        if (map == GameMap.GAON_SADAK) {
            // Layer 1: Golden-hour sky + warm sun + drifting clouds + flying birds
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF7B25), Color(0xFFFFBE5C), Color(0xFFFFF1C1))
                )
            )
            val sunCenter = Offset(w * 0.76f, h * 0.20f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF8D6), Color(0x99FFD166), Color.Transparent),
                    center = sunCenter,
                    radius = w * 0.28f
                ),
                radius = w * 0.28f,
                center = sunCenter
            )
            drawCircle(color = Color(0xFFFFF3B0), radius = w * 0.085f, center = sunCenter)
            // Volumetric golden sunbeams fanning through the sky (MEDIUM+)
            if (quality >= GraphicsQuality.MEDIUM) {
                val rayCount = if (quality == GraphicsQuality.ULTRA) 6 else if (quality == GraphicsQuality.HIGH) 5 else 3
                val rayAlpha = if (quality == GraphicsQuality.ULTRA) 0.24f else if (quality == GraphicsQuality.HIGH) 0.18f else 0.11f
                for (ray in 0 until rayCount) {
                    val angle = -0.42f + ray * (0.95f / rayCount) + sin(animTime * 0.45f + ray) * 0.03f
                    drawLine(
                        color = Color(0xFFFFF3B0).copy(alpha = rayAlpha),
                        start = sunCenter,
                        end = Offset(
                            sunCenter.x - cos(angle) * w * 0.48f,
                            sunCenter.y + sin(angle) * h * 0.48f + h * 0.24f
                        ),
                        strokeWidth = if (quality == GraphicsQuality.ULTRA) 30f else 22f,
                        cap = StrokeCap.Round
                    )
                }
            }

            val cloudCount = if (quality == GraphicsQuality.LOW) 3 else 5
            for (i in 0 until cloudCount) {
                val period = w + 260f
                val cx = ((i * 290f - camX * 4f - animTime * 10f) % period + period) % period - 130f
                val cy = h * (0.12f + (i % 3) * 0.085f)
                val cw = 90f + (i % 2) * 40f
                if (quality >= GraphicsQuality.MEDIUM) {
                    drawRoundRect(
                        color = Color(0x55E08A3C),
                        topLeft = Offset(cx + 4f, cy + 5f),
                        size = Size(cw, 24f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
                drawRoundRect(
                    color = Color(0xDDFFF8E7),
                    topLeft = Offset(cx, cy),
                    size = Size(cw, 26f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawCircle(color = Color(0xDDFFF8E7), radius = 22f, center = Offset(cx + cw * 0.35f, cy + 4f))
                drawCircle(color = Color(0xDDFFF8E7), radius = 17f, center = Offset(cx + cw * 0.65f, cy + 7f))
            }

            // Festive colorful Desi kites (patang) swaying gently in the village sky
            val kiteColors = arrayOf(Color(0xFFE63946), Color(0xFF2EC4B6), Color(0xFFFF006E))
            for (k in 0 until 3) {
                val period = w + 240f
                val kx = ((k * 310f + 120f - camX * 7f) % period + period) % period - 80f
                val ky = h * (0.20f + (k % 2) * 0.11f) + sin(animTime * 2.8f + k * 2.1f) * 9f
                val sway = sin(animTime * 4.2f + k) * 4f
                val kite = Path().apply {
                    moveTo(kx, ky - 14f)
                    lineTo(kx + 11f, ky)
                    lineTo(kx, ky + 14f)
                    lineTo(kx - 11f, ky)
                    close()
                }
                drawPath(kite, color = kiteColors[k % kiteColors.size])
                drawLine(Color(0xAAFFF8E8), Offset(kx, ky - 14f), Offset(kx, ky + 14f), 1.4f)
                drawLine(Color(0xAAFFF8E8), Offset(kx - 11f, ky), Offset(kx + 11f, ky), 1.4f)
                val tail = Path().apply {
                    moveTo(kx, ky + 14f)
                    quadraticTo(kx - 8f + sway, ky + 24f, kx + 4f - sway, ky + 34f)
                }
                drawPath(tail, color = Color(0xCCFFD166), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            }

            for (i in 0 until 4) {
                val period = w + 180f
                val bx = ((i * 210f + animTime * 26f - camX * 6f) % period + period) % period - 90f
                val by = h * (0.18f + (i % 2) * 0.07f) + sin(animTime * 4f + i) * 6f
                val flap = sin(animTime * 9f + i * 1.7f) * 6f
                val bird = Path().apply {
                    moveTo(bx - 10f, by + flap)
                    quadraticTo(bx - 5f, by - 5f, bx, by)
                    quadraticTo(bx + 5f, by - 5f, bx + 10f, by + flap)
                }
                drawPath(bird, color = Color(0xFF5A3722), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            }

            // Layer 2: Soft green horizon hills + temple shikhara, village water tank & spinning wind turbines
            val hillBaseY = h * 0.56f
            val hillPath = Path().apply {
                moveTo(0f, h)
                var sx = 0f
                while (sx <= w + 32f) {
                    val worldSample = sx * 0.008f + camX * 0.04f
                    val hy = hillBaseY - sin(worldSample) * 32f - cos(worldSample * 0.5f) * 20f
                    lineTo(sx, hy)
                    sx += 32f
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                hillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF8CC152), Color(0xFF5D9445)),
                    startY = hillBaseY - 56f,
                    endY = h * 0.72f
                )
            )

            val span2 = 520f
            val startIdx2 = floor((camX * 14f) / span2).toInt() - 1
            for (k in startIdx2..(startIdx2 + 4)) {
                val px = k * span2 - camX * 14f
                if (px < -100f || px > w + 100f) continue
                when (abs(k) % 3) {
                    0 -> {
                        val ty = hillBaseY - 12f
                        drawLine(Color(0xFF5D6D7E), Offset(px - 14f, ty + 24f), Offset(px - 10f, ty - 28f), 4f)
                        drawLine(Color(0xFF5D6D7E), Offset(px + 14f, ty + 24f), Offset(px + 10f, ty - 28f), 4f)
                        drawLine(Color(0xFF5D6D7E), Offset(px, ty + 24f), Offset(px, ty - 28f), 4f)
                        drawRoundRect(
                            color = Color(0xFFD5D8DC),
                            topLeft = Offset(px - 22f, ty - 52f),
                            size = Size(44f, 26f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRect(Color(0xFFABB2B9), Offset(px - 24f, ty - 56f), Size(48f, 6f))
                    }
                    1 -> {
                        val ty = hillBaseY - 10f
                        drawLine(Color(0xFFECEFF1), Offset(px, ty + 24f), Offset(px, ty - 52f), 4.5f)
                        val hub = Offset(px, ty - 52f)
                        for (b in 0 until 3) {
                            val a = animTime * 2.2f + b * (2f * PI.toFloat() / 3f)
                            drawLine(
                                color = Color(0xFFFFFFFF),
                                start = hub,
                                end = Offset(hub.x + cos(a) * 32f, hub.y + sin(a) * 32f),
                                strokeWidth = 3.5f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(Color(0xFFCFD8DC), 4.5f, hub)
                    }
                    else -> {
                        // Hilltop village temple dome with fluttering saffron flag
                        val ty = hillBaseY - 10f
                        drawRect(Color(0xFFFFE5B4), Offset(px - 18f, ty - 24f), Size(36f, 34f))
                        val dome = Path().apply {
                            moveTo(px - 20f, ty - 24f)
                            quadraticTo(px - 10f, ty - 54f, px, ty - 62f)
                            quadraticTo(px + 10f, ty - 54f, px + 20f, ty - 24f)
                            close()
                        }
                        drawPath(dome, color = Color(0xFFE76F51))
                        drawLine(Color(0xFFFFD166), Offset(px, ty - 62f), Offset(px, ty - 74f), 2.5f)
                        val flag = Path().apply {
                            moveTo(px, ty - 74f)
                            lineTo(px + 14f, ty - 70f + sin(animTime * 6f) * 2.5f)
                            lineTo(px, ty - 65f)
                            close()
                        }
                        drawPath(flag, color = Color(0xFFFF7A00))
                    }
                }
            }

            // Layer 3: Mustard fields + Bustling Background Street Shops, Chai Bazaar, Brick Houses & Electric Poles!
            val fieldY = h * 0.66f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF4C430), Color(0xFFDAA520), Color(0xFF558B2F)),
                    startY = fieldY - 16f,
                    endY = h
                ),
                topLeft = Offset(0f, fieldY - 16f),
                size = Size(w, h - fieldY + 16f)
            )

            val span3 = 230f
            val startIdx3 = floor((camX * 28f) / span3).toInt() - 1
            var prevPoleTop: Offset? = null
            for (k in startIdx3..(startIdx3 + 7)) {
                val px = k * span3 - camX * 28f
                val poleTop = Offset(px + 102f, fieldY - 72f)
                // Electric pole + sagging wire + colorful street bunting!
                drawLine(Color(0xFF5C4033), Offset(poleTop.x, fieldY + 8f), poleTop, 4f)
                drawLine(Color(0xFF5C4033), Offset(poleTop.x - 10f, poleTop.y + 6f), Offset(poleTop.x + 10f, poleTop.y + 6f), 3f)
                prevPoleTop?.let { prev ->
                    val wire = Path().apply {
                        moveTo(prev.x, prev.y + 6f)
                        quadraticTo((prev.x + poleTop.x) * 0.5f, poleTop.y + 26f, poleTop.x, poleTop.y + 6f)
                    }
                    drawPath(wire, Color(0x88212529), style = Stroke(1.8f))
                    // Festive Indian bazaar triangle bunting on every second span!
                    if (k % 2 == 0) {
                        val bColors = arrayOf(Color(0xFFE63946), Color(0xFFFFD166), Color(0xFF2EC4B6), Color(0xFFFF7A00))
                        for (f in 1..6) {
                            val t = f / 7f
                            val bx = prev.x + (poleTop.x - prev.x) * t
                            val by = poleTop.y + 6f + sin(t * PI.toFloat()) * 14f
                            val tri = Path().apply {
                                moveTo(bx - 5f, by)
                                lineTo(bx + 5f, by)
                                lineTo(bx, by + 10f)
                                close()
                            }
                            drawPath(tri, bColors[f % bColors.size])
                        }
                    }
                }
                prevPoleTop = poleTop

                when (abs(k) % 4) {
                    0 -> {
                        // Background Desi Street Shopfront with striped awning & warm glowing counter!
                        drawRect(Color(0xFFE9C46A), Offset(px - 34f, fieldY - 46f), Size(74f, 46f))
                        // Glowing warm shop interior window
                        drawRect(Color(0xFFFFE6A7), Offset(px - 24f, fieldY - 26f), Size(54f, 22f))
                        drawRect(Color(0xFF8D5524), Offset(px - 26f, fieldY - 8f), Size(58f, 6f))
                        // Striped red-and-white bazaar awning
                        for (s in 0 until 5) {
                            drawRect(
                                color = if (s % 2 == 0) Color(0xFFD62828) else Color(0xFFFFF8E8),
                                topLeft = Offset(px - 38f + s * 16.4f, fieldY - 42f),
                                size = Size(16.4f, 12f)
                            )
                        }
                        // Rooftop signboard
                        drawRect(Color(0xFF264653), Offset(px - 28f, fieldY - 56f), Size(62f, 11f))
                    }
                    1 -> {
                        // Background Chai Stall & Bakery Kiosk with steaming chimney
                        drawRect(Color(0xFF2A9D8F), Offset(px - 28f, fieldY - 40f), Size(62f, 40f))
                        drawRect(Color(0xFFFFD166), Offset(px - 22f, fieldY - 34f), Size(50f, 10f))
                        drawRect(Color(0xFF4A2511), Offset(px - 18f, fieldY - 20f), Size(42f, 20f))
                        // Slanted tin roof
                        drawLine(Color(0xFFE76F51), Offset(px - 34f, fieldY - 40f), Offset(px + 40f, fieldY - 48f), 7f)
                        // Subtle rising chai steam in background
                        val stPhase = (animTime * 0.9f + k) % 1f
                        drawCircle(
                            Color.White.copy(alpha = (1f - stPhase) * 0.45f),
                            5f + stPhase * 7f,
                            Offset(px + 12f, fieldY - 48f - stPhase * 22f)
                        )
                    }
                    2 -> {
                        // Terracotta brick village house with balcony & painted shop below
                        drawRect(Color(0xFFC1553B), Offset(px - 28f, fieldY - 52f), Size(62f, 52f))
                        val roof = Path().apply {
                            moveTo(px - 36f, fieldY - 52f)
                            lineTo(px + 3f, fieldY - 72f)
                            lineTo(px + 42f, fieldY - 52f)
                            close()
                        }
                        drawPath(roof, Color(0xFF7B2D1F))
                        // Ground-floor blue shutter shop
                        drawRect(Color(0xFF1D3557), Offset(px - 18f, fieldY - 22f), Size(42f, 22f))
                        drawRect(Color(0xFFFFB703), Offset(px - 22f, fieldY - 28f), Size(50f, 7f))
                    }
                    else -> {
                        // Lush village Banyan tree next to a small tea cart
                        drawLine(Color(0xFF5D4037), Offset(px, fieldY + 4f), Offset(px + 4f, fieldY - 48f), 8f)
                        drawCircle(Color(0xFF2D6A4F), 28f, Offset(px + 4f, fieldY - 58f))
                        drawCircle(Color(0xFF40916C), 20f, Offset(px - 16f, fieldY - 50f))
                        drawCircle(Color(0xFF40916C), 20f, Offset(px + 22f, fieldY - 50f))
                    }
                }
            }
        } else if (map == GameMap.PAHADI_GHAAT) {
            // MAP 2: Pahadi Ghaat & Quarry Pass — Misty Himalayan Peaks, Waterfalls, Pine Forest & Hilltop Chai Huts
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F3B57), Color(0xFF4E8098), Color(0xFFBFD9E3))
                )
            )

            val peakSpan = 320f
            val pStart = floor((camX * 9f) / peakSpan).toInt() - 1
            for (k in pStart..(pStart + 5)) {
                val px = k * peakSpan - camX * 9f
                val peakH = 155f + abs((k * 53) % 90)
                val mtn = Path().apply {
                    moveTo(px - 190f, h * 0.72f)
                    lineTo(px, h * 0.72f - peakH)
                    lineTo(px + 210f, h * 0.72f)
                    close()
                }
                drawPath(mtn, color = Color(0xFF3E6B7E))
                val cap = Path().apply {
                    moveTo(px - 45f, h * 0.72f - peakH * 0.75f)
                    lineTo(px, h * 0.72f - peakH)
                    lineTo(px + 50f, h * 0.72f - peakH * 0.74f)
                    close()
                }
                drawPath(cap, color = Color(0x99E0F2F7))

                if (k % 2 == 0) {
                    val wfX = px + 36f
                    val shimmer = sin(animTime * 8f + k) * 2.5f
                    val wfTop = h * 0.72f - peakH * 0.62f
                    val wfHeight = peakH * 0.60f
                    drawRect(
                        color = Color(0xAAD9F4FF),
                        topLeft = Offset(wfX, wfTop),
                        size = Size(11f + shimmer * 0.3f, wfHeight)
                    )
                    // Animated churning mist spray at waterfall base
                    val sprayPulse = 1f + 0.16f * sin(animTime * 5f + k)
                    drawCircle(Color(0x77EBF8FF), 18f * sprayPulse, Offset(wfX + 5f, wfTop + wfHeight - 4f))
                    drawCircle(Color(0x55FFFFFF), 12f * sprayPulse, Offset(wfX - 6f, wfTop + wfHeight - 2f))
                    drawCircle(Color(0x55FFFFFF), 13f * sprayPulse, Offset(wfX + 16f, wfTop + wfHeight - 1f))
                }
            }

            // High-altitude mountain cableway / ropeway gliding across the misty valley!
            val ropeYLeft = h * 0.32f
            val ropeYRight = h * 0.24f
            drawLine(Color(0x88243642), Offset(0f, ropeYLeft), Offset(w, ropeYRight), 2.2f)
            val cabT = ((animTime * 0.045f + camX * 0.002f) % 1f + 1f) % 1f
            val cabX = w * cabT
            val cabY = ropeYLeft + (ropeYRight - ropeYLeft) * cabT
            drawLine(Color(0xFF243642), Offset(cabX, cabY), Offset(cabX, cabY + 12f), 2.5f)
            drawRoundRect(
                color = Color(0xFFFFB703),
                topLeft = Offset(cabX - 11f, cabY + 12f),
                size = Size(22f, 14f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRect(Color(0xFF90E0EF), Offset(cabX - 7f, cabY + 15f), Size(14f, 5f))

            // Stepped green Pahadi tea-garden terraces in mid-ground
            val terraceY = h * 0.60f
            val terracePath = Path().apply {
                moveTo(0f, h)
                var sx = 0f
                while (sx <= w + 28f) {
                    val sample = sx * 0.011f + camX * 0.07f
                    val ty = terraceY - sin(sample) * 20f - (sin(sample * 2.5f) * 7f)
                    lineTo(sx, ty)
                    sx += 28f
                }
                lineTo(w, h)
                close()
            }
            drawPath(terracePath, color = Color(0xFF2F6658))

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x66E6F4F8), Color.Transparent),
                    startY = h * 0.44f,
                    endY = h * 0.68f
                ),
                topLeft = Offset(0f, h * 0.44f),
                size = Size(w, h * 0.24f)
            )

            // Layer 3: Layered pine forest + glowing roadside mountain chai & Maggi stalls
            val pineSpan = 92f
            val pineStart = floor((camX * 24f) / pineSpan).toInt() - 1
            val treeBase = h * 0.75f
            for (k in pineStart..(pineStart + 15)) {
                val px = k * pineSpan - camX * 24f
                if (abs(k) % 5 == 0) {
                    drawRect(Color(0xFF7B4A21), Offset(px - 24f, treeBase - 34f), Size(52f, 34f))
                    drawRect(Color(0xFFFFE6A7), Offset(px - 16f, treeBase - 22f), Size(36f, 15f))
                    drawRect(Color(0xFFD62828), Offset(px - 28f, treeBase - 39f), Size(60f, 8f))
                    // Warm hanging string bulbs on Pahadi stall
                    for (b in 0..3) {
                        drawCircle(Color(0xFFFFD166), 2.5f, Offset(px - 18f + b * 12f, treeBase - 29f))
                    }
                } else {
                    val th = 56f + abs((k * 29) % 38)
                    val pine = Path().apply {
                        moveTo(px - 25f, treeBase)
                        lineTo(px, treeBase - th)
                        lineTo(px + 25f, treeBase)
                        close()
                    }
                    drawPath(pine, color = if (k % 2 == 0) Color(0xFF1F4745) else Color(0xFF28594E))
                }
            }
        } else {
            // MAP 3: Himalayan Mountain Ridge — Alpenglow Aurora Sky, Towering Glacier Peaks, Prayer Flags & Snowfall!
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1F33), Color(0xFF234B72), Color(0xFF8EC5E8), Color(0xFFE7D3C5))
                )
            )
            // Subtle shimmering alpine aurora ribbon high across the sky
            val auroraPath = Path().apply {
                moveTo(0f, h * 0.17f)
                var ax = 0f
                while (ax <= w + 40f) {
                    val ay = h * 0.16f + sin(ax * 0.008f + animTime * 0.9f) * 18f + cos(ax * 0.015f - animTime * 0.5f) * 10f
                    lineTo(ax, ay)
                    ax += 40f
                }
            }
            drawPath(
                auroraPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0x2248CAE4), Color(0x4452B788), Color(0x33A8DADC), Color(0x22FFB703))
                ),
                style = Stroke(width = 28f, cap = StrokeCap.Round)
            )

            // Crisp alpine sun with rose-gold alpenglow halo
            val alpineSun = Offset(w * 0.24f, h * 0.19f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF8EE), Color(0x66FFD6A5), Color(0x33B5E2FA), Color.Transparent),
                    center = alpineSun,
                    radius = w * 0.28f
                ),
                radius = w * 0.28f,
                center = alpineSun
            )

            // Layer 2: Towering jagged snow-capped Himalayan peaks with golden alpenglow sunlit edges
            val ridgeSpan = 265f
            val rStart = floor((camX * 7.5f) / ridgeSpan).toInt() - 1
            for (k in rStart..(rStart + 6)) {
                val px = k * ridgeSpan - camX * 7.5f
                val peakH = 200f + abs((k * 67) % 110)
                val baseY = h * 0.72f
                val shadowFace = Path().apply {
                    moveTo(px - 205f, baseY)
                    lineTo(px, baseY - peakH)
                    lineTo(px + 20f, baseY)
                    close()
                }
                drawPath(shadowFace, color = Color(0xFF284154))
                val lightFace = Path().apply {
                    moveTo(px, baseY - peakH)
                    lineTo(px + 215f, baseY)
                    lineTo(px + 12f, baseY)
                    close()
                }
                drawPath(lightFace, color = Color(0xFF537B96))
                // Crisp snow & alpenglow glacier summit cap
                val snowCap = Path().apply {
                    moveTo(px - 60f, baseY - peakH * 0.67f)
                    lineTo(px, baseY - peakH)
                    lineTo(px + 68f, baseY - peakH * 0.63f)
                    lineTo(px + 20f, baseY - peakH * 0.55f)
                    lineTo(px - 18f, baseY - peakH * 0.63f)
                    close()
                }
                drawPath(
                    snowCap,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFF3E6), Color(0xFFEAF6FF)),
                        startY = baseY - peakH,
                        endY = baseY - peakH * 0.52f
                    )
                )
            }

            // Layer 3: Frosted Alpine Pine Ridge, Tibetan Prayer Flags & Glowing Snow-Roofed Chai Huts
            val pineSpan = 88f
            val pineStart = floor((camX * 22f) / pineSpan).toInt() - 1
            val treeBase = h * 0.75f
            var prevHutTop: Offset? = null
            for (k in pineStart..(pineStart + 15)) {
                val px = k * pineSpan - camX * 22f
                if (abs(k) % 6 == 0) {
                    drawRect(Color(0xFF5D4037), Offset(px - 24f, treeBase - 32f), Size(48f, 32f))
                    drawRect(Color(0xFFFFE5A5), Offset(px - 14f, treeBase - 20f), Size(28f, 13f))
                    drawRect(Color(0xFFEAF6FF), Offset(px - 28f, treeBase - 38f), Size(56f, 8f))
                    val postTop = Offset(px, treeBase - 54f)
                    drawLine(Color(0xFF6D4C41), Offset(px, treeBase - 36f), postTop, 3f)
                    prevHutTop?.let { prev ->
                        if (postTop.x - prev.x < 600f) {
                            val flags = arrayOf(Color(0xFF219EBC), Color.White, Color(0xFFE63946), Color(0xFF2A9D8F), Color(0xFFFFB703))
                            for (f in 1..8) {
                                val t = f / 9f
                                val fx = prev.x + (postTop.x - prev.x) * t
                                val fy = prev.y + sin(t * PI.toFloat()) * 16f + sin(animTime * 6f + f) * 2.2f
                                drawRect(flags[f % flags.size], Offset(fx - 4f, fy), Size(8f, 9f))
                            }
                        }
                    }
                    prevHutTop = postTop
                } else {
                    val th = 50f + abs((k * 31) % 36)
                    val pine = Path().apply {
                        moveTo(px - 23f, treeBase)
                        lineTo(px, treeBase - th)
                        lineTo(px + 23f, treeBase)
                        close()
                    }
                    drawPath(pine, color = Color(0xFF1A3A3D))
                    val tip = Path().apply {
                        moveTo(px - 10f, treeBase - th * 0.58f)
                        lineTo(px, treeBase - th)
                        lineTo(px + 10f, treeBase - th * 0.58f)
                        close()
                    }
                    drawPath(tip, color = Color(0xDDECF7FF))
                }
            }

            // Layered drifting alpine snow flurries scaled by GraphicsQuality
            val flakeCount = when (quality) {
                GraphicsQuality.LOW -> 10
                GraphicsQuality.MEDIUM -> 22
                GraphicsQuality.HIGH -> 34
                GraphicsQuality.ULTRA -> 46
            }
            for (s in 0 until flakeCount) {
                val speed = if (s % 2 == 0) 48f else 28f
                val sx = ((s * 97f - camX * (14f + (s % 3) * 5f) - animTime * speed) % w + w) % w
                val sy = ((s * 73f + animTime * (26f + (s % 4) * 11f)) % (h * 0.88f))
                drawCircle(
                    color = Color.White.copy(alpha = if (s % 2 == 0) 0.80f else 0.48f),
                    radius = 1.9f + (s % 3) * 1.25f,
                    center = Offset(sx, sy)
                )
            }
        }
    }

    private fun DrawScope.drawWindZones(
        sim: GameSimulation,
        worldToScreen: (Float, Float) -> Offset,
        ppm: Float
    ) {
        for (i in sim.terrain.zones.indices) {
            val z = sim.terrain.zones[i]
            if (!z.isLowGravityWind) continue
            val p0 = worldToScreen(z.startX, sim.terrain.rawGroundHeight(z.startX))
            val p1 = worldToScreen(z.endX, sim.terrain.rawGroundHeight(z.endX))
            if (p1.x < -80f || p0.x > size.width + 80f) continue

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x3390E0EF), Color(0x18CAF0F8))
                ),
                topLeft = Offset(p0.x, 0f),
                size = Size((p1.x - p0.x).coerceAtLeast(1f), size.height)
            )

            for (r in 0 until 5) {
                val rx = z.startX + ((r * 4.7f + sim.animTime * 3.5f) % (z.endX - z.startX))
                val baseH = sim.terrain.rawGroundHeight(rx) + 1.2f + (r % 3) * 1.4f
                val ribbon = Path()
                for (step in 0..8) {
                    val u = step / 8f
                    val wx = rx + u * 2.6f
                    val wy = baseH + sin(u * 2f * PI.toFloat() + sim.animTime * 6f + r) * 0.45f
                    val pt = worldToScreen(wx, wy)
                    if (step == 0) ribbon.moveTo(pt.x, pt.y) else ribbon.lineTo(pt.x, pt.y)
                }
                drawPath(
                    ribbon,
                    color = Color(0xAAFFFFFF),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }
        }
    }

    private fun DrawScope.drawRoadsideProp(
        prop: RoadsideProp,
        basePos: Offset,
        ppm: Float,
        animTime: Float
    ) {
        when (prop.type) {
            RoadsidePropType.CHAI_TAPRI -> {
                val stallW = 2.8f * ppm
                val stallH = 2.0f * ppm
                // Wooden back wall
                drawRect(Color(0xFF6B3E26), Offset(basePos.x - stallW * 0.5f, basePos.y - stallH), Size(stallW, stallH))
                // Warm interior glow & hanging filament bulb
                drawRect(Color(0xFF4A2511), Offset(basePos.x - stallW * 0.44f, basePos.y - stallH * 0.58f), Size(stallW * 0.88f, stallH * 0.50f))
                drawCircle(Color(0x99FFF3B0), ppm * 0.34f, Offset(basePos.x, basePos.y - stallH * 0.50f))
                drawCircle(Color(0xFFFFF8D6), ppm * 0.08f, Offset(basePos.x, basePos.y - stallH * 0.50f))

                // Corrugated red tin roof
                val roof = Path().apply {
                    moveTo(basePos.x - stallW * 0.62f, basePos.y - stallH * 0.96f)
                    lineTo(basePos.x + stallW * 0.62f, basePos.y - stallH * 1.18f)
                    lineTo(basePos.x + stallW * 0.62f, basePos.y - stallH * 1.02f)
                    lineTo(basePos.x - stallW * 0.62f, basePos.y - stallH * 0.82f)
                    close()
                }
                drawPath(roof, Color(0xFFD62828))

                // Yellow painted Chai signboard
                drawRoundRect(
                    color = Color(0xFFFFD166),
                    topLeft = Offset(basePos.x - stallW * 0.45f, basePos.y - stallH * 0.84f),
                    size = Size(stallW * 0.90f, stallH * 0.27f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawContext.canvas.nativeCanvas.apply {
                    signTextPaint.color = android.graphics.Color.rgb(122, 20, 12)
                    signTextPaint.textSize = (ppm * 0.28f).coerceIn(10f, 26f)
                    drawText(prop.label.ifEmpty { "CHAI" }, basePos.x, basePos.y - stallH * 0.64f, signTextPaint)
                }

                // Counter + Kulhad clay cups + steaming brass kettle
                drawRect(Color(0xFF8D5524), Offset(basePos.x - stallW * 0.48f, basePos.y - stallH * 0.36f), Size(stallW * 0.96f, stallH * 0.14f))
                // Stacked clay kulhads
                for (c in 0..2) {
                    drawRect(
                        Color(0xFFC86D44),
                        Offset(basePos.x - stallW * 0.34f + c * ppm * 0.17f, basePos.y - stallH * 0.47f),
                        Size(ppm * 0.12f, ppm * 0.14f)
                    )
                }
                val kettle = Offset(basePos.x + stallW * 0.18f, basePos.y - stallH * 0.46f)
                drawCircle(Color(0xFFE0A458), ppm * 0.19f, kettle)
                for (s in 0 until 3) {
                    val phase = (animTime * 1.25f + s * 0.33f) % 1f
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - phase) * 0.72f),
                        radius = ppm * (0.07f + phase * 0.13f),
                        center = Offset(kettle.x + sin(phase * 6f + s) * ppm * 0.08f, kettle.y - ppm * 0.22f - phase * ppm * 0.76f)
                    )
                }
                // Wooden tea bench out front
                drawRect(Color(0xFFA46334), Offset(basePos.x - stallW * 0.96f, basePos.y - ppm * 0.34f), Size(ppm * 1.05f, ppm * 0.12f))
                drawLine(Color(0xFF5C341A), Offset(basePos.x - stallW * 0.88f, basePos.y), Offset(basePos.x - stallW * 0.88f, basePos.y - ppm * 0.32f), ppm * 0.08f)
                drawLine(Color(0xFF5C341A), Offset(basePos.x - stallW * 0.56f, basePos.y), Offset(basePos.x - stallW * 0.56f, basePos.y - ppm * 0.32f), ppm * 0.08f)
            }

            RoadsidePropType.SAMOSA_STALL -> {
                // Iconic Indian Roadside Samosa & Snacks Street Stall!
                val w = 2.7f * ppm
                val h = 1.95f * ppm
                drawRect(Color(0xFF5C3D2E), Offset(basePos.x - w * 0.46f, basePos.y - h * 0.88f), Size(w * 0.92f, h * 0.88f))
                // Striped saffron-and-white canopy awning
                for (s in 0 until 6) {
                    drawRect(
                        color = if (s % 2 == 0) Color(0xFFFF7A00) else Color(0xFFFFF8E8),
                        topLeft = Offset(basePos.x - w * 0.56f + s * (w * 1.12f / 6f), basePos.y - h * 1.04f),
                        size = Size(w * 1.12f / 6f, h * 0.22f)
                    )
                }
                // Marigold flower garland (toran) hanging under awning
                for (g in 0 until 7) {
                    val gx = basePos.x - w * 0.42f + g * (w * 0.84f / 6f)
                    val gy = basePos.y - h * 0.80f + sin(g * 1.0f) * ppm * 0.05f
                    drawCircle(if (g % 2 == 0) Color(0xFFFFB703) else Color(0xFFFF5400), ppm * 0.075f, Offset(gx, gy))
                }
                // Signboard
                drawRoundRect(
                    color = Color(0xFFE63946),
                    topLeft = Offset(basePos.x - w * 0.44f, basePos.y - h * 1.26f),
                    size = Size(w * 0.88f, h * 0.24f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawContext.canvas.nativeCanvas.apply {
                    signTextPaint.color = android.graphics.Color.rgb(255, 241, 184)
                    signTextPaint.textSize = (ppm * 0.26f).coerceIn(10f, 24f)
                    drawText(prop.label.ifEmpty { "SAMOSA" }, basePos.x, basePos.y - h * 1.09f, signTextPaint)
                }
                // Glass display box filled with golden triangular samosas!
                drawRect(Color(0x99CAF0F8), Offset(basePos.x - w * 0.38f, basePos.y - h * 0.58f), Size(w * 0.76f, h * 0.30f))
                for (k in 0..3) {
                    val sx = basePos.x - w * 0.28f + k * ppm * 0.42f
                    val sy = basePos.y - h * 0.32f
                    val tri = Path().apply {
                        moveTo(sx - ppm * 0.14f, sy)
                        lineTo(sx + ppm * 0.14f, sy)
                        lineTo(sx, sy - ppm * 0.22f)
                        close()
                    }
                    drawPath(tri, Color(0xFFE09F3E))
                }
                drawRect(Color(0xFF9C5221), Offset(basePos.x - w * 0.46f, basePos.y - h * 0.28f), Size(w * 0.92f, h * 0.28f))
            }

            RoadsidePropType.KIRANA_SHOP -> {
                // Colorful Indian Kirana / General Street Store with hanging snack strips!
                val w = 3.0f * ppm
                val h = 2.15f * ppm
                drawRect(Color(0xFF1B9AAA), Offset(basePos.x - w * 0.5f, basePos.y - h), Size(w, h))
                // Half-rolled corrugated metal shop shutter
                drawRect(Color(0xFFCED4DA), Offset(basePos.x - w * 0.44f, basePos.y - h * 0.76f), Size(w * 0.88f, h * 0.20f))
                drawRect(Color(0xFF3D2B1F), Offset(basePos.x - w * 0.44f, basePos.y - h * 0.56f), Size(w * 0.88f, h * 0.56f))
                // Bright yellow/red top shop board
                drawRect(Color(0xFFFFC300), Offset(basePos.x - w * 0.52f, basePos.y - h * 1.12f), Size(w * 1.04f, h * 0.24f))
                drawContext.canvas.nativeCanvas.apply {
                    signTextPaint.color = android.graphics.Color.rgb(20, 20, 24)
                    signTextPaint.textSize = (ppm * 0.28f).coerceIn(10f, 26f)
                    drawText(prop.label.ifEmpty { "KIRANA" }, basePos.x, basePos.y - h * 0.95f, signTextPaint)
                }
                // Iconic colorful hanging chip & snack sachet strips!
                val packColors = arrayOf(Color(0xFFE63946), Color(0xFFFFD166), Color(0xFF2EC4B6), Color(0xFFFF7A00))
                for (col in 0..4) {
                    val px = basePos.x - w * 0.34f + col * (w * 0.17f)
                    for (row in 0..2) {
                        drawRect(
                            color = packColors[(col + row) % packColors.size],
                            topLeft = Offset(px, basePos.y - h * 0.54f + row * ppm * 0.20f),
                            size = Size(ppm * 0.18f, ppm * 0.16f)
                        )
                    }
                }
                // Wooden shop counter
                drawRect(Color(0xFFA46334), Offset(basePos.x - w * 0.44f, basePos.y - h * 0.20f), Size(w * 0.88f, h * 0.20f))
            }

            RoadsidePropType.PUNCTURE_SHOP -> {
                // Highway Puncture & Tyre Repair Street Shop!
                val w = 2.6f * ppm
                val h = 1.9f * ppm
                drawRect(Color(0xFF1D3557), Offset(basePos.x - w * 0.5f, basePos.y - h), Size(w, h))
                drawRect(Color(0xFFFFD166), Offset(basePos.x - w * 0.52f, basePos.y - h * 1.14f), Size(w * 1.04f, h * 0.24f))
                drawContext.canvas.nativeCanvas.apply {
                    signTextPaint.color = android.graphics.Color.rgb(180, 20, 20)
                    signTextPaint.textSize = (ppm * 0.25f).coerceIn(10f, 24f)
                    drawText(prop.label.ifEmpty { "TYRE SHOP" }, basePos.x, basePos.y - h * 0.96f, signTextPaint)
                }
                // Stacked spare black tires leaning outside the shop
                for (t in 0..2) {
                    val ty = basePos.y - ppm * (0.28f + t * 0.30f)
                    drawRoundRect(
                        color = Color(0xFF1A1B1E),
                        topLeft = Offset(basePos.x - w * 0.78f, ty - ppm * 0.14f),
                        size = Size(ppm * 0.62f, ppm * 0.24f),
                        cornerRadius = CornerRadius(ppm * 0.08f, ppm * 0.08f)
                    )
                }
                // Red air compressor cylinder
                drawRoundRect(
                    color = Color(0xFFE63946),
                    topLeft = Offset(basePos.x + w * 0.12f, basePos.y - ppm * 0.62f),
                    size = Size(ppm * 0.65f, ppm * 0.38f),
                    cornerRadius = CornerRadius(ppm * 0.16f, ppm * 0.16f)
                )
            }

            RoadsidePropType.FRUIT_THELA -> {
                // Vibrant wooden Indian roadside fruit/sabzi pushcart (Thela) with umbrella!
                val w = 2.1f * ppm
                // Umbrella pole & colorful striped shade
                drawLine(Color(0xFF5C4033), Offset(basePos.x, basePos.y - ppm * 0.72f), Offset(basePos.x, basePos.y - ppm * 2.05f), ppm * 0.07f)
                drawArc(
                    color = Color(0xFFE63946),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(basePos.x - w * 0.65f, basePos.y - ppm * 2.25f),
                    size = Size(w * 1.3f, ppm * 0.95f)
                )
                drawArc(
                    color = Color(0xFFFFD166),
                    startAngle = 225f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = Offset(basePos.x - w * 0.65f, basePos.y - ppm * 2.25f),
                    size = Size(w * 1.3f, ppm * 0.95f)
                )
                // Piles of colorful mangoes, tomatoes & green sabzi!
                drawCircle(Color(0xFFFF9F1C), ppm * 0.24f, Offset(basePos.x - ppm * 0.50f, basePos.y - ppm * 0.90f))
                drawCircle(Color(0xFFE63946), ppm * 0.26f, Offset(basePos.x, basePos.y - ppm * 0.94f))
                drawCircle(Color(0xFF2EC4B6), ppm * 0.24f, Offset(basePos.x + ppm * 0.52f, basePos.y - ppm * 0.90f))
                // Wooden cart bed & spoked wheels
                drawRect(Color(0xFFA46334), Offset(basePos.x - w * 0.52f, basePos.y - ppm * 0.84f), Size(w * 1.04f, ppm * 0.30f))
                drawCircle(Color(0xFF3E2723), ppm * 0.28f, Offset(basePos.x - w * 0.34f, basePos.y - ppm * 0.28f), style = Stroke(ppm * 0.08f))
                drawCircle(Color(0xFF3E2723), ppm * 0.28f, Offset(basePos.x + w * 0.34f, basePos.y - ppm * 0.28f), style = Stroke(ppm * 0.08f))
            }

            RoadsidePropType.PAHADI_CHAI_MAGGI -> {
                // Iconic Himalayan Highway "CHAI & MAGGI POINT" wooden cabin!
                val w = 2.9f * ppm
                val h = 2.05f * ppm
                drawRect(Color(0xFF5C4033), Offset(basePos.x - w * 0.5f, basePos.y - h), Size(w, h))
                drawRect(Color(0xFFFFE5A5), Offset(basePos.x - w * 0.42f, basePos.y - h * 0.58f), Size(w * 0.84f, h * 0.36f))
                // Slanted green mountain tin roof
                val roof = Path().apply {
                    moveTo(basePos.x - w * 0.62f, basePos.y - h * 0.94f)
                    lineTo(basePos.x, basePos.y - h * 1.32f)
                    lineTo(basePos.x + w * 0.62f, basePos.y - h * 0.94f)
                    close()
                }
                drawPath(roof, Color(0xFF1B8A5A))
                // Bright yellow Maggi & Chai signboard
                drawRoundRect(
                    color = Color(0xFFFFD166),
                    topLeft = Offset(basePos.x - w * 0.46f, basePos.y - h * 0.92f),
                    size = Size(w * 0.92f, h * 0.26f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawContext.canvas.nativeCanvas.apply {
                    signTextPaint.color = android.graphics.Color.rgb(185, 16, 16)
                    signTextPaint.textSize = (ppm * 0.26f).coerceIn(10f, 24f)
                    drawText(prop.label.ifEmpty { "CHAI MAGGI" }, basePos.x, basePos.y - h * 0.72f, signTextPaint)
                }
                // Warm steam rising from mountain Maggi pot!
                for (s in 0 until 3) {
                    val phase = (animTime * 1.3f + s * 0.33f) % 1f
                    drawCircle(
                        Color.White.copy(alpha = (1f - phase) * 0.75f),
                        ppm * (0.08f + phase * 0.14f),
                        Offset(basePos.x + w * 0.22f, basePos.y - h * 0.48f - phase * ppm * 0.85f)
                    )
                }
            }

            RoadsidePropType.GRAZING_COW -> {
                val bob = sin(animTime * 2.5f + prop.x) * ppm * 0.04f
                drawRoundRect(
                    color = Color(0xFFFFF8F0),
                    topLeft = Offset(basePos.x - 0.55f * ppm, basePos.y - 0.88f * ppm),
                    size = Size(1.1f * ppm, 0.54f * ppm),
                    cornerRadius = CornerRadius(0.22f * ppm, 0.22f * ppm)
                )
                drawCircle(Color(0xFF8D5524), 0.18f * ppm, Offset(basePos.x - 0.12f * ppm, basePos.y - 0.65f * ppm))
                drawLine(Color(0xFFE5D4C0), Offset(basePos.x - 0.38f * ppm, basePos.y - 0.40f * ppm), Offset(basePos.x - 0.38f * ppm, basePos.y), ppm * 0.09f)
                drawLine(Color(0xFFE5D4C0), Offset(basePos.x + 0.35f * ppm, basePos.y - 0.40f * ppm), Offset(basePos.x + 0.35f * ppm, basePos.y), ppm * 0.09f)
                drawCircle(Color(0xFFFFF8F0), 0.20f * ppm, Offset(basePos.x + 0.62f * ppm, basePos.y - 0.48f * ppm + bob))
                drawLine(Color(0xFF4A3B32), Offset(basePos.x + 0.56f * ppm, basePos.y - 0.64f * ppm + bob), Offset(basePos.x + 0.48f * ppm, basePos.y - 0.78f * ppm + bob), ppm * 0.05f)
            }

            RoadsidePropType.PAINTED_TRUCK -> {
                drawRoundRect(
                    color = Color(0xFF2B9348),
                    topLeft = Offset(basePos.x - 1.8f * ppm, basePos.y - 1.95f * ppm),
                    size = Size(2.45f * ppm, 1.45f * ppm),
                    cornerRadius = CornerRadius(0.10f * ppm, 0.10f * ppm)
                )
                drawRect(Color(0xFFFFD166), Offset(basePos.x - 1.8f * ppm, basePos.y - 1.45f * ppm), Size(2.45f * ppm, 0.34f * ppm))
                drawRect(Color(0xFFE63946), Offset(basePos.x - 1.8f * ppm, basePos.y - 1.95f * ppm), Size(2.45f * ppm, 0.24f * ppm))
                drawRoundRect(
                    color = Color(0xFFFF7A00),
                    topLeft = Offset(basePos.x + 0.65f * ppm, basePos.y - 1.65f * ppm),
                    size = Size(1.05f * ppm, 1.15f * ppm),
                    cornerRadius = CornerRadius(0.16f * ppm, 0.16f * ppm)
                )
                drawRect(Color(0xFF90E0EF), Offset(basePos.x + 0.95f * ppm, basePos.y - 1.45f * ppm), Size(0.62f * ppm, 0.45f * ppm))
                drawCircle(Color(0xFF1A1B1E), 0.36f * ppm, Offset(basePos.x - 1.1f * ppm, basePos.y - 0.36f * ppm))
                drawCircle(Color(0xFF1A1B1E), 0.36f * ppm, Offset(basePos.x + 1.15f * ppm, basePos.y - 0.36f * ppm))
                drawContext.canvas.nativeCanvas.apply {
                    signTextPaint.color = android.graphics.Color.rgb(28, 22, 18)
                    signTextPaint.textSize = (ppm * 0.25f).coerceIn(9f, 22f)
                    drawText("HORN OK", basePos.x - 0.58f * ppm, basePos.y - 1.20f * ppm, signTextPaint)
                }
            }

            RoadsidePropType.MILESTONE_STONE -> {
                drawRoundRect(
                    color = Color(0xFFF8F9FA),
                    topLeft = Offset(basePos.x - 0.36f * ppm, basePos.y - 0.95f * ppm),
                    size = Size(0.72f * ppm, 0.95f * ppm),
                    cornerRadius = CornerRadius(0.28f * ppm, 0.28f * ppm)
                )
                drawArc(
                    color = Color(0xFFFFB703),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(basePos.x - 0.36f * ppm, basePos.y - 0.95f * ppm),
                    size = Size(0.72f * ppm, 0.56f * ppm)
                )
                drawContext.canvas.nativeCanvas.apply {
                    signTextPaint.color = android.graphics.Color.rgb(25, 25, 28)
                    signTextPaint.textSize = (ppm * 0.24f).coerceIn(9f, 22f)
                    drawText(prop.label, basePos.x, basePos.y - 0.32f * ppm, signTextPaint)
                }
            }

            RoadsidePropType.QUARRY_SIGN -> {
                drawLine(Color(0xFF495057), Offset(basePos.x, basePos.y), Offset(basePos.x, basePos.y - 1.4f * ppm), ppm * 0.08f)
                val diamond = Path().apply {
                    moveTo(basePos.x, basePos.y - 2.0f * ppm)
                    lineTo(basePos.x + 0.45f * ppm, basePos.y - 1.55f * ppm)
                    lineTo(basePos.x, basePos.y - 1.1f * ppm)
                    lineTo(basePos.x - 0.45f * ppm, basePos.y - 1.55f * ppm)
                    close()
                }
                drawPath(diamond, Color(0xFFFFB703))
                drawPath(diamond, Color(0xFF1A1A1A), style = Stroke(ppm * 0.05f))
            }

            RoadsidePropType.PRAYER_FLAGS -> {
                val leftPole = Offset(basePos.x - 1.4f * ppm, basePos.y - 2.1f * ppm)
                val rightPole = Offset(basePos.x + 1.4f * ppm, basePos.y - 2.1f * ppm)
                drawLine(Color(0xFF6C584C), Offset(leftPole.x, basePos.y), leftPole, ppm * 0.06f)
                drawLine(Color(0xFF6C584C), Offset(rightPole.x, basePos.y), rightPole, ppm * 0.06f)
                val flagColors = arrayOf(Color(0xFF219EBC), Color.White, Color(0xFFE63946), Color(0xFF2A9D8F), Color(0xFFFFB703))
                for (f in 0 until 7) {
                    val t = (f + 0.5f) / 7f
                    val fx = leftPole.x + (rightPole.x - leftPole.x) * t
                    val fy = leftPole.y + sin(t * PI.toFloat()) * ppm * 0.35f
                    val wave = sin(animTime * 8f + f) * ppm * 0.08f
                    drawRect(
                        color = flagColors[f % flagColors.size],
                        topLeft = Offset(fx - 0.14f * ppm, fy + wave),
                        size = Size(0.26f * ppm, 0.32f * ppm)
                    )
                }
            }
        }
    }

    private fun DrawScope.drawTerrainAndObstacles(
        sim: GameSimulation,
        minVisX: Float,
        maxVisX: Float,
        worldToScreen: (Float, Float) -> Offset,
        ppm: Float,
        quality: GraphicsQuality
    ) {
        val terrain = sim.terrain
        val step = 0.42f
        val startX = floor(minVisX / step) * step
        val endX = maxVisX + step

        val fillPath = Path()
        val rimPath = Path()
        val strataPath = Path()
        var first = true
        var x = startX
        while (x <= endX) {
            val gy = terrain.rawGroundHeight(x)
            val pt = worldToScreen(x, gy)
            val strataY = gy - 0.65f - sin(x * 0.65f) * 0.18f
            val stPt = worldToScreen(x, strataY)
            if (first) {
                fillPath.moveTo(pt.x, size.height + 60f)
                fillPath.lineTo(pt.x, pt.y)
                rimPath.moveTo(pt.x, pt.y)
                strataPath.moveTo(stPt.x, stPt.y)
                first = false
            } else {
                fillPath.lineTo(pt.x, pt.y)
                rimPath.lineTo(pt.x, pt.y)
                strataPath.lineTo(stPt.x, stPt.y)
            }
            x += step
        }
        val lastPt = worldToScreen(endX, terrain.rawGroundHeight(endX))
        fillPath.lineTo(lastPt.x, size.height + 60f)
        fillPath.close()

        val earthBrush = when (sim.map) {
            GameMap.GAON_SADAK -> Brush.verticalGradient(
                colors = listOf(Color(0xFFD07B36), Color(0xFF8C4A1F), Color(0xFF3E1F0D))
            )
            GameMap.PAHADI_GHAAT -> Brush.verticalGradient(
                colors = listOf(Color(0xFF767F6C), Color(0xFF474E49), Color(0xFF1E2324))
            )
            GameMap.HIMALAYAN_RIDGE -> Brush.verticalGradient(
                colors = listOf(Color(0xFF7197B3), Color(0xFF364D62), Color(0xFF141E28))
            )
        }
        drawPath(fillPath, brush = earthBrush)

        // HCR2-style wavy subsurface strata ribbon beneath the road crust (MEDIUM+)
        if (quality >= GraphicsQuality.MEDIUM) {
            val strataRibbonColor = when (sim.map) {
                GameMap.GAON_SADAK -> Color(0x5552250B)
                GameMap.PAHADI_GHAAT -> Color(0x55222728)
                GameMap.HIMALAYAN_RIDGE -> Color(0x55A8E6FF)
            }
            drawPath(
                strataPath,
                color = strataRibbonColor,
                style = Stroke(width = ppm * 0.44f, cap = StrokeCap.Round)
            )
        }

        // Biome subsurface strata & road edge accents for rich tactile depth
        val detailSpacing = if (quality >= GraphicsQuality.HIGH) 2.6f else 4.2f
        val detailStart = floor(minVisX / detailSpacing).toInt()
        val detailEnd = floor(maxVisX / detailSpacing).toInt() + 1
        for (d in detailStart..detailEnd) {
            val dx = d * detailSpacing
            val gy = terrain.rawGroundHeight(dx)
            val surfacePt = worldToScreen(dx, gy)
            val strataPt = worldToScreen(dx + 0.55f, gy - 0.90f - abs(d % 3) * 0.38f)
            when (sim.map) {
                GameMap.GAON_SADAK -> {
                    // Warm soil pebbles & lush grass blades + marigold wildflowers along the village road
                    drawCircle(Color(0x483D1B07), ppm * 0.14f, strataPt)
                    if (quality >= GraphicsQuality.HIGH && abs(d) % 2 == 0) {
                        drawLine(
                            color = Color(0xFF8AC926),
                            start = Offset(surfacePt.x, surfacePt.y - ppm * 0.04f),
                            end = Offset(surfacePt.x - ppm * 0.10f, surfacePt.y - ppm * 0.28f),
                            strokeWidth = (ppm * 0.055f).coerceAtLeast(2f),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFF5A9E2B),
                            start = Offset(surfacePt.x + ppm * 0.04f, surfacePt.y - ppm * 0.04f),
                            end = Offset(surfacePt.x + ppm * 0.14f, surfacePt.y - ppm * 0.24f),
                            strokeWidth = (ppm * 0.05f).coerceAtLeast(2f),
                            cap = StrokeCap.Round
                        )
                        if (abs(d) % 4 == 0) {
                            drawCircle(Color(0xFFFFCA3A), ppm * 0.065f, Offset(surfacePt.x + ppm * 0.08f, surfacePt.y - ppm * 0.22f))
                        }
                    }
                }
                GameMap.PAHADI_GHAAT -> {
                    // Layered granite boulders & mountain highway yellow-black reflector posts
                    drawRoundRect(
                        color = Color(0x48262B2B),
                        topLeft = Offset(strataPt.x - ppm * 0.30f, strataPt.y),
                        size = Size(ppm * 0.60f, ppm * 0.20f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    if (abs(d) % 3 == 0) {
                        drawRect(Color(0xFFF8F9FA), Offset(surfacePt.x - ppm * 0.05f, surfacePt.y - ppm * 0.42f), Size(ppm * 0.10f, ppm * 0.36f))
                        drawRect(Color(0xFFFFB703), Offset(surfacePt.x - ppm * 0.05f, surfacePt.y - ppm * 0.42f), Size(ppm * 0.10f, ppm * 0.12f))
                    } else if (quality >= GraphicsQuality.HIGH) {
                        // Dashed yellow mountain highway centerline edge mark
                        drawLine(
                            color = Color(0xCCFFD166),
                            start = Offset(surfacePt.x - ppm * 0.24f, surfacePt.y + ppm * 0.02f),
                            end = Offset(surfacePt.x + ppm * 0.24f, surfacePt.y + ppm * 0.02f),
                            strokeWidth = (ppm * 0.065f).coerceAtLeast(2.2f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                GameMap.HIMALAYAN_RIDGE -> {
                    // Glacial ice crystal veins under the snow crust
                    drawLine(
                        color = Color(0x77A8E6FF),
                        start = Offset(strataPt.x - ppm * 0.34f, strataPt.y),
                        end = Offset(strataPt.x + ppm * 0.34f, strataPt.y + ppm * 0.11f),
                        strokeWidth = ppm * 0.095f,
                        cap = StrokeCap.Round
                    )
                    if (quality >= GraphicsQuality.HIGH && abs(d) % 2 == 0) {
                        drawCircle(Color(0xEEFFFFFF), ppm * 0.06f, Offset(surfacePt.x, surfacePt.y - ppm * 0.05f))
                    }
                }
            }
        }

        // Deep road-rim contact shadow for crisp 3D depth separation (MEDIUM+)
        if (quality >= GraphicsQuality.MEDIUM) {
            drawPath(
                rimPath,
                color = Color(0x55180B04),
                style = Stroke(width = ppm * 0.40f, cap = StrokeCap.Round)
            )
        }
        // Sub-rim ice / asphalt highlight layer + crisp biome top rim
        if (sim.map == GameMap.HIMALAYAN_RIDGE) {
            drawPath(
                rimPath,
                color = Color(0xFF90E0EF),
                style = Stroke(width = ppm * 0.34f, cap = StrokeCap.Round)
            )
        }
        drawPath(
            rimPath,
            color = when (sim.map) {
                GameMap.GAON_SADAK -> Color(0xFF6BB33B)
                GameMap.PAHADI_GHAAT -> Color(0xFFA9B2AA)
                GameMap.HIMALAYAN_RIDGE -> Color(0xFFF4FAFF)
            },
            style = Stroke(width = ppm * 0.22f, cap = StrokeCap.Round)
        )
        // Bright top highlight sheen along road rim (HIGH+)
        if (quality >= GraphicsQuality.HIGH) {
            drawPath(
                rimPath,
                color = when (sim.map) {
                    GameMap.GAON_SADAK -> Color(0x88A7E95E)
                    GameMap.PAHADI_GHAAT -> Color(0x66FFFFFF)
                    GameMap.HIMALAYAN_RIDGE -> Color(0xCCFFFFFF)
                },
                style = Stroke(width = ppm * 0.065f, cap = StrokeCap.Round)
            )
        }

        for (i in terrain.zones.indices) {
            val z = terrain.zones[i]
            if (z.endX < minVisX || z.startX > maxVisX) continue

            when (z.surfaceType) {
                SurfaceType.SPEED_BREAKER -> {
                    val segs = 18
                    for (s in 0 until segs) {
                        val x0 = z.startX + (z.endX - z.startX) * (s.toFloat() / segs)
                        val x1 = z.startX + (z.endX - z.startX) * ((s + 1f) / segs)
                        val p0 = worldToScreen(x0, terrain.rawGroundHeight(x0))
                        val p1 = worldToScreen(x1, terrain.rawGroundHeight(x1))
                        drawLine(
                            color = if (s % 2 == 0) Color(0xFFFFD166) else Color(0xFF1A1A1A),
                            start = p0,
                            end = p1,
                            strokeWidth = ppm * 0.28f,
                            cap = StrokeCap.Butt
                        )
                    }
                }

                SurfaceType.MUD -> {
                    val mudPath = Path()
                    var mx = z.startX
                    var mFirst = true
                    while (mx <= z.endX) {
                        val pt = worldToScreen(mx, terrain.rawGroundHeight(mx))
                        if (mFirst) {
                            mudPath.moveTo(pt.x, pt.y)
                            mFirst = false
                        } else {
                            mudPath.lineTo(pt.x, pt.y)
                        }
                        mx += 0.4f
                    }
                    drawPath(mudPath, color = Color(0xFF4B2E19), style = Stroke(width = ppm * 0.36f, cap = StrokeCap.Round))
                    drawPath(mudPath, color = Color(0xFF6E472B), style = Stroke(width = ppm * 0.11f, cap = StrokeCap.Round))
                }

                SurfaceType.WATER -> {
                    val pStart = worldToScreen(z.startX, terrain.rawBaseTerrain(z.startX) - 0.14f)
                    val pEnd = worldToScreen(z.endX, terrain.rawBaseTerrain(z.endX) - 0.14f)
                    val waterPoly = Path().apply {
                        moveTo(pStart.x, pStart.y)
                        lineTo(pEnd.x, pEnd.y)
                        var wx = z.endX
                        while (wx >= z.startX) {
                            val pt = worldToScreen(wx, terrain.rawGroundHeight(wx))
                            lineTo(pt.x, pt.y)
                            wx -= 0.5f
                        }
                        close()
                    }
                    drawPath(waterPoly, color = Color(0xAA219EBC))
                    drawLine(color = Color(0xCC90E0EF), start = pStart, end = pEnd, strokeWidth = ppm * 0.09f)
                }

                SurfaceType.BOOST_RAMP -> {
                    val rampPath = Path()
                    var rx = z.startX
                    var rFirst = true
                    while (rx <= z.endX - 0.4f) {
                        val pt = worldToScreen(rx, terrain.rawGroundHeight(rx))
                        if (rFirst) {
                            rampPath.moveTo(pt.x, pt.y)
                            rFirst = false
                        } else {
                            rampPath.lineTo(pt.x, pt.y)
                        }
                        rx += 0.35f
                    }
                    drawPath(rampPath, color = Color(0xFFFF5400), style = Stroke(width = ppm * 0.34f, cap = StrokeCap.Round))
                    drawPath(rampPath, color = Color(0xFFFFD166), style = Stroke(width = ppm * 0.12f, cap = StrokeCap.Round))
                }

                SurfaceType.BAMBOO_BRIDGE -> {
                    if (z.bridgeIndex >= 0) {
                        val bridge = terrain.bridges[z.bridgeIndex]
                        val c0 = worldToScreen(bridge.startX + 1.2f, bridge.startY - 2.0f)
                        val c1 = worldToScreen(bridge.endX - 1.2f, bridge.endY - 2.0f)
                        drawLine(Color(0x99219EBC), c0, c1, strokeWidth = ppm * 0.8f, cap = StrokeCap.Round)

                        val leftAnchor = worldToScreen(bridge.startX, bridge.startY)
                        val rightAnchor = worldToScreen(bridge.endX, bridge.endY)
                        drawLine(Color(0xFF5C3A21), Offset(leftAnchor.x, leftAnchor.y + ppm * 0.3f), Offset(leftAnchor.x, leftAnchor.y - ppm * 0.9f), ppm * 0.14f)
                        drawLine(Color(0xFF5C3A21), Offset(rightAnchor.x, rightAnchor.y + ppm * 0.3f), Offset(rightAnchor.x, rightAnchor.y - ppm * 0.9f), ppm * 0.14f)

                        val ropePath = Path()
                        for (p in 0 until bridge.plankCount) {
                            val t = p.toFloat() / (bridge.plankCount - 1)
                            val px = bridge.startX + (bridge.endX - bridge.startX) * t
                            val py = bridge.heightAt(px)
                            val scr = worldToScreen(px, py)
                            if (p == 0) ropePath.moveTo(scr.x, scr.y - ppm * 0.75f)
                            else ropePath.lineTo(scr.x, scr.y - ppm * 0.75f)
                        }
                        drawPath(ropePath, color = Color(0xFFD4A373), style = Stroke(width = ppm * 0.055f))

                        for (p in 0 until bridge.plankCount - 1) {
                            val t0 = p.toFloat() / (bridge.plankCount - 1)
                            val t1 = (p + 1f) / (bridge.plankCount - 1)
                            val x0 = bridge.startX + (bridge.endX - bridge.startX) * t0
                            val x1 = bridge.startX + (bridge.endX - bridge.startX) * t1
                            val pt0 = worldToScreen(x0, bridge.heightAt(x0))
                            val pt1 = worldToScreen(x1, bridge.heightAt(x1))
                            drawLine(
                                color = if (p % 2 == 0) Color(0xFFC89F5D) else Color(0xFFB08949),
                                start = pt0,
                                end = pt1,
                                strokeWidth = ppm * 0.20f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color(0xAA8D6E63),
                                start = pt0,
                                end = Offset(pt0.x, pt0.y - ppm * 0.75f),
                                strokeWidth = ppm * 0.03f
                            )
                        }
                    }
                }

                else -> Unit
            }
        }
    }

    private fun DrawScope.drawRollingBoulder(center: Offset, radiusPx: Float, angleRad: Float) {
        rotate(degrees = -(angleRad * 180f / PI.toFloat()), pivot = center) {
            drawCircle(color = Color(0xFF5C5B57), radius = radiusPx, center = center)
            drawCircle(color = Color(0xFF3E3D3A), radius = radiusPx, center = center, style = Stroke(radiusPx * 0.14f))
            drawCircle(color = Color(0xFF7D7B75), radius = radiusPx * 0.34f, center = Offset(center.x - radiusPx * 0.25f, center.y - radiusPx * 0.25f))
            drawCircle(color = Color(0xFF42403C), radius = radiusPx * 0.24f, center = Offset(center.x + radiusPx * 0.30f, center.y + radiusPx * 0.20f))
        }
    }

    private fun DrawScope.drawCollectibles(
        sim: GameSimulation,
        minVisX: Float,
        maxVisX: Float,
        worldToScreen: (Float, Float) -> Offset,
        ppm: Float
    ) {
        val pulse = 1f + 0.08f * sin(sim.animTime * 6.5f)

        for (i in sim.terrain.coins.indices) {
            val c = sim.terrain.coins[i]
            if (c.collected || c.x < minVisX || c.x > maxVisX) continue
            val pos = worldToScreen(c.x, c.y + sin(sim.animTime * 4.5f + c.x) * 0.09f)
            val r = ppm * (if (c.value >= 100) 0.44f else if (c.value >= 25) 0.39f else 0.34f) * pulse
            drawPureGoldenCoin(
                center = pos,
                radius = r,
                shimmerPhase = sim.animTime * 5.5f + c.x,
                isHighValue = c.value >= 100
            )
        }

        for (i in sim.terrain.fuelPickups.indices) {
            val f = sim.terrain.fuelPickups[i]
            if (f.collected || f.x < minVisX || f.x > maxVisX) continue
            val bob = sin(sim.animTime * 4f + f.x) * 0.10f
            val pos = worldToScreen(f.x, f.y + bob)
            val cw = ppm * 0.62f
            val ch = ppm * 0.78f

            drawCircle(
                color = Color(0x44E63946),
                radius = ppm * (0.62f + 0.08f * sin(sim.animTime * 6f)),
                center = pos
            )
            drawRoundRect(
                color = Color(0xFFD62828),
                topLeft = Offset(pos.x - cw * 0.5f, pos.y - ch * 0.5f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(ppm * 0.10f, ppm * 0.10f)
            )
            drawRoundRect(
                color = Color(0xFF780000),
                topLeft = Offset(pos.x - cw * 0.5f, pos.y - ch * 0.5f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(ppm * 0.10f, ppm * 0.10f),
                style = Stroke(width = ppm * 0.045f)
            )
            drawRect(
                color = Color(0xFFFFD166),
                topLeft = Offset(pos.x + cw * 0.10f, pos.y - ch * 0.66f),
                size = Size(cw * 0.24f, ch * 0.18f)
            )
            drawLine(Color(0xFFFF9F1C), Offset(pos.x - cw * 0.28f, pos.y - ch * 0.20f), Offset(pos.x + cw * 0.28f, pos.y + ch * 0.25f), ppm * 0.05f)
            drawLine(Color(0xFFFF9F1C), Offset(pos.x + cw * 0.28f, pos.y - ch * 0.20f), Offset(pos.x - cw * 0.28f, pos.y + ch * 0.25f), ppm * 0.05f)
        }
    }

    private fun DrawScope.drawParticles(
        sim: GameSimulation,
        worldToScreen: (Float, Float) -> Offset,
        ppm: Float
    ) {
        for (i in sim.particles.indices) {
            val p = sim.particles[i]
            if (!p.active) continue
            val pos = worldToScreen(p.x, p.y)
            val rad = p.size * ppm
            val color = when (p.kind) {
                ParticleKind.SMOKE -> Color(0xFF495057).copy(alpha = p.alpha * 0.68f)
                ParticleKind.DUST -> Color(0xFFBC8A5F).copy(alpha = p.alpha * 0.65f)
                ParticleKind.MUD -> Color(0xFF4A2C16).copy(alpha = p.alpha * 0.90f)
                ParticleKind.WATER -> Color(0xFF48CAE4).copy(alpha = p.alpha * 0.85f)
                ParticleKind.SPARK -> Color(0xFFFFD166).copy(alpha = p.alpha)
                ParticleKind.COIN_SPARKLE -> Color(0xFFFFF3B0).copy(alpha = p.alpha)
                ParticleKind.STEAM -> Color(0xFFF8F9FA).copy(alpha = p.alpha * 0.75f)
                ParticleKind.NITRO_FLAME -> Color(0xFF00D4FF).copy(alpha = p.alpha * 0.92f)
            }
            if (p.kind == ParticleKind.SMOKE) {
                drawCircle(color = color, radius = rad, center = pos, style = Stroke(width = (rad * 0.45f).coerceAtLeast(2f)))
            } else {
                drawCircle(color = color, radius = rad, center = pos)
            }
        }
    }

    private fun DrawScope.drawFloatingPopups(
        sim: GameSimulation,
        worldToScreen: (Float, Float) -> Offset,
        ppm: Float
    ) {
        val canvas = drawContext.canvas.nativeCanvas
        for (i in sim.popups.indices) {
            val pop = sim.popups[i]
            if (!pop.active) continue
            val pos = worldToScreen(pop.worldX, pop.worldY)
            val alpha = ((1f - pop.age / pop.maxAge).coerceIn(0f, 1f) * 255).toInt()
            val textSz = (ppm * 0.46f).coerceIn(22f, 44f)
            popupStrokePaint.textSize = textSz
            popupStrokePaint.alpha = alpha
            popupFillPaint.textSize = textSz
            popupFillPaint.color = when {
                pop.isGold -> android.graphics.Color.rgb(255, 214, 70)
                pop.isPositive -> android.graphics.Color.rgb(66, 232, 165)
                else -> android.graphics.Color.rgb(255, 92, 92)
            }
            popupFillPaint.alpha = alpha
            canvas.drawText(pop.text, pos.x, pos.y, popupStrokePaint)
            canvas.drawText(pop.text, pos.x, pos.y, popupFillPaint)
        }
    }

    private fun DrawScope.drawSpeedLines(animTime: Float, isNitro: Boolean) {
        val w = size.width
        val h = size.height
        val color = if (isNitro) Color(0x8800E5FF) else Color(0x66FFF8E7)
        for (i in 0 until 12) {
            val y = ((i * 89f + animTime * 120f) % h)
            val len = 65f + (i % 3) * 45f
            val isLeft = i % 2 == 0
            val x0 = if (isLeft) 0f else w - len
            val x1 = if (isLeft) len else w
            drawLine(color = color, start = Offset(x0, y), end = Offset(x1, y), strokeWidth = 4.5f, cap = StrokeCap.Round)
        }
    }

    private fun DrawScope.drawAtmosphericForeground(
        map: GameMap,
        camX: Float,
        animTime: Float,
        quality: GraphicsQuality
    ) {
        val w = size.width
        val h = size.height
        val count = if (quality == GraphicsQuality.ULTRA) 18 else 10
        when (map) {
            GameMap.GAON_SADAK -> {
                // Warm floating golden sunlit dust motes
                for (i in 0 until count) {
                    val mx = ((i * 113f - camX * 26f - animTime * 18f) % w + w) % w
                    val my = h * (0.25f + ((i * 37) % 55) / 100f) + sin(animTime * 2.2f + i) * 14f
                    val alpha = 0.22f + 0.18f * sin(animTime * 3.1f + i * 1.4f)
                    drawCircle(
                        color = Color(0xFFFFF3B0).copy(alpha = alpha.coerceIn(0.08f, 0.45f)),
                        radius = 2.2f + (i % 3) * 1.3f,
                        center = Offset(mx, my)
                    )
                }
            }
            GameMap.PAHADI_GHAAT -> {
                // Drifting misty mountain cloud wisps
                for (i in 0 until (count / 2).coerceAtLeast(4)) {
                    val period = w + 260f
                    val mx = ((i * 250f - camX * 22f - animTime * 22f) % period + period) % period - 130f
                    val my = h * (0.48f + (i % 3) * 0.14f)
                    drawOval(
                        color = Color(0x22E8F7FC),
                        topLeft = Offset(mx, my),
                        size = Size(160f + (i % 2) * 70f, 34f)
                    )
                }
            }
            GameMap.HIMALAYAN_RIDGE -> {
                // Extra foreground bokeh snow sparkles
                for (i in 0 until count) {
                    val sx = ((i * 131f - camX * 34f - animTime * 56f) % w + w) % w
                    val sy = ((i * 89f + animTime * 48f) % h)
                    drawCircle(
                        color = Color(0x55E0F7FF),
                        radius = 3.2f + (i % 3) * 1.5f,
                        center = Offset(sx, sy)
                    )
                }
            }
        }
    }

    private fun DrawScope.drawUltraCinematicGrade(map: GameMap) {
        val w = size.width
        val h = size.height
        val glowColor = when (map) {
            GameMap.GAON_SADAK -> Color(0x18FFAD33)
            GameMap.PAHADI_GHAAT -> Color(0x1490E0EF)
            GameMap.HIMALAYAN_RIDGE -> Color(0x18B5E2FA)
        }
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(glowColor, Color.Transparent, Color(0x320B0705))
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, Color(0x420A0604)),
                center = Offset(w * 0.5f, h * 0.48f),
                radius = max(w, h) * 0.72f
            )
        )
    }
}
