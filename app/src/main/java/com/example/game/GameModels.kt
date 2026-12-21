package com.example.game

import androidx.compose.runtime.Immutable

enum class GameScreenPhase {
    MENU,
    LEVEL_SELECT,
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    ACHIEVEMENTS,
    DAILY_HUB,
    LEVEL_EDITOR,
    ENDLESS_OVER,
    MISSIONS,
    SHOP
}

enum class GamePlayMode {
    STORY,
    DAILY,
    ENDLESS,
    CUSTOM
}

enum class WorldTheme(
    val skyTop: Long,
    val skyMid: Long,
    val skyBot: Long,
    val cityCol: Long,
    val midCol: Long
) {
    CYBER_CITY(0xFF040716, 0xFF0B1130, 0xFF140D32, 0xFF0E1638, 0xFF131D48),
    PLASMA_CORE(0xFF140519, 0xFF240928, 0xFF120826, 0xFF1D0D2A, 0xFF2A1238),
    STAR_VAULT(0xFF120E04, 0xFF231A09, 0xFF0D142C, 0xFF1D1710, 0xFF2A2112)
}

enum class RobotSkin(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val starsRequired: Int,
    val coreCost: Int,
    val bodyColorArgb: Long,
    val accentColorArgb: Long
) {
    CYAN("cyan", "Cyber Cyan", "فیروزه‌ای", 0, 0, 0xFF00F0FF, 0xFFFFC845),
    EMERALD("emerald", "Neon Mint", "سبز نئون", 5, 40, 0xFF39FFB0, 0xFF00F0FF),
    MAGENTA("magenta", "Synth Pink", "سرخابی", 10, 70, 0xFFFF2EC4, 0xFFFFF3BF),
    GOLD("gold", "Solar Gold", "طلایی", 18, 110, 0xFFFFC845, 0xFFFF4B6E),
    VIOLET("violet", "Pulse Violet", "بنفش پالس", 26, 160, 0xFFB078FF, 0xFF39FFB0);

    companion object {
        fun fromId(id: String?): RobotSkin = entries.find { it.id == id } ?: CYAN
    }
}

enum class MissionId(
    val titleEn: String,
    val titleFa: String,
    val target: Int,
    val rewardCores: Int
) {
    COLLECT_CORES("Collect 15 Cores", "جمع‌آوری ۱۵ هسته", GameConfig.MISSION_CORES_TARGET, 15),
    WALL_JUMPS("8 Wall Jumps", "۸ پرش از دیوار", GameConfig.MISSION_WALLS_TARGET, 20),
    CLEAR_LEVELS("Clear 2 Levels", "تکمیل ۲ مرحله", GameConfig.MISSION_CLEARS_TARGET, 25)
}

@Immutable
data class DailyMissionState(
    val id: MissionId,
    val progress: Int,
    val claimed: Boolean
) {
    val completed: Boolean get() = progress >= id.target
}

enum class AchievementId(
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String
) {
    FIRST_CLEAR("First Spark", "اولین جرقه", "Complete any story level", "یک مرحله را تمام کنید"),
    CORE_SWEEPER("Core Sweeper", "جاروگر هسته", "Collect all cores in a level", "تمام هسته‌های یک مرحله را جمع کنید"),
    FLAWLESS("Flawless", "بی‌نقص", "Clear a level without losing a life", "مرحله‌ای را بدون باخت تمام کنید"),
    WALL_NINJA("Wall Ninja", "نینجای دیوار", "Perform 10 wall jumps", "۱۰ پرش از روی دیوار انجام دهید"),
    BOSS_SLAYER("Boss Slayer", "شکارچی باس", "Defeat the Overlord Drone", "پهپاد فرمانروا را شکست دهید"),
    SPEED_DEMON("Speed Demon", "سرعت نئون", "Beat a level under par time", "یک مرحله را زودتر از زمان هدف ببرید"),
    WORLD2_CLEAR("Plasma Legend", "افسانه پلاسما", "Defeat the Level 15 Omega Boss", "باس مرحله ۱۵ را شکست دهید"),
    SECRET_SEEKER("Vault Opener", "کاشف خزانه", "Unlock Secret Level 16", "مرحله مخفی ۱۶ را باز کنید"),
    ENDLESS_500("Neon Runner", "دونده نئون", "Reach 250m in Endless mode", "به ۲۵۰ متر در حالت بی‌پایان برسید"),
    CREATOR("Architect", "معمار مراحل", "Save & play a custom level", "یک مرحله سفارشی بسازید و بازی کنید")
}

// ── Entities ───────────────────────────────────────────────────────────────
class Coin {
    var x = 0f
    var y = 0f
    var collected = false
    var bobPhase = 0f
}

class PatrolEnemy {
    var x = 0f
    var y = 0f
    var vx = GameConfig.PATROL_ENEMY_SPEED
    var alive = true
    var width = GameConfig.PATROL_ENEMY_WIDTH
    var height = GameConfig.PATROL_ENEMY_HEIGHT
}

class FlyingEnemy {
    var originX = 0f
    var originY = 0f
    var x = 0f
    var y = 0f
    var phase = 0f
    var patrolSpan = 58f
    var speed = GameConfig.FLY_ENEMY_SPEED
    var dir = 1f
    var alive = true
    var radius = GameConfig.FLY_ENEMY_RADIUS
}

