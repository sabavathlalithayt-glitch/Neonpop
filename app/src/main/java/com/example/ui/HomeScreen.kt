package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.UserProfile
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Page 1: Real-time clock in the top-left corner, gear icon in the top-right corner,
 * and an animated glowing Play button in the center over a blue/pink/black backdrop.
 */
@Composable
fun HomeScreen(
    profile: UserProfile?,
    onPlayClicked: () -> Unit,
    onSettingsClicked: () -> Unit
) {
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
        while (true) {
            val now = Date()
            timeText = timeFmt.format(now)
            dateText = dateFmt.format(now).uppercase(Locale.getDefault())
            delay(1000L)
        }
    }

    val infinite = rememberInfiniteTransition(label = "home_anim")
    val playScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "play_scale"
    )
    val ringScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ring_scale"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ring_alpha"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_hero_art_1798098270429)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        AsyncImage(
            model = R.drawable.img_home_hero_art_1798098270429,
            contentDescription = "NeonPop background",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.72f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.50f),
                            ObsidianVoid.copy(alpha = 0.35f),
                            ObsidianVoid.copy(alpha = 0.72f)
                        )
                    )
                )
        )
        AmbientNeonBubbles()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Real-time clock on LEFT, Gear icon on RIGHT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianElevated.copy(alpha = 0.85f),
                    border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(NeonCyan, NeonPink.copy(alpha = 0.6f)))),
                    modifier = Modifier.testTag("realtime_clock_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = timeText.ifEmpty { "--:--:--" },
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onSettingsClicked,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ObsidianElevated.copy(alpha = 0.85f))
                        .border(1.2.dp, NeonPink.copy(alpha = 0.8f), CircleShape)
                        .testTag("settings_gear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings and account verification",
                        tint = NeonPink,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Center: NeonPop Title + Pulsing Animated Play Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NEONPOP",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 52.sp,
                        letterSpacing = 5.sp,
                        brush = Brush.horizontalGradient(listOf(NeonCyan, TextPrimary, NeonPink))
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "BUBBLE SHOOTER",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 4.sp),
                    color = NeonPink
                )

                Spacer(Modifier.height(48.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(200.dp)
                ) {
                    // Expanding pulsing outer neon ring
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(ringScale)
                            .alpha(ringAlpha)
                            .border(3.dp, Brush.sweepGradient(listOf(NeonCyan, NeonPink, NeonCyan)), CircleShape)
                    )

                    // Play Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(156.dp)
                            .scale(playScale)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(NeonCyan, NeonPink)
                                )
                            )
                            .border(3.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                            .clickable(onClick = onPlayClicked)
                            .testTag("home_play_button")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Start Game",
                                tint = TextPrimary,
                                modifier = Modifier.size(58.dp)
                            )
                            Text(
                                text = "PLAY",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    letterSpacing = 3.sp,
                                    fontSize = 20.sp
                                ),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Bottom subtle player welcome chip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianElevated.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile?.displayName ?: "Player",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "LVL ${profile?.highestUnlockedLevel ?: 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }
            }
        }
    }
}
