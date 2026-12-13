package com.example.game.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.DeepDusk
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.theme.TractorCrimson
import com.example.ui.theme.WarmSand
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StartScreen(
    soundEnabled: Boolean,
    onStartClick: () -> Unit,
    onToggleSound: () -> Unit
) {
    var appeared by remember { mutableStateOf(false) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        appeared = true
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    animTime += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                last = now
            }
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (appeared) 1.0f else 0.72f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 260f),
        label = "logo_entry_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "start_pulse")
    val ctaPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cta_pulse"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF181412))
    ) {
        // Atmospheric animated sunset silhouette hills & floating golden dust motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // Warm radial sunset halo behind the logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SaffronFlame.copy(alpha = glowAlpha),
                        MarigoldGold.copy(alpha = glowAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.42f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.5f, h * 0.42f)
            )

            // Layered distant dusk hills at bottom
            val hill1 = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 32f) {
                    val y = h * 0.80f - sin(x * 0.006f + animTime * 0.35f) * 34f - cos(x * 0.012f) * 18f
                    lineTo(x, y)
                    x += 32f
                }
                lineTo(w, h)
                close()
            }
            drawPath(hill1, color = Color(0xFF2B1C14))

            val hill2 = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 32f) {
                    val y = h * 0.87f - sin(x * 0.009f - animTime * 0.55f + 1.2f) * 26f
                    lineTo(x, y)
                    x += 32f
                }
                lineTo(w, h)
                close()
            }
            drawPath(hill2, color = Color(0xFF1E130D))

            // Subtle rising golden sparks / embers
            for (i in 0 until 16) {
                val progress = ((animTime * 0.16f + i * 0.13f) % 1f)
                val px = ((i * 97f) % w) + sin(animTime * 2f + i) * 18f
                val py = h * (0.92f - progress * 0.82f)
                val alpha = sin(progress * Math.PI.toFloat()) * 0.55f
                drawCircle(
                    color = if (i % 2 == 0) MarigoldGold.copy(alpha = alpha) else SaffronFlame.copy(alpha = alpha),
                    radius = 2.5f + (i % 3) * 1.5f,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with edition pill & sound toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2A211B),
                    modifier = Modifier.border(1.5.dp, Color(0x66FFB703), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "DESI TWIST EDITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MarigoldGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2A211B))
                        .border(2.dp, MarigoldGold, CircleShape)
                        .testTag("start_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = if (soundEnabled) MarigoldGold else Color(0xFFBDBDBD),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Horizontal Widescreen Hero Row: Logo on left + CTA & Tagline on right
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 820.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .scale(logoScale),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_desi_hill_climb_logo),
                        contentDescription = stringResource(R.string.cd_game_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("start_screen_logo")
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TractorCrimson
                    ) {
                        Text(
                            text = "HILL CLIMB RACING • DESI ROADS",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamPaper,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }

                    Text(
                        text = "Conquer steep hills, chai tapris & mountain passes!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSand,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = onStartClick,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronFlame,
                            contentColor = Color(0xFF1A0D00)
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .scale(ctaPulse)
                            .border(3.dp, MarigoldGold, RoundedCornerShape(20.dp))
                            .shadow(14.dp, RoundedCornerShape(20.dp))
                            .testTag("start_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_start_game),
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 21.sp)
                        )
                    }

                    Text(
                        text = "OFFLINE ARCADE • 60 FPS PHYSICS",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSand.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}