class MovingPlatform {
    var originX = 0f
    var originY = 0f
    var x = 0f
    var y = 0f
    var prevX = 0f
    var prevY = 0f
    var width = GameConfig.MOVING_PLAT_WIDTH
    var height = GameConfig.MOVING_PLAT_HEIGHT
    var minX = 0f
    var maxX = 0f
    var vx = GameConfig.MOVING_PLAT_SPEED
}

class SpringPad {
    var x = 0f
    var y = 0f
    var compressTimer = 0f
}

enum class CrumbleState { SOLID, SHAKING, GONE }

class CrumbleBlock {
    var col = 0
    var row = 0
    var x = 0f
    var y = 0f
    var state = CrumbleState.SOLID
    var timer = 0f
}

enum class LaserState { OFF, WARN, ON }

class LaserBeam {
    var col = 0
    var x = 0f
    var topY = 0f
    var bottomY = 0f
    var phaseOffset = 0f
    var state = LaserState.OFF
}

class BossEntity {
    var active = false
    var alive = false
    var originX = 0f
    var originY = 0f
    var x = 0f
    var y = 0f
    var hp = GameConfig.BOSS_MAX_HP
    var maxHp = GameConfig.BOSS_MAX_HP
    var dir = 1f
    var phase = 0f
    var fireTimer = 1.6f
    var invulnTimer = 0f
    var hitFlash = 0f
}

class BossOrb {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var radius = 5.5f
}

class Checkpoint {
    var x = 0f
    var y = 0f
    var activated = false
}

class Particle {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var size = 3f
    var life = 0f
    var maxLife = 0.4f
    var colorArgb = 0xFF00F0FF.toInt()
}

class TrailPoint {
    var active = false
    var x = 0f
    var y = 0f
    var life = 0f
    var maxLife = 0.22f
    var facing = 1
    var colorArgb = 0xFF00F0FF.toInt()
}

class Player {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var width = GameConfig.PLAYER_WIDTH
    var height = GameConfig.PLAYER_HEIGHT
    var facing = 1
    var onGround = false
    var wallSlideDir = 0       // -1 = wall on left, 1 = wall on right, 0 = none
    var wallJumpLockTimer = 0f
    var coyoteTimer = 0f
    var jumpBufferTimer = 0f
    var jumpsRemaining = 1
    var maxJumps = 1
    var dashEnabled = false
    var canDash = false
    var dashTimer = 0f
    var dashCooldown = 0f
    var dashDir = 1
    var squashX = 1f
    var squashY = 1f
    var dead = false
    var deathTimer = 0f
    var runAnim = 0f
    var spawnX = 0f
    var spawnY = 0f
}

@Immutable
data class LevelProgress(
    val levelNumber: Int,
    val unlocked: Boolean,
    val stars: Int,
    val bestTimeSec: Float,
    val isSecret: Boolean = false,
    val world: Int = 1
)

@Immutable
data class ControlSettings(
    val sfxMuted: Boolean = false,
    val musicMuted: Boolean = false,
    val buttonScale: Float = 1.0f,
    val buttonAlpha: Float = 0.50f,
    val selectedSkin: RobotSkin = RobotSkin.CYAN
)

@Immutable
data class HudSnapshot(
    val phase: GameScreenPhase = GameScreenPhase.MENU,
    val playMode: GamePlayMode = GamePlayMode.STORY,
    val levelNumber: Int = 1,
    val levelNameEn: String = "",
    val levelNameFa: String = "",
    val parTimeSec: Float = 30f,
    val lives: Int = GameConfig.PLAYER_START_LIVES,
    val coinsCollected: Int = 0,
    val coinsTotal: Int = 0,
    val score: Int = 0,
    val elapsedSec: Float = 0f,
    val bestTimeSec: Float = 0f,
    val endlessDistanceM: Int = 0,
    val endlessBestM: Int = 0,
    val doubleJumpEnabled: Boolean = false,
    val dashEnabled: Boolean = false,
    val dashReady: Boolean = false,
    val earnedStars: Int = 0,
    val totalStars: Int = 0,
    val unlockedLevel: Int = 1,
    val levelProgressList: List<LevelProgress> = emptyList(),
    val unlockedAchievements: Set<AchievementId> = emptySet(),
    val achievementToast: AchievementId? = null,
    val dailyTopTimes: List<Float> = emptyList(),
    val dailyDateLabel: String = "",
    val isLastStoryLevel: Boolean = false,
    val isSecretLevel: Boolean = false,
    val secretUnlocked: Boolean = false,
    val checkpointBannerVisible: Boolean = false,
    val bossHp: Int = 0,
    val bossMaxHp: Int = GameConfig.BOSS_MAX_HP,
    val bossDefeatedBanner: Boolean = false,
    val portalLocked: Boolean = false,
    val worldTheme: WorldTheme = WorldTheme.CYBER_CITY,
    // Retention & Core Economy
    val walletCores: Int = 0,
    val lastBonusCoresEarned: Int = 0,
    val comboCount: Int = 0,
    val hasActiveShield: Boolean = false,
    val shieldCharges: Int = 0,
    val extraLifeCharges: Int = 0,
    val ownedSkinIds: Set<String> = setOf("cyan"),
    val dailyStreakDay: Int = 1,
    val dailyStreakClaimed: Boolean = false,
    val dailyMissions: List<DailyMissionState> = emptyList()
)
