package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class ShotMode {
    NORMAL,
    FIREBALL,
    BOMB
}

enum class GameStatus {
    PLAYING,
    WON,
    LOST
}

data class FallingBubble(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val colorIndex: Int,
    var alpha: Float = 1f
)

data class PopParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val colorIndex: Int,
    var radius: Float,
    var life: Float,
    val maxLife: Float,
    val isFire: Boolean = false
)

data class ActiveShot(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val colorIndex: Int,
    val mode: ShotMode,
    val trail: MutableList<Offset> = mutableListOf()
)

data class BlastRing(
    val x: Float,
    val y: Float,
    var radius: Float,
    val maxRadius: Float,
    var alpha: Float,
    val isFire: Boolean
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    var alpha: Float = 1f,
    var vy: Float = -110f
)

class BubbleGameEngine(val config: LevelConfig) {

    // Dynamic layout dimensions (in px), refreshed when canvas measures
    var boardWidth: Float = 1000f
        private set
    var boardHeight: Float = 1600f
        private set
    var bubbleRadius: Float = 52f
        private set
    var rowHeight: Float = 90f
        private set
    var dangerY: Float = 1220f
        private set
    var shooterX: Float = 500f
        private set
    var shooterY: Float = 1380f
        private set
    var topOffsetPx: Float = 24f
        private set

    // Hex grid: each row stores bubble color index (-1 for empty)
    // Parity: rowIndex % 2 determines staggered offset (tracked with rowParityOffset so ceiling drops keep bubbles aligned!)
    val grid: MutableList<MutableList<Int>> = mutableListOf()
    private var rowParityOffset: Int = 0

    var currentColorIndex: Int = 0
        private set
    var nextColorIndex: Int = 1
        private set
    var activeMode: ShotMode = ShotMode.NORMAL
        private set

    var shotsLeft: Int = config.maxShots
        private set
    var shotsUntilDrop: Int = config.shotsPerDrop
        private set
    var score: Int = 0
        private set
    var status: GameStatus = GameStatus.PLAYING
        private set

    var aimAngleRad: Float = (-PI / 2.0).toFloat()
        private set

    var activeShot: ActiveShot? = null
        private set
    val fallingBubbles: MutableList<FallingBubble> = mutableListOf()
    val particles: MutableList<PopParticle> = mutableListOf()
    val blastRings: MutableList<BlastRing> = mutableListOf()
    val floatingTexts: MutableList<FloatingText> = mutableListOf()

    var screenShake: Float = 0f
        private set

    private var nextFallingId = 1L
    private var initialized = false
    private val rng = Random(config.number * 997L + System.nanoTime())

    // Audio event callbacks wired by GameScreen
    var onShoot: (() -> Unit)? = null
    var onBounce: (() -> Unit)? = null
    var onPop: ((Int) -> Unit)? = null
    var onFireball: (() -> Unit)? = null
    var onBomb: (() -> Unit)? = null
    var onWin: ((stars: Int, score: Int) -> Unit)? = null
    var onLose: (() -> Unit)? = null

    init {
        resetGrid()
    }

    fun updateBounds(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val wasInit = initialized
        boardWidth = width
        boardHeight = height
        bubbleRadius = width / (LevelDefinitions.GRID_COLS * 2f)
        rowHeight = bubbleRadius * sqrt(3f)
        topOffsetPx = bubbleRadius * 1.15f
        shooterX = width / 2f
        shooterY = height - bubbleRadius * 2.15f
        dangerY = shooterY - bubbleRadius * 2.5f
        initialized = true
        if (!wasInit) {
            pickNextColors()
        }
    }

    private fun resetGrid() {
        grid.clear()
        rowParityOffset = 0
        for (r in config.rows.indices) {
            grid.add(config.rows[r].toMutableList())
        }
        shotsLeft = config.maxShots
        shotsUntilDrop = config.shotsPerDrop
        score = 0
        status = GameStatus.PLAYING
        activeMode = ShotMode.NORMAL
        activeShot = null
        fallingBubbles.clear()
        particles.clear()
        blastRings.clear()
        floatingTexts.clear()
        screenShake = 0f
        pickNextColors()
    }

    fun isOddRow(row: Int): Boolean = ((row + rowParityOffset) and 1) == 1

    fun colsInRow(row: Int): Int = if (isOddRow(row)) LevelDefinitions.GRID_COLS - 1 else LevelDefinitions.GRID_COLS

