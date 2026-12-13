package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FilterHdr
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.EconomyConfig
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerProgress
import com.example.game.render.WorldRenderer.drawPureGoldenCoin
import com.example.ui.theme.AutoEmerald
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.TractorCrimson
import com.example.ui.theme.WarmCharcoal
import com.example.ui.theme.WarmSand

/**
 * Pure shiny metallic golden coin icon (no bank/building emblem).
 */
@Composable
fun GoldenCoinIcon(
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension * 0.44f
        drawPureGoldenCoin(
            center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
            radius = r,
            shimmerPhase = 0.8f,
            isHighValue = false
        )
    }
}

@Composable
fun CoinAmountBadge(
    amountText: String,
    coinSize: Dp = 15.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    textColor: Color = CoinGold,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        GoldenCoinIcon(size = coinSize)
        Text(
            text = amountText,
            style = textStyle,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun CoinBalancePill(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xEC1B130E),
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(24.dp))
            .border(2.dp, CoinGold, RoundedCornerShape(24.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            GoldenCoinIcon(size = 20.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "%,d".format(coins),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = CoinGold
            )
        }
    }
}

/**
 * Tactile 3D-beveled Hill Climb Racing style arcade button with glossy top highlight & deep bottom lip.
 */
@Composable
fun ArcadeBevelButton(
    label: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    topColor: Color,
    bottomColor: Color,
    lipColor: Color,
    borderColor: Color,
    contentColor: Color = Color.White,
    badgeCount: Int = 0,
    showDot: Boolean = false,
    height: Dp = 54.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(height)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(lipColor)
            .border(2.dp, borderColor, shape)
            .clickable(onClick = onClick)
    ) {
        // Raised glossy top face leaving a chunky 5dp 3D bottom lip
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 5.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
        ) {
            // Subtle top specular highlight band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(if (subtitle != null) 24.dp else 19.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = if (subtitle != null) 16.5.sp else 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            ),
                            color = contentColor.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (badgeCount > 0) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(TractorCrimson)
                            .border(1.2.dp, CoinGold, CircleShape)
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color.White
                        )
                    }
                } else if (showDot) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF39FF14))
                            .border(1.dp, Color.White, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun LobbyGraphicsQuickPill(
    quality: GraphicsQuality,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (quality) {
        GraphicsQuality.LOW -> Color(0xFF90A4AE)
        GraphicsQuality.MEDIUM -> Color(0xFF42A5F5)
        GraphicsQuality.HIGH -> AutoEmerald
        GraphicsQuality.ULTRA -> MarigoldGold
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xE81C1410),
        modifier = modifier
            .height(48.dp)
            .border(1.8.dp, accent, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("lobby_graphics_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Graphics quality settings",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Column {
                Text(
                    text = "GFX",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = WarmSand
                )
                Text(
                    text = quality.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = accent
                )
            }
        }
    }
}

@Composable
fun LobbyDriverRankPill(
    rankTitle: String,
    totalBestMeters: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xE81B130E),
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(22.dp))
            .border(1.8.dp, Color(0xAAFFD166), RoundedCornerShape(22.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF7D4B16), Color(0xFF3E2209))))
                    .border(1.5.dp, MarigoldGold, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.MilitaryTech,
                    contentDescription = "Driver rank",
                    tint = MarigoldGold,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = rankTitle,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp
                    ),
                    color = CreamPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${totalBestMeters}m Career",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = CoinGold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DailyBonusPill(
    canClaim: Boolean,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (canClaim) Color(0xF0156657) else Color(0xDC1C1410)
    val borderColor = if (canClaim) CoinGold else Color(0xFF6B5D52)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = modifier
            .height(48.dp)
            .border(if (canClaim) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = canClaim, onClick = onClaim)
            .testTag("daily_bonus_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (canClaim) Icons.Default.CardGiftcard else Icons.Default.CheckCircle,
                contentDescription = if (canClaim) "Claim daily bonus" else "Daily bonus claimed",
                tint = if (canClaim) CoinGold else AutoEmerald,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Column {
                Text(
                    text = if (canClaim) "DAILY GIFT" else "CLAIMED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (canClaim) CreamPaper else WarmSand
                )
                if (canClaim) {
                    CoinAmountBadge(
                        amountText = "+250",
                        coinSize = 12.dp,
                        textStyle = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        textColor = CoinGold
                    )
                } else {
                    Text(
                        text = "Tomorrow",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF9C8E82)
                    )
                }
            }
        }
    }
}

