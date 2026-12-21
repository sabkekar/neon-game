package com.example.game

import android.app.Application
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val progressStore = ProgressStore(application.applicationContext)
    private val haptics = GameHaptics(application.applicationContext)
    val audio = GameAudio(
        initialSfxMuted = progressStore.isSfxMuted(),
        initialMusicMuted = progressStore.isMusicMuted()
    )
    val engine = GameEngine(audio = audio, haptics = haptics, progressStore = progressStore)
    private val dailyAdManager = DailyAdManager(
        application = application,
        onAdOpened = { audio.onAppPause() },
        onAdClosed = { audio.onAppResume() }
    )

    private val _hudState = MutableStateFlow(engine.buildHudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    private val _settings = MutableStateFlow(
        ControlSettings(
            sfxMuted = progressStore.isSfxMuted(),
            musicMuted = progressStore.isMusicMuted(),
            buttonScale = progressStore.getButtonScale(),
            buttonAlpha = progressStore.getButtonAlpha(),
            selectedSkin = progressStore.getSelectedSkin()
        )
    )
    val settings: StateFlow<ControlSettings> = _settings.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _language = MutableStateFlow(progressStore.getLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _customMap = MutableStateFlow(progressStore.loadCustomMap())
    val customMap: StateFlow<List<String>> = _customMap.asStateFlow()

    val renderTick = mutableLongStateOf(0L)

    private var touchLeft = false
    private var touchRight = false
    private var touchJump = false
    private var touchDash = false
    private var keyLeft = false
    private var keyRight = false
    private var keyJump = false
    private var keyDash = false

    fun onFrame(dtSeconds: Float) {
        val refresh = engine.step(dtSeconds)
        renderTick.longValue += 1L
        if (refresh) _hudState.value = engine.buildHudSnapshot()
    }

    fun onAppPause() { audio.onAppPause(); pauseIfActive() }
    fun onAppResume() {
        audio.onAppResume()
        dailyAdManager.preloadIfNeeded()
    }

    override fun onCleared() {
        dailyAdManager.release()
        super.onCleared()
    }

    fun startLatestUnlocked() {
        audio.unlock(); audio.playClick()
        dailyAdManager.runWithDailyAdGate {
            engine.startStoryLevel(progressStore.getUnlockedLevel())
            _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun startLevel(levelNumber: Int) {
        audio.unlock(); audio.playClick()
        dailyAdManager.runWithDailyAdGate {
            engine.startStoryLevel(levelNumber)
            _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun startDailyChallenge() {
        audio.unlock(); audio.playClick()
        dailyAdManager.runWithDailyAdGate {
            engine.startDailyChallenge()
            _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun startEndlessMode() {
        audio.unlock(); audio.playClick()
        dailyAdManager.runWithDailyAdGate {
            engine.startEndlessMode()
            _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun testPlayCustomMap(lines: List<String>) {
        audio.unlock(); audio.playClick()
        progressStore.saveCustomMap(lines)
        _customMap.value = lines
        dailyAdManager.runWithDailyAdGate {
            engine.startCustomLevel(lines)
            _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun saveCustomMap(lines: List<String>) {
        audio.unlock(); audio.playClick()
        progressStore.saveCustomMap(lines)
        _customMap.value = lines
    }

    fun openLevelSelect() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        engine.openLevelSelect(); _hudState.value = engine.buildHudSnapshot()
    }

    fun openAchievements() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        engine.openAchievements(); _hudState.value = engine.buildHudSnapshot()
    }

    fun openDailyHub() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        engine.openDailyHub(); _hudState.value = engine.buildHudSnapshot()
    }

    fun openLevelEditor() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        engine.openLevelEditor(); _hudState.value = engine.buildHudSnapshot()
    }

    fun openMissions() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        engine.openMissions(); _hudState.value = engine.buildHudSnapshot()
    }

    fun openShop() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        engine.openShop(); _hudState.value = engine.buildHudSnapshot()
    }

    fun claimDailyStreak() {
        audio.unlock()
        if (progressStore.claimDailyStreak() > 0) {
            audio.playCheckpoint()
            haptics.buzz(GameConfig.VIBRATE_CHECKPOINT_MS)
            _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun claimMission(id: MissionId) {
        audio.unlock()
        if (progressStore.claimMissionReward(id) > 0) {
            audio.playCoin()
            haptics.buzz(GameConfig.VIBRATE_COIN_MS)
            _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun buyShield(): Boolean {
        audio.unlock()
        val ok = progressStore.buyShieldCharge()
        if (ok) {
            audio.playCoin()
            haptics.buzz(GameConfig.VIBRATE_COIN_MS)
            _hudState.value = engine.buildHudSnapshot()
        }
        return ok
    }

    fun buyExtraLife(): Boolean {
        audio.unlock()
        val ok = progressStore.buyExtraLifeCharge()
        if (ok) {
            audio.playCoin()
            haptics.buzz(GameConfig.VIBRATE_COIN_MS)
            _hudState.value = engine.buildHudSnapshot()
        }
        return ok
    }

    fun openMenu() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        clearAllInputs(); engine.openMenu(); _hudState.value = engine.buildHudSnapshot()
    }

    fun toggleSettings(visible: Boolean) {
        audio.unlock(); audio.playClick(); _showSettings.value = visible
    }

    fun togglePause() {
        audio.unlock(); audio.playClick(); _showSettings.value = false
        if (engine.phase == GameScreenPhase.PLAYING) { clearAllInputs(); engine.pauseGame() }
        else if (engine.phase == GameScreenPhase.PAUSED) engine.resumeGame()
        _hudState.value = engine.buildHudSnapshot()
    }

    fun pauseIfActive() {
        if (engine.phase == GameScreenPhase.PLAYING) {
            clearAllInputs(); engine.pauseGame(); _hudState.value = engine.buildHudSnapshot()
        }
    }

    fun restartLevel() {
        audio.unlock(); audio.playClick(); _showSettings.value = false; clearAllInputs()
        engine.restartCurrentRun(); _hudState.value = engine.buildHudSnapshot()
    }

    fun nextLevel() {
        audio.unlock(); audio.playClick(); clearAllInputs()
        val cur = engine.currentLevel.number
        val target = when {
            engine.playMode == GamePlayMode.DAILY -> { openDailyHub(); return }
            engine.playMode == GamePlayMode.CUSTOM -> { openLevelEditor(); return }
            cur == GameConfig.STORY_LEVEL_COUNT && progressStore.isSecretUnlocked() -> GameConfig.SECRET_LEVEL_NUMBER
            cur < GameConfig.STORY_LEVEL_COUNT -> cur + 1
            else -> 1
        }
        engine.startStoryLevel(target)
        _hudState.value = engine.buildHudSnapshot()
    }

    fun toggleSfxMute() {
        audio.unlock()
        val next = !_settings.value.sfxMuted
        audio.isSfxMuted = next; progressStore.setSfxMuted(next)
        _settings.value = _settings.value.copy(sfxMuted = next)
        if (!next) audio.playClick()
    }

    fun toggleMusicMute() {
        audio.unlock()
        val next = !_settings.value.musicMuted
        audio.isMusicMuted = next; progressStore.setMusicMuted(next)
        _settings.value = _settings.value.copy(musicMuted = next); audio.playClick()
    }

    fun updateButtonScale(scale: Float) {
        progressStore.setButtonScale(scale)
        _settings.value = _settings.value.copy(buttonScale = scale.coerceIn(0.8f, 1.25f))
    }

    fun updateButtonAlpha(alpha: Float) {
        progressStore.setButtonAlpha(alpha)
        _settings.value = _settings.value.copy(buttonAlpha = alpha.coerceIn(0.25f, 0.85f))
    }

    fun selectSkin(skin: RobotSkin) {
        if (!progressStore.isSkinUnlocked(skin)) return
        audio.unlock(); audio.playClick()
        progressStore.setSelectedSkin(skin); engine.activeSkin = skin
        _settings.value = _settings.value.copy(selectedSkin = skin)
        _hudState.value = engine.buildHudSnapshot()
    }

    fun buyOrEquipSkin(skin: RobotSkin): Boolean {
        audio.unlock()
        if (progressStore.isSkinUnlocked(skin)) {
            selectSkin(skin)
            return true
        }
        val ok = progressStore.buySkin(skin)
        if (ok) {
            engine.activeSkin = skin
            _settings.value = _settings.value.copy(selectedSkin = skin)
            audio.playCheckpoint()
            haptics.buzz(GameConfig.VIBRATE_CHECKPOINT_MS)
            _hudState.value = engine.buildHudSnapshot()
        }
        return ok
    }

    fun toggleLanguage() {
        audio.unlock(); audio.playClick()
        val next = if (_language.value == AppLanguage.EN) AppLanguage.FA else AppLanguage.EN
        _language.value = next; progressStore.setLanguage(next)
    }

    fun setTouchMove(left: Boolean, right: Boolean) {
        if (left || right) audio.unlock(); touchLeft = left; touchRight = right; syncInputs()
    }
    fun setTouchJump(held: Boolean) { if (held) audio.unlock(); touchJump = held; syncInputs() }
    fun setTouchDash(held: Boolean) { if (held) audio.unlock(); touchDash = held; syncInputs() }
    fun setKeyboardInput(left: Boolean, right: Boolean, jump: Boolean, dash: Boolean) {
        if (left || right || jump || dash) audio.unlock()
        keyLeft = left; keyRight = right; keyJump = jump; keyDash = dash; syncInputs()
    }

    private fun clearAllInputs() {
        touchLeft = false; touchRight = false; touchJump = false; touchDash = false
        keyLeft = false; keyRight = false; keyJump = false; keyDash = false
        syncInputs()
    }
    private fun syncInputs() {
        engine.inputLeft = touchLeft || keyLeft
        engine.inputRight = touchRight || keyRight
        engine.inputJumpHeld = touchJump || keyJump
        engine.inputDashHeld = touchDash || keyDash
    }
}
