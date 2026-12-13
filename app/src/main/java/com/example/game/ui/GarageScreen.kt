package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.EconomyConfig
import com.example.game.model.GameMap
import com.example.game.model.PlayerProgress
import com.example.game.model.UpgradeStat
import com.example.game.model.VehicleType
import com.example.game.render.VehicleRenderer.drawPreviewVehicle
import com.example.ui.theme.AutoEmerald
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.ElevatedCardDark
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.TractorCrimson
import com.example.ui.theme.WarmCharcoal
import com.example.ui.theme.WarmSand
import kotlinx.coroutines.delay

@Composable
fun GarageScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onSelectOrUnlockVehicle: (VehicleType) -> Unit,
    onPurchaseUpgrade: (VehicleType, UpgradeStat) -> Unit,
    onSelectOrUnlockMap: (GameMap) -> Unit,
    onPreviewHorn: (VehicleType) -> Unit,
    onDriveNow: () -> Unit
) {
    BackHandler(onBack = onBack)

    val inspectedVehicle = VehicleType.DESI_CAR
    var animTime by remember { mutableFloatStateOf(0f) }
    var hornBounceTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) animTime += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
            }
        }
    }

    LaunchedEffect(hornBounceTrigger) {
        if (hornBounceTrigger) {
            delay(220)
            hornBounceTrigger = false
        }
    }

    val bouncePx by animateFloatAsState(
        targetValue = if (hornBounceTrigger) 22f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "horn_bounce"
    )

    val upgrades = progress.upgradesFor(inspectedVehicle)
    val powerPct = progress.carPowerPercent()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF211813), DeepDusk))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElevatedCardDark)
                            .testTag("garage_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = CreamPaper
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "CAR GARAGE & TUNING",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MarigoldGold
                    )
                }
                CoinBalancePill(coins = progress.coins)
            }

            // Horizontal 2-Pane Garage: Left Car Showcase + Live Specs + Drive CTA, Right Scrollable Upgrades & Tracks
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left Pane: Live Interactive Desi Car Showcase + Spec Chips + DRIVE NOW CTA
                Column(
                    modifier = Modifier
                        .weight(0.41f)
                        .fillMaxHeight()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = WarmCharcoal,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(2.dp, Color(0xFF5A4535), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF3E2A1E), Color(0xFF281C15), Color(0xFF1D1511))
                                        )
                                    )
                                    .clickable {
                                        hornBounceTrigger = true
                                        onPreviewHorn(inspectedVehicle)
                                    }
                                    .testTag("garage_vehicle_showcase")
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val groundY = size.height * 0.84f
                                    drawRect(
                                        color = Color(0xFF42362F),
                                        topLeft = Offset(0f, groundY),
                                        size = androidx.compose.ui.geometry.Size(size.width, size.height - groundY)
                                    )
                                    drawLine(
                                        color = MarigoldGold.copy(alpha = 0.45f),
                                        start = Offset(0f, groundY),
                                        end = Offset(size.width, groundY),
                                        strokeWidth = 4f
                                    )
                                    val ppm = (size.height * 0.27f).coerceIn(26f, 50f)
                                    drawPreviewVehicle(
                                        vehicle = inspectedVehicle,
                                        groundCenter = Offset(size.width * 0.5f, groundY),
                                        ppm = ppm,
                                        animTime = animTime,
                                        bounceOffsetPx = bouncePx,
                                        quality = progress.graphicsQuality
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xCC3C2512),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .border(1.dp, MarigoldGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                ) {
                                    Text(
                                        text = "POWER $powerPct%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = CoinGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = DeepDusk.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = null,
                                            tint = MarigoldGold,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Honk",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmSand
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = inspectedVehicle.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = CreamPaper
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            // Live Car Performance Spec Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                GarageSpecChip(
                                    label = EconomyConfig.statMetricText(UpgradeStat.ENGINE, upgrades.engine),
                                    accent = SaffronFlame,
                                    modifier = Modifier.weight(1f)
                                )
                                GarageSpecChip(
                                    label = EconomyConfig.statMetricText(UpgradeStat.BRAKES, upgrades.brakes),
                                    accent = TractorCrimson,
                                    modifier = Modifier.weight(1f)
                                )
                                GarageSpecChip(
                                    label = EconomyConfig.statMetricText(UpgradeStat.FUEL_TANK, upgrades.fuelTank),
                                    accent = AutoEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onDriveNow,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronFlame,
                            contentColor = Color(0xFF1A0D00)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .border(2.dp, MarigoldGold, RoundedCornerShape(16.dp))
                            .testTag("garage_drive_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "DRIVE NOW", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Right Pane: Scrollable 5-Part Upgrades & Milestone Tracks
                LazyColumn(
                    modifier = Modifier
                        .weight(0.59f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    item {
                        Text(
                            text = "PERFORMANCE UPGRADES (MAX LV 10)",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 14.5.sp),
                            color = MarigoldGold
                        )
                    }

                    UpgradeStat.entries.forEach { stat ->
                        item {
                            val level = upgrades.levelFor(stat)
                            val nextCost = EconomyConfig.costForNextLevel(level)
                            val canBuy = nextCost != null && progress.coins >= nextCost

                            UpgradeCard(
                                stat = stat,
                                level = level,
                                nextCost = nextCost,
                                enabled = canBuy,
                                isVehicleLocked = false,
                                onUpgrade = { onPurchaseUpgrade(inspectedVehicle, stat) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "TRACKS & COIN MILESTONE UNLOCKS",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 14.5.sp),
                            color = MarigoldGold
                        )
                    }

                    GameMap.entries.forEach { map ->
                        item {
                            val unlocked = progress.isMapUnlocked(map)
                            val canAfford = progress.canAffordMap(map)
                            val selected = unlocked && progress.selectedMap == map
                            val best = progress.bestDistanceForMap(map)
                            val milestoneProgress = progress.mapMilestoneProgress(map)
                            val milestoneFrac = if (map.unlockCost > 0) {
                                (milestoneProgress.toFloat() / map.unlockCost.toFloat()).coerceIn(0f, 1f)
                            } else 1f
                            val badgeColor = when (map) {
                                GameMap.GAON_SADAK -> Color(0xFFE07A22)
                                GameMap.PAHADI_GHAAT -> Color(0xFF2B6777)
                                GameMap.HIMALAYAN_RIDGE -> Color(0xFF3A6EA5)
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    selected -> Color(0xFF3E2918)
                                    unlocked -> ElevatedCardDark
                                    canAfford -> Color(0xFF2D2315)
                                    else -> Color(0xFF211A16)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (selected || canAfford) 2.5.dp else 1.dp,
                                        color = when {
                                            selected -> SaffronFlame
                                            canAfford -> CoinGold
                                            else -> Color(0xFF52443A)
                                        },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = unlocked || canAfford) { onSelectOrUnlockMap(map) }
                                    .testTag("map_card_${map.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (unlocked) badgeColor else if (canAfford) Color(0xFF473414) else Color(0xFF3A312C))
                                    ) {
                                        Icon(
                                            imageVector = if (unlocked) Icons.Default.Terrain else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (unlocked) CreamPaper else if (canAfford) CoinGold else Color(0xFFB5A599),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = map.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                            color = if (unlocked) CreamPaper else WarmSand
                                        )
                                        Text(
                                            text = map.highlights,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                            color = WarmSand
                                        )
                                        Spacer(modifier = Modifier.height(5.dp))
                                        if (unlocked) {
                                            Text(
                                                text = "Best Record: ${best}m",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CoinGold
                                            )
                                        } else {
                                            Text(
                                                text = if (canAfford) {
                                                    "Ready! Tap to unlock for %,d coins".format(map.unlockCost)
                                                } else {
                                                    "Milestone: %,d / %,d coins".format(milestoneProgress, map.unlockCost)
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (canAfford) AutoEmerald else CoinGold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFF3E322B))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(milestoneFrac)
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(if (canAfford) AutoEmerald else CoinGold)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (unlocked) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) AutoEmerald else WarmCharcoal
                                        ) {
                                            Text(
                                                text = if (selected) "ACTIVE" else "SELECT",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CreamPaper,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (canAfford) AutoEmerald else Color(0xFF3A2E28),
                                            modifier = Modifier.testTag("locked_map_${map.id}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                GoldenCoinIcon(size = 14.dp)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "%,d".format(map.unlockCost),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (canAfford) Color.White else CoinGold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(4.dp)) }
                }
            }
        }
    }
}

@Composable
private fun GarageSpecChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DeepDusk,
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
            color = CreamPaper,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun UpgradeCard(
    stat: UpgradeStat,
    level: Int,
    nextCost: Int?,
    enabled: Boolean,
    isVehicleLocked: Boolean,
    onUpgrade: () -> Unit
) {
    val icon = when (stat) {
        UpgradeStat.ENGINE -> Icons.Default.Speed
        UpgradeStat.BRAKES -> Icons.Default.StopCircle
        UpgradeStat.SUSPENSION -> Icons.Default.Build
        UpgradeStat.TIRES -> Icons.Default.TireRepair
        UpgradeStat.FUEL_TANK -> Icons.Default.LocalGasStation
    }
    val accent = when (stat) {
        UpgradeStat.ENGINE -> SaffronFlame
        UpgradeStat.BRAKES -> TractorCrimson
        UpgradeStat.SUSPENSION -> MarigoldGold
        UpgradeStat.TIRES -> AutoEmerald
        UpgradeStat.FUEL_TANK -> Color(0xFF4EA8DE)
    }
    val currentMetric = EconomyConfig.statMetricText(stat, level)
    val nextGain = EconomyConfig.nextLevelGainText(stat, level)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCardDark,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, if (enabled) accent.copy(alpha = 0.65f) else Color(0xFF4D3F35), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.20f))
                    .border(1.2.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stat.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = CreamPaper
                    )
                    Text(
                        text = "Lv $level/${EconomyConfig.MAX_UPGRADE_LEVEL}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MarigoldGold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currentMetric,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = CreamPaper
                    )
                    if (nextGain != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AutoEmerald.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = nextGain,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                                color = AutoEmerald,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = stat.shortEffect,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                    color = WarmSand
                )
                Spacer(modifier = Modifier.height(5.dp))
                // 10-segment color-coded level bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (seg in 1..EconomyConfig.MAX_UPGRADE_LEVEL) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (seg <= level) accent else Color(0xFF4D423B)
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Button(
                onClick = onUpgrade,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AutoEmerald,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF403630),
                    disabledContentColor = Color(0xFF9E8F85)
                ),
                modifier = Modifier
                    .widthIn(min = 90.dp)
                    .height(48.dp)
                    .testTag("upgrade_${stat.name.lowercase()}")
            ) {
                when {
                    isVehicleLocked -> Text("LOCKED", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                    nextCost == null -> Text("MAX", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GoldenCoinIcon(size = 15.dp)
                            Text(
                                text = "%,d".format(nextCost),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}
