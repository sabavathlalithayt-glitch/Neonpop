package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.BubblePalette
import com.example.model.GameConstants
import com.example.model.SkinStyle
import com.example.model.UserProfile
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianStroke
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawStyledBubble(
    center: Offset,
    radius: Float,
    color: Color,
    highlight: Color,
    skinStyle: SkinStyle
) {
    // Subtle outer glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.42f), Color.Transparent),
            center = center,
            radius = radius * 1.24f
        ),
        radius = radius * 1.24f,
        center = center
    )

    // Core sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight, color, color.copy(alpha = 0.72f), ObsidianVoid.copy(alpha = 0.5f)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.25f
        ),
        radius = radius,
        center = center
    )

    when (skinStyle) {
        SkinStyle.CYBER_NEON -> {
            drawCircle(
                color = highlight.copy(alpha = 0.55f),
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = radius * 0.08f)
            )
            // Specular gloss dot
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = radius * 0.22f,
                center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f)
            )
        }

        SkinStyle.CANDY_CHROME -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = radius * 0.88f,
                center = center,
                style = Stroke(width = radius * 0.14f)
            )
            // Star sparkle in center
            val starPath = Path().apply {
                val spikes = 4
                for (i in 0 until spikes * 2) {
                    val ang = (i * Math.PI / spikes) - Math.PI / 2.0
                    val r = if (i % 2 == 0) radius * 0.36f else radius * 0.13f
                    val px = center.x + (cos(ang) * r).toFloat()
                    val py = center.y + (sin(ang) * r).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(starPath, Color.White.copy(alpha = 0.85f))
        }

        SkinStyle.SOLAR_PLASMA -> {
            drawCircle(
                color = NeonGold.copy(alpha = 0.75f),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.1f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = radius * 0.52f,
                center = center,
                style = Stroke(width = radius * 0.09f)
            )
            drawCircle(
                color = NeonGold.copy(alpha = 0.85f),
                radius = radius * 0.18f,
                center = center
            )
        }

        SkinStyle.CRYSTAL_PRISM -> {
            val diamond = Path().apply {
                moveTo(center.x, center.y - radius * 0.62f)
                lineTo(center.x + radius * 0.56f, center.y)
                lineTo(center.x, center.y + radius * 0.62f)
                lineTo(center.x - radius * 0.56f, center.y)
                close()
            }
            drawPath(diamond, Color.White.copy(alpha = 0.28f))
            drawPath(diamond, Color.White.copy(alpha = 0.82f), style = Stroke(width = radius * 0.08f))
            drawCircle(
                color = NeonCyan.copy(alpha = 0.65f),
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = radius * 0.07f)
            )
        }
    }
}

@Composable
fun SkinPreviewCluster(skinStyle: SkinStyle, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.25f
        val cy = size.height / 2f
        val palettes = listOf(BubblePalette.CYAN, BubblePalette.PINK, BubblePalette.GOLD)
        val xs = listOf(size.width * 0.24f, size.width * 0.5f, size.width * 0.76f)
        palettes.forEachIndexed { idx, pal ->
            drawStyledBubble(
                center = Offset(xs[idx], if (idx == 1) cy - r * 0.18f else cy + r * 0.1f),
                radius = if (idx == 1) r * 1.12f else r * 0.95f,
                color = pal.color,
                highlight = pal.highlight,
                skinStyle = skinStyle
            )
        }
    }
}

@Composable
fun AmbientNeonBubbles(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ambient_bubbles")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val seeds = listOf(
            Triple(0.14f, 0.20f, NeonCyan),
            Triple(0.84f, 0.18f, NeonPink),
            Triple(0.18f, 0.76f, NeonPink),
            Triple(0.82f, 0.72f, NeonCyan),
            Triple(0.50f, 0.12f, NeonCyan),
            Triple(0.45f, 0.88f, NeonPink)
        )
        seeds.forEachIndexed { idx, (fx, fy, color) ->
            val phase = (drift * 2f * Math.PI + idx * 1.1).toFloat()
            val cx = w * fx + sin(phase) * 22f
            val cy = h * fy + cos(phase) * 28f
            val rad = 28f + (idx % 3) * 16f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rad * 1.9f
                ),
                radius = rad * 1.9f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = color.copy(alpha = 0.25f),
                radius = rad,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f)
            )
        }
    }
}

@Composable
fun CoinBalanceChip(
    coins: Long,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Coins",
                tint = NeonGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = NeonGold,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(50),
            color = ObsidianElevated.copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, NeonGold.copy(alpha = 0.65f)),
            modifier = modifier.testTag("coin_balance_chip")
        ) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(50),
            color = ObsidianElevated.copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, NeonGold.copy(alpha = 0.65f)),
            modifier = modifier.testTag("coin_balance_chip")
        ) {
            content()
        }
    }
}

