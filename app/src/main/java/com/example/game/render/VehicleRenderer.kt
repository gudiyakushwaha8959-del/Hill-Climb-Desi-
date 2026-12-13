package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.game.model.GraphicsQuality
import com.example.game.model.RunEndReason
import com.example.game.model.VehicleType
import com.example.game.physics.GameSimulation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object VehicleRenderer {

    fun DrawScope.drawSimulationVehicle(
        sim: GameSimulation,
        worldToScreen: (Float, Float) -> Offset,
        ppm: Float,
        quality: GraphicsQuality = GraphicsQuality.HIGH
    ) {
        val vibeY = sin(sim.idleVibePhase) * 0.012f
        val chassisScreen = worldToScreen(sim.chassisX, sim.chassisY + vibeY)
        val rearScreen = worldToScreen(sim.rearWheelX, sim.rearWheelY)
        val frontScreen = worldToScreen(sim.frontWheelX, sim.frontWheelY)
        val headScreen = worldToScreen(sim.headWorldX, sim.headWorldY)

        val angleDeg = -(sim.chassisAngle * 180f / PI.toFloat())

        // Dynamic soft ground shadow beneath vehicle (MEDIUM+)
        if (quality >= GraphicsQuality.MEDIUM) {
            val groundY = sim.terrain.rawGroundHeight(sim.chassisX)
            val heightAboveGround = (sim.chassisY - groundY).coerceAtLeast(0f)
            val shadowAlpha = (0.48f - heightAboveGround * 0.10f).coerceIn(0f, 0.48f)
            if (shadowAlpha > 0.03f) {
                val shadowCenter = worldToScreen(sim.chassisX, groundY)
                val shadowW = (3.4f - heightAboveGround * 0.16f).coerceIn(1.5f, 3.5f) * ppm
                val shadowH = 0.34f * ppm
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0A0705).copy(alpha = shadowAlpha), Color.Transparent),
                        center = shadowCenter,
                        radius = shadowW * 0.55f
                    ),
                    topLeft = Offset(shadowCenter.x - shadowW * 0.5f, shadowCenter.y - shadowH * 0.5f),
                    size = Size(shadowW, shadowH)
                )
            }
        }

        // Long HCR coil-over suspension struts connecting chassis wheel wells to wheel hubs
        val cosA = cos(sim.chassisAngle)
        val sinA = sin(sim.chassisAngle)
        val rearAnchorW = Offset(
            sim.chassisX + sim.vehicle.rearAxleX * cosA - sim.vehicle.axleY * sinA,
            sim.chassisY + sim.vehicle.rearAxleX * sinA + sim.vehicle.axleY * cosA
        )
        val frontAnchorW = Offset(
            sim.chassisX + sim.vehicle.frontAxleX * cosA - sim.vehicle.axleY * sinA,
            sim.chassisY + sim.vehicle.frontAxleX * sinA + sim.vehicle.axleY * cosA
        )
        drawCoilSpring(worldToScreen(rearAnchorW.x, rearAnchorW.y), rearScreen, ppm, quality)
        drawCoilSpring(worldToScreen(frontAnchorW.x, frontAnchorW.y), frontScreen, ppm, quality)

        // Flowing checkered gamchha scarf behind driver
        drawGamchhaScarf(sim.scarfX, sim.scarfY, worldToScreen, ppm)

        // Expressive Desi driver visible inside open-air rally cabin
        drawDriverHead(
            headCenter = headScreen,
            angleDeg = angleDeg,
            ppm = ppm,
            isCrashed = sim.endReason == RunEndReason.CRASHED,
            crashStarPhase = sim.crashStarPhase
        )

        // Sporty Desi Hill Climber Car chassis
        rotate(degrees = angleDeg, pivot = chassisScreen) {
            drawDesiCarChassis(
                center = chassisScreen,
                ppm = ppm,
                brakeLightOn = sim.brakePressed,
                nitroActive = sim.nitroTimeLeft > 0f,
                animTime = sim.animTime,
                quality = quality
            )
        }

        // Chunky HCR off-road car wheels with spinning 5-spoke golden alloy rims, brake discs & landing squash
        drawCarWheel(
            center = rearScreen,
            radiusPx = sim.vehicle.rearWheelRadius * ppm,
            rotationRad = -sim.rearWheelAngle,
            squash = sim.rearSquash,
            brakeActive = sim.brakePressed,
            quality = quality
        )
        drawCarWheel(
            center = frontScreen,
            radiusPx = sim.vehicle.frontWheelRadius * ppm,
            rotationRad = -sim.frontWheelAngle,
            squash = sim.frontSquash,
            brakeActive = sim.brakePressed,
            quality = quality
        )
    }

    /**
     * Showcase car renderer for Title Screen diorama and Garage preview.
     */
    fun DrawScope.drawPreviewVehicle(
        vehicle: VehicleType,
        groundCenter: Offset,
        ppm: Float,
        animTime: Float,
        bounceOffsetPx: Float = 0f,
        quality: GraphicsQuality = GraphicsQuality.HIGH
    ) {
        val vibePx = sin(animTime * 22f) * (ppm * 0.015f)
        val chassisCenter = Offset(groundCenter.x, groundCenter.y - ppm * 0.96f + vibePx - bounceOffsetPx)
        val rearCenter = Offset(chassisCenter.x + vehicle.rearAxleX * ppm, groundCenter.y - vehicle.rearWheelRadius * ppm)
        val frontCenter = Offset(chassisCenter.x + vehicle.frontAxleX * ppm, groundCenter.y - vehicle.frontWheelRadius * ppm)

        // Rich under-car contact shadow for realistic grounding in Lobby & Garage
        if (quality >= GraphicsQuality.MEDIUM) {
            val shadowW = 3.7f * ppm
            val shadowH = 0.42f * ppm
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x990A0705), Color(0x440A0705), Color.Transparent),
                    center = Offset(groundCenter.x, groundCenter.y + ppm * 0.04f),
                    radius = shadowW * 0.52f
                ),
                topLeft = Offset(groundCenter.x - shadowW * 0.5f, groundCenter.y - shadowH * 0.42f),
                size = Size(shadowW, shadowH)
            )
        }

        drawCoilSpring(
            Offset(chassisCenter.x + vehicle.rearAxleX * ppm, chassisCenter.y - vehicle.axleY * ppm),
            rearCenter,
            ppm,
            quality
        )
        drawCoilSpring(
            Offset(chassisCenter.x + vehicle.frontAxleX * ppm, chassisCenter.y - vehicle.axleY * ppm),
            frontCenter,
            ppm,
            quality
        )

        val headOffset = Offset(
            chassisCenter.x - 0.18f * ppm,
            chassisCenter.y - 1.06f * ppm
        )
        val sx = FloatArray(5) { i -> headOffset.x - i * ppm * 0.16f }
        val sy = FloatArray(5) { i -> headOffset.y + ppm * 0.16f + sin(animTime * 9f + i * 1.1f) * ppm * 0.04f }
        drawScarfDirect(sx, sy, ppm)

        drawDriverHead(headOffset, 0f, ppm, isCrashed = false, crashStarPhase = 0f)
        drawDesiCarChassis(
            center = chassisCenter,
            ppm = ppm,
            brakeLightOn = false,
            nitroActive = false,
            animTime = animTime,
            quality = quality
        )

        drawCarWheel(
            center = rearCenter,
            radiusPx = vehicle.rearWheelRadius * ppm,
            rotationRad = animTime * 0.6f,
            squash = 1f,
            brakeActive = false,
            quality = quality
        )
        drawCarWheel(
            center = frontCenter,
            radiusPx = vehicle.frontWheelRadius * ppm,
            rotationRad = animTime * 0.6f,
            squash = 1f,
            brakeActive = false,
            quality = quality
        )
    }

    private fun DrawScope.drawCoilSpring(
        top: Offset,
        bottom: Offset,
        ppm: Float,
        quality: GraphicsQuality
    ) {
        val dx = bottom.x - top.x
        val dy = bottom.y - top.y
        val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val amp = ppm * 0.115f
        val coils = 6

        // Hydraulic shock damper tube + metallic piston shaft
        drawLine(
            color = Color(0xFF2B3036),
            start = top,
            end = bottom,
            strokeWidth = ppm * 0.085f,
            cap = StrokeCap.Round
        )
        if (quality >= GraphicsQuality.HIGH) {
            drawLine(
                color = Color(0xFFCED4DA),
                start = Offset(top.x + dx * 0.45f, top.y + dy * 0.45f),
                end = bottom,
                strokeWidth = ppm * 0.038f,
                cap = StrokeCap.Round
            )
        }

        // Bright golden rally coil spring
        val path = Path().apply {
            moveTo(top.x, top.y)
            for (i in 1 until coils) {
                val t = i.toFloat() / coils
                val side = if (i % 2 == 0) 1f else -1f
                lineTo(top.x + dx * t + nx * amp * side, top.y + dy * t + ny * amp * side)
            }
            lineTo(bottom.x, bottom.y)
        }
        if (quality >= GraphicsQuality.HIGH) {
            drawPath(
                path = path,
                color = Color(0xFF8C5300),
                style = Stroke(width = ppm * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        drawPath(
            path = path,
            color = Color(0xFFFFD166),
            style = Stroke(width = ppm * 0.052f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    private fun DrawScope.drawDesiCarChassis(
        center: Offset,
        ppm: Float,
        brakeLightOn: Boolean,
        nitroActive: Boolean,
        animTime: Float,
        quality: GraphicsQuality
    ) {
        val carRed = Color(0xFFE62E2D)
        val carDarkRed = Color(0xFF931212)
        val rallyGold = Color(0xFFFFC300)
        val darkBumper = Color(0xFF1F2327)
        val chrome = Color(0xFFF1F3F5)

        // Volumetric Warm Headlight Beam Cone projecting ahead of the car (MEDIUM+)
        if (quality >= GraphicsQuality.MEDIUM) {
            val lamp = Offset(center.x + 1.66f * ppm, center.y - 0.34f * ppm)
            val beamLen = if (quality == GraphicsQuality.ULTRA) 3.4f * ppm else 2.6f * ppm
            val beamPath = Path().apply {
                moveTo(lamp.x, lamp.y - 0.11f * ppm)
                lineTo(lamp.x + beamLen, lamp.y - 0.62f * ppm)
                lineTo(lamp.x + beamLen, lamp.y + 0.56f * ppm)
                lineTo(lamp.x, lamp.y + 0.11f * ppm)
                close()
            }
            val beamAlpha = when (quality) {
                GraphicsQuality.ULTRA -> 0.34f
                GraphicsQuality.HIGH -> 0.26f
                else -> 0.17f
            }
            drawPath(
                path = beamPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFF3B0).copy(alpha = beamAlpha),
                        Color(0xFFFFD166).copy(alpha = beamAlpha * 0.45f),
                        Color.Transparent
                    ),
                    startX = lamp.x,
                    endX = lamp.x + beamLen
                )
            )
            if (quality >= GraphicsQuality.HIGH) {
                val corePath = Path().apply {
                    moveTo(lamp.x, lamp.y - 0.06f * ppm)
                    lineTo(lamp.x + beamLen * 0.68f, lamp.y - 0.26f * ppm)
                    lineTo(lamp.x + beamLen * 0.68f, lamp.y + 0.24f * ppm)
                    lineTo(lamp.x, lamp.y + 0.06f * ppm)
                    close()
                }
                drawPath(
                    path = corePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0x55FFFFFF), Color.Transparent),
                        startX = lamp.x,
                        endX = lamp.x + beamLen * 0.68f
                    )
                )
            }
        }

        // Heavy-duty black undercarriage & exhaust pipe
        drawRoundRect(
            color = darkBumper,
            topLeft = Offset(center.x - 1.56f * ppm, center.y - 0.04f * ppm),
            size = Size(3.16f * ppm, 0.28f * ppm),
            cornerRadius = CornerRadius(0.10f * ppm, 0.10f * ppm)
        )
        // Rear chrome exhaust tailpipe
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE9ECEF), Color(0xFF868E96), Color(0xFF495057)),
                startY = center.y + 0.03f * ppm,
                endY = center.y + 0.16f * ppm
            ),
            topLeft = Offset(center.x - 1.74f * ppm, center.y + 0.04f * ppm),
            size = Size(0.26f * ppm, 0.11f * ppm),
            cornerRadius = CornerRadius(0.04f * ppm, 0.04f * ppm)
        )

        // Open-air rally roll-bar & rear pillar behind driver
        val rollBar = Path().apply {
            moveTo(center.x - 1.15f * ppm, center.y - 0.56f * ppm)
            lineTo(center.x - 0.85f * ppm, center.y - 1.24f * ppm)
            lineTo(center.x + 0.30f * ppm, center.y - 1.24f * ppm)
            lineTo(center.x + 0.72f * ppm, center.y - 0.62f * ppm)
        }
        drawPath(
            rollBar,
            color = darkBumper,
            style = Stroke(width = ppm * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        if (quality >= GraphicsQuality.HIGH) {
            drawPath(
                rollBar,
                color = Color(0x55CED4DA),
                style = Stroke(width = ppm * 0.03f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Sloped front windshield glass with crisp specular highlight
        drawLine(
            color = Color(0xCC90E0EF),
            start = Offset(center.x + 0.30f * ppm, center.y - 1.22f * ppm),
            end = Offset(center.x + 0.72f * ppm, center.y - 0.62f * ppm),
            strokeWidth = ppm * 0.095f,
            cap = StrokeCap.Round
        )
        if (quality >= GraphicsQuality.MEDIUM) {
            drawLine(
                color = Color(0xBBFFFFFF),
                start = Offset(center.x + 0.36f * ppm, center.y - 1.13f * ppm),
                end = Offset(center.x + 0.56f * ppm, center.y - 0.84f * ppm),
                strokeWidth = ppm * 0.03f,
                cap = StrokeCap.Round
            )
        }

        // Rear luggage rack + strapped spare yellow jerrycan
        drawLine(
            color = darkBumper,
            start = Offset(center.x - 1.52f * ppm, center.y - 0.66f * ppm),
            end = Offset(center.x - 0.82f * ppm, center.y - 0.66f * ppm),
            strokeWidth = ppm * 0.07f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFD166), Color(0xFFFFB703), Color(0xFFD48806)),
                startY = center.y - 1.02f * ppm,
                endY = center.y - 0.66f * ppm
            ),
            topLeft = Offset(center.x - 1.44f * ppm, center.y - 1.02f * ppm),
            size = Size(0.36f * ppm, 0.36f * ppm),
            cornerRadius = CornerRadius(0.06f * ppm, 0.06f * ppm)
        )
        if (quality >= GraphicsQuality.HIGH) {
            drawRoundRect(
                color = Color(0xFF7F4F00),
                topLeft = Offset(center.x - 1.44f * ppm, center.y - 1.02f * ppm),
                size = Size(0.36f * ppm, 0.36f * ppm),
                cornerRadius = CornerRadius(0.06f * ppm, 0.06f * ppm),
                style = Stroke(width = ppm * 0.025f)
            )
        }

        // Iconic Hill Climb Racing Red Car Body Silhouette (sporty sloped hood + squared rally tail!)
        val bodyPath = Path().apply {
            moveTo(center.x - 1.58f * ppm, center.y + 0.06f * ppm)
            lineTo(center.x - 1.58f * ppm, center.y - 0.62f * ppm)
            lineTo(center.x - 0.68f * ppm, center.y - 0.62f * ppm)
            lineTo(center.x - 0.52f * ppm, center.y - 0.44f * ppm)
            lineTo(center.x + 0.50f * ppm, center.y - 0.44f * ppm)
            lineTo(center.x + 0.68f * ppm, center.y - 0.64f * ppm)
            lineTo(center.x + 1.48f * ppm, center.y - 0.52f * ppm)
            quadraticTo(center.x + 1.70f * ppm, center.y - 0.46f * ppm, center.x + 1.66f * ppm, center.y + 0.06f * ppm)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF6666), Color(0xFFFF3838), carRed, carDarkRed),
                startY = center.y - 0.68f * ppm,
                endY = center.y + 0.10f * ppm
            )
        )

        // Metallic glossy paint specular highlights along hood, rear deck & door curve (HIGH+)
        if (quality >= GraphicsQuality.HIGH) {
            drawLine(
                color = Color(0x88FFFFFF),
                start = Offset(center.x + 0.72f * ppm, center.y - 0.57f * ppm),
                end = Offset(center.x + 1.42f * ppm, center.y - 0.46f * ppm),
                strokeWidth = ppm * 0.055f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0x70FFFFFF),
                start = Offset(center.x - 1.50f * ppm, center.y - 0.56f * ppm),
                end = Offset(center.x - 0.74f * ppm, center.y - 0.56f * ppm),
                strokeWidth = ppm * 0.05f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0x45FFE0B2),
                start = Offset(center.x - 0.46f * ppm, center.y - 0.39f * ppm),
                end = Offset(center.x + 0.46f * ppm, center.y - 0.39f * ppm),
                strokeWidth = ppm * 0.035f,
                cap = StrokeCap.Round
            )
        }

        drawPath(
            path = bodyPath,
            color = Color(0xFF5A0B0B),
            style = Stroke(width = ppm * 0.038f, join = StrokeJoin.Round)
        )

        // Bold Marigold-Gold & White Desi Rally Racing Stripe along side
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFE066), rallyGold, Color(0xFFD99100)),
                startY = center.y - 0.30f * ppm,
                endY = center.y - 0.16f * ppm
            ),
            topLeft = Offset(center.x - 1.55f * ppm, center.y - 0.30f * ppm),
            size = Size(3.16f * ppm, 0.14f * ppm)
        )
        drawRect(
            color = Color(0xFFFFF8E8),
            topLeft = Offset(center.x - 1.55f * ppm, center.y - 0.16f * ppm),
            size = Size(3.16f * ppm, 0.05f * ppm)
        )

        // Door seam, hood vent & silver chrome handle
        drawLine(
            color = Color(0x66220505),
            start = Offset(center.x - 0.48f * ppm, center.y - 0.42f * ppm),
            end = Offset(center.x - 0.48f * ppm, center.y + 0.02f * ppm),
            strokeWidth = ppm * 0.03f
        )
        drawLine(
            color = Color(0x66220505),
            start = Offset(center.x + 0.48f * ppm, center.y - 0.42f * ppm),
            end = Offset(center.x + 0.48f * ppm, center.y + 0.02f * ppm),
            strokeWidth = ppm * 0.03f
        )
        drawRoundRect(
            color = chrome,
            topLeft = Offset(center.x - 0.24f * ppm, center.y - 0.36f * ppm),
            size = Size(0.24f * ppm, 0.06f * ppm),
            cornerRadius = CornerRadius(0.03f * ppm, 0.03f * ppm)
        )

        // Flared matte-black off-road fender arches over both wheels with subtle rim sheen
        drawArc(
            color = darkBumper,
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(center.x - 1.58f * ppm, center.y - 0.42f * ppm),
            size = Size(0.86f * ppm, 0.72f * ppm),
            style = Stroke(width = ppm * 0.115f, cap = StrokeCap.Round)
        )
        drawArc(
            color = darkBumper,
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(center.x + 0.72f * ppm, center.y - 0.42f * ppm),
            size = Size(0.86f * ppm, 0.72f * ppm),
            style = Stroke(width = ppm * 0.115f, cap = StrokeCap.Round)
        )
        if (quality >= GraphicsQuality.HIGH) {
            drawArc(
                color = Color(0x55ADB5BD),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - 1.58f * ppm, center.y - 0.42f * ppm),
                size = Size(0.86f * ppm, 0.72f * ppm),
                style = Stroke(width = ppm * 0.028f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0x55ADB5BD),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x + 0.72f * ppm, center.y - 0.42f * ppm),
                size = Size(0.86f * ppm, 0.72f * ppm),
                style = Stroke(width = ppm * 0.028f, cap = StrokeCap.Round)
            )
        }

        // Rugged front & rear steel bull-bumpers with brushed chrome highlight
        drawRoundRect(
            color = darkBumper,
            topLeft = Offset(center.x + 1.54f * ppm, center.y - 0.16f * ppm),
            size = Size(0.22f * ppm, 0.24f * ppm),
            cornerRadius = CornerRadius(0.06f * ppm, 0.06f * ppm)
        )
        drawRoundRect(
            color = darkBumper,
            topLeft = Offset(center.x - 1.70f * ppm, center.y - 0.18f * ppm),
            size = Size(0.18f * ppm, 0.24f * ppm),
            cornerRadius = CornerRadius(0.06f * ppm, 0.06f * ppm)
        )
        if (quality >= GraphicsQuality.HIGH) {
            drawLine(
                color = Color(0x99E9ECEF),
                start = Offset(center.x + 1.57f * ppm, center.y - 0.12f * ppm),
                end = Offset(center.x + 1.72f * ppm, center.y - 0.12f * ppm),
                strokeWidth = ppm * 0.03f,
                cap = StrokeCap.Round
            )
        }

        // Bright warm front headlight & glowing halo
        val headLamp = Offset(center.x + 1.62f * ppm, center.y - 0.34f * ppm)
        if (quality >= GraphicsQuality.MEDIUM) {
            drawCircle(
                color = Color(0x55FFF3B0),
                radius = 0.26f * ppm,
                center = headLamp
            )
        }
        drawCircle(
            color = Color(0xFFFFF8D6),
            radius = 0.135f * ppm,
            center = headLamp
        )
        drawCircle(
            color = Color.White,
            radius = 0.065f * ppm,
            center = Offset(headLamp.x + 0.02f * ppm, headLamp.y - 0.02f * ppm)
        )

        // Rear taillight (glows vivid red when braking!)
        drawRoundRect(
            color = if (brakeLightOn) Color(0xFFFF1744) else Color(0xFF7A1216),
            topLeft = Offset(center.x - 1.63f * ppm, center.y - 0.48f * ppm),
            size = Size(0.12f * ppm, 0.22f * ppm),
            cornerRadius = CornerRadius(0.04f * ppm, 0.04f * ppm)
        )
        if (brakeLightOn) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xAAFF1744), Color.Transparent),
                    center = Offset(center.x - 1.62f * ppm, center.y - 0.37f * ppm),
                    radius = 0.42f * ppm
                ),
                radius = 0.42f * ppm,
                center = Offset(center.x - 1.62f * ppm, center.y - 0.37f * ppm)
            )
        }

        // Steering wheel inside cabin
        drawLine(
            color = darkBumper,
            start = Offset(center.x + 0.44f * ppm, center.y - 0.44f * ppm),
            end = Offset(center.x + 0.18f * ppm, center.y - 0.72f * ppm),
            strokeWidth = ppm * 0.06f,
            cap = StrokeCap.Round
        )

        // Animated layered Cyan/White Nitro Flame Jet from exhaust
        if (nitroActive) {
            val flicker = 0.85f + 0.30f * sin(animTime * 48f)
            val jetOrigin = Offset(center.x - 1.74f * ppm, center.y + 0.09f * ppm)
            val outerFlame = Path().apply {
                moveTo(jetOrigin.x, jetOrigin.y - 0.14f * ppm)
                lineTo(jetOrigin.x - 0.92f * ppm * flicker, jetOrigin.y)
                lineTo(jetOrigin.x, jetOrigin.y + 0.14f * ppm)
                close()
            }
            drawPath(
                outerFlame,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0x0000D4FF), Color(0xCC00D4FF), Color(0xEE80F0FF)),
                    startX = jetOrigin.x - 0.92f * ppm * flicker,
                    endX = jetOrigin.x
                )
            )
            val innerFlame = Path().apply {
                moveTo(jetOrigin.x, jetOrigin.y - 0.07f * ppm)
                lineTo(jetOrigin.x - 0.48f * ppm * flicker, jetOrigin.y)
                lineTo(jetOrigin.x, jetOrigin.y + 0.07f * ppm)
                close()
            }
            drawPath(innerFlame, color = Color(0xEEFFFFFF))
        }
    }

    private fun DrawScope.drawDriverHead(
        headCenter: Offset,
        angleDeg: Float,
        ppm: Float,
        isCrashed: Boolean,
        crashStarPhase: Float
    ) {
        rotate(degrees = angleDeg, pivot = headCenter) {
            // Driver torso (kurta + jacket)
            drawRoundRect(
                color = Color(0xFFFFF8E8),
                topLeft = Offset(headCenter.x - 0.20f * ppm, headCenter.y + 0.18f * ppm),
                size = Size(0.40f * ppm, 0.46f * ppm),
                cornerRadius = CornerRadius(0.14f * ppm, 0.14f * ppm)
            )
            // Warm skin head with subtle highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE9A875), Color(0xFFD48850), Color(0xFFAF6633)),
                    center = Offset(headCenter.x + 0.06f * ppm, headCenter.y - 0.06f * ppm),
                    radius = 0.30f * ppm
                ),
                radius = 0.24f * ppm,
                center = headCenter
            )
            // Hair + Desi gamchha headband
            drawArc(
                color = Color(0xFF1F1D1B),
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(headCenter.x - 0.24f * ppm, headCenter.y - 0.25f * ppm),
                size = Size(0.48f * ppm, 0.34f * ppm)
            )
            drawRoundRect(
                color = Color(0xFFE63946),
                topLeft = Offset(headCenter.x - 0.23f * ppm, headCenter.y - 0.15f * ppm),
                size = Size(0.46f * ppm, 0.085f * ppm),
                cornerRadius = CornerRadius(0.04f * ppm, 0.04f * ppm)
            )
            // Cool dark aviator shades
            drawRoundRect(
                color = Color(0xFF111317),
                topLeft = Offset(headCenter.x + 0.03f * ppm, headCenter.y - 0.06f * ppm),
                size = Size(0.21f * ppm, 0.10f * ppm),
                cornerRadius = CornerRadius(0.03f * ppm, 0.03f * ppm)
            )
            drawLine(
                color = Color(0xCCFFFFFF),
                start = Offset(headCenter.x + 0.07f * ppm, headCenter.y - 0.03f * ppm),
                end = Offset(headCenter.x + 0.13f * ppm, headCenter.y - 0.01f * ppm),
                strokeWidth = ppm * 0.024f
            )
            // Desi mustache
            val stache = Path().apply {
                moveTo(headCenter.x + 0.04f * ppm, headCenter.y + 0.08f * ppm)
                quadraticTo(headCenter.x + 0.14f * ppm, headCenter.y + 0.04f * ppm, headCenter.x + 0.23f * ppm, headCenter.y + 0.11f * ppm)
            }
            drawPath(stache, color = Color(0xFF1A1614), style = Stroke(width = ppm * 0.042f, cap = StrokeCap.Round))
        }

        if (isCrashed) {
            val ringCenter = Offset(headCenter.x, headCenter.y - 0.44f * ppm)
            for (i in 0 until 4) {
                val a = crashStarPhase + i * (PI.toFloat() * 0.5f)
                val sx = ringCenter.x + cos(a) * 0.46f * ppm
                val sy = ringCenter.y + sin(a) * 0.16f * ppm
                if (i % 2 == 0) {
                    drawCircle(color = Color(0xFFFFD166), radius = 0.09f * ppm, center = Offset(sx, sy))
                    drawCircle(color = Color(0xFFFF7A00), radius = 0.045f * ppm, center = Offset(sx, sy))
                } else {
                    drawCircle(color = Color(0xFF4CC9F0), radius = 0.08f * ppm, center = Offset(sx, sy))
                    drawLine(
                        color = Color(0xFFFFB703),
                        start = Offset(sx + 0.06f * ppm, sy),
                        end = Offset(sx + 0.14f * ppm, sy - 0.02f * ppm),
                        strokeWidth = ppm * 0.035f
                    )
                }
            }
        }
    }

    private fun DrawScope.drawGamchhaScarf(
        scarfX: FloatArray,
        scarfY: FloatArray,
        worldToScreen: (Float, Float) -> Offset,
        ppm: Float
    ) {
        val sx = FloatArray(scarfX.size)
        val sy = FloatArray(scarfY.size)
        for (i in scarfX.indices) {
            val pt = worldToScreen(scarfX[i], scarfY[i])
            sx[i] = pt.x
            sy[i] = pt.y
        }
        drawScarfDirect(sx, sy, ppm)
    }

    private fun DrawScope.drawScarfDirect(sx: FloatArray, sy: FloatArray, ppm: Float) {
        for (i in 0 until sx.lastIndex) {
            val color = if (i % 2 == 0) Color(0xFFE63946) else Color(0xFFFFF7E8)
            drawLine(
                color = color,
                start = Offset(sx[i], sy[i]),
                end = Offset(sx[i + 1], sy[i + 1]),
                strokeWidth = ppm * (0.13f - i * 0.015f),
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawCarWheel(
        center: Offset,
        radiusPx: Float,
        rotationRad: Float,
        squash: Float,
        brakeActive: Boolean,
        quality: GraphicsQuality
    ) {
        val scaleX = 2f - squash
        val scaleY = squash
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(center.x, center.y + radiusPx * 0.7f)) {
            // Chunky off-road rubber tire with subtle 3D radial shading
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2B2E35), Color(0xFF17191D), Color(0xFF0E0F12)),
                    center = Offset(center.x - radiusPx * 0.15f, center.y - radiusPx * 0.15f),
                    radius = radiusPx * 1.15f
                ),
                radius = radiusPx,
                center = center
            )

            // Rotating tread lugs
            val treadCount = 10
            for (i in 0 until treadCount) {
                val a = rotationRad + i * (2f * PI.toFloat() / treadCount)
                val x0 = center.x + cos(a) * (radiusPx * 0.85f)
                val y0 = center.y + sin(a) * (radiusPx * 0.85f)
                val x1 = center.x + cos(a) * (radiusPx * 1.07f)
                val y1 = center.y + sin(a) * (radiusPx * 1.07f)
                drawLine(
                    color = Color(0xFF0C0D0F),
                    start = Offset(x0, y0),
                    end = Offset(x1, y1),
                    strokeWidth = radiusPx * 0.21f,
                    cap = StrokeCap.Butt
                )
            }

            // Sidewall molded ring
            drawCircle(
                color = Color(0xFF343A42),
                radius = radiusPx * 0.76f,
                center = center,
                style = Stroke(width = radiusPx * 0.09f)
            )

            // Sporty metallic alloy rim with specular shine
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF8F9FA), Color(0xFFC4CCD4), Color(0xFF7D8590)),
                    start = Offset(center.x - radiusPx * 0.56f, center.y - radiusPx * 0.56f),
                    end = Offset(center.x + radiusPx * 0.56f, center.y + radiusPx * 0.56f)
                ),
                radius = radiusPx * 0.57f,
                center = center
            )
            drawCircle(color = Color(0xFF1D2026), radius = radiusPx * 0.45f, center = center)

            // Ventilated steel brake disc rotor + red caliper (glows bright orange-red when braking!)
            if (quality >= GraphicsQuality.MEDIUM) {
                drawCircle(
                    color = if (brakeActive) Color(0xFF995B4A) else Color(0xFF6C757D),
                    radius = radiusPx * 0.36f,
                    center = center
                )
                drawArc(
                    color = if (brakeActive) Color(0xFFFF3D00) else Color(0xFFD62828),
                    startAngle = -55f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - radiusPx * 0.34f, center.y - radiusPx * 0.34f),
                    size = Size(radiusPx * 0.68f, radiusPx * 0.68f),
                    style = Stroke(width = radiusPx * 0.14f, cap = StrokeCap.Round)
                )
            }

            // 5 golden rally spokes clearly showing tire spin!
            for (i in 0 until 5) {
                val a = rotationRad + i * (2f * PI.toFloat() / 5f)
                drawLine(
                    color = Color(0xFFFFC300),
                    start = center,
                    end = Offset(center.x + cos(a) * (radiusPx * 0.48f), center.y + sin(a) * (radiusPx * 0.48f)),
                    strokeWidth = radiusPx * 0.135f,
                    cap = StrokeCap.Round
                )
                if (quality >= GraphicsQuality.HIGH) {
                    drawLine(
                        color = Color(0xAAFFF3B0),
                        start = center,
                        end = Offset(center.x + cos(a) * (radiusPx * 0.42f), center.y + sin(a) * (radiusPx * 0.42f)),
                        strokeWidth = radiusPx * 0.04f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Red racing center nut with chrome highlight dot
            drawCircle(color = Color(0xFFE62E2D), radius = radiusPx * 0.19f, center = center)
            if (quality >= GraphicsQuality.HIGH) {
                drawCircle(
                    color = Color(0xCCFFFFFF),
                    radius = radiusPx * 0.055f,
                    center = Offset(center.x - radiusPx * 0.05f, center.y - radiusPx * 0.05f)
                )
            }
        }
    }
}
