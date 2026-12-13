package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.VehicleType
import com.example.game.render.VehicleRenderer.drawPreviewVehicle
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.ElevatedCardDark
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.WarmSand
import kotlin.math.sin

private val DESI_DRIVING_TIPS = listOf(
    "Tap BRAKE in mid-air to drop your car's nose for smooth 2-wheel landings!",
    "Land a PERFECT FLIP in mid-air to earn +500 bonus golden coins and charge Nitro Boost!",
    "Build speed before slippery mud pits so you don't stall on the next steep hill!",
    "Upgrade Tires and Suspension in the Garage to dominate 45°+ Pahadi climbs!",
    "Watch for red petrol cans after steep climbs — grabbing one under 5% gives a bonus!"
)

@Composable
fun LoadingScreen(
    selectedMap: GameMap,
    selectedMode: GameMode,
    onLoadingFinished: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    val tipText = remember { DESI_DRIVING_TIPS.random() }

    LaunchedEffect(Unit) {
        val totalDurationSec = 1.85f
        var elapsed = 0f
        var lastNanos = 0L
        while (elapsed < totalDurationSec) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsed += dt
                    animTime += dt
                    // Smooth arcade loading curve with realistic quick burst near finish
                    val raw = (elapsed / totalDurationSec).coerceIn(0f, 1f)
                    progress = (raw * raw * (3f - 2f * raw)).coerceIn(0f, 1f)
                }
                lastNanos = now
            }
        }
        progress = 1f
        onLoadingFinished()
    }

    val statusLabel = when {
        progress < 0.28f -> "WARMING UP ENGINE..."
        progress < 0.56f -> when (selectedMap) {
            GameMap.GAON_SADAK -> "OPENING CHAI TAPRIS & BAZAAR..."
            GameMap.PAHADI_GHAAT -> "CLEARING PAHADI GHAAT ROCKS..."
            GameMap.HIMALAYAN_RIDGE -> "SETTING HIMALAYAN BASE CAMP..."
        }
        progress < 0.84f -> when (selectedMap) {
            GameMap.GAON_SADAK -> "SHAPING STEEP DESI HILLS..."
            GameMap.PAHADI_GHAAT -> "CHECKING MOUNTAIN BOULDERS..."
            GameMap.HIMALAYAN_RIDGE -> "SCALING SNOWY RIDGE PEAKS..."
        }
        else -> "READY TO CLIMB!"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF241811), DeepDusk, Color(0xFF120D0A)))
            )
            .testTag("loading_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Horizontal Header: Compact Logo + Track Name & Mode Badges
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(94.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_desi_hill_climb_logo),
                        contentDescription = stringResource(R.string.cd_game_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = selectedMap.displayName.uppercase(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                        color = MarigoldGold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LoadingBadge(icon = Icons.Default.Terrain, text = selectedMap.subtitle)
                        LoadingBadge(icon = Icons.Default.Flag, text = selectedMode.displayName)
                    }
                }
            }

            // Center Animated Desi Car Cruising Across Progress Track
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF221A15))
                        .border(1.5.dp, Color(0xFF524034), RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) return@Canvas
                        val roadY = h * 0.80f

                        // Biome-tinted mini sky inside track strip
                        val stripSkyColors = when (selectedMap) {
                            GameMap.GAON_SADAK -> listOf(Color(0xFF422718), Color(0xFF2B1C14))
                            GameMap.PAHADI_GHAAT -> listOf(Color(0xFF1D3B46), Color(0xFF15252C))
                            GameMap.HIMALAYAN_RIDGE -> listOf(Color(0xFF1A3A5A), Color(0xFF284D6B))
                        }
                        val stripEarthColor = when (selectedMap) {
                            GameMap.GAON_SADAK -> Color(0xFF7D431D)
                            GameMap.PAHADI_GHAAT -> Color(0xFF4B555B)
                            GameMap.HIMALAYAN_RIDGE -> Color(0xFF3E4C59)
                        }
                        val stripRimColor = when (selectedMap) {
                            GameMap.GAON_SADAK -> Color(0xFF6BB33B)
                            GameMap.PAHADI_GHAAT -> Color(0xFF8AA2AD)
                            GameMap.HIMALAYAN_RIDGE -> Color(0xFFE8F4FA)
                        }
                        drawRect(brush = Brush.verticalGradient(colors = stripSkyColors))

                        // Road bed & biome surface rim
                        drawRect(
                            color = stripEarthColor,
                            topLeft = Offset(0f, roadY),
                            size = androidx.compose.ui.geometry.Size(w, h - roadY)
                        )
                        drawLine(
                            color = stripRimColor,
                            start = Offset(0f, roadY),
                            end = Offset(w, roadY),
                            strokeWidth = 6f
                        )

                        // Car position advances smoothly with loading progress!
                        val carX = (w * 0.14f) + (w * 0.72f) * progress
                        val bounce = kotlin.math.abs(sin(animTime * 16f)) * 4f
                        val ppm = (h * 0.25f).coerceIn(20f, 34f)

                        // Little exhaust puffs trailing behind the car
                        for (i in 0 until 3) {
                            val phase = (animTime * 2.2f + i * 0.33f) % 1f
                            drawCircle(
                                color = Color(0xFFADB5BD).copy(alpha = (1f - phase) * 0.55f),
                                radius = ppm * (0.12f + phase * 0.22f),
                                center = Offset(carX - ppm * 1.85f - phase * ppm * 1.4f, roadY - ppm * 0.85f - phase * 12f)
                            )
                        }

                        drawPreviewVehicle(
                            vehicle = VehicleType.DESI_CAR,
                            groundCenter = Offset(carX, roadY),
                            ppm = ppm,
                            animTime = animTime * 7.5f,
                            bounceOffsetPx = bounce
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Crisp Progress Bar
                val pct = (progress * 100).toInt().coerceIn(0, 100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = CreamPaper
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = CoinGold,
                        modifier = Modifier.testTag("loading_percentage_text")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF362A23))
                        .border(1.5.dp, Color(0xFF6B5342), RoundedCornerShape(10.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                            .height(16.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(listOf(SaffronFlame, MarigoldGold, CoinGold))
                            )
                    )
                }
            }

            // Bottom Rotating Pro Driving Tip Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCardDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .border(1.5.dp, Color(0x55FFB703), RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = MarigoldGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tipText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = WarmSand
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ElevatedCardDark,
        modifier = Modifier.border(1.dp, Color(0x55FFB703), RoundedCornerShape(10.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MarigoldGold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = CreamPaper
            )
        }
    }
}