@Composable
fun WatchAdsChip(
    label: String = "Watch ads +20",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = NeonPink.copy(alpha = 0.22f),
        border = BorderStroke(1.3.dp, NeonPink),
        modifier = modifier.testTag("watch_ads_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.PlayCircle,
                contentDescription = "Watch ad for coins",
                tint = NeonPink,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    colors: List<Color> = listOf(NeonCyan, NeonPink),
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (enabled) Brush.horizontalGradient(colors)
                else Brush.horizontalGradient(listOf(ObsidianStroke, ObsidianStroke))
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) TextPrimary else TextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RewardAdDialog(
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(5) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val progress = (5 - secondsLeft) / 5f

    Dialog(
        onDismissRequest = { if (secondsLeft == 0) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = secondsLeft == 0, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(NeonCyan, NeonPink))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = NeonPink.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, NeonPink),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (secondsLeft == 0) Icons.Filled.MonetizationOn else Icons.Filled.PlayCircle,
                            contentDescription = "Reward preview",
                            tint = if (secondsLeft == 0) NeonGold else NeonPink,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (secondsLeft > 0) "SPONSOR REWARD" else "REWARD READY!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (secondsLeft > 0) {
                        "Preview completes in ${secondsLeft}s to unlock +${GameConstants.AD_COIN_REWARD} coins."
                    } else {
                        "Thanks for watching! Collect your +${GameConstants.AD_COIN_REWARD} bonus coins now."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = NeonCyan,
                    trackColor = ObsidianStroke
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "AdMob live unit placeholder • Ready to link ad unit ID",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                NeonGradientButton(
                    text = if (secondsLeft > 0) "WAITING (${secondsLeft}s)" else "CLAIM +${GameConstants.AD_COIN_REWARD} COINS",
                    enabled = secondsLeft == 0,
                    onClick = onClaim,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_ad_reward_button")
                )
                if (secondsLeft == 0) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close", color = TextSecondary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndProfileSheet(
    profile: UserProfile,
    onSave: (displayName: String, phone: String?, musicMuted: Boolean, sfxMuted: Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber ?: "") }
    var musicMuted by remember(profile.musicMuted) { mutableStateOf(profile.musicMuted) }
    var sfxMuted by remember(profile.sfxMuted) { mutableStateOf(profile.sfxMuted) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "SETTINGS & VERIFICATION",
                style = MaterialTheme.typography.headlineMedium,
                color = NeonCyan
            )

            // Verified Google Email Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = "Verified email",
                        tint = NeonLime,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Google Email Verified", style = MaterialTheme.typography.labelMedium, color = NeonLime)
                        Text(
                            text = profile.email ?: "Signed in with Google",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Verified",
                        tint = NeonLime,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(40) },
                label = { Text("Player Name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianStroke,
                    focusedLabelColor = NeonCyan,
                    unfocusedLabelColor = TextSecondary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = {
                    phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15)
                    phoneError = null
                },
                label = { Text("Mobile Number (e.g. +919347718394)") },
                leadingIcon = {
                    Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = NeonPink)
                },
                supportingText = {
                    Text(
                        text = phoneError ?: "Saved securely in your profile. SMS OTP requires Firebase Phone Auth enabled in console.",
                        color = if (phoneError != null) MaterialTheme.colorScheme.error else TextMuted
                    )
                },
                isError = phoneError != null,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonPink,
                    unfocusedBorderColor = ObsidianStroke,
                    focusedLabelColor = NeonPink,
                    unfocusedLabelColor = TextSecondary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_phone_input")
            )

            HorizontalDivider(color = ObsidianStroke)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (musicMuted) Icons.Filled.MusicOff else Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = NeonCyan
                    )
                    Column {
                        Text("East Duo Music", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Calm ambient duet in gameplay", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
                Switch(
                    checked = !musicMuted,
                    onCheckedChange = { musicMuted = !it },
                    colors = SwitchDefaults.colors(checkedTrackColor = NeonCyan, checkedThumbColor = ObsidianVoid),
                    modifier = Modifier.testTag("settings_music_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (sfxMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = null,
                        tint = NeonPink
                    )
                    Column {
                        Text("Sound Effects", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Pop, bounce, fireball & bomb SFX", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
                Switch(
                    checked = !sfxMuted,
                    onCheckedChange = { sfxMuted = !it },
                    colors = SwitchDefaults.colors(checkedTrackColor = NeonPink, checkedThumbColor = ObsidianVoid),
                    modifier = Modifier.testTag("settings_sfx_switch")
                )
            }

            NeonGradientButton(
                text = "SAVE SETTINGS",
                onClick = {
                    val trimmed = phone.trim()
                    if (trimmed.isNotEmpty() && !trimmed.matches(Regex("^\\+?[0-9]{10,14}$"))) {
                        phoneError = "Enter a valid 10–14 digit mobile number."
                    } else {
                        onSave(displayName, trimmed.ifEmpty { null }, musicMuted, sfxMuted)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_settings_button")
            )

            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianElevated,
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
