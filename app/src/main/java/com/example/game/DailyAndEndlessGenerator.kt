package com.example.game

import java.util.Calendar
import kotlin.random.Random

/**
 * Generates deterministic Daily Challenge levels (seeded by calendar date YYYYMMDD)
 * and fair procedural chunks for the Endless Runner mode.
 */
object DailyAndEndlessGenerator {

    fun todayDateInt(): Int {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return y * 10000 + m * 100 + d
    }

    fun todayDateLabel(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    /**
     * Generates a fun, always-completable 52x15 Daily Challenge level unique to today's date.
     */
    fun generateDailyLevel(dateSeed: Int = todayDateInt()): LevelDefinition {
        val rng = Random(dateSeed)
        val cols = 52
        val rows = 15
        val grid = Array(rows) { CharArray(cols) { ' ' } }

        // Outer ceiling & walls
        for (c in 0 until cols) grid[0][c] = '#'
        for (r in 0 until rows) {
            grid[r][0] = '#'
            grid[r][cols - 1] = '#'
        }

        // Start platform
        for (c in 0..5) {
            grid[10][c] = '#'
            grid[11][c] = '#'
        }
        grid[9][2] = 'P'

        var cursor = 6
        var height = 10
        var checkpointPlaced = false

        while (cursor < cols - 8) {
            if (!checkpointPlaced && cursor >= cols / 2 - 2) {
                for (c in cursor until (cursor + 5).coerceAtMost(cols - 5)) {
                    grid[height][c] = '#'
                }
                grid[height - 1][cursor + 2] = 'C'
                cursor += 6
                checkpointPlaced = true
                continue
            }

            val pattern = rng.nextInt(5)
            when (pattern) {
                0 -> { // Solid bridge + coins + spike or enemy
                    val len = 4 + rng.nextInt(3)
                    val gap = 1 + rng.nextInt(2)
                    cursor += gap
                    height = (height + rng.nextInt(3) - 1).coerceIn(7, 11)
                    for (c in cursor until (cursor + len).coerceAtMost(cols - 5)) {
                        grid[height][c] = '#'
                    }
                    if (cursor + 2 < cols - 5) {
                        if (rng.nextBoolean()) grid[height - 1][cursor + 2] = '^'
                        else grid[height - 1][cursor + 2] = 'E'
                    }
                    grid[height - 3][cursor + 1] = 'o'
                    grid[height - 3][cursor + len - 2] = 'o'
                    cursor += len
                }
                1 -> { // Spring boost up to high bonus platform
                    for (c in cursor until (cursor + 3).coerceAtMost(cols - 5)) {
                        grid[height][c] = '#'
                    }
                    if (cursor + 1 < cols - 5) grid[height - 1][cursor + 1] = 'B'
                    val high = (height - 3).coerceAtLeast(5)
                    for (c in (cursor + 3) until (cursor + 7).coerceAtMost(cols - 5)) {
                        grid[high][c] = '#'
                        if (c % 2 == 0) grid[high - 1][c] = 'o'
                    }
                    height = high
                    cursor += 7
                }
                2 -> { // Crumble sprint
                    cursor += 1
                    for (c in cursor until (cursor + 4).coerceAtMost(cols - 5)) {
                        grid[height][c] = 'D'
                        if (c % 2 == 1) grid[height - 2][c] = 'o'
                    }
                    cursor += 5
                }
                3 -> { // Moving deck + flying drone
                    cursor += 1
                    if (cursor + 2 < cols - 5) {
                        grid[height][cursor + 2] = 'M'
                        grid[height - 3][cursor + 2] = 'F'
                    }
                    cursor += 6
                }
                else -> { // Laser gate over solid span
                    for (c in cursor until (cursor + 5).coerceAtMost(cols - 5)) {
                        grid[height][c] = '#'
                    }
                    if (cursor + 2 < cols - 5) {
                        grid[(height - 4).coerceAtLeast(2)][cursor + 2] = 'L'
                        grid[height - 2][cursor + 1] = 'o'
                        grid[height - 2][cursor + 3] = 'o'
                    }
                    cursor += 6
                }
            }
        }

        // Safe exit platform
        val exitStart = (cols - 6).coerceAtLeast(cursor)
        for (c in exitStart until cols) {
            grid[9][c] = '#'
            grid[10][c] = '#'
        }
        grid[8][cols - 3] = 'X'

        return LevelDefinition(
            number = 99,
            nameEn = "Daily Run",
            nameFa = "چالش روزانه",
            parTimeSec = 32f,
            accentColorArgb = 0xFF39FFB0,
            world = 1,
            theme = WorldTheme.CYBER_CITY,
            isSecret = false,
            map = grid.map { String(it) }
        )
    }

    /**
     * Generates a default starter map for the player's Level Editor (34x15).
     */
    fun createStarterCustomMap(): List<String> {
        val cols = GameConfig.EDITOR_COLS
        val rows = GameConfig.EDITOR_ROWS
        val grid = Array(rows) { CharArray(cols) { ' ' } }
        for (c in 0 until cols) {
            grid[0][c] = '#'
        }
        for (r in 0 until rows) {
            grid[r][0] = '#'
            grid[r][cols - 1] = '#'
        }
        for (c in 1..6) grid[11][c] = '#'
        for (c in 10..15) grid[9][c] = '#'
        for (c in 19..24) grid[10][c] = '#'
        for (c in 27..32) grid[9][c] = '#'
        grid[10][3] = 'P'
        grid[8][12] = 'o'
        grid[8][13] = 'o'
        grid[9][21] = 'E'
        grid[8][30] = 'X'
        return grid.map { String(it) }
    }
}
