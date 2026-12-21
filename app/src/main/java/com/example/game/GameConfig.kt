package com.example.game

/**
 * Centralized tuning & physics configuration for Neon Jump.
 * Adjust these numbers to make the platformer easier, harder, floatier, or snappier.
 */
object GameConfig {
    // ── Logical Resolution & Fixed Timestep ────────────────────────────────
    const val LOGICAL_WIDTH = 640f
    const val LOGICAL_HEIGHT = 360f
    const val TILE_SIZE = 24f
    const val FIXED_DT = 1f / 60f
    const val MAX_FRAME_DT = 0.05f

    // ── Player Hitbox & Feel ───────────────────────────────────────────────
    const val PLAYER_WIDTH = 16f
    const val PLAYER_HEIGHT = 20f
    const val PLAYER_START_LIVES = 3

    // Horizontal movement
    const val MOVE_MAX_SPEED = 160f
    const val GROUND_ACCEL = 1480f
    const val GROUND_DECEL = 1680f
    const val AIR_ACCEL = 1080f
    const val AIR_DECEL = 620f

    // Gravity & Jump Physics
    const val GRAVITY = 1120f
    const val MAX_FALL_SPEED = 420f
    const val JUMP_FORCE = -368f
    const val DOUBLE_JUMP_FORCE = -342f
    const val DOUBLE_JUMP_UNLOCK_LEVEL = 3
    const val JUMP_CUT_MULTIPLIER = 0.46f
    const val STOMP_BOUNCE_FORCE = -295f

    // Wall Slide & Wall Jump (available on all levels!)
    const val WALL_SLIDE_MAX_FALL = 82f     // Slow controlled slide down vertical walls
    const val WALL_JUMP_VX = 220f           // Crisp horizontal kick away from wall
    const val WALL_JUMP_VY = -352f          // Vertical upward boost on wall kick
    const val WALL_JUMP_LOCK_TIME = 0.11f   // Brief momentum commit so kick feels great

    // Air Dash (unlocked from level 5+, Daily, Endless, Custom)
    const val DASH_UNLOCK_LEVEL = 5
    const val DASH_SPEED = 360f
    const val DASH_DURATION = 0.16f
    const val DASH_COOLDOWN = 0.48f

    // Forgiveness timers
    const val COYOTE_TIME = 0.115f
    const val JUMP_BUFFER_TIME = 0.125f

    // ── Special Platforms & Hazards ────────────────────────────────────────
    const val SPRING_BOUNCE_FORCE = -475f
    const val CRUMBLE_SHAKE_TIME = 0.55f
    const val CRUMBLE_RESPAWN_TIME = 2.6f
    const val LASER_CYCLE_SECONDS = 3.2f
    const val LASER_WARN_START = 1.45f
    const val LASER_ON_START = 2.0f

    // ── Enemies & Moving Platforms ─────────────────────────────────────────
    const val PATROL_ENEMY_SPEED = 56f
    const val PATROL_ENEMY_WIDTH = 18f
    const val PATROL_ENEMY_HEIGHT = 16f

    const val FLY_ENEMY_SPEED = 52f
    const val FLY_ENEMY_RADIUS = 9f
    const val FLY_BOB_AMPLITUDE = 18f
    const val FLY_BOB_FREQUENCY = 2.6f

    const val MOVING_PLAT_WIDTH = 48f
    const val MOVING_PLAT_HEIGHT = 10f
    const val MOVING_PLAT_SPEED = 54f
    const val MOVING_PLAT_RANGE = 48f

    // ── Bosses (Level 8 & Level 15) ────────────────────────────────────────
    const val BOSS_MAX_HP = 3
    const val BOSS_WORLD2_MAX_HP = 5
    const val BOSS_RADIUS = 20f
    const val BOSS_SPEED = 66f
    const val BOSS_FIRE_INTERVAL = 2.3f
    const val BOSS_ORB_SPEED = 120f
    const val BOSS_INVULN_TIME = 0.85f

    // ── Endless Runner Mode ────────────────────────────────────────────────
    const val ENDLESS_START_SCROLL_SPEED = 112f
    const val ENDLESS_MAX_SCROLL_SPEED = 205f
    const val ENDLESS_SPEED_RAMP = 2.2f    // px/s faster per second survived

    // ── Secret Bonus Level 16 & Editor ─────────────────────────────────────
    const val STORY_LEVEL_COUNT = 15
    const val SECRET_LEVEL_NUMBER = 16
    const val SECRET_LEVEL_STARS_REQUIRED = 28
    const val EDITOR_COLS = 34
    const val EDITOR_ROWS = 15

    // ── Scoring & Juice ────────────────────────────────────────────────────
    const val COIN_SCORE = 100
    const val ENEMY_STOMP_SCORE = 200
    const val BOSS_DEFEAT_SCORE = 1000
    const val COMBO_WINDOW_SEC = 2.4f
    const val MAX_COMBO = 5
    const val SHOP_SHIELD_COST = 20
    const val SHOP_EXTRA_LIFE_COST = 30
    const val MISSION_CORES_TARGET = 15
    const val MISSION_WALLS_TARGET = 8
    const val MISSION_CLEARS_TARGET = 2
    const val DEATH_SHAKE_INTENSITY = 8.5f
    const val DEATH_SHAKE_DURATION = 0.34f
    const val DEATH_RESPAWN_DELAY = 0.55f
    const val CHECKPOINT_BANNER_TIME = 1.6f
    const val ACHIEVEMENT_BANNER_TIME = 2.6f
    const val CAMERA_SMOOTH = 8.5f
    const val CAMERA_LOOKAHEAD_X = 36f
    const val MAX_PARTICLES = 180
    const val MAX_TRAIL_POINTS = 14

    // ── Haptics (milliseconds) ─────────────────────────────────────────────
    const val VIBRATE_COIN_MS = 18L
    const val VIBRATE_DASH_MS = 16L
    const val VIBRATE_SPRING_MS = 22L
    const val VIBRATE_WALL_MS = 12L
    const val VIBRATE_STOMP_MS = 28L
    const val VIBRATE_CHECKPOINT_MS = 32L
    const val VIBRATE_DEATH_MS = 95L
}