    fun cellCenter(row: Int, col: Int): Offset {
        val xOffset = if (isOddRow(row)) bubbleRadius else 0f
        val x = bubbleRadius + col * (bubbleRadius * 2f) + xOffset
        val y = topOffsetPx + bubbleRadius + row * rowHeight
        return Offset(x, y)
    }

    fun setAimToward(targetX: Float, targetY: Float) {
        val dx = targetX - shooterX
        val dy = targetY - shooterY
        if (dy > -bubbleRadius * 0.6f) return
        val raw = atan2(dy, dx)
        // Clamp angle to prevent horizontal stalling
        val minAngle = (-PI + 0.18).toFloat()
        val maxAngle = (-0.18).toFloat()
        aimAngleRad = raw.coerceIn(minAngle, maxAngle)
    }

    fun swapBubbles() {
        if (activeShot != null || status != GameStatus.PLAYING) return
        val tmp = currentColorIndex
        currentColorIndex = nextColorIndex
        nextColorIndex = tmp
    }

    fun equipShotMode(mode: ShotMode) {
        if (activeShot != null || status != GameStatus.PLAYING) return
        activeMode = mode
    }

    fun fireShot(): Boolean {
        if (activeShot != null || status != GameStatus.PLAYING || shotsLeft <= 0) return false
        val speed = max(bubbleRadius * 28f, 1450f)
        val vx = cos(aimAngleRad) * speed
        val vy = sin(aimAngleRad) * speed
        val mode = activeMode
        activeShot = ActiveShot(
            x = shooterX,
            y = shooterY,
            vx = vx,
            vy = vy,
            colorIndex = currentColorIndex,
            mode = mode
        )
        shotsLeft = (shotsLeft - 1).coerceAtLeast(0)
        activeMode = ShotMode.NORMAL
        when (mode) {
            ShotMode.FIREBALL -> onFireball?.invoke()
            ShotMode.BOMB -> onBomb?.invoke()
            ShotMode.NORMAL -> onShoot?.invoke()
        }
        return true
    }

    fun computeAimPath(maxBounces: Int = 2): List<Offset> {
        val points = mutableListOf(Offset(shooterX, shooterY))
        var x = shooterX
        var y = shooterY
        var dx = cos(aimAngleRad)
        var dy = sin(aimAngleRad)
        val step = (bubbleRadius * 0.28f).coerceAtLeast(8f)
        var bounces = 0
        val leftWall = bubbleRadius
        val rightWall = boardWidth - bubbleRadius

        for (i in 0 until 220) {
            x += dx * step
            y += dy * step
            if (x <= leftWall) {
                x = leftWall
                dx = abs(dx)
                bounces++
                points.add(Offset(x, y))
                if (bounces > maxBounces) break
            } else if (x >= rightWall) {
                x = rightWall
                dx = -abs(dx)
                bounces++
                points.add(Offset(x, y))
                if (bounces > maxBounces) break
            }
            if (y <= topOffsetPx + bubbleRadius) {
                points.add(Offset(x, topOffsetPx + bubbleRadius))
                break
            }
            if (activeMode != ShotMode.FIREBALL && collidesWithGrid(x, y, bubbleRadius * 1.68f)) {
                points.add(Offset(x, y))
                break
            }
            if (i % 2 == 0) {
                points.add(Offset(x, y))
            }
        }
        return points
    }

    fun step(dtSec: Float) {
        val dt = dtSec.coerceIn(0.001f, 0.035f)
        screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)

