package com.example.game

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.max

/**
 * Persists all 16 levels' progress, achievements, daily top-5 leaderboard,
 * endless runner best distance, wall-jump count, custom editor map, skins, and settings.
 */
class ProgressStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("neon_jump_progress", Context.MODE_PRIVATE)

    fun getUnlockedLevel(): Int =
        prefs.getInt(KEY_UNLOCKED_LEVEL, 1).coerceIn(1, GameConfig.STORY_LEVEL_COUNT)

    fun getStars(levelNumber: Int): Int = prefs.getInt("stars_$levelNumber", 0).coerceIn(0, 3)

    fun getTotalStars(): Int = LevelData.levels.sumOf { getStars(it.number) }

    fun isSecretUnlocked(): Boolean = getTotalStars() >= GameConfig.SECRET_LEVEL_STARS_REQUIRED

    fun getBestTime(levelNumber: Int): Float = prefs.getFloat("best_time_$levelNumber", 0f)

    fun recordLevelClear(levelNumber: Int, stars: Int, timeSec: Float) {
        val editor = prefs.edit()
        val def = LevelData.levels.find { it.number == levelNumber }
        if (def != null && !def.isSecret) {
            val currentUnlocked = getUnlockedLevel()
            if (levelNumber + 1 > currentUnlocked && levelNumber < GameConfig.STORY_LEVEL_COUNT) {
                editor.putInt(KEY_UNLOCKED_LEVEL, levelNumber + 1)
            }
        }
        val prevStars = getStars(levelNumber)
        editor.putInt("stars_$levelNumber", max(prevStars, stars))

        val prevTime = getBestTime(levelNumber)
        if (prevTime <= 0f || timeSec < prevTime) {
            editor.putFloat("best_time_$levelNumber", timeSec)
        }
        editor.apply()
    }

    fun getAllProgress(): List<LevelProgress> {
        val unlocked = getUnlockedLevel()
        val secretOpen = isSecretUnlocked()
        return LevelData.levels.map { def ->
            val isOpen = if (def.isSecret) secretOpen else def.number <= unlocked
            LevelProgress(
                levelNumber = def.number,
                unlocked = isOpen,
                stars = getStars(def.number),
                bestTimeSec = getBestTime(def.number),
                isSecret = def.isSecret,
                world = def.world
            )
        }
    }

    // ── Achievements ───────────────────────────────────────────────────────
    fun getUnlockedAchievements(): Set<AchievementId> {
        val raw = prefs.getStringSet(KEY_ACHIEVEMENTS, emptySet()) ?: emptySet()
        return raw.mapNotNull { name -> AchievementId.entries.find { it.name == name } }.toSet()
    }

    fun unlockAchievement(id: AchievementId): Boolean {
        val current = getUnlockedAchievements()
        if (id in current) return false
        val updated = current.map { it.name }.toMutableSet()
        updated.add(id.name)
        prefs.edit().putStringSet(KEY_ACHIEVEMENTS, updated).apply()
        return true
    }

    fun incrementWallJumps(): Int {
        val count = prefs.getInt(KEY_WALL_JUMPS, 0) + 1
        prefs.edit().putInt(KEY_WALL_JUMPS, count).apply()
        return count
    }

    // ── Endless Runner Best ────────────────────────────────────────────────
    fun getEndlessBestMeters(): Int = prefs.getInt(KEY_ENDLESS_BEST, 0)
    fun recordEndlessMeters(meters: Int): Boolean {
        return if (meters > getEndlessBestMeters()) {
            prefs.edit().putInt(KEY_ENDLESS_BEST, meters).apply()
            true
        } else false
    }

    // ── Daily Challenge Top 5 Times ────────────────────────────────────────
    fun getDailyTopTimes(dateInt: Int = DailyAndEndlessGenerator.todayDateInt()): List<Float> {
        val raw = prefs.getString("daily_times_$dateInt", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.toFloatOrNull() }.sorted().take(5)
    }

    fun recordDailyTime(timeSec: Float, dateInt: Int = DailyAndEndlessGenerator.todayDateInt()) {
        val list = getDailyTopTimes(dateInt).toMutableList()
        list.add(timeSec)
        val top5 = list.sorted().take(5)
        prefs.edit().putString("daily_times_$dateInt", top5.joinToString(",")).apply()
    }

    // ── Custom Level Editor Slot ───────────────────────────────────────────
    fun loadCustomMap(): List<String> {
        val raw = prefs.getString(KEY_CUSTOM_MAP, null)
        if (raw.isNullOrBlank()) return DailyAndEndlessGenerator.createStarterCustomMap()
        val lines = raw.split("\n")
        return if (lines.size == GameConfig.EDITOR_ROWS) lines else DailyAndEndlessGenerator.createStarterCustomMap()
    }

    fun saveCustomMap(lines: List<String>) {
        prefs.edit().putString(KEY_CUSTOM_MAP, lines.joinToString("\n")).apply()
    }

    // ── Core Wallet, Boosts & Coin-Unlocked Skins ──────────────────────────
    fun getWalletCores(): Int = prefs.getInt(KEY_WALLET_CORES, 0).coerceAtLeast(0)

    fun addWalletCores(amount: Int) {
        if (amount <= 0) return
        prefs.edit().putInt(KEY_WALLET_CORES, getWalletCores() + amount).apply()
    }

    fun spendWalletCores(amount: Int): Boolean {
        val current = getWalletCores()
        if (amount <= 0 || current < amount) return false
        prefs.edit().putInt(KEY_WALLET_CORES, current - amount).apply()
        return true
    }

    fun getShieldCharges(): Int = prefs.getInt(KEY_SHIELD_CHARGES, 0).coerceAtLeast(0)
    fun buyShieldCharge(): Boolean {
        if (!spendWalletCores(GameConfig.SHOP_SHIELD_COST)) return false
        prefs.edit().putInt(KEY_SHIELD_CHARGES, getShieldCharges() + 1).apply()
        return true
    }
    fun consumeShieldCharge(): Boolean {
        val cur = getShieldCharges()
        if (cur <= 0) return false
        prefs.edit().putInt(KEY_SHIELD_CHARGES, cur - 1).apply()
        return true
    }

    fun getExtraLifeCharges(): Int = prefs.getInt(KEY_EXTRA_LIFE_CHARGES, 0).coerceAtLeast(0)
    fun buyExtraLifeCharge(): Boolean {
        if (!spendWalletCores(GameConfig.SHOP_EXTRA_LIFE_COST)) return false
        prefs.edit().putInt(KEY_EXTRA_LIFE_CHARGES, getExtraLifeCharges() + 1).apply()
        return true
    }
    fun consumeExtraLifeCharge(): Boolean {
        val cur = getExtraLifeCharges()
        if (cur <= 0) return false
        prefs.edit().putInt(KEY_EXTRA_LIFE_CHARGES, cur - 1).apply()
        return true
    }

    fun getOwnedSkinIds(): Set<String> {
        val stored = prefs.getStringSet(KEY_OWNED_SKINS, emptySet()) ?: emptySet()
        val stars = getTotalStars()
        val result = stored.toMutableSet()
        RobotSkin.entries.forEach { if (stars >= it.starsRequired) result.add(it.id) }
        return result
    }

    fun isSkinUnlocked(skin: RobotSkin): Boolean = skin.id in getOwnedSkinIds()

    fun buySkin(skin: RobotSkin): Boolean {
        if (isSkinUnlocked(skin)) return true
        if (!spendWalletCores(skin.coreCost)) return false
        val updated = (prefs.getStringSet(KEY_OWNED_SKINS, emptySet()) ?: emptySet()).toMutableSet()
        updated.add(skin.id)
        prefs.edit().putStringSet(KEY_OWNED_SKINS, updated).apply()
        setSelectedSkin(skin)
        return true
    }

    // ── Daily Login Streak & Daily Missions ────────────────────────────────
    fun getDailyStreakDay(): Int = prefs.getInt(KEY_STREAK_DAY, 0).coerceIn(0, 7)

    fun isDailyStreakClaimed(today: Int = DailyAndEndlessGenerator.todayDateInt()): Boolean =
        prefs.getInt(KEY_STREAK_LAST_DATE, 0) == today

    fun getDailyStreakReward(day: Int = getDailyStreakDay()): Int = when (day.coerceIn(1, 7)) {
        1 -> 10
        2 -> 15
        3 -> 20
        4 -> 25
        5 -> 30
        6 -> 40
        else -> 55
    }

    fun claimDailyStreak(today: Int = DailyAndEndlessGenerator.todayDateInt()): Int {
        if (isDailyStreakClaimed(today)) return 0
        val prevDay = prefs.getInt(KEY_STREAK_DAY, 0)
        val nextDay = if (prevDay in 1..6) prevDay + 1 else 1
        val reward = getDailyStreakReward(nextDay)
        prefs.edit()
            .putInt(KEY_STREAK_DAY, nextDay)
            .putInt(KEY_STREAK_LAST_DATE, today)
            .apply()
        addWalletCores(reward)
        return reward
    }

    private fun ensureMissionDate(today: Int) {
        if (prefs.getInt(KEY_MISSION_DATE, 0) != today) {
            val ed = prefs.edit().putInt(KEY_MISSION_DATE, today)
            MissionId.entries.forEach {
                ed.putInt("mission_prog_${it.name}", 0)
                ed.putBoolean("mission_claimed_${it.name}", false)
            }
            ed.apply()
        }
    }

    fun recordMissionProgress(id: MissionId, delta: Int, today: Int = DailyAndEndlessGenerator.todayDateInt()) {
        if (delta <= 0) return
        ensureMissionDate(today)
        val cur = prefs.getInt("mission_prog_${id.name}", 0)
        prefs.edit().putInt("mission_prog_${id.name}", (cur + delta).coerceAtMost(id.target)).apply()
    }

    fun getDailyMissions(today: Int = DailyAndEndlessGenerator.todayDateInt()): List<DailyMissionState> {
        ensureMissionDate(today)
        return MissionId.entries.map {
            DailyMissionState(
                id = it,
                progress = prefs.getInt("mission_prog_${it.name}", 0).coerceAtMost(it.target),
                claimed = prefs.getBoolean("mission_claimed_${it.name}", false)
            )
        }
    }

    fun claimMissionReward(id: MissionId, today: Int = DailyAndEndlessGenerator.todayDateInt()): Int {
        ensureMissionDate(today)
        val prog = prefs.getInt("mission_prog_${id.name}", 0)
        val claimed = prefs.getBoolean("mission_claimed_${id.name}", false)
        if (claimed || prog < id.target) return 0
        prefs.edit().putBoolean("mission_claimed_${id.name}", true).apply()
        addWalletCores(id.rewardCores)
        return id.rewardCores
    }

    // ── Audio, Controls & Skin Settings ────────────────────────────────────
    fun isSfxMuted(): Boolean = prefs.getBoolean(KEY_SFX_MUTED, false)
    fun setSfxMuted(muted: Boolean) = prefs.edit().putBoolean(KEY_SFX_MUTED, muted).apply()

    fun isMusicMuted(): Boolean = prefs.getBoolean(KEY_MUSIC_MUTED, false)
    fun setMusicMuted(muted: Boolean) = prefs.edit().putBoolean(KEY_MUSIC_MUTED, muted).apply()

    fun getButtonScale(): Float = prefs.getFloat(KEY_BTN_SCALE, 1.0f).coerceIn(0.8f, 1.25f)
    fun setButtonScale(scale: Float) = prefs.edit().putFloat(KEY_BTN_SCALE, scale.coerceIn(0.8f, 1.25f)).apply()

    fun getButtonAlpha(): Float = prefs.getFloat(KEY_BTN_ALPHA, 0.50f).coerceIn(0.25f, 0.85f)
    fun setButtonAlpha(alpha: Float) = prefs.edit().putFloat(KEY_BTN_ALPHA, alpha.coerceIn(0.25f, 0.85f)).apply()

    fun getSelectedSkin(): RobotSkin {
        val skin = RobotSkin.fromId(prefs.getString(KEY_SKIN, RobotSkin.CYAN.id))
        return if (isSkinUnlocked(skin)) skin else RobotSkin.CYAN
    }

    fun setSelectedSkin(skin: RobotSkin) = prefs.edit().putString(KEY_SKIN, skin.id).apply()

    fun getLanguage(): AppLanguage {
        val code = prefs.getString(KEY_LANGUAGE, AppLanguage.EN.code)
        return if (code == AppLanguage.FA.code) AppLanguage.FA else AppLanguage.EN
    }

    fun setLanguage(language: AppLanguage) = prefs.edit().putString(KEY_LANGUAGE, language.code).apply()

    private companion object {
        const val KEY_UNLOCKED_LEVEL = "unlocked_level"
        const val KEY_ACHIEVEMENTS = "achievements_set"
        const val KEY_WALL_JUMPS = "wall_jumps_total"
        const val KEY_ENDLESS_BEST = "endless_best_m"
        const val KEY_CUSTOM_MAP = "custom_editor_map"
        const val KEY_WALLET_CORES = "wallet_cores"
        const val KEY_SHIELD_CHARGES = "shield_charges"
        const val KEY_EXTRA_LIFE_CHARGES = "extra_life_charges"
        const val KEY_OWNED_SKINS = "owned_skins_set"
        const val KEY_STREAK_DAY = "daily_streak_day"
        const val KEY_STREAK_LAST_DATE = "daily_streak_last_date"
        const val KEY_MISSION_DATE = "daily_mission_date"
        const val KEY_SFX_MUTED = "sound_muted"
        const val KEY_MUSIC_MUTED = "music_muted"
        const val KEY_BTN_SCALE = "btn_scale"
        const val KEY_BTN_ALPHA = "btn_alpha"
        const val KEY_SKIN = "robot_skin"
        const val KEY_LANGUAGE = "app_language"
    }
}
