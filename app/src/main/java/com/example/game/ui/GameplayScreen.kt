package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameMode
import com.example.game.model.HudSnapshot
import com.example.game.model.PlayerProgress
import com.example.game.model.RunEndReason
import com.example.game.model.RunSummary
import com.example.game.physics.GameSimulation
import com.example.game.render.WorldRenderer.drawGameWorld
import com.example.ui.theme.AutoEmerald
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.ElevatedCardDark
import com.example.ui.theme.FuelAmber
import com.example.ui.theme.FuelDanger
import com.example.ui.theme.FuelGreen
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.TractorCrimson
import com.example.ui.theme.WarmSand
import kotlin.math.abs

@Composable
fun GameplayScreen(
    simulation: GameSimulation,
    simulationVersion: Int,
    hud: HudSnapshot,
    progress: PlayerProgress,
    onFrameTickHud: () -> Unit,
    onPauseToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    onOpenGarage: () -> Unit,
    onGoHome: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit
) {
    BackHandler {
        if (hud.runSummary != null) {
            onGoHome()
        } else {
            onPauseToggle(!hud.isPaused)
        }
    }

    var viewportSize by remember { mutableStateOf(IntSize(1920, 1080)) }
    var frameCounter by remember(simulationVersion) { mutableLongStateOf(0L) }
    var brakeDown by remember(simulationVersion) { mutableStateOf(false) }
    var gasDown by remember(simulationVersion) { mutableStateOf(false) }
    var hornDown by remember(simulationVersion) { mutableStateOf(false) }

    LaunchedEffect(simulationVersion, hud.isPaused, hud.runSummary != null) {
        if (hud.isPaused || hud.runSummary != null) {
            brakeDown = false
            gasDown = false
            hornDown = false
            simulation.clearInputs()
        }
    }

    // Locked 60 FPS frame loop driving physics simulation & HUD sync
    LaunchedEffect(simulation, simulationVersion) {
        var lastNanos = 0L
        var hudAccum = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    simulation.stepFrame(
                        rawDt = dt,
                        viewportWidthPx = viewportSize.width.toFloat().coerceAtLeast(1f),
                        viewportHeightPx = viewportSize.height.toFloat().coerceAtLeast(1f)
                    )
                    frameCounter++
                    hudAccum += dt
                    if (hudAccum >= 0.05f || simulation.showSummaryCard || simulation.endReason != RunEndReason.NONE) {
                        hudAccum = 0f
                        onFrameTickHud()
                    }
                }
                lastNanos = now
            }
        }
    }

    // Low fuel flashing animation
    val infiniteTransition = rememberInfiniteTransition(label = "hud_pulses")
    val lowFuelFlash by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(280), RepeatMode.Reverse),
        label = "low_fuel_flash"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
    ) {
        // 1. Live 60 FPS Game World Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameCounter so Canvas invalidates every frame
            val tick = frameCounter
            if (tick >= 0L) {
                drawGameWorld(simulation, progress.graphicsQuality)
            }
        }

        // 2. Responsive Landscape In-Game HUD & Multi-Touch Controls Layer
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val isCompactScreen = maxWidth < 680.dp || maxHeight < 360.dp
            val pedalWidth = if (isCompactScreen) 108.dp else 124.dp
            val pedalHeight = if (isCompactScreen) 74.dp else 84.dp
            val hornSize = if (isCompactScreen) 62.dp else 70.dp
            val fuelBarWidth = if (isCompactScreen) 120.dp else 144.dp

            // Top-Left: Fuel Bar & Distance/Best side-by-side in a sleek horizontal bar
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fuelColor = when {
                        hud.isLowFuel -> FuelDanger.copy(alpha = lowFuelFlash)
                        hud.fuelFraction < 0.45f -> FuelAmber
                        else -> FuelGreen
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DeepDusk.copy(alpha = 0.80f),
                        modifier = Modifier
                            .width(fuelBarWidth)
                            .border(
                                width = 2.dp,
                                color = if (hud.isLowFuel) FuelDanger.copy(alpha = lowFuelFlash) else Color(0xFF6B5A4E),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalGasStation,
                                contentDescription = "Fuel gauge",
                                tint = fuelColor,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(13.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFF332924))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(hud.fuelFraction.coerceIn(0f, 1f))
                                        .height(13.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(fuelColor)
                                )
                            }
                        }
                    }

                    // Distance & Best Record Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepDusk.copy(alpha = 0.78f),
                        modifier = Modifier.border(1.5.dp, Color(0x66FFD166), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${hud.distanceMeters}m",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 17.sp),
                                color = CreamPaper
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "BEST ${hud.bestMeters}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MarigoldGold
                            )
                        }
                    }
                }

                // Mode-Specific Goal Badge
                when (simulation.mode) {
                    GameMode.SPRINT_500M -> {
                        ModeLiveBadge(
                            text = "500m SPRINT • ${"%.1f".format(hud.sprintRemainingSeconds)}s",
                            accent = if (hud.sprintRemainingSeconds < 10f) FuelDanger else MarigoldGold
                        )
                    }
                    GameMode.NO_FLIP_750M -> {
                        val tilt = abs(hud.tiltDegrees).toInt()
                        ModeLiveBadge(
                            text = "TILT ${tilt}° / 90° • ${hud.distanceMeters}/750m",
                            accent = if (tilt > 68) FuelDanger else AutoEmerald
                        )
                    }
                    GameMode.SINGLE_TANK -> {
                        ModeLiveBadge(text = "SINGLE TANK • 0 FUEL CANS", accent = SaffronFlame)
                    }
                    GameMode.ENDLESS -> Unit
                }
            }

            // Top-Right: Live Golden Coin Counter + Quick Music/SFX Toggles + Settings & Pause
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoinBalancePill(coins = hud.totalDisplayCoins)

                IconButton(
                    onClick = onToggleMusic,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepDusk.copy(alpha = 0.82f))
                        .border(
                            2.dp,
                            if (progress.musicEnabled) MarigoldGold else Color(0xFF7D6B5D),
                            CircleShape
                        )
                        .testTag("gameplay_music_button")
                ) {
                    Icon(
                        imageVector = if (progress.musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = if (progress.musicEnabled) "Mute music" else "Unmute music",
                        tint = if (progress.musicEnabled) MarigoldGold else WarmSand,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepDusk.copy(alpha = 0.82f))
                        .border(
                            2.dp,
                            if (progress.soundEnabled) MarigoldGold else Color(0xFF7D6B5D),
                            CircleShape
                        )
                        .testTag("gameplay_sfx_button")
                ) {
                    Icon(
                        imageVector = if (progress.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (progress.soundEnabled) "Mute sound effects" else "Unmute sound effects",
                        tint = if (progress.soundEnabled) MarigoldGold else WarmSand,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepDusk.copy(alpha = 0.82f))
                        .border(2.dp, MarigoldGold, CircleShape)
                        .testTag("gameplay_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MarigoldGold,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = { onPauseToggle(true) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepDusk.copy(alpha = 0.82f))
                        .border(2.dp, Color(0xFF7D6B5D), CircleShape)
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = stringResource(R.string.cd_pause_game),
                        tint = CreamPaper,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            // Center-Top Transient Banners: Milestone, Comedic Desi Voice Bubble, Out-of-Fuel Countdown
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 50.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(
                    visible = hud.outOfFuelCountdown > 0f && hud.runSummary == null,
                    enter = scaleIn() + fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = FuelDanger,
                        modifier = Modifier.border(2.dp, Color.White, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = "OUT OF FUEL! ${"%.1f".format(hud.outOfFuelCountdown)}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = hud.milestoneBannerText != null,
                    enter = scaleIn() + fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MarigoldGold,
                        modifier = Modifier.border(2.5.dp, DeepDusk, RoundedCornerShape(16.dp))
                    ) {
                        Text(
                            text = hud.milestoneBannerText.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepDusk,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = hud.voiceLineText != null,
                    enter = scaleIn(spring(dampingRatio = 0.55f)) + fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CreamPaper,
                        modifier = Modifier.border(2.5.dp, DeepDusk, RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = "\"${hud.voiceLineText.orEmpty()}\"",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1F140E),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Pop-up "CRASH!" Comic Burst Banner right on crash before Summary Card appears
                AnimatedVisibility(
                    visible = hud.isCrashed && hud.runSummary == null,
                    enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TractorCrimson,
                        modifier = Modifier.border(3.5.dp, CoinGold, RoundedCornerShape(18.dp))
                    ) {
                        Text(
                            text = "CRASH!",
                            style = MaterialTheme.typography.displayMedium,
                            color = CoinGold,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Authentic Hill Climb Racing Multi-Touch Controls: BRAKE (Nose Down) & GAS (Nose Up) + Horn/Nitro
            if (hud.runSummary == null && !hud.isPaused) {
                // Bottom-Left: BRAKE / NOSE DOWN Pedal
                DrivePedalButton(
                    resetKey = simulationVersion,
                    label = stringResource(R.string.label_brake),
                    subLabel = "NOSE DOWN",
                    accentColor = TractorCrimson,
                    isPressed = brakeDown,
                    widthDp = pedalWidth,
                    heightDp = pedalHeight,
                    onPressChanged = { down ->
                        brakeDown = down
                        simulation.brakePressed = down
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .testTag("brake_pedal")
                )

                // Bottom-Right: HORN / NITRO + GAS / NOSE UP Pedal
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HornNitroButton(
                        resetKey = simulationVersion,
                        boostFraction = hud.boostFraction,
                        isNitroActive = hud.isNitroActive,
                        isPressed = hornDown,
                        sizeDp = hornSize,
                        onPressChanged = { down ->
                            val risingEdge = down && !hornDown
                            hornDown = down
                            simulation.hornPressed = down
                            if (risingEdge) simulation.triggerHornOrNitro()
                        }
                    )

                    DrivePedalButton(
                        resetKey = simulationVersion,
                        label = stringResource(R.string.label_gas),
                        subLabel = "NOSE UP",
                        accentColor = AutoEmerald,
                        isPressed = gasDown,
                        widthDp = pedalWidth,
                        heightDp = pedalHeight,
                        onPressChanged = { down ->
                            gasDown = down
                            simulation.gasPressed = down
                        },
                        modifier = Modifier.testTag("gas_pedal")
                    )
                }
            }
        }

        // 3. Pause Overlay
        if (hud.isPaused && hud.runSummary == null) {
            PauseOverlay(
                soundEnabled = progress.soundEnabled,
                onResume = { onPauseToggle(false) },
                onRetry = onRetry,
                onGarage = onOpenGarage,
                onOpenSettings = onOpenSettings,
                onToggleSound = onToggleSound,
                onHome = onGoHome
            )
        }

        // 4. Post-Run Summary Card (PRD Section 9)
        hud.runSummary?.let { summary ->
            val canUpgradeNow = progress.upgradesFor(progress.selectedVehicle)
                .canAffordAnyUpgrade(progress.coins)
            PostRunSummaryOverlay(
                summary = summary,
                canAffordUpgrade = canUpgradeNow,
                onUpgrade = onOpenGarage,
                onRetry = onRetry,
                onHome = onGoHome
            )
        }
    }
}

@Composable
private fun ModeLiveBadge(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DeepDusk.copy(alpha = 0.80f),
        modifier = Modifier.border(1.5.dp, accent, RoundedCornerShape(10.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DrivePedalButton(
    resetKey: Int,
    label: String,
    subLabel: String,
    accentColor: Color,
    isPressed: Boolean,
    widthDp: androidx.compose.ui.unit.Dp = 122.dp,
    heightDp: androidx.compose.ui.unit.Dp = 82.dp,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnPressChanged by androidx.compose.runtime.rememberUpdatedState(onPressChanged)
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(stiffness = 1200f),
        label = "pedal_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = widthDp, height = heightDp)
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    if (isPressed) {
                        listOf(accentColor, accentColor.copy(alpha = 0.72f))
                    } else {
                        listOf(Color(0xDD2E2825), Color(0xEE181412))
                    }
                )
            )
            .border(
                width = 3.dp,
                color = if (isPressed) MarigoldGold else accentColor,
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(resetKey) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyDown = event.changes.any { it.pressed }
                        latestOnPressChanged(anyDown)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .size(width = 12.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = if (isPressed) 0.75f else 0.28f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 17.sp),
                color = CreamPaper
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = if (isPressed) Color.White else WarmSand
            )
        }
    }
}

@Composable
private fun HornNitroButton(
    resetKey: Int,
    boostFraction: Float,
    isNitroActive: Boolean,
    isPressed: Boolean,
    sizeDp: androidx.compose.ui.unit.Dp = 68.dp,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnPressChanged by androidx.compose.runtime.rememberUpdatedState(onPressChanged)
    val isReady = boostFraction >= 0.98f || isNitroActive
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(stiffness = 1200f),
        label = "horn_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp)
            .scale(scale)
            .clip(CircleShape)
            .background(
                if (isReady) Color(0xEE003D5B) else DeepDusk.copy(alpha = 0.82f)
            )
            .pointerInput(resetKey) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyDown = event.changes.any { it.pressed }
                        latestOnPressChanged(anyDown)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .testTag("horn_nitro_button")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 7f
            drawArc(
                color = Color(0x44FFFFFF),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(strokeW, strokeW),
                size = Size(size.width - strokeW * 2, size.height - strokeW * 2),
                style = Stroke(strokeW)
            )
            drawArc(
                color = if (isReady) NitroCyan else MarigoldGold,
                startAngle = -90f,
                sweepAngle = 360f * boostFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(strokeW, strokeW),
                size = Size(size.width - strokeW * 2, size.height - strokeW * 2),
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (isReady) Icons.Default.Bolt else Icons.Default.Campaign,
                contentDescription = stringResource(R.string.cd_horn_nitro),
                tint = if (isReady) NitroCyan else MarigoldGold,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = if (isReady) stringResource(R.string.label_nitro) else stringResource(R.string.label_horn),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = if (isReady) NitroCyan else CreamPaper
            )
        }
    }
}

@Composable
private fun PauseOverlay(
    soundEnabled: Boolean,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onGarage: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSound: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA0E0A08))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ElevatedCardDark,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .border(2.5.dp, MarigoldGold, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "PAUSED",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MarigoldGold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AutoEmerald, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("resume_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame, contentColor = DeepDusk),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("pause_retry_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_retry), style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onGarage,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepDusk, contentColor = CreamPaper),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_garage), fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepDusk, contentColor = CreamPaper),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MarigoldGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_settings), fontSize = 12.sp)
                    }
                    Button(
                        onClick = onHome,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF473A32), contentColor = CreamPaper),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_home_button")
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_home), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PostRunSummaryOverlay(
    summary: RunSummary,
    canAffordUpgrade: Boolean,
    onUpgrade: () -> Unit,
    onRetry: () -> Unit,
    onHome: () -> Unit
) {
    val headerTitle = when (summary.endReason) {
        RunEndReason.CHALLENGE_COMPLETE -> "CHALLENGE WON!"
        RunEndReason.CRASHED -> "DRIVER DOWN!"
        RunEndReason.OUT_OF_FUEL -> "OUT OF DIESEL!"
        RunEndReason.TILT_FAILED -> "TILTED PAST 90°!"
        RunEndReason.TIME_UP -> "TIME'S UP!"
        RunEndReason.NONE -> "RUN COMPLETE"
    }
    val headerColor = if (summary.endReason == RunEndReason.CHALLENGE_COMPLETE) AutoEmerald else TractorCrimson

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80E0A08))
            .safeDrawingPadding()
            .padding(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ElevatedCardDark,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .border(3.dp, MarigoldGold, RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Column: Header, Distance & Coin Breakdown
                Column(
                    modifier = Modifier.weight(1.2f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = headerColor
                        ) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamPaper,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = "${summary.distanceMeters} m",
                            style = MaterialTheme.typography.headlineLarge,
                            color = CreamPaper
                        )
                        if (summary.isNewBest) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CoinGold
                            ) {
                                Text(
                                    text = "BEST!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepDusk,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    summary.newlyUnlockedMap?.let { unlockedMap ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1D4F43),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, CoinGold, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "NEW TRACK UNLOCKED: ${unlockedMap.displayName.uppercase()}!",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = CoinGold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DeepDusk,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SummaryCoinRow("Road & Distance Coins", "+${summary.coinsCollected}")
                            if (summary.flipBonus > 0) {
                                SummaryCoinRow("Perfect Flips (${summary.flipCount}×)", "+${summary.flipBonus}")
                            }
                            if (summary.airtimeBonus > 0) {
                                SummaryCoinRow("Stunts & Airtime", "+${summary.airtimeBonus}")
                            }
                            if (summary.milestoneBonus > 0) {
                                SummaryCoinRow("500m Checkpoints", "+${summary.milestoneBonus}")
                            }
                            if (summary.challengeBonus > 0) {
                                SummaryCoinRow("Challenge Bonus", "+${summary.challengeBonus}")
                            }
                            HorizontalDivider(color = Color(0xFF4A3D34), modifier = Modifier.padding(vertical = 3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TOTAL EARNED",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamPaper
                                )
                                CoinAmountBadge(
                                    amountText = "+%,d".format(summary.totalEarned),
                                    coinSize = 20.dp,
                                    textStyle = MaterialTheme.typography.headlineMedium,
                                    textColor = CoinGold
                                )
                            }
                        }
                    }
                }

                // Right Column: Instant RETRY, UPGRADE & HOME Actions
                Column(
                    modifier = Modifier.weight(0.8f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronFlame,
                            contentColor = Color(0xFF1A0D00)
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .border(2.dp, MarigoldGold, RoundedCornerShape(16.dp))
                            .testTag("retry_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.btn_retry), style = MaterialTheme.typography.headlineMedium)
                    }

                    Button(
                        onClick = onUpgrade,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAffordUpgrade) AutoEmerald else DeepDusk,
                            contentColor = CreamPaper
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(
                                1.5.dp,
                                if (canAffordUpgrade) CoinGold else Color(0xFF6B5A4E),
                                RoundedCornerShape(14.dp)
                            )
                            .testTag("upgrade_shortcut_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (canAffordUpgrade) "UPGRADE!" else stringResource(R.string.btn_upgrade),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onHome,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepDusk, contentColor = CreamPaper),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("summary_home_button")
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_home), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCoinRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = WarmSand)
        CoinAmountBadge(
            amountText = value,
            coinSize = 14.dp,
            textStyle = MaterialTheme.typography.labelMedium,
            textColor = CoinGold
        )
    }
}