        // Update particles
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (!p.isFire) p.vy += 900f * dt
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }

        // Update falling orphan bubbles
        val fIter = fallingBubbles.iterator()
        while (fIter.hasNext()) {
            val f = fIter.next()
            f.x += f.vx * dt
            f.y += f.vy * dt
            f.vy += 1750f * dt
            f.alpha = (f.alpha - dt * 0.75f).coerceAtLeast(0f)
            if (f.y > boardHeight + bubbleRadius * 2f || f.alpha <= 0f) {
                fIter.remove()
            }
        }

        // Update blast rings
        val rIter = blastRings.iterator()
        while (rIter.hasNext()) {
            val r = rIter.next()
            r.radius += (r.maxRadius - r.radius) * (dt * 12f).coerceAtMost(1f)
            r.alpha = (r.alpha - dt * 2.6f).coerceAtLeast(0f)
            if (r.alpha <= 0.02f) rIter.remove()
        }

        // Update floating score texts
        val tIter = floatingTexts.iterator()
        while (tIter.hasNext()) {
            val ft = tIter.next()
            ft.y += ft.vy * dt
            ft.alpha = (ft.alpha - dt * 1.15f).coerceAtLeast(0f)
            if (ft.alpha <= 0.02f) tIter.remove()
        }

        val shot = activeShot ?: return
        val subSteps = 4
        val subDt = dt / subSteps
        val leftWall = bubbleRadius
        val rightWall = boardWidth - bubbleRadius

        for (s in 0 until subSteps) {
            shot.x += shot.vx * subDt
            shot.y += shot.vy * subDt

            if (shot.x <= leftWall) {
                shot.x = leftWall
                shot.vx = abs(shot.vx)
                onBounce?.invoke()
            } else if (shot.x >= rightWall) {
                shot.x = rightWall
                shot.vx = -abs(shot.vx)
                onBounce?.invoke()
            }

            if (shot.mode == ShotMode.FIREBALL) {
                // Fireball pierces and incinerates everything in its path!
                incinerateAlongPath(shot.x, shot.y)
                if (shot.y <= topOffsetPx + bubbleRadius) {
                    spawnBlastRing(shot.x, shot.y, bubbleRadius * 3.0f, isFire = true)
                    screenShake = 10f
                    activeShot = null
                    dropFloatingOrphans()
                    afterShotResolved(hadPop = true)
                    return
                }
            } else {
                val hitWallTop = shot.y <= topOffsetPx + bubbleRadius
                val hitBubble = collidesWithGrid(shot.x, shot.y, bubbleRadius * 1.72f)
                if (hitWallTop || hitBubble) {
                    activeShot = null
                    if (shot.mode == ShotMode.BOMB) {
                        detonateBomb(shot.x, shot.y)
                        afterShotResolved(hadPop = true)
                    } else {
                        snapAndResolve(shot.x, shot.y, shot.colorIndex)
                    }
                    return
                }
            }
        }

        shot.trail.add(Offset(shot.x, shot.y))
        if (shot.trail.size > 14) {
            shot.trail.removeAt(0)
        }
        if (shot.mode == ShotMode.FIREBALL) {
            spawnFireTrail(shot.x, shot.y)
        }
    }

    private fun collidesWithGrid(x: Float, y: Float, threshold: Float): Boolean {
        for (r in grid.indices) {
            val row = grid[r]
            for (c in row.indices) {
                if (row[c] >= 0) {
                    val center = cellCenter(r, c)
                    if (hypot(x - center.x, y - center.y) <= threshold) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun incinerateAlongPath(x: Float, y: Float) {
        var burned = 0
        for (r in grid.indices) {
            val row = grid[r]
            for (c in row.indices) {
                val color = row[c]
                if (color >= 0) {
                    val center = cellCenter(r, c)
                    if (hypot(x - center.x, y - center.y) <= bubbleRadius * 1.65f) {
                        row[c] = -1
                        burned++
                        spawnPopParticles(center.x, center.y, color, isFire = true)
                        score += 60
                    }
                }
            }
        }
        if (burned > 0) {
            screenShake = max(screenShake, 7f)
            onPop?.invoke(burned + 2)
            floatingTexts.add(FloatingText(x, y, "+${burned * 60}"))
        }
    }

    private fun detonateBomb(x: Float, y: Float) {
        val blastRadius = bubbleRadius * 3.15f
        spawnBlastRing(x, y, blastRadius, isFire = false)
        screenShake = 14f
        var popped = 0
        for (r in grid.indices) {
            val row = grid[r]
            for (c in row.indices) {
                val color = row[c]
                if (color >= 0) {
                    val center = cellCenter(r, c)
                    if (hypot(x - center.x, y - center.y) <= blastRadius) {
                        row[c] = -1
                        popped++
                        spawnPopParticles(center.x, center.y, color, isFire = true)
                    }
                }
            }
        }
        if (popped > 0) {
            val pts = popped * 75
            score += pts
            floatingTexts.add(FloatingText(x, y, "BOOM +$pts"))
            onPop?.invoke(popped + 3)
        }
        dropFloatingOrphans()
        trimEmptyRows()
    }

    private fun snapAndResolve(x: Float, y: Float, colorIndex: Int) {
        // Estimate row near collision point
        val rawRow = ((y - topOffsetPx - bubbleRadius) / rowHeight).roundToInt().coerceAtLeast(0)
        var bestRow = rawRow
        var bestCol = 0
        var bestDist = Float.MAX_VALUE

        val searchStart = (rawRow - 1).coerceAtLeast(0)
        val searchEnd = rawRow + 2
        for (r in searchStart..searchEnd) {
            ensureRowExists(r)
            val cols = colsInRow(r)
            for (c in 0 until cols) {
                if (grid[r][c] == -1) {
                    val center = cellCenter(r, c)
                    val d = hypot(x - center.x, y - center.y)
                    if (d < bestDist) {
                        bestDist = d
                        bestRow = r
                        bestCol = c
                    }
                }
            }
        }

        ensureRowExists(bestRow)
        if (bestCol in grid[bestRow].indices) {
            grid[bestRow][bestCol] = colorIndex
        }

        val matches = findConnectedSameColor(bestRow, bestCol, colorIndex)
        val hadPop = matches.size >= 3
        if (hadPop) {
            for ((r, c) in matches) {
                val center = cellCenter(r, c)
                spawnPopParticles(center.x, center.y, grid[r][c], isFire = false)
                grid[r][c] = -1
            }
            val matchPts = matches.size * 50 + if (matches.size > 3) (matches.size - 3) * 40 else 0
            score += matchPts
            val snapPos = cellCenter(bestRow, bestCol)
            floatingTexts.add(FloatingText(snapPos.x, snapPos.y, "+$matchPts"))
            onPop?.invoke(matches.size)
            dropFloatingOrphans()
        }
        trimEmptyRows()
        afterShotResolved(hadPop)
    }

    private fun afterShotResolved(hadPop: Boolean) {
        val remaining = countRemainingBubbles()
        if (remaining == 0) {
            status = GameStatus.WON
            val stars = when {
                shotsLeft >= config.threeStarShotsLeft -> 3
                shotsLeft >= config.twoStarShotsLeft -> 2
                else -> 1
            }
            score += shotsLeft * 100
            onWin?.invoke(stars, score)
            return
        }

        if (!hadPop) {
            shotsUntilDrop--
            if (shotsUntilDrop <= 0) {
                shotsUntilDrop = config.shotsPerDrop
                dropCeilingRow()
            }
        }

        if (isBelowDangerLine() || shotsLeft <= 0) {
            status = GameStatus.LOST
            onLose?.invoke()
            return
        }

        currentColorIndex = nextColorIndex
        nextColorIndex = randomActiveColor()
    }

    private fun dropCeilingRow() {
        rowParityOffset = rowParityOffset xor 1
        val newCols = colsInRow(0)
        val colors = activeColors().ifEmpty { (0 until config.colorCount).toList() }
        val newRow = MutableList(newCols) { c ->
            if (c % 2 == 0) colors.random(rng) else colors.random(rng)
        }
        grid.add(0, newRow)
        floatingTexts.add(FloatingText(boardWidth / 2f, topOffsetPx + bubbleRadius * 2f, "ROW DROP!"))
        screenShake = 5f
    }

    private fun ensureRowExists(row: Int) {
        while (grid.size <= row) {
            grid.add(MutableList(colsInRow(grid.size)) { -1 })
        }
    }

    private fun trimEmptyRows() {
        while (grid.isNotEmpty() && grid.last().all { it < 0 }) {
            grid.removeAt(grid.lastIndex)
        }
    }

    private fun neighborsOf(row: Int, col: Int): List<Pair<Int, Int>> {
        val odd = isOddRow(row)
        val deltas = if (odd) {
            listOf(-1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to 0, 1 to 1)
        } else {
            listOf(-1 to -1, -1 to 0, 0 to -1, 0 to 1, 1 to -1, 1 to 0)
        }
        return deltas.mapNotNull { (dr, dc) ->
            val nr = row + dr
            val nc = col + dc
            if (nr in grid.indices && nc in grid[nr].indices) nr to nc else null
        }
    }

    private fun findConnectedSameColor(startR: Int, startC: Int, color: Int): List<Pair<Int, Int>> {
        val visited = mutableSetOf<Pair<Int, Int>>()
        val queue = ArrayDeque<Pair<Int, Int>>()
        val result = mutableListOf<Pair<Int, Int>>()
        queue.add(startR to startC)
        visited.add(startR to startC)

        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            result.add(r to c)
            for ((nr, nc) in neighborsOf(r, c)) {
                val key = nr to nc
                if (key !in visited && grid[nr][nc] == color) {
                    visited.add(key)
                    queue.add(key)
                }
            }
        }
        return result
    }

    private fun dropFloatingOrphans() {
        val anchored = mutableSetOf<Pair<Int, Int>>()
        val queue = ArrayDeque<Pair<Int, Int>>()

        if (grid.isNotEmpty()) {
            for (c in grid[0].indices) {
                if (grid[0][c] >= 0) {
                    val key = 0 to c
                    anchored.add(key)
                    queue.add(key)
                }
            }
        }

        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            for ((nr, nc) in neighborsOf(r, c)) {
                val key = nr to nc
                if (key !in anchored && grid[nr][nc] >= 0) {
                    anchored.add(key)
                    queue.add(key)
                }
            }
        }

        var dropped = 0
        for (r in grid.indices) {
            for (c in grid[r].indices) {
                val color = grid[r][c]
                if (color >= 0 && (r to c) !in anchored) {
                    val center = cellCenter(r, c)
                    grid[r][c] = -1
                    fallingBubbles.add(
                        FallingBubble(
                            id = nextFallingId++,
                            x = center.x,
                            y = center.y,
                            vx = (rng.nextFloat() - 0.5f) * 260f,
                            vy = -120f - rng.nextFloat() * 160f,
                            colorIndex = color
                        )
                    )
                    dropped++
                }
            }
        }
        if (dropped > 0) {
            val bonus = dropped * 80
            score += bonus
            floatingTexts.add(FloatingText(boardWidth / 2f, boardHeight * 0.45f, "DROP +$bonus"))
        }
    }

    private fun isBelowDangerLine(): Boolean {
        for (r in grid.indices) {
            val row = grid[r]
            for (c in row.indices) {
                if (row[c] >= 0) {
                    val center = cellCenter(r, c)
                    if (center.y + bubbleRadius >= dangerY) {
                        return true
                    }
                }
            }
        }
        return false
    }

    fun countRemainingBubbles(): Int = grid.sumOf { row -> row.count { it >= 0 } }

    private fun activeColors(): List<Int> {
        val set = mutableSetOf<Int>()
        for (row in grid) {
            for (c in row) {
                if (c >= 0) set.add(c)
            }
        }
        return set.toList()
    }

    private fun randomActiveColor(): Int {
        val colors = activeColors()
        return if (colors.isNotEmpty()) colors.random(rng) else rng.nextInt(config.colorCount)
    }

    private fun pickNextColors() {
        currentColorIndex = randomActiveColor()
        nextColorIndex = randomActiveColor()
    }

    private fun spawnPopParticles(x: Float, y: Float, colorIndex: Int, isFire: Boolean) {
        val count = if (isFire) 12 else 8
        for (i in 0 until count) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 140f + rng.nextFloat() * 340f
            particles.add(
                PopParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    colorIndex = colorIndex,
                    radius = (if (isFire) 8f else 6f) + rng.nextFloat() * 6f,
                    life = 0.45f + rng.nextFloat() * 0.25f,
                    maxLife = 0.7f,
                    isFire = isFire
                )
            )
        }
    }

    private fun spawnFireTrail(x: Float, y: Float) {
        for (i in 0 until 2) {
            particles.add(
                PopParticle(
                    x = x + (rng.nextFloat() - 0.5f) * bubbleRadius * 0.8f,
                    y = y + (rng.nextFloat() - 0.5f) * bubbleRadius * 0.8f,
                    vx = (rng.nextFloat() - 0.5f) * 80f,
                    vy = 40f + rng.nextFloat() * 120f,
                    colorIndex = 3,
                    radius = 7f + rng.nextFloat() * 9f,
                    life = 0.28f,
                    maxLife = 0.28f,
                    isFire = true
                )
            )
        }
    }

    private fun spawnBlastRing(x: Float, y: Float, maxRadius: Float, isFire: Boolean) {
        blastRings.add(
            BlastRing(
                x = x,
                y = y,
                radius = bubbleRadius * 0.4f,
                maxRadius = maxRadius,
                alpha = 0.95f,
                isFire = isFire
            )
        )
    }

    fun getBubbleColor(colorIndex: Int): Color =
        BubblePalette.entries.getOrElse(colorIndex.coerceIn(0, BubblePalette.entries.lastIndex)) { BubblePalette.CYAN }.color
}
