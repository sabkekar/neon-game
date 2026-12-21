package com.example.game

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Headless fixed-timestep platformer engine supporting:
 * - Story (16 levels across Cyber City, Plasma Core, and Secret Star Vault)
 * - Daily Challenge (date-seeded level + Top-5 local leaderboard)
 * - Endless Runner (procedural streaming platforms with rising speed & distance tracking)
 * - Custom Editor Level playtesting
 * - Wall Slide & Wall Jump, Double Jump, Air Dash, Springs, Crumble, Lasers, Patrol/Fly enemies, Bosses
 * - Achievements system with live toast banners
 */
class GameEngine(
    private val audio: GameAudio,
    private val haptics: GameHaptics,
    private val progressStore: ProgressStore
) {
    val player = Player()
    val particles = Array(GameConfig.MAX_PARTICLES) { Particle() }
    val trail = Array(GameConfig.MAX_TRAIL_POINTS) { TrailPoint() }
    val boss = BossEntity()
    val bossOrbs = Array(12) { BossOrb() }

    val coins = ArrayList<Coin>(64)
    val patrolEnemies = ArrayList<PatrolEnemy>(24)
    val flyingEnemies = ArrayList<FlyingEnemy>(24)
    val movingPlatforms = ArrayList<MovingPlatform>(16)
    val springs = ArrayList<SpringPad>(16)
    val crumbleBlocks = ArrayList<CrumbleBlock>(32)
    val lasers = ArrayList<LaserBeam>(16)
    val checkpoints = ArrayList<Checkpoint>(8)

    var phase: GameScreenPhase = GameScreenPhase.MENU
        private set
    var playMode: GamePlayMode = GamePlayMode.STORY
        private set
    var currentLevel: LevelDefinition = LevelData.levels.first()
        private set
    var activeSkin: RobotSkin = progressStore.getSelectedSkin()

    var mapCols: Int = 0
        private set
    var mapRows: Int = 0
        private set
    private var tileGrid: Array<CharArray> = emptyArray()

    // For Endless Runner streaming world
    private var endlessSolidBlocks = ArrayList<Pair<Int, Int>>(160) // unused, we use a dynamic Ring map
    private var endlessColsGenerated = 0
    private var endlessLastHeight = 11
    private var endlessScrollX = 0f
    private var endlessDistanceM = 0
    private var endlessBestNew = false

    // Fast dynamic tile storage for both static levels & endless mode
    private val dynamicTiles = HashMap<Long, Char>(512)

    var portalX: Float = 0f
        private set
    var portalY: Float = 0f
        private set

    var lives: Int = GameConfig.PLAYER_START_LIVES
        private set
    var coinsCollected: Int = 0
        private set
    var coinsTotal: Int = 0
        private set
    var score: Int = 0
        private set
    var elapsedSec: Float = 0f
        private set
    var earnedStars: Int = 0
        private set
    var worldTime: Float = 0f
        private set

    var checkpointBannerTimer: Float = 0f
        private set
    var bossDefeatedBannerTimer: Float = 0f
        private set
    var achievementToast: AchievementId? = null
        private set
    private var achievementToastTimer: Float = 0f

    // Retention & Boost runtime state
    var hasActiveShield: Boolean = false
        private set
    private var shieldInvulnTimer: Float = 0f
    var comboCount: Int = 0
        private set
    private var comboTimer: Float = 0f
    var lastBonusCoresEarned: Int = 0
        private set

    var cameraX: Float = 0f
        private set
    var cameraY: Float = 0f
        private set
    var shakeOffsetX: Float = 0f
        private set
    var shakeOffsetY: Float = 0f
        private set

    var inputLeft: Boolean = false
    var inputRight: Boolean = false
    var inputJumpHeld: Boolean = false
    var inputDashHeld: Boolean = false
    private var prevJumpHeld: Boolean = false
    private var prevDashHeld: Boolean = false

    private var accumulator: Float = 0f
    private var trailTimer: Float = 0f
    private var wallSparkTimer: Float = 0f
    private var shakeIntensity: Float = 0f
    private var shakeTimer: Float = 0f
    private var hudDirty: Boolean = true
    private var hudTimer: Float = 0f
    private val rng = Random(System.currentTimeMillis())

    init {
        loadStoryLevel(1, keepPhase = true)
    }

    // ── Mode Starters ──────────────────────────────────────────────────────
    fun startStoryLevel(levelNumber: Int) {
        playMode = GamePlayMode.STORY
        loadStoryLevel(levelNumber, keepPhase = false)
    }

    fun startDailyChallenge() {
        playMode = GamePlayMode.DAILY
        val daily = DailyAndEndlessGenerator.generateDailyLevel()
        loadDefinition(daily, forceDoubleAndDash = true, keepPhase = false)
    }

    fun startCustomLevel(lines: List<String>) {
        playMode = GamePlayMode.CUSTOM
        awardAchievement(AchievementId.CREATOR)
        val def = LevelDefinition(
            number = 98,
            nameEn = "Custom Map",
            nameFa = "مرحله سفارشی",
            parTimeSec = 30f,
            accentColorArgb = 0xFF00F0FF,
            world = 1,
            theme = WorldTheme.CYBER_CITY,
            map = lines
        )
        loadDefinition(def, forceDoubleAndDash = true, keepPhase = false)
    }

    fun startEndlessMode() {
        playMode = GamePlayMode.ENDLESS
        clearWorldObjects()
        dynamicTiles.clear()
        mapRows = 15
        mapCols = 10000
        endlessColsGenerated = 0
        endlessLastHeight = 11
        endlessScrollX = 0f
        endlessDistanceM = 0
        endlessBestNew = false

        currentLevel = LevelDefinition(
            number = 0,
            nameEn = "Endless",
            nameFa = "بی‌پایان",
            parTimeSec = 999f,
            accentColorArgb = 0xFF00F0FF,
            world = 1,
            theme = WorldTheme.CYBER_CITY,
            map = emptyList()
        )

        // Starter runway
        for (c in 0..14) {
            setDynamicTile(c, 11, '#')
            setDynamicTile(c, 12, '#')
            setDynamicTile(c, 13, '#')
            setDynamicTile(c, 14, '#')
        }
        endlessColsGenerated = 15
        streamEndlessChunksAhead(40)

        portalX = -9999f
        portalY = -9999f
        lives = 1
        coinsCollected = 0
        coinsTotal = 0
        score = 0
        elapsedSec = 0f
        earnedStars = 0
        comboCount = 0
        comboTimer = 0f
        shieldInvulnTimer = 0f
        hasActiveShield = progressStore.consumeShieldCharge()

        player.spawnX = 4f * GameConfig.TILE_SIZE
        player.spawnY = 10f * GameConfig.TILE_SIZE
        player.maxJumps = 2
        player.dashEnabled = true
        respawnPlayer()
        cameraX = 0f
        cameraY = 0f
        phase = GameScreenPhase.PLAYING
        hudDirty = true
    }

    private fun loadStoryLevel(levelNumber: Int, keepPhase: Boolean) {
        val def = LevelData.levels.find { it.number == levelNumber } ?: LevelData.levels.first()
        loadDefinition(def, forceDoubleAndDash = false, keepPhase = keepPhase)
    }

    private fun loadDefinition(def: LevelDefinition, forceDoubleAndDash: Boolean, keepPhase: Boolean) {
        currentLevel = def
        mapRows = def.map.size
        mapCols = def.map.maxOfOrNull { it.length } ?: 26
        tileGrid = Array(mapRows) { r ->
            val rowStr = def.map[r]
            CharArray(mapCols) { c -> if (c < rowStr.length) rowStr[c] else ' ' }
        }
        dynamicTiles.clear()
        clearWorldObjects()

        val T = GameConfig.TILE_SIZE
        var startX = T * 2f
        var startY = T * 8f

        for (r in 0 until mapRows) {
            for (c in 0 until mapCols) {
                val ch = tileGrid[r][c]
                val wx = c * T
                val wy = r * T
                when (ch) {
                    'P' -> {
                        startX = wx + (T - player.width) * 0.5f
                        startY = wy + T - player.height
                        tileGrid[r][c] = ' '
                    }
                    'X' -> {
                        portalX = wx + T * 0.5f
                        portalY = wy + T * 0.5f
                        tileGrid[r][c] = ' '
                    }
                    'o' -> {
                        coins.add(Coin().apply {
                            x = wx + T * 0.5f
                            y = wy + T * 0.5f
                            bobPhase = (c * 0.6f + r * 0.3f)
                        })
                        tileGrid[r][c] = ' '
                    }
                    'E' -> {
                        patrolEnemies.add(PatrolEnemy().apply {
                            x = wx + (T - width) * 0.5f
                            y = wy + T - height
                        })
                        tileGrid[r][c] = ' '
                    }
                    'F' -> {
                        flyingEnemies.add(FlyingEnemy().apply {
                            originX = wx + T * 0.5f
                            originY = wy + T * 0.5f
                            x = originX
                            y = originY
                            phase = c * 0.9f
                        })
                        tileGrid[r][c] = ' '
                    }
                    'B' -> {
                        springs.add(SpringPad().apply { x = wx + T * 0.5f; y = wy + T })
                        tileGrid[r][c] = ' '
                    }
                    'D' -> {
                        crumbleBlocks.add(CrumbleBlock().apply { col = c; row = r; x = wx; y = wy })
                        tileGrid[r][c] = ' '
                    }
                    'L' -> {
                        var endR = r
                        while (endR + 1 < mapRows && endR - r < 4 && tileGrid[endR + 1][c] != '#') endR++
                        lasers.add(LaserBeam().apply {
                            col = c
                            x = wx + T * 0.5f
                            topY = wy
                            bottomY = (endR + 1) * T
                            phaseOffset = (c * 0.45f) % GameConfig.LASER_CYCLE_SECONDS
                        })
                        tileGrid[r][c] = ' '
                    }
                    'K' -> {
                        val hpMax = if (def.number >= 15) GameConfig.BOSS_WORLD2_MAX_HP else GameConfig.BOSS_MAX_HP
                        boss.active = true
                        boss.alive = true
                        boss.originX = wx + T * 0.5f
                        boss.originY = wy + T * 0.5f
                        boss.x = boss.originX
                        boss.y = boss.originY
                        boss.hp = hpMax
                        boss.maxHp = hpMax
                        boss.dir = -1f
                        boss.phase = 0f
                        boss.fireTimer = 1.6f
                        boss.invulnTimer = 0f
                        boss.hitFlash = 0f
                        tileGrid[r][c] = ' '
                    }
                    'C' -> {
                        checkpoints.add(Checkpoint().apply { x = wx + T * 0.5f; y = wy + T })
                        tileGrid[r][c] = ' '
                    }
                    'M' -> {
                        val platW = GameConfig.MOVING_PLAT_WIDTH
                        val centerOrigin = wx + T * 0.5f
                        var leftBound = centerOrigin - GameConfig.MOVING_PLAT_RANGE
                        var rightBound = centerOrigin + GameConfig.MOVING_PLAT_RANGE
                        var scanC = c - 1
                        while (scanC >= 0 && tileGrid[r][scanC] != '#') scanC--
                        leftBound = max(leftBound, (scanC + 1) * T + platW * 0.5f + 2f)
                        scanC = c + 1
                        while (scanC < mapCols && tileGrid[r][scanC] != '#') scanC++
                        rightBound = min(rightBound, scanC * T - platW * 0.5f - 2f)
                        if (rightBound < leftBound) {
                            leftBound = centerOrigin; rightBound = centerOrigin
                        }
                        movingPlatforms.add(MovingPlatform().apply {
                            originX = centerOrigin; originY = wy + T * 0.5f
                            x = centerOrigin; y = originY; prevX = x; prevY = y
                            minX = leftBound; maxX = rightBound; vx = GameConfig.MOVING_PLAT_SPEED
                        })
                        tileGrid[r][c] = ' '
                    }
                }
            }
        }

        coinsTotal = coins.size
        coinsCollected = 0
        val extraLife = if (!keepPhase && progressStore.consumeExtraLifeCharge()) 1 else 0
        lives = GameConfig.PLAYER_START_LIVES + extraLife
        hasActiveShield = if (!keepPhase) progressStore.consumeShieldCharge() else false
        shieldInvulnTimer = 0f
        comboCount = 0
        comboTimer = 0f
        lastBonusCoresEarned = 0
        score = 0
        elapsedSec = 0f
        earnedStars = 0
        checkpointBannerTimer = 0f
        bossDefeatedBannerTimer = 0f

        player.spawnX = startX
        player.spawnY = startY
        player.maxJumps = if (forceDoubleAndDash || def.doubleJumpEnabled) 2 else 1
        player.dashEnabled = forceDoubleAndDash || def.dashEnabled
        respawnPlayer()
        snapCameraToPlayer()

        if (!keepPhase) phase = GameScreenPhase.PLAYING
        hudDirty = true
    }

    private fun clearWorldObjects() {
        coins.clear()
        patrolEnemies.clear()
        flyingEnemies.clear()
        movingPlatforms.clear()
        springs.clear()
        crumbleBlocks.clear()
        lasers.clear()
        checkpoints.clear()
        clearParticles()
        clearTrail()
        for (o in bossOrbs) o.active = false
        boss.active = false
        boss.alive = false
    }

    private fun respawnPlayer() {
        player.x = player.spawnX
        player.y = player.spawnY
        player.vx = 0f
        player.vy = 0f
        player.facing = 1
        player.onGround = false
        player.wallSlideDir = 0
        player.wallJumpLockTimer = 0f
        player.coyoteTimer = 0f
        player.jumpBufferTimer = 0f
        player.jumpsRemaining = player.maxJumps
        player.dashTimer = 0f
        player.dashCooldown = 0f
        player.canDash = player.dashEnabled
        player.squashX = 1f
        player.squashY = 1f
        player.dead = false
        player.deathTimer = 0f
        clearTrail()
        for (o in bossOrbs) o.active = false
        for (cb in crumbleBlocks) { cb.state = CrumbleState.SOLID; cb.timer = 0f }
    }

    // ── Screen Transitions ─────────────────────────────────────────────────
    fun openLevelSelect() { phase = GameScreenPhase.LEVEL_SELECT; hudDirty = true }
    fun openAchievements() { phase = GameScreenPhase.ACHIEVEMENTS; hudDirty = true }
    fun openDailyHub() { phase = GameScreenPhase.DAILY_HUB; hudDirty = true }
    fun openLevelEditor() { phase = GameScreenPhase.LEVEL_EDITOR; hudDirty = true }
    fun openMissions() { phase = GameScreenPhase.MISSIONS; hudDirty = true }
    fun openShop() { phase = GameScreenPhase.SHOP; hudDirty = true }
    fun markHudDirty() { hudDirty = true }
    fun openMenu() {
        playMode = GamePlayMode.STORY
        loadStoryLevel(1, keepPhase = true)
        phase = GameScreenPhase.MENU
        hudDirty = true
    }
    fun pauseGame() { if (phase == GameScreenPhase.PLAYING) { phase = GameScreenPhase.PAUSED; hudDirty = true } }
    fun resumeGame() { if (phase == GameScreenPhase.PAUSED) { phase = GameScreenPhase.PLAYING; hudDirty = true } }

    fun restartCurrentRun() {
        when (playMode) {
            GamePlayMode.STORY -> startStoryLevel(currentLevel.number)
            GamePlayMode.DAILY -> startDailyChallenge()
            GamePlayMode.ENDLESS -> startEndlessMode()
            GamePlayMode.CUSTOM -> startCustomLevel(progressStore.loadCustomMap())
        }
    }

    // ── Tile Access (Unified Static & Endless) ─────────────────────────────
    private fun tileKey(col: Int, row: Int): Long = (col.toLong() shl 16) or (row.toLong() and 0xFFFFL)
    private fun setDynamicTile(col: Int, row: Int, ch: Char) {
        dynamicTiles[tileKey(col, row)] = ch
    }

    fun isSolidTile(col: Int, row: Int): Boolean {
        if (playMode == GamePlayMode.ENDLESS) {
            if (row < 0) return false
            if (row >= mapRows) return false
            if (col < 0) return true
            return dynamicTiles[tileKey(col, row)] == '#'
        }
        if (col < 0 || col >= mapCols) return true
        if (row < 0) return true
        if (row >= mapRows) return false
        return tileGrid[row][col] == '#'
    }

    fun tileAt(col: Int, row: Int): Char {
        if (playMode == GamePlayMode.ENDLESS) {
            return dynamicTiles[tileKey(col, row)] ?: ' '
        }
        if (col < 0 || col >= mapCols || row < 0 || row >= mapRows) return ' '
        return tileGrid[row][col]
    }

    // ── Game Loop ──────────────────────────────────────────────────────────
    fun step(rawDt: Float): Boolean {
        val clampedDt = rawDt.coerceIn(0f, GameConfig.MAX_FRAME_DT)
        worldTime += clampedDt

        if (achievementToastTimer > 0f) {
            achievementToastTimer = max(0f, achievementToastTimer - clampedDt)
            if (achievementToastTimer == 0f) {
                achievementToast = null
                hudDirty = true
            }
        }

        if (phase == GameScreenPhase.MENU || phase == GameScreenPhase.LEVEL_SELECT ||
            phase == GameScreenPhase.ACHIEVEMENTS || phase == GameScreenPhase.DAILY_HUB ||
            phase == GameScreenPhase.LEVEL_EDITOR || phase == GameScreenPhase.MISSIONS ||
            phase == GameScreenPhase.SHOP
        ) {
            val maxCamX = max(0f, mapCols * GameConfig.TILE_SIZE - GameConfig.LOGICAL_WIDTH)
            cameraX = (sin(worldTime * 0.16f) * 0.5f + 0.5f) * maxCamX
            cameraY = max(0f, mapRows * GameConfig.TILE_SIZE - GameConfig.LOGICAL_HEIGHT)
            updateParticles(clampedDt)
            if (hudDirty) { hudDirty = false; return true }
            return false
        }

        if (phase != GameScreenPhase.PLAYING) {
            updateScreenShake(clampedDt)
            if (hudDirty) { hudDirty = false; return true }
            return false
        }

        accumulator += clampedDt
        while (accumulator >= GameConfig.FIXED_DT) {
            fixedUpdate(GameConfig.FIXED_DT)
            accumulator -= GameConfig.FIXED_DT
        }

        hudTimer += clampedDt
        if (hudDirty || hudTimer >= 0.08f) {
            hudDirty = false
            hudTimer = 0f
            return true
        }
        return false
    }

    private fun fixedUpdate(dt: Float) {
        if (checkpointBannerTimer > 0f) {
            checkpointBannerTimer = max(0f, checkpointBannerTimer - dt)
            if (checkpointBannerTimer == 0f) hudDirty = true
        }
        if (bossDefeatedBannerTimer > 0f) {
            bossDefeatedBannerTimer = max(0f, bossDefeatedBannerTimer - dt)
            if (bossDefeatedBannerTimer == 0f) hudDirty = true
        }
        if (shieldInvulnTimer > 0f) shieldInvulnTimer = max(0f, shieldInvulnTimer - dt)
        if (comboTimer > 0f) {
            comboTimer = max(0f, comboTimer - dt)
            if (comboTimer == 0f && comboCount > 0) {
                comboCount = 0
                hudDirty = true
            }
        }

        updateMovingPlatforms(dt)
        updateSprings(dt)
        updateCrumbleBlocks(dt)
        updateLasers()
        updateEnemies(dt)
        updateBoss(dt)
        updateCoins(dt)
        updateParticles(dt)
        updateTrail(dt)
        updateScreenShake(dt)

        if (player.dead) {
            player.deathTimer -= dt
            if (player.deathTimer <= 0f) {
                if (playMode == GamePlayMode.ENDLESS) {
                    endlessBestNew = progressStore.recordEndlessMeters(endlessDistanceM)
                    phase = GameScreenPhase.ENDLESS_OVER
                } else if (lives > 0) {
                    respawnPlayer()
                    snapCameraToPlayer()
                } else {
                    restartCurrentRun()
                }
                hudDirty = true
            }
            prevJumpHeld = inputJumpHeld
            prevDashHeld = inputDashHeld
            return
        }

        elapsedSec += dt
        updatePlayer(dt)

        if (playMode == GamePlayMode.ENDLESS) {
            updateEndlessRunner(dt)
        } else {
            updateCheckpointsAndPortal()
            updateCamera(dt)
        }

        prevJumpHeld = inputJumpHeld
        prevDashHeld = inputDashHeld
    }

    // ── Endless Runner Streaming ───────────────────────────────────────────
    private fun updateEndlessRunner(dt: Float) {
        val scrollSpd = min(
            GameConfig.ENDLESS_MAX_SCROLL_SPEED,
            GameConfig.ENDLESS_START_SCROLL_SPEED + elapsedSec * GameConfig.ENDLESS_SPEED_RAMP
        )
        endlessScrollX += scrollSpd * dt
        // Let player stay ahead or catch up smoothly
        val targetCam = max(endlessScrollX, player.x - GameConfig.LOGICAL_WIDTH * 0.42f)
        cameraX += (targetCam - cameraX) * min(1f, dt * 10f)
        cameraY = 0f

        val meters = (player.x / (GameConfig.TILE_SIZE * 2f)).toInt().coerceAtLeast(0)
        if (meters > endlessDistanceM) {
            endlessDistanceM = meters
            if (endlessDistanceM >= 250) awardAchievement(AchievementId.ENDLESS_500)
        }

        // Stream chunks ahead
        val aheadCol = floor((cameraX + GameConfig.LOGICAL_WIDTH) / GameConfig.TILE_SIZE).toInt() + 26
        if (endlessColsGenerated < aheadCol) {
            streamEndlessChunksAhead(aheadCol - endlessColsGenerated)
        }

        // Cull passed objects behind camera
        val cullX = cameraX - 180f
        coins.removeAll { it.x < cullX }
        patrolEnemies.removeAll { it.x < cullX }
        flyingEnemies.removeAll { it.originX < cullX }
        springs.removeAll { it.x < cullX }
        crumbleBlocks.removeAll { it.x < cullX }
        lasers.removeAll { it.x < cullX }
        val cullCol = floor(cullX / GameConfig.TILE_SIZE).toInt()
        dynamicTiles.keys.removeAll { (it shr 16).toInt() < cullCol }

        // Falling behind screen edge triggers run over
        if (player.x + player.width < cameraX - 12f) {
            killPlayer()
        }
    }

    private fun streamEndlessChunksAhead(neededCols: Int) {
        val T = GameConfig.TILE_SIZE
        val targetEnd = endlessColsGenerated + neededCols
        while (endlessColsGenerated < targetEnd) {
            val startC = endlessColsGenerated
            val pattern = rng.nextInt(5)
            when (pattern) {
                0 -> { // Solid runway with coins & spike or enemy
                    val gap = 1 + rng.nextInt(2)
                    val len = 4 + rng.nextInt(4)
                    val h = (endlessLastHeight + rng.nextInt(3) - 1).coerceIn(7, 12)
                    for (c in (startC + gap) until (startC + gap + len)) {
                        for (r in h until mapRows) setDynamicTile(c, r, '#')
                    }
                    if (rng.nextFloat() < 0.55f) {
                        setDynamicTile(startC + gap + len / 2, h - 1, '^')
                    } else {
                        patrolEnemies.add(PatrolEnemy().apply {
                            x = (startC + gap + len / 2) * T
                            y = (h - 1) * T + T - height
                        })
                    }
                    coins.add(Coin().apply { x = (startC + gap + 1) * T + 12f; y = (h - 2) * T })
                    coins.add(Coin().apply { x = (startC + gap + len - 2) * T + 12f; y = (h - 2) * T })
                    endlessLastHeight = h
                    endlessColsGenerated = startC + gap + len
                }
                1 -> { // Spring jump arc
                    for (c in startC until startC + 3) {
                        for (r in endlessLastHeight until mapRows) setDynamicTile(c, r, '#')
                    }
                    springs.add(SpringPad().apply { x = (startC + 1) * T + 12f; y = endlessLastHeight * T })
                    val high = (endlessLastHeight - 3).coerceAtLeast(5)
                    for (c in (startC + 4) until (startC + 8)) {
                        setDynamicTile(c, high, '#')
                        coins.add(Coin().apply { x = c * T + 12f; y = (high - 1) * T })
                    }
                    endlessLastHeight = high
                    endlessColsGenerated = startC + 8
                }
                2 -> { // Crumble bridge dash!
                    val h = endlessLastHeight.coerceIn(7, 11)
                    for (c in (startC + 1) until (startC + 5)) {
                        crumbleBlocks.add(CrumbleBlock().apply { col = c; row = h; x = c * T; y = h * T })
                        if (c % 2 == 0) coins.add(Coin().apply { x = c * T + 12f; y = (h - 2) * T })
                    }
                    endlessColsGenerated = startC + 6
                }
                3 -> { // Hover drone gap
                    val h = endlessLastHeight.coerceIn(7, 11)
                    for (c in (startC + 2) until (startC + 6)) {
                        setDynamicTile(c, h, '#')
                    }
                    flyingEnemies.add(FlyingEnemy().apply {
                        originX = (startC + 3) * T
                        originY = (h - 2) * T
                        x = originX; y = originY
                    })
                    endlessColsGenerated = startC + 6
                }
                else -> { // Laser gate
                    val h = endlessLastHeight.coerceIn(8, 12)
                    for (c in (startC + 1) until (startC + 6)) {
                        for (r in h until mapRows) setDynamicTile(c, r, '#')
                    }
                    lasers.add(LaserBeam().apply {
                        col = startC + 3
                        x = (startC + 3) * T + 12f
                        topY = max(1, h - 4) * T
                        bottomY = h * T
                        phaseOffset = rng.nextFloat() * GameConfig.LASER_CYCLE_SECONDS
                    })
                    coins.add(Coin().apply { x = (startC + 4) * T + 12f; y = (h - 1) * T })
                    endlessColsGenerated = startC + 6
                }
            }
        }
    }

    // ── Player Physics: Wall Slide, Wall Jump, Double Jump, Air Dash ───────
    private fun updatePlayer(dt: Float) {
        val jumpJustPressed = inputJumpHeld && !prevJumpHeld
        val jumpJustReleased = !inputJumpHeld && prevJumpHeld
        val dashJustPressed = inputDashHeld && !prevDashHeld

        player.squashX += (1f - player.squashX) * min(1f, dt * 14f)
        player.squashY += (1f - player.squashY) * min(1f, dt * 14f)
        if (player.dashCooldown > 0f) player.dashCooldown = max(0f, player.dashCooldown - dt)
        if (player.wallJumpLockTimer > 0f) player.wallJumpLockTimer = max(0f, player.wallJumpLockTimer - dt)

        val moveDir = (if (inputRight) 1 else 0) - (if (inputLeft) 1 else 0)
        if (moveDir != 0 && player.wallJumpLockTimer <= 0f) player.facing = moveDir

        // Air Dash
        if (player.dashEnabled && dashJustPressed && player.canDash && player.dashCooldown <= 0f && player.dashTimer <= 0f) {
            player.dashTimer = GameConfig.DASH_DURATION
            player.dashCooldown = GameConfig.DASH_COOLDOWN
            player.canDash = false
            player.dashDir = if (moveDir != 0) moveDir else player.facing
            player.vx = player.dashDir * GameConfig.DASH_SPEED
            player.vy = 0f
            player.squashX = 1.42f; player.squashY = 0.68f
            audio.playDash()
            haptics.buzz(GameConfig.VIBRATE_DASH_MS)
            spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, activeSkin.accentColorArgb.toInt(), 12, 130f)
            hudDirty = true
        }

        if (player.dashTimer > 0f) {
            player.dashTimer = max(0f, player.dashTimer - dt)
            player.vx = player.dashDir * GameConfig.DASH_SPEED
            player.vy = 0f
            spawnTrailPoint(activeSkin.accentColorArgb.toInt())
            player.x += player.vx * dt
            resolveHorizontalCollisions()
            if (player.y + player.height > mapRows * GameConfig.TILE_SIZE + 4f) {
                killPlayer(ignoreShield = true)
            } else if (touchesSpikes() || touchesActiveLaser()) {
                killPlayer()
            }
            return
        }

        // Horizontal movement (paused briefly right after wall kick)
        if (player.wallJumpLockTimer <= 0f) {
            if (moveDir != 0) {
                val accel = if (player.onGround) GameConfig.GROUND_ACCEL else GameConfig.AIR_ACCEL
                player.vx += moveDir * accel * dt
                if (abs(player.vx) > GameConfig.MOVE_MAX_SPEED) player.vx = moveDir * GameConfig.MOVE_MAX_SPEED
                if (player.onGround) player.runAnim += dt * 13f
            } else {
                val decel = if (player.onGround) GameConfig.GROUND_DECEL else GameConfig.AIR_DECEL
                if (abs(player.vx) <= decel * dt) player.vx = 0f
                else player.vx -= (if (player.vx > 0f) 1f else -1f) * decel * dt
            }
        }

        // Detect Wall Slide (touching solid wall while airborne & pressing toward it or sliding down)
        player.wallSlideDir = 0
        if (!player.onGround) {
            val midRow = floor((player.y + player.height * 0.5f) / GameConfig.TILE_SIZE).toInt()
            val leftTouch = isSolidTile(floor((player.x - 1.5f) / GameConfig.TILE_SIZE).toInt(), midRow)
            val rightTouch = isSolidTile(floor((player.x + player.width + 1.5f) / GameConfig.TILE_SIZE).toInt(), midRow)
            if (leftTouch && (moveDir <= 0)) {
                player.wallSlideDir = -1
            } else if (rightTouch && (moveDir >= 0)) {
                player.wallSlideDir = 1
            }
            if (player.wallSlideDir != 0 && player.vy > GameConfig.WALL_SLIDE_MAX_FALL) {
                player.vy = GameConfig.WALL_SLIDE_MAX_FALL
                wallSparkTimer -= dt
                if (wallSparkTimer <= 0f) {
                    wallSparkTimer = 0.08f
                    val sx = if (player.wallSlideDir < 0) player.x else player.x + player.width
                    spawnBurst(sx, player.y + player.height * 0.5f, activeSkin.bodyColorArgb.toInt(), 2, 40f)
                }
            }
        }

        // Coyote & jump buffer
        if (player.onGround) {
            player.coyoteTimer = GameConfig.COYOTE_TIME
            player.jumpsRemaining = player.maxJumps
            if (player.dashEnabled && !player.canDash && player.dashCooldown <= 0f) {
                player.canDash = true; hudDirty = true
            }
        } else {
            player.coyoteTimer = max(0f, player.coyoteTimer - dt)
        }

        if (jumpJustPressed) player.jumpBufferTimer = GameConfig.JUMP_BUFFER_TIME
        else player.jumpBufferTimer = max(0f, player.jumpBufferTimer - dt)

        // Execute Jump / Wall Jump / Double Jump
        if (player.jumpBufferTimer > 0f) {
            when {
                player.coyoteTimer > 0f -> {
                    player.vy = GameConfig.JUMP_FORCE
                    player.onGround = false
                    player.coyoteTimer = 0f
                    player.jumpBufferTimer = 0f
                    player.jumpsRemaining = player.maxJumps - 1
                    player.squashX = 0.72f; player.squashY = 1.34f
                    audio.playJump()
                    spawnBurst(player.x + player.width * 0.5f, player.y + player.height, activeSkin.bodyColorArgb.toInt(), 7, 90f)
                }
                player.wallSlideDir != 0 -> {
                    val kickDir = -player.wallSlideDir
                    player.vx = kickDir * GameConfig.WALL_JUMP_VX
                    player.vy = GameConfig.WALL_JUMP_VY
                    player.facing = kickDir
                    player.wallJumpLockTimer = GameConfig.WALL_JUMP_LOCK_TIME
                    player.jumpBufferTimer = 0f
                    player.squashX = 0.72f; player.squashY = 1.34f
                    audio.playDoubleJump()
                    haptics.buzz(GameConfig.VIBRATE_WALL_MS)
                    val sx = if (player.wallSlideDir < 0) player.x else player.x + player.width
                    spawnBurst(sx, player.y + player.height * 0.5f, 0xFFFF2EC4.toInt(), 9, 120f)
                    progressStore.recordMissionProgress(MissionId.WALL_JUMPS, 1)
                    if (progressStore.incrementWallJumps() >= 10) {
                        awardAchievement(AchievementId.WALL_NINJA)
                    }
                }
                player.jumpsRemaining > 0 -> {
                    player.vy = GameConfig.DOUBLE_JUMP_FORCE
                    player.jumpBufferTimer = 0f
                    player.jumpsRemaining -= 1
                    player.squashX = 0.68f; player.squashY = 1.38f
                    audio.playDoubleJump()
                    spawnBurst(player.x + player.width * 0.5f, player.y + player.height, 0xFFFF2EC4.toInt(), 11, 125f)
                }
            }
        }

        if (jumpJustReleased && player.vy < 0f) {
            player.vy *= GameConfig.JUMP_CUT_MULTIPLIER
        }

        player.vy = min(GameConfig.MAX_FALL_SPEED, player.vy + GameConfig.GRAVITY * dt)

        player.x += player.vx * dt
        resolveHorizontalCollisions()

        val wasOnGround = player.onGround
        val prevBottom = player.y + player.height
        player.y += player.vy * dt
        player.onGround = false
        resolveVerticalCollisions(prevBottom)

        if (!wasOnGround && player.onGround) {
            player.squashX = 1.30f; player.squashY = 0.72f
            spawnBurst(player.x + player.width * 0.5f, player.y + player.height, activeSkin.bodyColorArgb.toInt(), 6, 70f)
        }

        if (abs(player.vx) > 125f || player.vy < -220f) {
            trailTimer -= dt
            if (trailTimer <= 0f) {
                trailTimer = 0.045f
                spawnTrailPoint(activeSkin.bodyColorArgb.toInt())
            }
        }

        if (player.y + player.height > mapRows * GameConfig.TILE_SIZE + 4f) {
            killPlayer(ignoreShield = true)
        } else if (touchesSpikes() || touchesActiveLaser()) {
            killPlayer()
        }
    }

    private fun resolveHorizontalCollisions() {
        val T = GameConfig.TILE_SIZE
        val topRow = floor((player.y + 1f) / T).toInt()
        val bottomRow = floor((player.y + player.height - 1f) / T).toInt()
        if (player.vx > 0f) {
            val rightCol = floor((player.x + player.width) / T).toInt()
            for (r in topRow..bottomRow) {
                if (isSolidTile(rightCol, r)) { player.x = rightCol * T - player.width; player.vx = 0f; break }
            }
        } else if (player.vx < 0f) {
            val leftCol = floor(player.x / T).toInt()
            for (r in topRow..bottomRow) {
                if (isSolidTile(leftCol, r)) { player.x = (leftCol + 1) * T; player.vx = 0f; break }
            }
        }
    }

    private fun resolveVerticalCollisions(prevBottom: Float) {
        val T = GameConfig.TILE_SIZE
        val leftCol = floor((player.x + 2f) / T).toInt()
        val rightCol = floor((player.x + player.width - 2f) / T).toInt()

        if (player.vy >= 0f) {
            val bottomRow = floor((player.y + player.height) / T).toInt()
            for (c in leftCol..rightCol) {
                if (isSolidTile(c, bottomRow)) {
                    player.y = bottomRow * T - player.height
                    player.vy = 0f; player.onGround = true; break
                }
            }
            if (!player.onGround) {
                for (cb in crumbleBlocks) {
                    if (cb.state == CrumbleState.GONE) continue
                    if ((player.x + player.width - 2f) > cb.x && (player.x + 2f) < cb.x + T &&
                        prevBottom <= cb.y + 6f && (player.y + player.height) >= cb.y
                    ) {
                        player.y = cb.y - player.height; player.vy = 0f; player.onGround = true
                        if (cb.state == CrumbleState.SOLID) { cb.state = CrumbleState.SHAKING; cb.timer = GameConfig.CRUMBLE_SHAKE_TIME }
                        break
                    }
                }
            }
            if (!player.onGround) {
                for (mp in movingPlatforms) {
                    val pLeft = mp.x - mp.width * 0.5f; val pRight = mp.x + mp.width * 0.5f
                    val pTop = mp.y - mp.height * 0.5f
                    if ((player.x + player.width - 2f) > pLeft && (player.x + 2f) < pRight &&
                        prevBottom <= pTop + 6f && (player.y + player.height) >= pTop
                    ) {
                        player.y = pTop - player.height; player.vy = 0f; player.onGround = true
                        player.x += (mp.x - mp.prevX); break
                    }
                }
            }
        } else {
            val topRow = floor(player.y / T).toInt()
            for (c in leftCol..rightCol) {
                if (isSolidTile(c, topRow)) { player.y = (topRow + 1) * T; player.vy = 0f; break }
            }
        }
    }

    private fun updateSprings(dt: Float) {
        for (s in springs) {
            if (s.compressTimer > 0f) s.compressTimer = max(0f, s.compressTimer - dt)
            if (!player.dead && player.vy >= 0f) {
                val pBottom = player.y + player.height
                val pCx = player.x + player.width * 0.5f
                if (abs(pCx - s.x) < 16f && pBottom >= s.y - 12f && pBottom <= s.y + 4f) {
                    player.vy = GameConfig.SPRING_BOUNCE_FORCE
                    player.onGround = false
                    player.jumpsRemaining = player.maxJumps - 1
                    player.canDash = player.dashEnabled
                    player.squashX = 0.65f; player.squashY = 1.44f
                    s.compressTimer = 0.25f
                    audio.playSpring()
                    haptics.buzz(GameConfig.VIBRATE_SPRING_MS)
                    spawnBurst(s.x, s.y - 8f, 0xFF39FFB0.toInt(), 14, 150f)
                }
            }
        }
    }

    private fun updateCrumbleBlocks(dt: Float) {
        for (cb in crumbleBlocks) {
            when (cb.state) {
                CrumbleState.SOLID -> Unit
                CrumbleState.SHAKING -> {
                    cb.timer -= dt
                    if (cb.timer <= 0f) {
                        cb.state = CrumbleState.GONE
                        cb.timer = GameConfig.CRUMBLE_RESPAWN_TIME
                        audio.playCrumble()
                        spawnBurst(cb.x + 12f, cb.y + 12f, 0xFFFFC845.toInt(), 10, 95f)
                    }
                }
                CrumbleState.GONE -> {
                    cb.timer -= dt
                    if (cb.timer <= 0f) cb.state = CrumbleState.SOLID
                }
            }
        }
    }

    private fun updateLasers() {
        for (l in lasers) {
            val t = (worldTime + l.phaseOffset) % GameConfig.LASER_CYCLE_SECONDS
            l.state = when {
                t < GameConfig.LASER_WARN_START -> LaserState.OFF
                t < GameConfig.LASER_ON_START -> LaserState.WARN
                else -> LaserState.ON
            }
        }
    }

    private fun touchesActiveLaser(): Boolean {
        val left = player.x + 3f; val right = player.x + player.width - 3f
        val top = player.y + 2f; val bottom = player.y + player.height - 2f
        for (l in lasers) {
            if (l.state == LaserState.ON && right > l.x - 3f && left < l.x + 3f && bottom > l.topY + 2f && top < l.bottomY - 2f) {
                return true
            }
        }
        return false
    }

    private fun touchesSpikes(): Boolean {
        val T = GameConfig.TILE_SIZE
        val left = player.x + 4f; val right = player.x + player.width - 4f
        val top = player.y + 5f; val bottom = player.y + player.height - 1f
        for (r in floor(top / T).toInt()..floor(bottom / T).toInt()) {
            for (c in floor(left / T).toInt()..floor(right / T).toInt()) {
                if (tileAt(c, r) == '^') {
                    val sx = c * T + 5f; val sy = r * T + 9f
                    if (right > sx && left < sx + T - 10f && bottom > sy && top < r * T + T) return true
                }
            }
        }
        return false
    }

    private fun bumpCombo() {
        comboCount = min(GameConfig.MAX_COMBO, comboCount + 1)
        comboTimer = GameConfig.COMBO_WINDOW_SEC
    }

    private fun killPlayer(ignoreShield: Boolean = false) {
        if (player.dead) return
        if (!ignoreShield) {
            if (shieldInvulnTimer > 0f) return
            if (hasActiveShield) {
                hasActiveShield = false
                shieldInvulnTimer = 0.9f
                player.vy = GameConfig.STOMP_BOUNCE_FORCE * 0.7f
                triggerShake(5f, 0.2f)
                audio.playSpring()
                haptics.buzz(GameConfig.VIBRATE_STOMP_MS)
                spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, 0xFF39FFB0.toInt(), 20, 175f)
                hudDirty = true
                return
            }
        }
        player.dead = true
        player.deathTimer = GameConfig.DEATH_RESPAWN_DELAY
        comboCount = 0
        comboTimer = 0f
        lives = max(0, lives - 1)
        triggerShake(GameConfig.DEATH_SHAKE_INTENSITY, GameConfig.DEATH_SHAKE_DURATION)
        audio.playDeath()
        haptics.buzz(GameConfig.VIBRATE_DEATH_MS)
        spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, 0xFFFF204E.toInt(), 24, 190f)
        spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, activeSkin.bodyColorArgb.toInt(), 14, 150f)
        hudDirty = true
    }

    private fun updateMovingPlatforms(dt: Float) {
        for (mp in movingPlatforms) {
            mp.prevX = mp.x; mp.prevY = mp.y
            mp.x += mp.vx * dt
            if (mp.x <= mp.minX) { mp.x = mp.minX; mp.vx = abs(mp.vx) }
            else if (mp.x >= mp.maxX) { mp.x = mp.maxX; mp.vx = -abs(mp.vx) }
        }
    }

    private fun updateEnemies(dt: Float) {
        val T = GameConfig.TILE_SIZE
        val pLeft = player.x + 1f; val pRight = player.x + player.width - 1f
        val pTop = player.y + 1f; val pBottom = player.y + player.height
        val isDashing = player.dashTimer > 0f

        for (e in patrolEnemies) {
            if (!e.alive) continue
            e.x += e.vx * dt
            val probeX = if (e.vx > 0f) e.x + e.width + 2f else e.x - 2f
            val wallCol = floor(probeX / T).toInt()
            if (isSolidTile(wallCol, floor((e.y + e.height * 0.5f) / T).toInt()) ||
                !isSolidTile(wallCol, floor((e.y + e.height + 4f) / T).toInt())
            ) e.vx = -e.vx

            if (!player.dead && pRight > e.x && pLeft < e.x + e.width && pBottom > e.y && pTop < e.y + e.height) {
                val isStomp = player.vy > 10f && (pBottom - player.vy * dt) <= e.y + e.height * 0.65f
                if (isStomp || isDashing) {
                    e.alive = false
                    if (!isDashing) { player.vy = GameConfig.STOMP_BOUNCE_FORCE; player.jumpsRemaining = player.maxJumps - 1 }
                    player.canDash = player.dashEnabled
                    bumpCombo()
                    score += GameConfig.ENEMY_STOMP_SCORE * max(1, comboCount)
                    audio.playStomp(); haptics.buzz(GameConfig.VIBRATE_STOMP_MS)
                    spawnBurst(e.x + e.width * 0.5f, e.y + e.height * 0.5f, 0xFFFF4B6E.toInt(), 16, 150f)
                    hudDirty = true
                } else killPlayer()
            }
        }

        for (f in flyingEnemies) {
            if (!f.alive) continue
            f.phase += dt * GameConfig.FLY_BOB_FREQUENCY
            f.x += f.dir * f.speed * dt
            if (abs(f.x - f.originX) > f.patrolSpan) { f.x = f.originX + f.dir * f.patrolSpan; f.dir = -f.dir }
            f.y = f.originY + sin(f.phase) * GameConfig.FLY_BOB_AMPLITUDE

            if (!player.dead) {
                val r = f.radius
                if (pRight > f.x - r && pLeft < f.x + r && pBottom > f.y - r && pTop < f.y + r) {
                    val isStomp = player.vy > 10f && (pBottom - player.vy * dt) <= f.y + r * 0.45f
                    if (isStomp || isDashing) {
                        f.alive = false
                        if (!isDashing) { player.vy = GameConfig.STOMP_BOUNCE_FORCE; player.jumpsRemaining = player.maxJumps }
                        player.canDash = player.dashEnabled
                        bumpCombo()
                        score += (GameConfig.ENEMY_STOMP_SCORE + 50) * max(1, comboCount)
                        audio.playStomp(); haptics.buzz(GameConfig.VIBRATE_STOMP_MS)
                        spawnBurst(f.x, f.y, 0xFFAEFF3E.toInt(), 18, 165f)
                        hudDirty = true
                    } else killPlayer()
                }
            }
        }
    }

    private fun updateBoss(dt: Float) {
        if (!boss.active) return
        for (o in bossOrbs) {
            if (!o.active) continue
            o.x += o.vx * dt; o.y += o.vy * dt
            if (isSolidTile(floor(o.x / GameConfig.TILE_SIZE).toInt(), floor(o.y / GameConfig.TILE_SIZE).toInt()) ||
                o.y > mapRows * GameConfig.TILE_SIZE
            ) { o.active = false; continue }
            if (!player.dead && player.dashTimer <= 0f) {
                val dx = (player.x + player.width * 0.5f) - o.x
                val dy = (player.y + player.height * 0.5f) - o.y
                if (dx * dx + dy * dy <= 13f * 13f) { o.active = false; killPlayer() }
            }
        }
        if (!boss.alive) return
        if (boss.invulnTimer > 0f) boss.invulnTimer = max(0f, boss.invulnTimer - dt)
        if (boss.hitFlash > 0f) boss.hitFlash = max(0f, boss.hitFlash - dt)

        boss.phase += dt * 1.9f
        boss.x += boss.dir * GameConfig.BOSS_SPEED * dt
        if (abs(boss.x - boss.originX) > 105f) boss.dir = -boss.dir
        boss.y = boss.originY + sin(boss.phase) * 28f

        if (hypot(player.x - boss.x, player.y - boss.y) < 360f && !player.dead) {
            boss.fireTimer -= dt
            if (boss.fireTimer <= 0f) {
                boss.fireTimer = GameConfig.BOSS_FIRE_INTERVAL
                bossOrbs.firstOrNull { !it.active }?.let { orb ->
                    val dx = (player.x + player.width * 0.5f) - boss.x
                    val dy = (player.y + player.height * 0.5f) - boss.y
                    val d = max(1f, hypot(dx, dy))
                    orb.active = true; orb.x = boss.x; orb.y = boss.y
                    orb.vx = (dx / d) * GameConfig.BOSS_ORB_SPEED
                    orb.vy = (dy / d) * GameConfig.BOSS_ORB_SPEED
                }
            }
        }

        if (!player.dead) {
            val r = GameConfig.BOSS_RADIUS
            if (player.x + player.width > boss.x - r && player.x < boss.x + r &&
                player.y + player.height > boss.y - r && player.y < boss.y + r
            ) {
                val isStomp = player.vy > 10f && (player.y + player.height - player.vy * dt) <= boss.y + 4f
                val isDashing = player.dashTimer > 0f
                if ((isStomp || isDashing) && boss.invulnTimer <= 0f) {
                    boss.hp -= 1
                    boss.invulnTimer = GameConfig.BOSS_INVULN_TIME
                    boss.hitFlash = 0.25f
                    player.vy = GameConfig.STOMP_BOUNCE_FORCE * 1.05f
                    player.jumpsRemaining = player.maxJumps
                    player.canDash = player.dashEnabled
                    player.dashTimer = 0f
                    triggerShake(9f, 0.3f)
                    haptics.buzz(GameConfig.VIBRATE_STOMP_MS)
                    if (boss.hp <= 0) {
                        boss.alive = false
                        score += GameConfig.BOSS_DEFEAT_SCORE
                        bossDefeatedBannerTimer = 2.4f
                        for (o in bossOrbs) o.active = false
                        audio.playBossDefeat()
                        spawnBurst(boss.x, boss.y, 0xFFFF2EC4.toInt(), 32, 220f)
                        spawnBurst(boss.x, boss.y, 0xFFFFC845.toInt(), 24, 190f)
                        awardAchievement(AchievementId.BOSS_SLAYER)
                        if (currentLevel.number >= 15) awardAchievement(AchievementId.WORLD2_CLEAR)
                    } else {
                        audio.playBossHit()
                        spawnBurst(boss.x, boss.y, 0xFFFF204E.toInt(), 18, 170f)
                    }
                    hudDirty = true
                } else if (boss.invulnTimer <= 0f) killPlayer()
            }
        }
    }

    private fun updateCoins(dt: Float) {
        val pcx = player.x + player.width * 0.5f
        val pcy = player.y + player.height * 0.5f
        for (c in coins) {
            if (c.collected) continue
            c.bobPhase += dt * 4.2f
            if (!player.dead) {
                val dx = pcx - c.x; val dy = pcy - c.y
                if (dx * dx + dy * dy <= 16f * 16f) {
                    c.collected = true; coinsCollected += 1
                    bumpCombo()
                    score += GameConfig.COIN_SCORE * max(1, comboCount)
                    progressStore.addWalletCores(1)
                    progressStore.recordMissionProgress(MissionId.COLLECT_CORES, 1)
                    audio.playCoin(); haptics.buzz(GameConfig.VIBRATE_COIN_MS)
                    spawnBurst(c.x, c.y, 0xFFFFC845.toInt(), 12, 130f)
                    hudDirty = true
                }
            }
        }
    }

    private fun updateCheckpointsAndPortal() {
        val pcx = player.x + player.width * 0.5f
        val pcy = player.y + player.height * 0.5f
        for (cp in checkpoints) {
            if (!cp.activated && abs(pcx - cp.x) < 18f && abs(pcy - (cp.y - 14f)) < 26f) {
                cp.activated = true
                player.spawnX = cp.x - player.width * 0.5f
                player.spawnY = cp.y - player.height
                checkpointBannerTimer = GameConfig.CHECKPOINT_BANNER_TIME
                audio.playCheckpoint(); haptics.buzz(GameConfig.VIBRATE_CHECKPOINT_MS)
                spawnBurst(cp.x, cp.y - 18f, 0xFF39FFB0.toInt(), 18, 135f)
                hudDirty = true
            }
        }
        val portalLocked = boss.active && boss.alive
        if (!portalLocked) {
            val pdx = pcx - portalX; val pdy = pcy - portalY
            if (pdx * pdx + pdy * pdy <= 22f * 22f) completeLevel()
        }
    }

    private fun completeLevel() {
        val coinRatio = if (coinsTotal > 0) coinsCollected.toFloat() / coinsTotal else 1f
        val beatPar = elapsedSec <= currentLevel.parTimeSec
        earnedStars = when {
            coinRatio >= 1f || (coinRatio >= 0.8f && beatPar) -> 3
            coinRatio >= 0.55f || beatPar -> 2
            else -> 1
        }
        when (playMode) {
            GamePlayMode.STORY -> {
                progressStore.recordLevelClear(currentLevel.number, earnedStars, elapsedSec)
                progressStore.recordMissionProgress(MissionId.CLEAR_LEVELS, 1)
                val bonus = earnedStars * 5 + if (beatPar) 5 else 0
                progressStore.addWalletCores(bonus)
                lastBonusCoresEarned = bonus
                awardAchievement(AchievementId.FIRST_CLEAR)
                if (coinsTotal > 0 && coinsCollected >= coinsTotal) awardAchievement(AchievementId.CORE_SWEEPER)
                if (lives >= GameConfig.PLAYER_START_LIVES) awardAchievement(AchievementId.FLAWLESS)
                if (beatPar) awardAchievement(AchievementId.SPEED_DEMON)
                if (progressStore.isSecretUnlocked()) awardAchievement(AchievementId.SECRET_SEEKER)
            }
            GamePlayMode.DAILY -> {
                progressStore.recordDailyTime(elapsedSec)
                progressStore.recordMissionProgress(MissionId.CLEAR_LEVELS, 1)
                val bonus = 15 + earnedStars * 5
                progressStore.addWalletCores(bonus)
                lastBonusCoresEarned = bonus
            }
            GamePlayMode.CUSTOM, GamePlayMode.ENDLESS -> {
                lastBonusCoresEarned = 0
            }
        }
        audio.playLevelClear()
        haptics.buzz(GameConfig.VIBRATE_CHECKPOINT_MS)
        spawnBurst(portalX, portalY, 0xFF00F0FF.toInt(), 24, 180f)
        spawnBurst(portalX, portalY, 0xFFFF2EC4.toInt(), 20, 160f)
        phase = GameScreenPhase.LEVEL_COMPLETE
        hudDirty = true
    }

    private fun awardAchievement(id: AchievementId) {
        if (progressStore.unlockAchievement(id)) {
            achievementToast = id
            achievementToastTimer = GameConfig.ACHIEVEMENT_BANNER_TIME
            audio.playCheckpoint()
            hudDirty = true
        }
    }

    // ── Camera, Trail & Particles ──────────────────────────────────────────
    private fun snapCameraToPlayer() {
        val maxX = max(0f, mapCols * GameConfig.TILE_SIZE - GameConfig.LOGICAL_WIDTH)
        val maxY = max(0f, mapRows * GameConfig.TILE_SIZE - GameConfig.LOGICAL_HEIGHT)
        cameraX = (player.x + player.width * 0.5f - GameConfig.LOGICAL_WIDTH * 0.5f).coerceIn(0f, maxX)
        cameraY = (player.y + player.height * 0.5f - GameConfig.LOGICAL_HEIGHT * 0.52f).coerceIn(0f, maxY)
    }

    private fun updateCamera(dt: Float) {
        val maxX = max(0f, mapCols * GameConfig.TILE_SIZE - GameConfig.LOGICAL_WIDTH)
        val maxY = max(0f, mapRows * GameConfig.TILE_SIZE - GameConfig.LOGICAL_HEIGHT)
        val targetX = (player.x + player.width * 0.5f + player.facing * GameConfig.CAMERA_LOOKAHEAD_X - GameConfig.LOGICAL_WIDTH * 0.5f).coerceIn(0f, maxX)
        val targetY = (player.y + player.height * 0.5f - GameConfig.LOGICAL_HEIGHT * 0.52f).coerceIn(0f, maxY)
        val k = min(1f, dt * GameConfig.CAMERA_SMOOTH)
        cameraX += (targetX - cameraX) * k
        cameraY += (targetY - cameraY) * k
    }

    private fun triggerShake(intensity: Float, duration: Float) {
        shakeIntensity = max(shakeIntensity, intensity)
        shakeTimer = max(shakeTimer, duration)
    }

    private fun updateScreenShake(dt: Float) {
        if (shakeTimer > 0f) {
            shakeTimer = max(0f, shakeTimer - dt)
            val s = shakeIntensity * (shakeTimer / GameConfig.DEATH_SHAKE_DURATION).coerceIn(0f, 1f)
            shakeOffsetX = (rng.nextFloat() * 2f - 1f) * s
            shakeOffsetY = (rng.nextFloat() * 2f - 1f) * s
        } else {
            shakeIntensity = 0f; shakeOffsetX = 0f; shakeOffsetY = 0f
        }
    }

    private fun clearTrail() { for (t in trail) t.active = false }
    private fun spawnTrailPoint(colorArgb: Int) {
        trail.firstOrNull { !it.active }?.let { t ->
            t.active = true; t.x = player.x; t.y = player.y
            t.life = t.maxLife; t.facing = player.facing; t.colorArgb = colorArgb
        }
    }
    private fun updateTrail(dt: Float) {
        for (t in trail) { if (t.active) { t.life -= dt; if (t.life <= 0f) t.active = false } }
    }

    private fun clearParticles() { for (p in particles) p.active = false }
    private fun spawnBurst(x: Float, y: Float, colorArgb: Int, count: Int, maxSpeed: Float) {
        var spawned = 0
        for (pt in particles) {
            if (pt.active) continue
            val a = rng.nextFloat() * 6.283185f
            val spd = (0.28f + rng.nextFloat() * 0.72f) * maxSpeed
            pt.active = true; pt.x = x; pt.y = y
            pt.vx = cos(a) * spd; pt.vy = sin(a) * spd - 20f
            pt.size = 2f + rng.nextFloat() * 2.8f
            pt.maxLife = 0.22f + rng.nextFloat() * 0.28f
            pt.life = pt.maxLife; pt.colorArgb = colorArgb
            if (++spawned >= count) return
        }
    }
    private fun updateParticles(dt: Float) {
        for (pt in particles) {
            if (!pt.active) continue
            pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.vy += 260f * dt
            pt.vx *= max(0f, 1f - dt * 3.5f); pt.life -= dt
            if (pt.life <= 0f) pt.active = false
        }
    }

    fun buildHudSnapshot(): HudSnapshot = HudSnapshot(
        phase = phase,
        playMode = playMode,
        levelNumber = currentLevel.number,
        levelNameEn = currentLevel.nameEn,
        levelNameFa = currentLevel.nameFa,
        parTimeSec = currentLevel.parTimeSec,
        lives = lives,
        coinsCollected = coinsCollected,
        coinsTotal = coinsTotal,
        score = score,
        elapsedSec = elapsedSec,
        bestTimeSec = if (playMode == GamePlayMode.STORY) progressStore.getBestTime(currentLevel.number) else 0f,
        endlessDistanceM = endlessDistanceM,
        endlessBestM = progressStore.getEndlessBestMeters(),
        doubleJumpEnabled = player.maxJumps >= 2,
        dashEnabled = player.dashEnabled,
        dashReady = player.dashEnabled && player.canDash && player.dashCooldown <= 0f,
        earnedStars = earnedStars,
        totalStars = progressStore.getTotalStars(),
        unlockedLevel = progressStore.getUnlockedLevel(),
        levelProgressList = progressStore.getAllProgress(),
        unlockedAchievements = progressStore.getUnlockedAchievements(),
        achievementToast = achievementToast,
        dailyTopTimes = progressStore.getDailyTopTimes(),
        dailyDateLabel = DailyAndEndlessGenerator.todayDateLabel(),
        isLastStoryLevel = playMode == GamePlayMode.STORY && currentLevel.number == GameConfig.STORY_LEVEL_COUNT,
        isSecretLevel = currentLevel.isSecret,
        secretUnlocked = progressStore.isSecretUnlocked(),
        checkpointBannerVisible = checkpointBannerTimer > 0f,
        bossHp = if (boss.active && boss.alive) boss.hp else 0,
        bossMaxHp = boss.maxHp,
        bossDefeatedBanner = bossDefeatedBannerTimer > 0f,
        portalLocked = boss.active && boss.alive,
        worldTheme = currentLevel.theme,
        walletCores = progressStore.getWalletCores(),
        lastBonusCoresEarned = lastBonusCoresEarned,
        comboCount = comboCount,
        hasActiveShield = hasActiveShield,
        shieldCharges = progressStore.getShieldCharges(),
        extraLifeCharges = progressStore.getExtraLifeCharges(),
        ownedSkinIds = progressStore.getOwnedSkinIds(),
        dailyStreakDay = progressStore.getDailyStreakDay(),
        dailyStreakClaimed = progressStore.isDailyStreakClaimed(),
        dailyMissions = progressStore.getDailyMissions()
    )
}
