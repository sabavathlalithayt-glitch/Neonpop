package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BubbleCrimson
import com.example.ui.theme.BubbleCyan
import com.example.ui.theme.BubbleGold
import com.example.ui.theme.BubbleLime
import com.example.ui.theme.BubblePink
import com.example.ui.theme.BubbleViolet

enum class BubblePalette(val color: Color, val highlight: Color) {
    CYAN(BubbleCyan, Color(0xFFA8F1FF)),
    PINK(BubblePink, Color(0xFFFFA3CE)),
    VIOLET(BubbleViolet, Color(0xFFD6B4FF)),
    GOLD(BubbleGold, Color(0xFFFFE7A1)),
    LIME(BubbleLime, Color(0xFF9EFFD2)),
    CRIMSON(BubbleCrimson, Color(0xFFFFA6A6))
}

data class LevelConfig(
    val number: Int,
    val title: String,
    val rows: List<List<Int>>, // -1 empty, 0..5 palette index
    val colorCount: Int,
    val maxShots: Int,
    val shotsPerDrop: Int,
    val twoStarShotsLeft: Int,
    val threeStarShotsLeft: Int
)

object LevelDefinitions {
    const val GRID_COLS = 9

    val allLevels: List<LevelConfig> by lazy {
        (1..20).map { generateLevel(it) }
    }

    fun getLevel(levelNumber: Int): LevelConfig {
        return allLevels.getOrElse((levelNumber - 1).coerceIn(0, allLevels.lastIndex)) { allLevels.first() }
    }

    private fun generateLevel(level: Int): LevelConfig {
        val colorCount = when {
            level <= 3 -> 3
            level <= 8 -> 4
            level <= 14 -> 5
            else -> 6
        }
        val rowCount = when {
            level <= 2 -> 4
            level <= 6 -> 5
            level <= 12 -> 6
            else -> 7
        }
        val maxShots = when {
            level <= 3 -> 28
            level <= 7 -> 30
            level <= 12 -> 32
            else -> 36
        }
        val shotsPerDrop = when {
            level <= 4 -> 8
            level <= 10 -> 7
            level <= 15 -> 6
            else -> 5
        }
        val title = when (level) {
            1 -> "Neon Dawn"
            2 -> "Pulse Gate"
            3 -> "Twin Arcs"
            4 -> "Prism Core"
            5 -> "Skyline"
            6 -> "Cyber Ring"
            7 -> "Wave Drift"
            8 -> "Pink Cascade"
            9 -> "Blue Matrix"
            10 -> "Star Vault"
            11 -> "Echo Spire"
            12 -> "Velvet Glow"
            13 -> "Orbit X"
            14 -> "Synth Maze"
            15 -> "Night Nova"
            16 -> "Laser Crown"
            17 -> "Chrome Wave"
            18 -> "Hyper Grid"
            19 -> "Final Echo"
            else -> "Apex Pulse"
        }

        val rows = MutableList(rowCount) { r ->
            val cols = if (r % 2 == 1) GRID_COLS - 1 else GRID_COLS
            MutableList(cols) { c ->
                val patternOpen = when (level % 5) {
                    1 -> true // solid rows with gentle clusters
                    2 -> !(r >= 2 && (c == 0 || c == cols - 1)) // tapered funnel
                    3 -> !(r in 1..3 && c == cols / 2) // center split corridor
                    4 -> (r + c + level) % 4 != 3 || r < 2 // breathable diamond weave
                    else -> r < 2 || c in 1..(cols - 2) // twin pillars
                }
                if (!patternOpen) {
                    -1
                } else {
                    // Cluster same colors in pairs/triples so early moves feel rewarding
                    val clusterSeed = (r * 3 + (c / 2) + level) % colorCount
                    val altSeed = ((r / 2) + c + level * 2) % colorCount
                    if (level <= 4) clusterSeed else if ((r + c) % 3 == 0) altSeed else clusterSeed
                }
            }
        }

        return LevelConfig(
            number = level,
            title = title,
            rows = rows,
            colorCount = colorCount,
            maxShots = maxShots,
            shotsPerDrop = shotsPerDrop,
            twoStarShotsLeft = maxShots / 4,
            threeStarShotsLeft = (maxShots * 2) / 5
        )
    }
}