@Composable
fun LobbyCarStatusCard(
    progress: PlayerProgress,
    canUpgrade: Boolean,
    onOpenGarage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val up = progress.carUpgrades
    val powerPct = progress.carPowerPercent()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xE81C1410),
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .border(1.8.dp, if (canUpgrade) AutoEmerald else Color(0x998C7663), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenGarage)
            .testTag("lobby_car_status_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = SaffronFlame,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = progress.selectedVehicle.displayName,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = CreamPaper
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF472C14),
                        modifier = Modifier.border(1.dp, MarigoldGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = "PWR $powerPct%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = MarigoldGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (canUpgrade) Color(0xFF1DB954) else WarmCharcoal
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = if (canUpgrade) DeepDusk else CreamPaper,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (canUpgrade) "UPGRADE!" else "TUNE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (canUpgrade) DeepDusk else CreamPaper
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniStatBar("ENG", up.engine, EconomyConfig.MAX_UPGRADE_LEVEL, SaffronFlame, Modifier.weight(1f))
                MiniStatBar("BRK", up.brakes, EconomyConfig.MAX_UPGRADE_LEVEL, Color(0xFFE63946), Modifier.weight(1f))
                MiniStatBar("SUSP", up.suspension, EconomyConfig.MAX_UPGRADE_LEVEL, MarigoldGold, Modifier.weight(1f))
                MiniStatBar("TIRE", up.tires, EconomyConfig.MAX_UPGRADE_LEVEL, AutoEmerald, Modifier.weight(1f))
                MiniStatBar("FUEL", up.fuelTank, EconomyConfig.MAX_UPGRADE_LEVEL, Color(0xFF4EA8DE), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStatBar(
    label: String,
    level: Int,
    maxLevel: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val frac = (level.toFloat() / maxLevel.toFloat()).coerceIn(0f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = WarmSand
            )
            Text(
                text = "L$level",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF3A302A))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
            )
        }
    }
}

