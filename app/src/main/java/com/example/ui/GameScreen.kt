package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePlayMode
import com.example.game.GameScreenPhase
import com.example.game.GameViewModel
import com.example.game.stringsFor
import com.example.ui.theme.VoidMidnight

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val customMap by viewModel.customMap.collectAsStateWithLifecycle()
    val text = remember(language) { stringsFor(language) }
    val renderTick by viewModel.renderTick

    val focusRequester = remember { FocusRequester() }
    val pressedKeys = remember { mutableSetOf<Key>() }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }

    fun pushKeyboard() {
        val left = Key.A in pressedKeys || Key.DirectionLeft in pressedKeys
        val right = Key.D in pressedKeys || Key.DirectionRight in pressedKeys
        val jump = Key.Spacebar in pressedKeys || Key.W in pressedKeys || Key.DirectionUp in pressedKeys
        val dash = Key.ShiftLeft in pressedKeys || Key.ShiftRight in pressedKeys || Key.X in pressedKeys || Key.K in pressedKeys
        viewModel.setKeyboardInput(left, right, jump, dash)
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastFrameNanos == 0L) 0.016f else (nanos - lastFrameNanos) / 1_000_000_000f
                lastFrameNanos = nanos
                viewModel.onFrame(dt)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                pressedKeys.clear()
                viewModel.setKeyboardInput(false, false, false, false)
                viewModel.onAppPause()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                lastFrameNanos = 0L
                viewModel.onAppResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = showSettings || hud.phase != GameScreenPhase.MENU) {
        when {
            showSettings -> viewModel.toggleSettings(false)
            hud.phase == GameScreenPhase.LEVEL_SELECT -> viewModel.openMenu()
            hud.phase == GameScreenPhase.ACHIEVEMENTS -> viewModel.openMenu()
            hud.phase == GameScreenPhase.DAILY_HUB -> viewModel.openMenu()
            hud.phase == GameScreenPhase.LEVEL_EDITOR -> viewModel.openMenu()
            hud.phase == GameScreenPhase.ENDLESS_OVER -> viewModel.openMenu()
            hud.phase == GameScreenPhase.MISSIONS -> viewModel.openMenu()
            hud.phase == GameScreenPhase.SHOP -> viewModel.openMenu()
            hud.phase == GameScreenPhase.PLAYING -> viewModel.togglePause()
            hud.phase == GameScreenPhase.PAUSED -> viewModel.togglePause()
            hud.phase == GameScreenPhase.LEVEL_COMPLETE -> when (hud.playMode) {
                GamePlayMode.DAILY -> viewModel.openDailyHub()
                GamePlayMode.CUSTOM -> viewModel.openLevelEditor()
                else -> viewModel.openLevelSelect()
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (text.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidMidnight)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    val k = event.key
                    val isGameKey = k == Key.A || k == Key.D || k == Key.W || k == Key.Spacebar ||
                        k == Key.DirectionLeft || k == Key.DirectionRight || k == Key.DirectionUp ||
                        k == Key.ShiftLeft || k == Key.ShiftRight || k == Key.X || k == Key.K
                    if (isGameKey) {
                        when (event.type) {
                            KeyEventType.KeyDown -> pressedKeys.add(k)
                            KeyEventType.KeyUp -> pressedKeys.remove(k)
                            else -> Unit
                        }
                        pushKeyboard()
                        true
                    } else if (k == Key.Escape && event.type == KeyEventType.KeyDown) {
                        if (showSettings) {
                            viewModel.toggleSettings(false)
                            true
                        } else if (hud.phase == GameScreenPhase.PLAYING || hud.phase == GameScreenPhase.PAUSED) {
                            viewModel.togglePause()
                            true
                        } else false
                    } else false
                }
        ) {
            GameCanvas(engine = viewModel.engine, renderTick = renderTick)

            when (hud.phase) {
                GameScreenPhase.MENU -> MainMenuOverlay(
                    hud = hud,
                    text = text,
                    settings = settings,
                    onPlay = viewModel::startLatestUnlocked,
                    onOpenLevels = viewModel::openLevelSelect,
                    onOpenEndless = viewModel::startEndlessMode,
                    onOpenDaily = viewModel::openDailyHub,
                    onOpenEditor = viewModel::openLevelEditor,
                    onOpenAchievements = viewModel::openAchievements,
                    onOpenMissions = viewModel::openMissions,
                    onOpenShop = viewModel::openShop,
                    onOpenSettings = { viewModel.toggleSettings(true) },
                    onToggleLanguage = viewModel::toggleLanguage
                )

                GameScreenPhase.MISSIONS -> MissionsOverlay(
                    hud = hud,
                    text = text,
                    onClaimStreak = viewModel::claimDailyStreak,
                    onClaimMission = viewModel::claimMission,
                    onBack = viewModel::openMenu
                )

                GameScreenPhase.SHOP -> ShopOverlay(
                    hud = hud,
                    settings = settings,
                    text = text,
                    onBuyShield = viewModel::buyShield,
                    onBuyExtraLife = viewModel::buyExtraLife,
                    onBuyOrEquipSkin = viewModel::buyOrEquipSkin,
                    onBack = viewModel::openMenu
                )

                GameScreenPhase.LEVEL_SELECT -> LevelSelectOverlay(
                    hud = hud,
                    text = text,
                    onSelectLevel = viewModel::startLevel,
                    onBack = viewModel::openMenu
                )

                GameScreenPhase.ACHIEVEMENTS -> AchievementsOverlay(
                    hud = hud,
                    text = text,
                    onBack = viewModel::openMenu
                )

                GameScreenPhase.DAILY_HUB -> DailyHubOverlay(
                    hud = hud,
                    text = text,
                    onPlayDaily = viewModel::startDailyChallenge,
                    onBack = viewModel::openMenu
                )

                GameScreenPhase.LEVEL_EDITOR -> LevelEditorOverlay(
                    initialMap = customMap,
                    text = text,
                    onSave = viewModel::saveCustomMap,
                    onTestPlay = viewModel::testPlayCustomMap,
                    onBack = viewModel::openMenu
                )

                GameScreenPhase.ENDLESS_OVER -> EndlessOverOverlay(
                    hud = hud,
                    text = text,
                    onRetry = viewModel::startEndlessMode,
                    onMenu = viewModel::openMenu
                )

                GameScreenPhase.PLAYING -> PlatformerHud(
                    hud = hud,
                    text = text,
                    settings = settings,
                    onMoveInput = viewModel::setTouchMove,
                    onJumpInput = viewModel::setTouchJump,
                    onDashInput = viewModel::setTouchDash,
                    onPause = viewModel::togglePause,
                    onToggleSfx = viewModel::toggleSfxMute,
                    onToggleMusic = viewModel::toggleMusicMute
                )

                GameScreenPhase.PAUSED -> {
                    PlatformerHud(
                        hud = hud,
                        text = text,
                        settings = settings,
                        onMoveInput = { _, _ -> },
                        onJumpInput = {},
                        onDashInput = {},
                        onPause = viewModel::togglePause,
                        onToggleSfx = viewModel::toggleSfxMute,
                        onToggleMusic = viewModel::toggleMusicMute
                    )
                    PauseOverlay(
                        hud = hud,
                        text = text,
                        onResume = viewModel::togglePause,
                        onRestart = viewModel::restartLevel,
                        onSettings = { viewModel.toggleSettings(true) },
                        onLevels = {
                            when (hud.playMode) {
                                GamePlayMode.ENDLESS -> viewModel.openMenu()
                                GamePlayMode.DAILY -> viewModel.openDailyHub()
                                GamePlayMode.CUSTOM -> viewModel.openLevelEditor()
                                GamePlayMode.STORY -> viewModel.openLevelSelect()
                            }
                        }
                    )
                }

                GameScreenPhase.LEVEL_COMPLETE -> LevelCompleteOverlay(
                    hud = hud,
                    text = text,
                    onNextLevel = viewModel::nextLevel,
                    onRetry = viewModel::restartLevel,
                    onLevels = {
                        when (hud.playMode) {
                            GamePlayMode.DAILY -> viewModel.openDailyHub()
                            GamePlayMode.CUSTOM -> viewModel.openLevelEditor()
                            else -> viewModel.openLevelSelect()
                        }
                    }
                )
            }

            if (showSettings) {
                SettingsModal(
                    settings = settings,
                    totalStars = hud.totalStars,
                    ownedSkinIds = hud.ownedSkinIds,
                    text = text,
                    onToggleSfx = viewModel::toggleSfxMute,
                    onToggleMusic = viewModel::toggleMusicMute,
                    onChangeButtonScale = viewModel::updateButtonScale,
                    onChangeButtonAlpha = viewModel::updateButtonAlpha,
                    onSelectSkin = viewModel::selectSkin,
                    onClose = { viewModel.toggleSettings(false) }
                )
            }
        }
    }
}
