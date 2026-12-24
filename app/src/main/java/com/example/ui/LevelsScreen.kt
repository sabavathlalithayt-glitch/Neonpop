package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.LEVEL_ZONES
import com.example.game.LevelConfig
import com.example.game.LevelDefinitions
import com.example.model.LevelScore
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

/**
 * Page 2: Level selection screen with top-right "Watch ads to get 20 coins" button,
 * live coin balance next to it, a prominent Shop button, and 200 levels organized into 4 zones.
 */
@Composable
fun LevelsScreen(
    profile: UserProfile,
    levelScores: Map<Int, LevelScore>,
    onBack: () -> Unit,
    onWatchAds: () -> Unit,
    onOpenShop: () -> Unit,
    onSelectLevel: (Int) -> Unit
) {
    val highestUnlocked = profile.highestUnlockedLevel.toInt().coerceAtLeast(1)
    val initialZone = remember(highestUnlocked) {
        LevelDefinitions.zoneForLevel(highestUnlocked).id
    }
    var selectedZoneId by remember { mutableIntStateOf(initialZone) }
    val selectedZone = LEVEL_ZONES.getOrElse(selectedZoneId) { LEVEL_ZONES.first() }
    val zoneLevels = remember(selectedZone) {
        LevelDefinitions.allLevels.filter { it.number in selectedZone.startLevel..selectedZone.endLevel }
    }
    val totalStars = remember(levelScores) {
        levelScores.values.sumOf { it.stars.toInt() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, Color(0xFF0E1025), ObsidianVoid)
                )
            )
    ) {
        AmbientNeonBubbles()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar: Back on left | Watch Ads + Coin Balance on RIGHT
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ObsidianElevated)
                        .testTag("levels_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = NeonCyan
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WatchAdsChip(
                        label = "Watch ads +20",
                        onClick = onWatchAds
                    )
                    CoinBalanceChip(
                        coins = profile.coins,
                        onClick = onOpenShop
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Title & Shop button row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SELECT LEVEL",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Unlocked $highestUnlocked / ${LevelDefinitions.allLevels.size} • ★ $totalStars • +35 coins/win",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Surface(
                    onClick = onOpenShop,
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(NeonCyan, NeonPink)))
                        .testTag("open_shop_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = "Open Shop",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "SHOP",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Power-Up quick inventory bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenShop,
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NeonOrange.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(18.dp))
                        Text("Fireballs: ${profile.fireballsOwned}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
                Surface(
                    onClick = onOpenShop,
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Whatshot, contentDescription = null, tint = NeonPink, modifier = Modifier.size(18.dp))
                        Text("Bombs: ${profile.bombsOwned}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 4-Zone Jump Bar for 200 Levels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface.copy(alpha = 0.92f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LEVEL_ZONES.forEach { zone ->
                    val active = selectedZoneId == zone.id
                    Surface(
                        onClick = { selectedZoneId = zone.id },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) NeonCyan.copy(alpha = 0.24f) else Color.Transparent,
                        border = if (active) BorderStroke(1.2.dp, NeonCyan) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("level_zone_tab_${zone.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = zone.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) NeonCyan else TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = selectedZone.name.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                color = NeonPink,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(Modifier.height(8.dp))

            // 50-Level Zone Grid (200 total across 4 zones)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 100.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(zoneLevels, key = { it.number }) { level ->
                    val unlocked = level.number <= highestUnlocked
                    val score = levelScores[level.number]
                    val isCurrent = level.number == highestUnlocked
                    LevelTile(
                        level = level,
                        unlocked = unlocked,
                        isCurrent = isCurrent,
                        starsEarned = score?.stars?.toInt() ?: 0,
                        onClick = { if (unlocked) onSelectLevel(level.number) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelTile(
    level: LevelConfig,
    unlocked: Boolean,
    isCurrent: Boolean,
    starsEarned: Int,
    onClick: () -> Unit
) {
    val isBoss = level.number % 10 == 0
    val borderBrush = when {
        isCurrent -> Brush.linearGradient(listOf(NeonCyan, NeonPink))
        isBoss && unlocked -> Brush.linearGradient(listOf(NeonGold, NeonPink))
        unlocked -> Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.5f), NeonPink.copy(alpha = 0.35f)))
        else -> Brush.linearGradient(listOf(ObsidianStroke, ObsidianStroke))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (unlocked) ObsidianElevated.copy(alpha = 0.92f) else ObsidianSurface.copy(alpha = 0.6f),
        border = BorderStroke(if (isCurrent || (isBoss && unlocked)) 2.dp else 1.dp, borderBrush),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_tile_${level.number}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                isCurrent -> Text(
                    text = "PLAY",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold
                )
                isBoss -> Text(
                    text = "BOSS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (unlocked) NeonGold else TextMuted,
                    fontWeight = FontWeight.Bold
                )
                else -> Spacer(Modifier.height(10.dp))
            }

            if (unlocked) {
                Text(
                    text = level.number.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = when {
                        isCurrent -> NeonCyan
                        isBoss -> NeonGold
                        else -> TextPrimary
                    }
                )
                Text(
                    text = level.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (i <= starsEarned) NeonGold else ObsidianStroke,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked level ${level.number}",
                    tint = TextMuted,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "${level.number}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