@Composable
fun LobbyModeStrip(
    progress: PlayerProgress,
    onSelectOrUnlockMode: (GameMode) -> Unit,
    onOpenModes: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GameMode.entries.forEach { mode ->
            val unlocked = progress.isModeUnlocked(mode)
            val selected = unlocked && mode == progress.selectedMode
            val accent = when (mode) {
                GameMode.ENDLESS -> SaffronFlame
                GameMode.SPRINT_500M -> TractorCrimson
                GameMode.NO_FLIP_750M -> AutoEmerald
                GameMode.SINGLE_TANK -> MarigoldGold
            }
            val icon = when (mode) {
                GameMode.ENDLESS -> Icons.Default.AllInclusive
                GameMode.SPRINT_500M -> Icons.Default.Timer
                GameMode.NO_FLIP_750M -> Icons.Default.Balance
                GameMode.SINGLE_TANK -> Icons.Default.LocalGasStation
            }
            val shortName = when (mode) {
                GameMode.ENDLESS -> "Endless"
                GameMode.SPRINT_500M -> "500m"
                GameMode.NO_FLIP_750M -> "No-Flip"
                GameMode.SINGLE_TANK -> "1 Tank"
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    selected -> Color(0xF03E2613)
                    unlocked -> Color(0xE01C1410)
                    else -> Color(0xCC18120F)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .border(
                        width = if (selected) 2.2.dp else 1.dp,
                        color = when {
                            selected -> accent
                            unlocked -> Color(0x887D6B5D)
                            else -> Color(0x5552443A)
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (unlocked) onSelectOrUnlockMode(mode) else onOpenModes()
                    }
                    .testTag("lobby_mode_${mode.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) icon else Icons.Default.Lock,
                            contentDescription = mode.displayName,
                            tint = when {
                                selected -> accent
                                unlocked -> Color(0xFFB5A79B)
                                else -> Color(0xFF9E8D80)
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = shortName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
                            ),
                            color = if (selected) CreamPaper else if (unlocked) WarmSand else Color(0xFFA8988C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!unlocked) {
                        CoinAmountBadge(
                            amountText = "%,d".format(mode.unlockCost),
                            coinSize = 10.dp,
                            textStyle = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            textColor = if (progress.coins >= mode.unlockCost) CoinGold else Color(0xFF8E7F74)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrackChoiceRow(
    selectedMap: GameMap,
    progress: PlayerProgress,
    onSelectMap: (GameMap) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SELECT STAGE",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.Black
                ),
                color = MarigoldGold
            )
            Text(
                text = "UNLOCK WITH COINS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = WarmSand.copy(alpha = 0.85f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameMap.entries.forEach { map ->
                val unlocked = progress.isMapUnlocked(map)
                val canAfford = progress.canAffordMap(map)
                val isSelected = unlocked && map == selectedMap
                val bannerBrush = when (map) {
                    GameMap.GAON_SADAK -> Brush.horizontalGradient(listOf(Color(0xFFFF7B25), Color(0xFFFFC15E), Color(0xFF6BB33B)))
                    GameMap.PAHADI_GHAAT -> Brush.horizontalGradient(listOf(Color(0xFF1F3B57), Color(0xFF4E8098), Color(0xFF2F6658)))
                    GameMap.HIMALAYAN_RIDGE -> Brush.horizontalGradient(listOf(Color(0xFF0E1F33), Color(0xFF3E7CB1), Color(0xFFEAF6FF)))
                }
                val accent = when (map) {
                    GameMap.GAON_SADAK -> Color(0xFFFF9F1C)
                    GameMap.PAHADI_GHAAT -> Color(0xFF48CAE4)
                    GameMap.HIMALAYAN_RIDGE -> Color(0xFFA8E6FF)
                }
                val icon = when (map) {
                    GameMap.GAON_SADAK -> Icons.Default.Landscape
                    GameMap.PAHADI_GHAAT -> Icons.Default.Terrain
                    GameMap.HIMALAYAN_RIDGE -> Icons.Default.FilterHdr
                }
                val shortLabel = when (map) {
                    GameMap.GAON_SADAK -> "Village"
                    GameMap.PAHADI_GHAAT -> "Ghaat Pass"
                    GameMap.HIMALAYAN_RIDGE -> "Himalayan"
                }
                val best = progress.bestDistanceForMap(map)
                val curMilestone = progress.mapMilestoneProgress(map)
                val milestoneFrac = if (map.unlockCost > 0) {
                    (curMilestone.toFloat() / map.unlockCost.toFloat()).coerceIn(0f, 1f)
                } else 1f

                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .shadow(if (isSelected || canAfford) 6.dp else 2.dp, shape)
                        .clip(shape)
                        .background(
                            when {
                                isSelected -> Color(0xF23A2413)
                                unlocked -> Color(0xE81C1410)
                                canAfford -> Color(0xF02B2214)
                                else -> Color(0xD816110E)
                            }
                        )
                        .border(
                            width = if (isSelected || canAfford) 2.5.dp else 1.2.dp,
                            color = when {
                                isSelected -> CoinGold
                                canAfford -> AutoEmerald
                                unlocked -> accent.copy(alpha = 0.60f)
                                else -> Color(0x5552443A)
                            },
                            shape = shape
                        )
                        .clickable(enabled = unlocked || canAfford) { onSelectMap(map) }
                        .testTag("title_map_${map.id}")
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Vivid HCR-style biome sky preview strip at top of track card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                                .background(bannerBrush)
                        ) {
                            if (!unlocked) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x990D0A08))
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (unlocked) icon else Icons.Default.Lock,
                                    contentDescription = map.displayName,
                                    tint = when {
                                        isSelected -> CoinGold
                                        canAfford -> AutoEmerald
                                        unlocked -> accent
                                        else -> Color(0xFF9E8D80)
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isSelected || canAfford) CreamPaper else if (unlocked) WarmSand else Color(0xFF9E8F84),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (unlocked) {
                                Text(
                                    text = if (best > 0) "BEST ${best}m" else map.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) CoinGold else Color(0xFFB8A99D),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                CoinAmountBadge(
                                    amountText = if (canAfford) "UNLOCK %,d".format(map.unlockCost) else "%,d".format(map.unlockCost),
                                    coinSize = 11.dp,
                                    textStyle = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    textColor = if (canAfford) AutoEmerald else CoinGold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFF3A302A))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(milestoneFrac)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (canAfford) AutoEmerald else CoinGold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
