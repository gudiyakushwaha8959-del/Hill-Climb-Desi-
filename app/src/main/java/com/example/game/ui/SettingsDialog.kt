package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.GraphicsQuality
import com.example.ui.theme.AutoEmerald
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.ElevatedCardDark
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.WarmCharcoal
import com.example.ui.theme.WarmSand

@Composable
fun SettingsDialog(
    musicEnabled: Boolean,
    soundEnabled: Boolean,
    graphicsQuality: GraphicsQuality,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCE0B0806))
            .safeDrawingPadding()
            .padding(12.dp)
            .testTag("settings_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ElevatedCardDark,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .border(2.5.dp, MarigoldGold, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MarigoldGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GAME SETTINGS",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                            color = MarigoldGold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close settings",
                            tint = CreamPaper
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF4D3F35))

                // Audio Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SettingToggleRow(
                            icon = if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            title = "Music",
                            subtitle = "Lobby & race beats",
                            checked = musicEnabled,
                            onCheckedChange = { onToggleMusic() },
                            tag = "settings_music_switch"
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SettingToggleRow(
                            icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            title = "SFX",
                            subtitle = "Engine, horn & coins",
                            checked = soundEnabled,
                            onCheckedChange = { onToggleSound() },
                            tag = "settings_sound_switch"
                        )
                    }
                }

                // Graphics Quality Selector Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmCharcoal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFF5D4B3B), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFF4A2E19))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MarigoldGold,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "GRAPHICS QUALITY",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = CreamPaper
                                    )
                                    Text(
                                        text = graphicsQuality.description,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                        color = WarmSand,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF3E2914),
                                modifier = Modifier.border(1.dp, MarigoldGold, RoundedCornerShape(8.dp))
                            ) {
                                Text(
                                    text = graphicsQuality.shortLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                    color = MarigoldGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GraphicsQuality.entries.forEach { quality ->
                                val selected = quality == graphicsQuality
                                val accentColor = when (quality) {
                                    GraphicsQuality.LOW -> Color(0xFF78909C)
                                    GraphicsQuality.MEDIUM -> Color(0xFF42A5F5)
                                    GraphicsQuality.HIGH -> AutoEmerald
                                    GraphicsQuality.ULTRA -> MarigoldGold
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) {
                                                Brush.verticalGradient(
                                                    listOf(accentColor, accentColor.copy(alpha = 0.72f))
                                                )
                                            } else {
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF352B25), Color(0xFF261E19))
                                                )
                                            }
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) Color(0xFFFFF8E1) else Color(0xFF56473D),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectGraphicsQuality(quality) }
                                        .testTag("graphics_quality_${quality.id}")
                                ) {
                                    Text(
                                        text = quality.shortLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (selected) DeepDusk else CreamPaper
                                    )
                                }
                            }
                        }
                    }
                }

                // Controls + Done Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarmCharcoal,
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text(
                            text = "GAS: Accelerate / Backflip • BRAKE: Power Brake / Frontflip • HORN: Nitro Boost",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = WarmSand,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronFlame,
                            contentColor = DeepDusk
                        ),
                        modifier = Modifier
                            .weight(0.55f)
                            .height(48.dp)
                            .testTag("settings_done_button")
                    ) {
                        Text(text = "DONE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WarmCharcoal,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF4D3F35), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF4A2E19))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) MarigoldGold else Color(0xFF8C7E75),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = CreamPaper
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = WarmSand,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = CreamPaper,
                    checkedTrackColor = AutoEmerald,
                    uncheckedThumbColor = Color(0xFFB5A79B),
                    uncheckedTrackColor = Color(0xFF4A3F38)
                ),
                modifier = Modifier.testTag(tag)
            )
        }
    }
}
