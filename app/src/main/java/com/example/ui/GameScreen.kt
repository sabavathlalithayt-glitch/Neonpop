package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.EastDuoAudioEngine
import com.example.data.PowerUpType
import com.example.game.BubbleGameEngine
import com.example.game.BubblePalette
import com.example.game.GameStatus
import com.example.game.LevelDefinitions
import com.example.game.ShotMode
import com.example.model.BUBBLE_SKINS
import com.example.model.GameConstants
import com.example.model.SkinStyle
import com.example.model.UserProfile
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianStroke
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Page 3: Playable Bubble Shooter screen with calm East Duo background music,
 * wall-bounce aiming laser, Fireball (50 coins), Bomb (75 coins), and exact Win/Lose popups.
 */
@Composable
fun GameScreen(
    levelNumber: Int,
    profile: UserProfile,
    audioEngine: EastDuoAudioEngine,
    onToggleMusic: () -> Unit,
    onConsumePowerUp: suspend (PowerUpType) -> Boolean,
    onWinReward: (level: Int, stars: Int, score: Int) -> Unit,
    onWatchAds: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onBackToLevels: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val levelConfig = remember(levelNumber) { LevelDefinitions.getLevel(levelNumber) }
    val skinStyle = remember(profile.equippedSkinId) {
        BUBBLE_SKINS.firstOrNull { it.id == profile.equippedSkinId }?.style ?: SkinStyle.CYBER_NEON
    }

    var retryKey by remember(levelNumber) { mutableIntStateOf(0) }
    val engine = remember(levelNumber, retryKey) { BubbleGameEngine(levelConfig) }

    var frameTick by remember { mutableLongStateOf(0L) }
    var currentStatus by remember(engine) { mutableStateOf(GameStatus.PLAYING) }
    var winStars by remember(engine) { mutableIntStateOf(1) }
    var scoreSnapshot by remember(engine) { mutableIntStateOf(0) }
    var shotsLeftSnapshot by remember(engine) { mutableIntStateOf(levelConfig.maxShots) }
    var activeModeSnapshot by remember(engine) { mutableStateOf(ShotMode.NORMAL) }
    var winRewardClaimed by remember(engine) { mutableStateOf(false) }

    // Wire SFX & completion callbacks
    LaunchedEffect(engine) {
        engine.onShoot = { audioEngine.playShoot() }
        engine.onBounce = { audioEngine.playBounce() }
        engine.onPop = { combo -> audioEngine.playPop(combo) }
        engine.onFireball = { audioEngine.playFireball() }
        engine.onBomb = { audioEngine.playBomb() }
        engine.onWin = { stars, finalScore ->
            winStars = stars
            scoreSnapshot = finalScore
            currentStatus = GameStatus.WON
            audioEngine.playWin()
            if (!winRewardClaimed) {
                winRewardClaimed = true
                onWinReward(levelNumber, stars, finalScore)
            }
        }
        engine.onLose = {
            currentStatus = GameStatus.LOST
            audioEngine.playLose()
        }
    }

    // Lifecycle-aware East Duo calm background music
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, profile.musicMuted) {
        if (!profile.musicMuted) {
            audioEngine.startMusic()
        } else {
            audioEngine.stopMusic()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!profile.musicMuted) audioEngine.startMusic()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> audioEngine.stopMusic()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioEngine.stopMusic()
        }
    }

    // 60fps physics frame loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else (nanos - lastNanos) / 1_000_000_000f
                lastNanos = nanos
                engine.step(dt)
                scoreSnapshot = engine.score
                shotsLeftSnapshot = engine.shotsLeft
                activeModeSnapshot = engine.activeMode
                frameTick = nanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianVoid, Color(0xFF0C1026), ObsidianVoid))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top Game HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBackToLevels,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianElevated)
                            .testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Levels",
                            tint = NeonCyan
                        )
                    }
                    Column {
                        Text(
                            text = "LEVEL ${levelConfig.number}",
                            style = MaterialTheme.typography.titleLarge,
                            color = NeonCyan
                        )
                        Text(
                            text = "Score: $scoreSnapshot",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, if (shotsLeftSnapshot <= 5) NeonPink else ObsidianStroke)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("SHOTS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                            Text(
                                text = shotsLeftSnapshot.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (shotsLeftSnapshot <= 5) NeonPink else TextPrimary
                            )
                        }
                    }

                    CoinBalanceChip(coins = profile.coins)

                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianElevated)
                            .testTag("game_music_toggle")
                    ) {
                        Icon(
                            imageVector = if (profile.musicMuted) Icons.Filled.MusicOff else Icons.Filled.MusicNote,
                            contentDescription = "Toggle East Duo music",
                            tint = if (profile.musicMuted) TextMuted else NeonPink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Main Bubble Shooter Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianVoid.copy(alpha = 0.85f))
                    .onSizeChanged { size ->
                        engine.updateBounds(size.width.toFloat(), size.height.toFloat())
                    }
                    .pointerInput(engine) {
                        detectDragGestures(
                            onDragStart = { offset -> engine.setAimToward(offset.x, offset.y) },
                            onDrag = { change, _ ->
                                change.consume()
                                engine.setAimToward(change.position.x, change.position.y)
                            },
                            onDragEnd = { engine.fireShot() }
                        )
                    }
                    .pointerInput(engine) {
                        detectTapGestures { offset ->
                            engine.setAimToward(offset.x, offset.y)
                            engine.fireShot()
                        }
                    }
                    .testTag("bubble_shooter_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Touch frameTick so Compose redraws smoothly each animation frame
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick

                    val shakeX = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 1.6f else 0f
                    val shakeY = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 1.6f else 0f

                    // Subtle neon side rails
                    drawLine(
                        color = NeonCyan.copy(alpha = 0.35f),
                        start = Offset(2f, 0f),
                        end = Offset(2f, size.height),
                        strokeWidth = 3f
                    )
                    drawLine(
                        color = NeonPink.copy(alpha = 0.35f),
                        start = Offset(size.width - 2f, 0f),
                        end = Offset(size.width - 2f, size.height),
                        strokeWidth = 3f
                    )

                    // Top ceiling bar
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(NeonCyan, NeonPink, NeonCyan)),
                        start = Offset(0f, engine.topOffsetPx),
                        end = Offset(size.width, engine.topOffsetPx),
                        strokeWidth = 4f
                    )

                    // Danger threshold dashed line
                    drawLine(
                        color = NeonPink.copy(alpha = 0.48f),
                        start = Offset(0f, engine.dangerY),
                        end = Offset(size.width, engine.dangerY),
                        strokeWidth = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                    )

                    // Grid Bubbles
                    val r = engine.bubbleRadius * 0.96f
                    for (row in engine.grid.indices) {
                        val rowData = engine.grid[row]
                        for (col in rowData.indices) {
                            val colorIdx = rowData[col]
                            if (colorIdx >= 0) {
                                val pal = BubblePalette.entries.getOrElse(colorIdx) { BubblePalette.CYAN }
                                val pos = engine.cellCenter(row, col)
                                drawStyledBubble(
                                    center = Offset(pos.x + shakeX, pos.y + shakeY),
                                    radius = r,
                                    color = pal.color,
                                    highlight = pal.highlight,
                                    skinStyle = skinStyle
                                )
                            }
                        }
                    }

                    // Aiming dotted laser guide
                    if (engine.activeShot == null && engine.status == GameStatus.PLAYING) {
                        val aimPts = engine.computeAimPath()
                        val guideColor = when (engine.activeMode) {
                            ShotMode.FIREBALL -> NeonOrange
                            ShotMode.BOMB -> NeonPink
                            ShotMode.NORMAL -> BubblePalette.entries.getOrElse(engine.currentColorIndex) { BubblePalette.CYAN }.color
                        }
                        aimPts.forEachIndexed { idx, pt ->
                            if (idx > 0 && idx % 2 == 0) {
                                drawCircle(
                                    color = guideColor.copy(alpha = 0.85f),
                                    radius = if (idx % 4 == 0) 6f else 4f,
                                    center = pt
                                )
                            }
                        }
                    }

                    // Falling orphan bubbles
                    engine.fallingBubbles.forEach { fb ->
                        val pal = BubblePalette.entries.getOrElse(fb.colorIndex) { BubblePalette.CYAN }
                        drawStyledBubble(
                            center = Offset(fb.x, fb.y),
                            radius = r,
                            color = pal.color.copy(alpha = fb.alpha),
                            highlight = pal.highlight.copy(alpha = fb.alpha),
                            skinStyle = skinStyle
                        )
                    }

                    // Blast shockwave rings
                    engine.blastRings.forEach { ring ->
                        drawCircle(
                            color = (if (ring.isFire) NeonOrange else NeonPink).copy(alpha = ring.alpha),
                            radius = ring.radius,
                            center = Offset(ring.x + shakeX, ring.y + shakeY),
                            style = Stroke(width = 6f)
                        )
                    }

                    // Active flying shot + trail
                    engine.activeShot?.let { shot ->
                        val trailColor = when (shot.mode) {
                            ShotMode.FIREBALL -> NeonOrange
                            ShotMode.BOMB -> NeonPink
                            ShotMode.NORMAL -> BubblePalette.entries.getOrElse(shot.colorIndex) { BubblePalette.CYAN }.color
                        }
                        shot.trail.forEachIndexed { idx, pt ->
                            val frac = (idx + 1f) / (shot.trail.size + 1f)
                            drawCircle(
                                color = trailColor.copy(alpha = frac * 0.45f),
                                radius = r * frac * 0.65f,
                                center = pt
                            )
                        }
                        when (shot.mode) {
                            ShotMode.FIREBALL -> {
                                drawCircle(
                                    brush = Brush.radialGradient(listOf(Color.White, NeonGold, NeonOrange, Color.Transparent)),
                                    radius = r * 1.35f,
                                    center = Offset(shot.x, shot.y)
                                )
                            }
                            ShotMode.BOMB -> {
                                drawCircle(
                                    brush = Brush.radialGradient(listOf(NeonPink, Color(0xFF1F0F2B), Color.Black)),
                                    radius = r * 1.15f,
                                    center = Offset(shot.x, shot.y)
                                )
                                drawCircle(
                                    color = NeonGold,
                                    radius = r * 1.1f,
                                    center = Offset(shot.x, shot.y),
                                    style = Stroke(width = 4f)
                                )
                            }
                            ShotMode.NORMAL -> {
                                val pal = BubblePalette.entries.getOrElse(shot.colorIndex) { BubblePalette.CYAN }
                                drawStyledBubble(
                                    center = Offset(shot.x, shot.y),
                                    radius = r,
                                    color = pal.color,
                                    highlight = pal.highlight,
                                    skinStyle = skinStyle
                                )
                            }
                        }
                    }

                    // Shooter turret ring
                    val sx = engine.shooterX
                    val sy = engine.shooterY
                    drawCircle(
                        color = ObsidianElevated,
                        radius = engine.bubbleRadius * 1.32f,
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(NeonCyan, NeonPink, NeonCyan)),
                        radius = engine.bubbleRadius * 1.32f,
                        center = Offset(sx, sy),
                        style = Stroke(width = 4f)
                    )

                    // Aim barrel indicator
                    val bx = sx + cos(engine.aimAngleRad) * engine.bubbleRadius * 1.55f
                    val by = sy + sin(engine.aimAngleRad) * engine.bubbleRadius * 1.55f
                    drawLine(
                        color = Color.White.copy(alpha = 0.7f),
                        start = Offset(sx, sy),
                        end = Offset(bx, by),
                        strokeWidth = 6f
                    )

                    // Loaded projectile bubble
                    if (engine.activeShot == null && engine.status == GameStatus.PLAYING) {
                        when (engine.activeMode) {
                            ShotMode.FIREBALL -> {
                                drawCircle(
                                    brush = Brush.radialGradient(listOf(Color.White, NeonGold, NeonOrange, Color.Transparent)),
                                    radius = r * 1.25f,
                                    center = Offset(sx, sy)
                                )
                            }
                            ShotMode.BOMB -> {
                                drawCircle(
                                    brush = Brush.radialGradient(listOf(NeonPink, Color(0xFF280B30), ObsidianVoid)),
                                    radius = r * 1.08f,
                                    center = Offset(sx, sy)
                                )
                                drawCircle(
                                    color = NeonGold,
                                    radius = r * 1.08f,
                                    center = Offset(sx, sy),
                                    style = Stroke(width = 4f)
                                )
                            }
                            ShotMode.NORMAL -> {
                                val curPal = BubblePalette.entries.getOrElse(engine.currentColorIndex) { BubblePalette.CYAN }
                                drawStyledBubble(
                                    center = Offset(sx, sy),
                                    radius = r,
                                    color = curPal.color,
                                    highlight = curPal.highlight,
                                    skinStyle = skinStyle
                                )
                            }
                        }
                    }

                    // Particles
                    engine.particles.forEach { p ->
                        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
                        val pColor = if (p.isFire) NeonOrange else {
                            BubblePalette.entries.getOrElse(p.colorIndex) { BubblePalette.CYAN }.color
                        }
                        drawCircle(
                            color = pColor.copy(alpha = a),
                            radius = p.radius * a,
                            center = Offset(p.x + shakeX, p.y + shakeY)
                        )
                    }
                }

                // Subtle ceiling drop countdown chip inside top-right corner of board
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, ObsidianStroke),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Drop in ${engine.shotsUntilDrop}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (engine.shotsUntilDrop <= 2) NeonPink else TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Hint text for first level before first shot
                if (levelNumber == 1 && shotsLeftSnapshot == levelConfig.maxShots && engine.activeShot == null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianElevated.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 120.dp)
                    ) {
                        Text(
                            text = "Drag to aim • Release to shoot",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Bottom Power-Up & Bubble Swap Control Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Fireball button (50 coins or owned)
                PowerUpDockButton(
                    title = "FIREBALL",
                    costLabel = if (profile.fireballsOwned > 0) "OWNED ${profile.fireballsOwned}" else "${GameConstants.FIREBALL_COST} COINS",
                    active = activeModeSnapshot == ShotMode.FIREBALL,
                    accent = NeonOrange,
                    icon = Icons.Filled.LocalFireDepartment,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("game_fireball_button"),
                    onClick = {
                        if (activeModeSnapshot == ShotMode.FIREBALL || engine.status != GameStatus.PLAYING) return@PowerUpDockButton
                        scope.launch {
                            if (onConsumePowerUp(PowerUpType.FIREBALL)) {
                                engine.equipShotMode(ShotMode.FIREBALL)
                            }
                        }
                    }
                )

                // Swap Next Bubble control
                Surface(
                    onClick = { engine.swapBubbles() },
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .height(58.dp)
                        .width(86.dp)
                        .testTag("game_swap_button")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(28.dp)) {
                            val nextPal = BubblePalette.entries.getOrElse(engine.nextColorIndex) { BubblePalette.PINK }
                            drawStyledBubble(
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.minDimension * 0.44f,
                                color = nextPal.color,
                                highlight = nextPal.highlight,
                                skinStyle = skinStyle
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Swap bubble",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Bomb button (75 coins or owned)
                PowerUpDockButton(
                    title = "BOMB",
                    costLabel = if (profile.bombsOwned > 0) "OWNED ${profile.bombsOwned}" else "${GameConstants.BOMB_COST} COINS",
                    active = activeModeSnapshot == ShotMode.BOMB,
                    accent = NeonPink,
                    icon = Icons.Filled.Whatshot,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("game_bomb_button"),
                    onClick = {
                        if (activeModeSnapshot == ShotMode.BOMB || engine.status != GameStatus.PLAYING) return@PowerUpDockButton
                        scope.launch {
                            if (onConsumePowerUp(PowerUpType.BOMB)) {
                                engine.equipShotMode(ShotMode.BOMB)
                            }
                        }
                    }
                )
            }
        }
    }

    // Exact Win / Lose Popups matching user specification
    if (currentStatus == GameStatus.WON) {
        RoundOutcomeDialog(
            won = true,
            headline = "Wow You won You collected 35 Coins",
            adButtonText = "Watch ads To get 20 coins More",
            stars = winStars,
            score = scoreSnapshot,
            onWatchAds = onWatchAds,
            primaryButtonText = if (levelNumber < GameConstants.TOTAL_LEVELS) "NEXT LEVEL" else "ALL LEVELS",
            onPrimaryAction = {
                if (levelNumber < GameConstants.TOTAL_LEVELS) onNextLevel(levelNumber + 1)
                else onBackToLevels()
            },
            onBackToLevels = onBackToLevels
        )
    } else if (currentStatus == GameStatus.LOST) {
        RoundOutcomeDialog(
            won = false,
            headline = "oh Nahh You loose the game",
            adButtonText = "Watch ads to Get 20 coins",
            stars = 0,
            score = scoreSnapshot,
            onWatchAds = onWatchAds,
            primaryButtonText = "RETRY LEVEL",
            onPrimaryAction = { retryKey++ },
            onBackToLevels = onBackToLevels
        )
    }
}

