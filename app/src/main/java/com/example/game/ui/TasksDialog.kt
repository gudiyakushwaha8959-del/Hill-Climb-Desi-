package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.GameTask
import com.example.game.model.PlayerProgress
import com.example.ui.theme.AutoEmerald
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.ElevatedCardDark
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.WarmCharcoal
import com.example.ui.theme.WarmSand

@Composable
fun TasksDialog(
    progress: PlayerProgress,
    onClaimReward: (GameTask) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val sortedTasks = GameTask.entries.sortedWith(
        compareBy<GameTask> { task ->
            when {
                progress.isTaskClaimable(task) -> 0
                !progress.isTaskClaimed(task) -> 1
                else -> 2
            }
        }
    )
    val claimedCount = progress.claimedTaskIds.size
    val totalCount = GameTask.entries.size

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC4110B07))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("tasks_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ElevatedCardDark,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .fillMaxHeight(0.94f)
                .border(2.5.dp, MarigoldGold, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF4A2B14))
                                .border(1.5.dp, MarigoldGold, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = CoinGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "TASKS & REWARDS",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                                color = MarigoldGold
                            )
                            Text(
                                text = "$claimedCount / $totalCount Rewards Claimed",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSand
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CoinBalancePill(coins = progress.coins)
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(WarmCharcoal)
                                .border(1.5.dp, Color(0xFF6B5A4E), CircleShape)
                                .testTag("tasks_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close tasks",
                                tint = CreamPaper
                            )
                        }
                    }
                }

                // 2-Column Horizontal Grid of Task Cards
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 6.dp)
                ) {
                    items(sortedTasks.chunked(2)) { rowTasks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTasks.forEach { task ->
                                Box(modifier = Modifier.weight(1f)) {
                                    TaskRewardCard(
                                        task = task,
                                        progress = progress,
                                        onClaim = { onClaimReward(task) }
                                    )
                                }
                            }
                            if (rowTasks.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRewardCard(
    task: GameTask,
    progress: PlayerProgress,
    onClaim: () -> Unit
) {
    val current = progress.taskCurrentValue(task).coerceAtMost(task.targetValue)
    val frac = (current.toFloat() / task.targetValue.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val claimed = progress.isTaskClaimed(task)
    val claimable = progress.isTaskClaimable(task)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            claimable -> Color(0xFF1D3E35)
            claimed -> Color(0xFF241D18)
            else -> DeepDusk
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (claimable) 2.dp else 1.dp,
                color = when {
                    claimable -> CoinGold
                    claimed -> AutoEmerald.copy(alpha = 0.55f)
                    else -> Color(0xFF4D3F35)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                    color = CreamPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = WarmSand,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF3E322A))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (claimable || claimed) AutoEmerald else SaffronFlame)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$current/${task.targetValue}${task.unitSuffix}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (claimable || claimed) AutoEmerald else CoinGold
                    )
                }
            }

            // Right Reward & Action Column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CoinAmountBadge(
                    amountText = "+%,d".format(task.rewardCoins),
                    coinSize = 15.dp,
                    textStyle = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    ),
                    textColor = CoinGold
                )

                when {
                    claimed -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1F3D2F)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = AutoEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "CLAIMED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = AutoEmerald
                                )
                            }
                        }
                    }
                    claimable -> {
                        Button(
                            onClick = onClaim,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoinGold,
                                contentColor = Color(0xFF1D1000)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_task_${task.id}")
                        ) {
                            Text(
                                text = "CLAIM",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WarmCharcoal
                        ) {
                            Text(
                                text = "IN PROGRESS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Color(0xFFA8988C),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
