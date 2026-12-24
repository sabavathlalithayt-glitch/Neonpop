package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.model.GameConstants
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

data class LevelZone(
    val id: Int,
    val label: String,
    val name: String,
    val startLevel: Int,
    val endLevel: Int
)

val LEVEL_ZONES: List<LevelZone> = listOf(
    LevelZone(0, "1–50", "Neon Arcade", 1, 50),
    LevelZone(1, "51–100", "Pink Pulse", 51, 100),
    LevelZone(2, "101–150", "Cyber Core", 101, 150),
    LevelZone(3, "151–200", "Hyper Apex", 151, 200)
)

data class LevelConfig(
    val number: Int,
    val title: String,
    val zoneName: String,
    val rows: List<List<Int>>, // -1 empty, 0..5 palette index
    val colorCount: Int,
    val maxShots: Int,
    val shotsPerDrop: Int,
    val twoStarShotsLeft: Int,
    val threeStarShotsLeft: Int
)

object LevelDefinitions {
    const val GRID_COLS = 9

    private val titlePrefixes = listOf(
        "Neon", "Pulse", "Cyber", "Prism", "Star",
        "Echo", "Velvet", "Orbit", "Synth", "Laser",
        "Chrome", "Hyper", "Apex", "Nova", "Drift",
        "Flux", "Sonic", "Astral", "Vortex", "Glow"
    )

    private val titleSuffixes = listOf(
        "Dawn", "Gate", "Arcs", "Core", "Ring",
        "Spire", "Wave", "Maze", "Vault", "Crown",
        "Matrix", "Bridge", "Cascade", "Prism", "Beam",
        "Rift", "Crest", "Forge", "Path", "Zenith"
    )

    val allLevels: List<LevelConfig> by lazy {
        (1..GameConstants.TOTAL_LEVELS).map { generateLevel(it) }
    }

    fun getLevel(levelNumber: Int): LevelConfig {
        return allLevels.getOrElse((levelNumber - 1).coerceIn(0, allLevels.lastIndex)) { allLevels.first() }
    }

    fun zoneForLevel(levelNumber: Int): LevelZone {
        val safe = levelNumber.coerceIn(1, GameConstants.TOTAL_LEVELS)
        return LEVEL_ZONES.firstOrNull { safe in it.startLevel..it.endLevel } ?: LEVEL_ZONES.first()
    }

    private fun generateLevel(level: Int): LevelConfig {
        val zone = zoneForLevel(level)
        val isBoss = level % 10 == 0

        val colorCount = when {
            level <= 8 -> 3
            level <= 35 -> 4
            level <= 95 -> 5
            else -> 6
        }

        val rowCount = when {
            level <= 4 -> 4
            level <= 20 -> 5
            level <= 60 -> 6
            level <= 120 -> 7
            level <= 170 -> 8
            else -> 8
        }.let { if (isBoss && it < 8) it + 1 else it }

        val maxShots = when {
            level <= 10 -> 30
            level <= 40 -> 32
            level <= 90 -> 35
            level <= 140 -> 38
            else -> 42
        } + if (isBoss) 6 else 0

        val shotsPerDrop = when {
            level <= 15 -> 9
            level <= 50 -> 8
            level <= 100 -> 7
            level <= 150 -> 6
            else -> 5
        }

        val prefix = titlePrefixes[(level - 1) % titlePrefixes.size]
        val suffix = titleSuffixes[((level - 1) / 3 + zone.id * 5) % titleSuffixes.size]
        val title = if (isBoss) "Boss: $prefix" else "$prefix $suffix"

        val patternType = (level - 1) % 10
        val rows = MutableList(rowCount) { r ->
            val cols = if (r % 2 == 1) GRID_COLS - 1 else GRID_COLS
            val mid = cols / 2
            MutableList(cols) { c ->
                val patternOpen = when (patternType) {
                    0 -> true // Solid Neon Wall
                    1 -> !(r >= 2 && (c == 0 || c == cols - 1)) // Tapered Funnel
                    2 -> !(r in 1..(rowCount - 2) && c == mid) // Center Corridor
                    3 -> (r + c + level) % 4 != 3 || r < 2 // Diamond Weave
                    4 -> r < 2 || c in 1..(cols - 2) // Twin Pillars
                    5 -> !(r >= 2 && kotlin.math.abs(c - mid) > (rowCount - r)) // Chevron Arrow
                    6 -> r == 0 || (r + c) % 2 == 0 || r == rowCount - 1 // Checker Pulse
                    7 -> !(r in 1..(rowCount - 3) && kotlin.math.abs(c - mid) <= 1) // Hollow Arch
                    8 -> r < 3 || c % 2 == 0 || (c == cols - 1 && r < rowCount - 1) // Fortress Wall
                    else -> !(r == 2 && c in 2..(cols - 3)) && !(r == 4 && (c == 0 || c == cols - 1)) // Spiral Gate
                }
                if (!patternOpen) {
                    -1
                } else {
                    val clusterSeed = (r * 3 + (c / 2) + level) % colorCount
                    val altSeed = ((r / 2) + c + level * 2) % colorCount
                    val waveSeed = (r + c / 2 + zone.id) % colorCount
                    when {
                        level <= 10 -> clusterSeed
                        (r + c) % 3 == 0 -> altSeed
                        (r * 2 + c) % 5 == 0 -> waveSeed
                        else -> clusterSeed
                    }
                }
            }
        }

        return LevelConfig(
            number = level,
            title = title,
            zoneName = zone.name,
            rows = rows,
            colorCount = colorCount,
            maxShots = maxShots,
            shotsPerDrop = shotsPerDrop,
            twoStarShotsLeft = maxShots / 4,
            threeStarShotsLeft = (maxShots * 2) / 5
        )
    }
}