@Composable
private fun PowerUpDockButton(
    title: String,
    costLabel: String,
    active: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.28f) else ObsidianElevated,
        border = BorderStroke(if (active) 2.dp else 1.dp, accent.copy(alpha = if (active) 1f else 0.55f)),
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = if (active) "ARMED!" else title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = costLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RoundOutcomeDialog(
    won: Boolean,
    headline: String,
    adButtonText: String,
    stars: Int,
    score: Int,
    onWatchAds: () -> Unit,
    primaryButtonText: String,
    onPrimaryAction: () -> Unit,
    onBackToLevels: () -> Unit
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = ObsidianSurface,
            border = BorderStroke(2.dp, Brush.linearGradient(if (won) listOf(NeonCyan, NeonGold) else listOf(NeonPink, NeonOrange))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (won) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (i <= stars) NeonGold else ObsidianStroke,
                                modifier = Modifier.size(if (i == 2) 44.dp else 34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = NeonPink,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (won) NeonGold else NeonPink,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Score: $score",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )

                Spacer(Modifier.height(18.dp))

                Surface(
                    onClick = onWatchAds,
                    shape = RoundedCornerShape(14.dp),
                    color = NeonPink.copy(alpha = 0.2f),
                    border = BorderStroke(1.4.dp, NeonPink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("popup_watch_ads_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = NeonPink, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = adButtonText,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                NeonGradientButton(
                    text = primaryButtonText,
                    onClick = onPrimaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("popup_primary_button")
                )

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onBackToLevels,
                    border = BorderStroke(1.dp, ObsidianStroke),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("popup_levels_button")
                ) {
                    Text("BACK TO LEVELS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
            }
        }
    }
}
