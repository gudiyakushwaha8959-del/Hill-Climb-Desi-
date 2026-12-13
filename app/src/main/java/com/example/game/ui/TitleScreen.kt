package com.example.game.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.PlayerProgress
import com.example.game.render.WorldRenderer.drawTitleDiorama
import com.example.ui.theme.AutoEmerald
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.WarmSand
import kotlinx.coroutines.delay

@Composable
fun TitleScreen(
    progress: PlayerProgress,
    onPlayClick: () -> Unit,
    onGarageClick: () -> Unit,
    onModesClick: () -> Unit,
    onOpenTasks: () -> Unit,
    onSelectMap: (GameMap) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onPreviewHorn: () -> Unit,
    onClaimDailyBonus: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit
) {
    var animTime by remember { mutableFloatStateOf(0f) }
    var hornPulseCount by remember { mutableIntStateOf(0) }
    var showHornBubble by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    animTime += dt
                }
                lastNanos = now
            }
        }
    }

    LaunchedEffect(hornPulseCount) {
        if (hornPulseCount > 0) {
            showHornBubble = true
            delay(950L)
            showHornBubble = false
        }
    }

    val canUpgrade = progress.upgradesFor(progress.selectedVehicle).canAffordAnyUpgrade(progress.coins)
    val todayEpochDay = remember { System.currentTimeMillis() / 86_400_000L }
    val canClaimDaily = progress.canClaimDailyBonus(todayEpochDay)
    val unclaimedTasks = progress.unclaimedTaskCount()
    val bestOnMap = progress.bestDistanceForMap(progress.selectedMap)

    Box(modifier = Modifier.fillMaxSize().testTag("lobby_screen")) {
        // 1. Live Full-Bleed Animated Hill-Climb Diorama powered by user's GraphicsQuality setting!
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTitleDiorama(
                selectedVehicle = progress.selectedVehicle,
                selectedMap = progress.selectedMap,
                animTime = animTime,
                quality = progress.graphicsQuality
            )
        }

        // Light top-bar readability gradient & subtle right-side panel vignette (keeps car hero stage super vivid!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xA8120A05), Color.Transparent))
                )
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.54f)
                .align(Alignment.CenterEnd)
                .background(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color(0xA6140B06), Color(0xD8140B06)))
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // 2. Classic HCR2-Style Top Bar: Logo + Rank + Coins (Left) | Gift + GFX + Audio + Settings (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_desi_hill_climb_logo),
                            contentDescription = stringResource(R.string.cd_game_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    LobbyDriverRankPill(
                        rankTitle = progress.driverRankTitle(),
                        totalBestMeters = progress.totalBestMeters()
                    )
                    CoinBalancePill(coins = progress.coins)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DailyBonusPill(
                        canClaim = canClaimDaily,
                        onClaim = onClaimDailyBonus
                    )
                    LobbyGraphicsQuickPill(
                        quality = progress.graphicsQuality,
                        onClick = onOpenSettings
                    )
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xE81C1410))
                            .border(
                                1.8.dp,
                                if (progress.musicEnabled) AutoEmerald else Color(0xFF7D6B5D),
                                CircleShape
                            )
                            .testTag("lobby_music_button")
                    ) {
                        Icon(
                            imageVector = if (progress.musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            contentDescription = "Toggle lobby music",
                            tint = if (progress.musicEnabled) AutoEmerald else Color(0xFFBDBDBD),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xE81C1410))
                            .border(1.8.dp, MarigoldGold, CircleShape)
                            .testTag("sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (progress.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (progress.soundEnabled) MarigoldGold else Color(0xFFBDBDBD),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xE81C1410))
                            .border(2.dp, CoinGold, CircleShape)
                            .testTag("title_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = CoinGold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Widescreen HCR2 Split Layout: Open Animated Car Hero Stage (Left) + Arcade Command Panel (Right)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Left Open Hero Stage (tap anywhere on the hill/car to honk!)
                Box(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onPreviewHorn()
                            hornPulseCount++
                        }
                ) {
                    // Top-Left Stage Record Banner (like HCR2 Stage Title Ribbon)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xD81B130E),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 4.dp)
                            .border(1.5.dp, Color(0x99FFD166), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = null,
                                tint = SaffronFlame,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = progress.selectedMap.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = CreamPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${progress.selectedMode.displayName} • Best ${bestOnMap}m",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = CoinGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Animated Honk Speech Bubble above car
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showHornBubble,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 52.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SaffronFlame,
                            modifier = Modifier.border(2.dp, CoinGold, RoundedCornerShape(18.dp))
                        ) {
                            Text(
                                text = "PEEP-PEEP!",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = DeepDusk,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Bottom-Left Chunky 3D Arcade Buttons: HORN & TASKS/REWARDS
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArcadeBevelButton(
                            label = "HORN",
                            icon = Icons.Default.Campaign,
                            topColor = Color(0xFF493A31),
                            bottomColor = Color(0xFF2B221D),
                            lipColor = Color(0xFF17110E),
                            borderColor = MarigoldGold.copy(alpha = 0.85f),
                            contentColor = CreamPaper,
                            height = 50.dp,
                            onClick = {
                                onPreviewHorn()
                                hornPulseCount++
                            },
                            modifier = Modifier.testTag("lobby_horn_button")
                        )

                        ArcadeBevelButton(
                            label = "TASKS",
                            icon = Icons.Default.Checklist,
                            topColor = if (unclaimedTasks > 0) Color(0xFF239E7C) else Color(0xFF2C5A7A),
                            bottomColor = if (unclaimedTasks > 0) Color(0xFF156952) else Color(0xFF1B3A52),
                            lipColor = if (unclaimedTasks > 0) Color(0xFF0C3E30) else Color(0xFF0F2233),
                            borderColor = if (unclaimedTasks > 0) CoinGold else Color(0xFF6BB7E0),
                            contentColor = Color.White,
                            badgeCount = unclaimedTasks,
                            height = 50.dp,
                            onClick = onOpenTasks,
                            modifier = Modifier.testTag("lobby_tasks_button")
                        )
                    }
                }

                // Right HCR2 Race & Garage Command Dock
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .widthIn(max = 468.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LobbyCarStatusCard(
                        progress = progress,
                        canUpgrade = canUpgrade,
                        onOpenGarage = onGarageClick
                    )

                    LobbyModeStrip(
                        progress = progress,
                        onSelectOrUnlockMode = onSelectMode,
                        onOpenModes = onModesClick
                    )

                    TrackChoiceRow(
                        selectedMap = progress.selectedMap,
                        progress = progress,
                        onSelectMap = onSelectMap
                    )

                    // Iconic HCR2 Bottom Action Dock: Big 3D Green START + Orange GARAGE + Blue MODES
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArcadeBevelButton(
                            label = "START",
                            subtitle = progress.selectedMap.subtitle,
                            icon = Icons.Default.PlayArrow,
                            topColor = Color(0xFF39D953),
                            bottomColor = Color(0xFF1B9E30),
                            lipColor = Color(0xFF0E5E1B),
                            borderColor = Color(0xFFB8FF9E),
                            contentColor = Color.White,
                            height = 58.dp,
                            onClick = onPlayClick,
                            modifier = Modifier
                                .weight(1.38f)
                                .testTag("play_button")
                        )

                        ArcadeBevelButton(
                            label = stringResource(R.string.btn_garage),
                            icon = Icons.Default.Build,
                            topColor = Color(0xFFFF981A),
                            bottomColor = Color(0xFFD96400),
                            lipColor = Color(0xFF873900),
                            borderColor = if (canUpgrade) CoinGold else Color(0xFFFFCA7A),
                            contentColor = Color.White,
                            showDot = canUpgrade,
                            height = 58.dp,
                            onClick = onGarageClick,
                            modifier = Modifier
                                .weight(0.92f)
                                .testTag("garage_button")
                        )

                        ArcadeBevelButton(
                            label = stringResource(R.string.btn_modes),
                            icon = Icons.Default.EmojiEvents,
                            topColor = Color(0xFF3B82F6),
                            bottomColor = Color(0xFF1D4ED8),
                            lipColor = Color(0xFF102C7A),
                            borderColor = Color(0xFF93C5FD),
                            contentColor = Color.White,
                            height = 58.dp,
                            onClick = onModesClick,
                            modifier = Modifier
                                .weight(0.84f)
                                .testTag("modes_button")
                        )
                    }
                }
            }
        }
    }
}
