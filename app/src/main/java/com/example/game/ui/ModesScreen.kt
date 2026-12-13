package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.PlayerProgress
import com.example.ui.theme.AutoEmerald
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.ElevatedCardDark
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.TractorCrimson
import com.example.ui.theme.WarmSand

@Composable
fun ModesScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectMap: (GameMap) -> Unit,
    onPlaySelectedMode: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF211813), DeepDusk)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp)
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
                            .testTag("modes_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = CreamPaper
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "MODES & TRACKS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MarigoldGold
                    )
                }
                CoinBalancePill(coins = progress.coins)
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 880.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    TrackChoiceRow(
                        selectedMap = progress.selectedMap,
                        progress = progress,
                        onSelectMap = onSelectMap,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                items(GameMode.entries.chunked(2)) { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowModes.forEach { mode ->
                            Box(modifier = Modifier.weight(1f)) {
                                ModeSelectionCard(
                                    mode = mode,
                                    progress = progress,
                                    onSelectMode = onSelectMode
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Start Selected Mode CTA
            Surface(
                color = DeepDusk,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Button(
                        onClick = onPlaySelectedMode,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronFlame,
                            contentColor = Color(0xFF1A0D00)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .height(50.dp)
                            .border(2.dp, MarigoldGold, RoundedCornerShape(16.dp))
                            .testTag("modes_play_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PLAY ${progress.selectedMode.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSelectionCard(
    mode: GameMode,
    progress: PlayerProgress,
    onSelectMode: (GameMode) -> Unit
) {
    val unlocked = progress.isModeUnlocked(mode)
    val canAfford = progress.coins >= mode.unlockCost
    val selected = unlocked && progress.selectedMode == mode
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
    val recordText = when (mode) {
        GameMode.ENDLESS -> {
            val best = progress.bestDistanceForMap(progress.selectedMap)
            "Best (${progress.selectedMap.subtitle}): ${best}m"
        }
        GameMode.SPRINT_500M -> {
            val t = progress.bestSprintTimeSec
            if (t != null) "Completed! Best Time: ${"%.1f".format(t)}s" else "Goal: 500m in < 40s"
        }
        GameMode.NO_FLIP_750M -> {
            if (progress.noFlipCompleted) "Challenge Conquered! (750m)" else "Best Attempt: ${progress.bestNoFlipDistance}m / 750m"
        }
        GameMode.SINGLE_TANK -> "Personal Best: ${progress.bestSingleTankDistance}m"
    }
    val completed = (mode == GameMode.SPRINT_500M && progress.bestSprintTimeSec != null) ||
        (mode == GameMode.NO_FLIP_750M && progress.noFlipCompleted)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            selected -> Color(0xFF3E2918)
            unlocked -> ElevatedCardDark
            else -> Color(0xFF211A16)
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = when {
                    selected -> accent
                    unlocked -> Color(0xFF52443A)
                    else -> Color(0xFF3F342C)
                },
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = unlocked || canAfford) { onSelectMode(mode) }
            .testTag("mode_card_${mode.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (unlocked) accent.copy(alpha = 0.22f) else Color(0xFF352C26))
                    .border(1.5.dp, if (unlocked) accent else Color(0xFF6B5A4E), RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = if (unlocked) icon else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (unlocked) accent else Color(0xFFB5A599),
                    modifier = Modifier.size(25.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = if (unlocked) CreamPaper else WarmSand
                    )
                    if (completed) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = AutoEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = mode.tagline.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) accent else Color(0xFF9E8D80)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = mode.goalDescription,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = WarmSand
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (unlocked) {
                    Text(
                        text = recordText,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                        color = CoinGold
                    )
                } else {
                    Button(
                        onClick = { onSelectMode(mode) },
                        enabled = canAfford,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoinGold,
                            contentColor = Color(0xFF1F1100),
                            disabledContainerColor = Color(0xFF3A312C),
                            disabledContentColor = Color(0xFFA6968A)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("unlock_mode_${mode.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "UNLOCK",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        GoldenCoinIcon(size = 14.dp)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "%,d".format(mode.unlockCost),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
                        )
                    }
                }
            }
        }
    }
}
