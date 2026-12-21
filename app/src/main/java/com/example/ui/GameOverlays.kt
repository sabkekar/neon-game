package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AchievementId
import com.example.game.ControlSettings
import com.example.game.GameConfig
import com.example.game.GamePlayMode
import com.example.game.HudSnapshot
import com.example.game.LevelData
import com.example.game.LevelProgress
import com.example.game.LocalizedText
import com.example.game.RobotSkin
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidMidnight
import com.example.ui.theme.bodyFont
import com.example.ui.theme.displayFont

fun formatTimeSec(sec: Float): String {
    val total = sec.coerceAtLeast(0f)
    val mins = (total / 60f).toInt()
    val rem = total - mins * 60f
    return if (mins > 0) "%d:%04.1f".format(mins, rem) else "%.1fs".format(rem)
}

// ── In-Game HUD + Multi-Touch Controls (with Dash & Customization) ─────────
@Composable
fun PlatformerHud(
    hud: HudSnapshot,
    text: LocalizedText,
    settings: ControlSettings,
    onMoveInput: (left: Boolean, right: Boolean) -> Unit,
    onJumpInput: (held: Boolean) -> Unit,
    onDashInput: (held: Boolean) -> Unit,
    onPause: () -> Unit,
    onToggleSfx: () -> Unit,
    onToggleMusic: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    var leftPressed by remember { mutableStateOf(false) }
    var rightPressed by remember { mutableStateOf(false) }
    var jumpPressed by remember { mutableStateOf(false) }
    var dashPressed by remember { mutableStateOf(false) }

    val btnScale = settings.buttonScale
    val btnAlpha = settings.buttonAlpha

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        // ── Top Bar ────────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val badgeLabel = when {
                        hud.playMode == GamePlayMode.ENDLESS -> "∞ ${text.endless}"
                        hud.playMode == GamePlayMode.DAILY -> "★ ${text.daily}"
                        hud.playMode == GamePlayMode.CUSTOM -> "✎ ${text.editor}"
                        hud.isSecretLevel -> "★ ${text.levelWord} ${hud.levelNumber}"
                        else -> "${text.levelWord} ${hud.levelNumber}"
                    }
                    val badgeColor = when {
                        hud.playMode == GamePlayMode.ENDLESS -> NeonViolet
                        hud.playMode == GamePlayMode.DAILY -> NeonEmerald
                        hud.playMode == GamePlayMode.CUSTOM -> NeonMagenta
                        hud.isSecretLevel -> NeonGold
                        else -> NeonCyan
                    }
                    Surface(
                        color = ArenaSurfaceElevated.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = badgeLabel,
                            color = badgeColor,
                            fontFamily = disp,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }

                    // Lives (hidden in Endless single-run mode)
                    if (hud.playMode != GamePlayMode.ENDLESS) {
                        Surface(
                            color = ArenaSurface.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                            ) {
                                repeat(GameConfig.PLAYER_START_LIVES) { idx ->
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = text.lives,
                                        tint = if (idx < hud.lives) NeonCoral else Color(0xFF392030),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Cores
                    Surface(
                        color = ArenaSurface.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Rounded.Diamond, contentDescription = text.cores, tint = NeonGold, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (hud.playMode == GamePlayMode.ENDLESS) "${hud.coinsCollected}" else "${hud.coinsCollected}/${hud.coinsTotal}",
                                color = TextPrimary,
                                fontFamily = disp,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Speedrun Timer or Endless Distance Meter
                    if (hud.playMode == GamePlayMode.ENDLESS) {
                        val beatingBest = hud.endlessBestM > 0 && hud.endlessDistanceM > hud.endlessBestM
                        Surface(
                            color = ArenaSurface.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, (if (beatingBest) NeonGold else NeonViolet).copy(alpha = 0.6f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(Icons.Rounded.DirectionsRun, contentDescription = text.distance, tint = if (beatingBest) NeonGold else NeonViolet, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${hud.endlessDistanceM}m",
                                    color = if (beatingBest) NeonGold else TextPrimary,
                                    fontFamily = disp,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                                if (hud.endlessBestM > 0) {
                                    Text(
                                        text = "/ ${hud.endlessBestM}m",
                                        color = TextMuted,
                                        fontFamily = disp,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    } else {
                        val isAhead = hud.bestTimeSec > 0f && hud.elapsedSec <= hud.bestTimeSec
                        Surface(
                            color = ArenaSurface.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (hud.bestTimeSec > 0f) (if (isAhead) NeonEmerald else NeonCoral).copy(alpha = 0.55f) else Color(0xFF2B3B75))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = text.time, tint = if (isAhead) NeonEmerald else TextSecondary, modifier = Modifier.size(12.dp))
                                Text(
                                    text = formatTimeSec(hud.elapsedSec),
                                    color = if (hud.bestTimeSec > 0f && isAhead) NeonEmerald else TextPrimary,
                                    fontFamily = disp,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            if (hud.bestTimeSec > 0f) {
                                    Text(
                                        text = "/ ${formatTimeSec(hud.bestTimeSec)}",
                                        color = TextMuted,
                                        fontFamily = disp,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }

                    // Active Shield Indicator
                    if (hud.hasActiveShield) {
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonEmerald)
                        ) {
                            Icon(Icons.Rounded.Shield, text.shieldBoost, tint = NeonEmerald, modifier = Modifier.padding(5.dp).size(14.dp))
                        }
                    }

                    // Live Combo Multiplier Badge
                    if (hud.comboCount >= 2) {
                        Surface(
                            color = NeonMagenta.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonMagenta)
                        ) {
                            Text(
                                text = "×${hud.comboCount}",
                                color = NeonMagenta,
                                fontFamily = disp,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Music, SFX, Pause
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleMusic, modifier = Modifier.testTag("hud_music_button")) {
                        Surface(
                            color = ArenaSurface.copy(alpha = 0.8f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFF2B3B75))
                        ) {
                            Icon(
                                imageVector = if (settings.musicMuted) Icons.Rounded.MusicOff else Icons.Rounded.MusicNote,
                                contentDescription = text.musicLabel,
                                tint = if (settings.musicMuted) TextMuted else NeonMagenta,
                                modifier = Modifier.padding(7.dp).size(17.dp)
                            )
                        }
                    }
                    IconButton(onClick = onToggleSfx, modifier = Modifier.testTag("hud_mute_button")) {
                        Surface(
                            color = ArenaSurface.copy(alpha = 0.8f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFF2B3B75))
                        ) {
                            Icon(
                                imageVector = if (settings.sfxMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = text.sfxLabel,
                                tint = if (settings.sfxMuted) TextMuted else NeonCyan,
                                modifier = Modifier.padding(7.dp).size(17.dp)
                            )
                        }
                    }
                    IconButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                        Surface(
                            color = ArenaSurfaceElevated.copy(alpha = 0.88f),
                            shape = CircleShape,
                            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.55f))
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = TextPrimary, modifier = Modifier.padding(7.dp).size(19.dp))
                        }
                    }
                }
            }

            // Boss Health Bar (Level 8)
            AnimatedVisibility(visible = hud.bossHp > 0, enter = fadeIn(), exit = fadeOut()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text.bossTitle, color = NeonCrimson, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(hud.bossMaxHp) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (idx < hud.bossHp) NeonCrimson else Color(0xFF34101B))
                                    .border(1.dp, Color(0xFFFF8BA4), RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // Subtle contextual onboarding hint badge + live Achievement Toast
            val toastAch = hud.achievementToast
            AnimatedVisibility(visible = toastAch != null, enter = fadeIn(), exit = fadeOut()) {
                if (toastAch != null) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            color = ArenaSurfaceElevated.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.4.dp, NeonGold.copy(alpha = 0.85f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = NeonGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${text.achievementUnlocked}: ${if (text.isRtl) toastAch.titleFa else toastAch.titleEn}",
                                    color = NeonGold,
                                    fontFamily = disp,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            val hintText = when {
                toastAch != null -> null
                hud.bossDefeatedBanner -> text.bossDefeated
                hud.checkpointBannerVisible -> text.checkpointSaved
                hud.playMode == GamePlayMode.STORY && hud.elapsedSec < 4.5f && hud.levelNumber == 1 -> text.hintMoveJump
                hud.playMode == GamePlayMode.STORY && hud.elapsedSec < 4.5f && hud.levelNumber == 3 -> text.hintDoubleJump
                hud.playMode == GamePlayMode.STORY && hud.elapsedSec < 4.5f && hud.levelNumber == 5 -> text.hintDash
                hud.playMode == GamePlayMode.STORY && hud.elapsedSec < 5.5f && (hud.levelNumber == 8 || hud.levelNumber == 15) -> text.hintBoss
                hud.playMode == GamePlayMode.STORY && hud.elapsedSec < 5.0f && hud.levelNumber == 9 -> text.hintWallJump
                else -> null
            }
            AnimatedVisibility(visible = hintText != null, enter = fadeIn(), exit = fadeOut()) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                    Surface(
                        color = ArenaSurfaceElevated.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (hud.checkpointBannerVisible || hud.bossDefeatedBanner) NeonEmerald else NeonCyan.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = hintText ?: "",
                            color = if (hud.checkpointBannerVisible || hud.bossDefeatedBanner) NeonEmerald else TextPrimary,
                            fontFamily = disp,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // ── Bottom Multi-Touch Controls (Customizable Size & Opacity!) ─────
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .alpha(btnAlpha + 0.25f)
            ) {
                val moveW = (74f * btnScale).dp
                val moveH = (68f * btnScale).dp
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .testTag("move_pad")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    var l = false
                                    var r = false
                                    var anyDown = false
                                    for (change in event.changes) {
                                        if (change.pressed) {
                                            anyDown = true
                                            val x = change.position.x
                                            if (x < w * 0.48f) l = true
                                            else if (x > w * 0.52f) r = true
                                            change.consume()
                                        }
                                    }
                                    if (l != leftPressed || r != rightPressed) {
                                        leftPressed = l
                                        rightPressed = r
                                        onMoveInput(l, r)
                                    }
                                    if (!anyDown) break
                                }
                                leftPressed = false
                                rightPressed = false
                                onMoveInput(false, false)
                            }
                        }
                ) {
                    TouchBtn(leftPressed, NeonCyan, btnAlpha, false, Modifier.size(moveW, moveH)) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, text.left, tint = if (leftPressed) VoidMidnight else NeonCyan, modifier = Modifier.size((38f * btnScale).dp))
                    }
                    TouchBtn(rightPressed, NeonCyan, btnAlpha, false, Modifier.size(moveW, moveH)) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, text.right, tint = if (rightPressed) VoidMidnight else NeonCyan, modifier = Modifier.size((38f * btnScale).dp))
                    }
                }

                // Right cluster: DASH (from Level 5+) + JUMP
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    if (hud.dashEnabled) {
                        val dashAccent = if (hud.dashReady) NeonGold else TextMuted
                        Box(
                            modifier = Modifier
                                .testTag("dash_button")
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val down = event.changes.any { it.pressed }
                                            for (c in event.changes) if (c.pressed) c.consume()
                                            if (down != dashPressed) {
                                                dashPressed = down
                                                onDashInput(down)
                                            }
                                            if (!down) break
                                        }
                                        dashPressed = false
                                        onDashInput(false)
                                    }
                                }
                        ) {
                            TouchBtn(dashPressed, dashAccent, btnAlpha, true, Modifier.size((66f * btnScale).dp)) {
                                Icon(Icons.Rounded.Bolt, text.dash, tint = if (dashPressed) VoidMidnight else dashAccent, modifier = Modifier.size((28f * btnScale).dp))
                            }
                        }
                    }

                    val jumpAccent = if (hud.doubleJumpEnabled) NeonMagenta else NeonEmerald
                    Box(
                        modifier = Modifier
                            .testTag("jump_button")
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val down = event.changes.any { it.pressed }
                                        for (c in event.changes) if (c.pressed) c.consume()
                                        if (down != jumpPressed) {
                                            jumpPressed = down
                                            onJumpInput(down)
                                        }
                                        if (!down) break
                                    }
                                    jumpPressed = false
                                    onJumpInput(false)
                                }
                            }
                    ) {
                        TouchBtn(jumpPressed, jumpAccent, btnAlpha, true, Modifier.size((84f * btnScale).dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.ArrowUpward, text.jump, tint = if (jumpPressed) VoidMidnight else jumpAccent, modifier = Modifier.size((32f * btnScale).dp))
                                if (hud.doubleJumpEnabled) {
                                    Text("2×", color = if (jumpPressed) VoidMidnight else jumpAccent, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TouchBtn(
    active: Boolean,
    accent: Color,
    opacity: Float,
    isCircle: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(18.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(if (active) accent.copy(alpha = 0.88f) else VoidMidnight.copy(alpha = opacity.coerceIn(0.25f, 0.75f)))
            .border(if (active) 2.4.dp else 1.8.dp, if (active) Color.White else accent.copy(alpha = 0.6f), shape)
    ) { content() }
}

// ── Main Menu Overlay ──────────────────────────────────────────────────────
@Composable
fun MainMenuOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    settings: ControlSettings,
    onPlay: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenEndless: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val body = bodyFont(text.isRtl)
    val skinColor = Color(settings.selectedSkin.bodyColorArgb)
    val hasClaimableMission = !hud.dailyStreakClaimed || hud.dailyMissions.any { it.completed && !it.claimed }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidMidnight.copy(alpha = 0.45f), VoidMidnight.copy(alpha = 0.72f))))
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        // Top-Start: Core Wallet + Shop shortcut
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WalletPill(hud.walletCores, disp)
            Surface(
                color = ArenaSurfaceElevated.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, NeonGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("menu_shop_button")
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(color = NeonGold), onClick = onOpenShop)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.ShoppingBag, text.shop, tint = NeonGold, modifier = Modifier.size(16.dp))
                    Text(text.shop, color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }

        // Top-End: Language & Settings
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = ArenaSurfaceElevated.copy(alpha = 0.86f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .testTag("language_button")
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(color = NeonCyan), onClick = onToggleLanguage)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                    Text(text.languageBadge, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("settings_button")) {
                Surface(
                    color = ArenaSurfaceElevated.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, skinColor.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = text.settings, tint = skinColor, modifier = Modifier.padding(10.dp).size(20.dp))
                }
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center).widthIn(max = 600.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = ArenaSurfaceElevated.copy(alpha = 0.84f),
                shape = CircleShape,
                border = BorderStroke(2.dp, skinColor.copy(alpha = 0.82f))
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = skinColor, modifier = Modifier.padding(11.dp).size(22.dp))
            }

            Spacer(Modifier.height(6.dp))
            Text(text.title, color = TextPrimary, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = if (text.isRtl) 33.sp else 31.sp, letterSpacing = if (text.isRtl) 0.sp else 2.4.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(3.dp))
            Text(text.subtitle, color = skinColor.copy(alpha = 0.9f), fontFamily = body, fontSize = 11.5.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = skinColor, contentColor = VoidMidnight),
                    modifier = Modifier.height(50.dp).widthIn(min = 160.dp).testTag("play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.play, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }

                OutlinedButton(
                    onClick = onOpenLevels,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, NeonMagenta.copy(alpha = 0.75f)),
                    modifier = Modifier.height(50.dp).widthIn(min = 160.dp).testTag("levels_button")
                ) {
                    Icon(Icons.Rounded.GridView, null, tint = NeonMagenta, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.levels, color = NeonMagenta, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Mode Pills: Missions, Endless, Daily, Editor, Badges
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                ModePillButton(
                    label = text.missions,
                    icon = Icons.Rounded.TaskAlt,
                    accent = NeonEmerald,
                    tag = "menu_missions_button",
                    isRtl = text.isRtl,
                    badgeDot = hasClaimableMission,
                    onClick = onOpenMissions
                )
                ModePillButton(text.endless, Icons.Rounded.DirectionsRun, NeonViolet, "menu_endless_button", text.isRtl, false, onOpenEndless)
                ModePillButton(text.daily, Icons.Rounded.CalendarToday, NeonCyan, "menu_daily_button", text.isRtl, false, onOpenDaily)
                ModePillButton(text.editor, Icons.Rounded.Edit, NeonCoral, "menu_editor_button", text.isRtl, false, onOpenEditor)
                ModePillButton(text.achievements, Icons.Rounded.EmojiEvents, NeonGold, "menu_achievements_button", text.isRtl, false, onOpenAchievements)
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = ArenaSurfaceElevated.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = NeonGold, modifier = Modifier.size(15.dp))
                        Text("${hud.totalStars} / ${LevelData.levels.size * 3}", color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
                Surface(
                    color = ArenaSurfaceElevated.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = NeonViolet, modifier = Modifier.size(14.dp))
                        Text("${hud.unlockedAchievements.size} / ${AchievementId.entries.size}", color = NeonViolet, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    isRtl: Boolean,
    badgeDot: Boolean = false,
    onClick: () -> Unit
) {
    Box {
        Surface(
            color = ArenaSurfaceElevated.copy(alpha = 0.86f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .height(48.dp)
                .testTag(tag)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(color = accent), onClick = onClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 11.dp)
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
                Text(label, color = TextPrimary, fontFamily = displayFont(isRtl), fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
            }
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(NeonGold)
            )
        }
    }
}

// ── Level Select Screen (World 1: 1–8, World 2: 9–15, Secret Level 16) ────
@Composable
fun LevelSelectOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val world1 = remember(hud.levelProgressList) { hud.levelProgressList.filter { it.world == 1 && !it.isSecret } }
    val world2 = remember(hud.levelProgressList) { hud.levelProgressList.filter { it.world == 2 && !it.isSecret } }
    val secretLevels = remember(hud.levelProgressList) { hud.levelProgressList.filter { it.isSecret } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidMidnight.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("level_select_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, text.menu, tint = TextPrimary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(text.levels, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                }
                Surface(
                    color = ArenaSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = NeonGold, modifier = Modifier.size(15.dp))
                        Text("${hud.totalStars}/${LevelData.levels.size * 3}", color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(4) }) {
                    WorldHeader(text.world1, NeonCyan, disp)
                }
                items(world1, key = { it.levelNumber }) { progress ->
                    val def = LevelData.levels[progress.levelNumber - 1]
                    LevelCard(
                        progress = progress,
                        totalStars = hud.totalStars,
                        levelName = if (text.isRtl) def.nameFa else def.nameEn,
                        accent = Color(def.accentColorArgb),
                        doubleJump = def.doubleJumpEnabled,
                        dash = def.dashEnabled,
                        text = text,
                        onClick = { if (progress.unlocked) onSelectLevel(progress.levelNumber) }
                    )
                }
                item(span = { GridItemSpan(4) }) {
                    WorldHeader(text.world2, NeonMagenta, disp, modifier = Modifier.padding(top = 6.dp))
                }
                items(world2, key = { it.levelNumber }) { progress ->
                    val def = LevelData.levels[progress.levelNumber - 1]
                    LevelCard(
                        progress = progress,
                        totalStars = hud.totalStars,
                        levelName = if (text.isRtl) def.nameFa else def.nameEn,
                        accent = Color(def.accentColorArgb),
                        doubleJump = def.doubleJumpEnabled,
                        dash = def.dashEnabled,
                        text = text,
                        onClick = { if (progress.unlocked) onSelectLevel(progress.levelNumber) }
                    )
                }
                if (secretLevels.isNotEmpty()) {
                    item(span = { GridItemSpan(4) }) {
                        WorldHeader("★ ${text.secretLabel}", NeonGold, disp, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(secretLevels, key = { it.levelNumber }, span = { GridItemSpan(2) }) { progress ->
                        val def = LevelData.levels[progress.levelNumber - 1]
                        LevelCard(
                            progress = progress,
                            totalStars = hud.totalStars,
                            levelName = if (text.isRtl) def.nameFa else def.nameEn,
                            accent = Color(def.accentColorArgb),
                            doubleJump = def.doubleJumpEnabled,
                            dash = def.dashEnabled,
                            text = text,
                            onClick = { if (progress.unlocked) onSelectLevel(progress.levelNumber) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldHeader(
    title: String,
    color: Color,
    font: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(width = 4.dp, height = 14.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(title, color = color, fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
    }
}

@Composable
private fun LevelCard(
    progress: LevelProgress,
    totalStars: Int,
    levelName: String,
    accent: Color,
    doubleJump: Boolean,
    dash: Boolean,
    text: LocalizedText,
    onClick: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val body = bodyFont(text.isRtl)
    val borderCol = when {
        progress.isSecret && progress.unlocked -> NeonGold
        progress.unlocked -> accent.copy(alpha = 0.72f)
        else -> Color(0xFF283359)
    }

    Surface(
        color = if (progress.unlocked) ArenaSurfaceElevated.copy(alpha = 0.94f) else ArenaSurface.copy(alpha = 0.6f),
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(if (progress.isSecret) 1.8.dp else 1.3.dp, borderCol),
        modifier = Modifier
            .height(82.dp)
            .testTag("level_card_${progress.levelNumber}")
            .clickable(enabled = progress.unlocked, interactionSource = remember { MutableInteractionSource() }, indication = ripple(color = accent), onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            if (!progress.unlocked) {
                Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Lock, text.locked, tint = if (progress.isSecret) NeonGold.copy(alpha = 0.7f) else TextMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (progress.isSecret) "$totalStars/${GameConfig.SECRET_LEVEL_STARS_REQUIRED} ★" else "${text.levelWord} ${progress.levelNumber}",
                        color = if (progress.isSecret) NeonGold else TextMuted,
                        fontFamily = disp,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (progress.isSecret) "★ ${progress.levelNumber}" else progress.levelNumber.toString().padStart(2, '0'),
                            color = accent,
                            fontFamily = disp,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (doubleJump) Text("2×", color = NeonMagenta, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 8.5.sp)
                            if (dash) Text("⚡", color = NeonGold, fontSize = 8.5.sp)
                        }
                    }

                    Text(levelName, color = TextPrimary, fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            repeat(3) { sIdx ->
                                Icon(
                                    imageVector = if (sIdx < progress.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = null,
                                    tint = if (sIdx < progress.stars) NeonGold else TextMuted.copy(alpha = 0.45f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = if (progress.bestTimeSec > 0f) formatTimeSec(progress.bestTimeSec) else "—",
                            color = TextSecondary,
                            fontFamily = disp,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}

// ── Settings & Robot Skins Modal ───────────────────────────────────────────
@Composable
fun SettingsModal(
    settings: ControlSettings,
    totalStars: Int,
    ownedSkinIds: Set<String>,
    text: LocalizedText,
    onToggleSfx: () -> Unit,
    onToggleMusic: () -> Unit,
    onChangeButtonScale: (Float) -> Unit,
    onChangeButtonAlpha: (Float) -> Unit,
    onSelectSkin: (RobotSkin) -> Unit,
    onClose: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val body = bodyFont(text.isRtl)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidMidnight.copy(alpha = 0.80f))
            .safeDrawingPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ArenaSurface.copy(alpha = 0.97f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.6f)),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text.settings, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = if (settings.sfxMuted) ArenaSurfaceElevated else NeonCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (settings.sfxMuted) TextMuted else NeonCyan),
                            modifier = Modifier.clickable(onClick = onToggleSfx).testTag("settings_sfx_toggle")
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(if (settings.sfxMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, null, tint = if (settings.sfxMuted) TextMuted else NeonCyan, modifier = Modifier.size(16.dp))
                                Text(text.sfxLabel, color = TextPrimary, fontFamily = body, fontSize = 11.sp)
                            }
                        }
                        Surface(
                            color = if (settings.musicMuted) ArenaSurfaceElevated else NeonMagenta.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (settings.musicMuted) TextMuted else NeonMagenta),
                            modifier = Modifier.clickable(onClick = onToggleMusic).testTag("settings_music_toggle")
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(if (settings.musicMuted) Icons.Rounded.MusicOff else Icons.Rounded.MusicNote, null, tint = if (settings.musicMuted) TextMuted else NeonMagenta, modifier = Modifier.size(16.dp))
                                Text(text.musicLabel, color = TextPrimary, fontFamily = body, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Sliders side-by-side in landscape
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${text.buttonSizeLabel}: ${(settings.buttonScale * 100).toInt()}%", color = TextSecondary, fontFamily = body, fontSize = 11.sp)
                        Slider(
                            value = settings.buttonScale,
                            onValueChange = onChangeButtonScale,
                            valueRange = 0.8f..1.25f,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${text.buttonOpacityLabel}: ${(settings.buttonAlpha * 100).toInt()}%", color = TextSecondary, fontFamily = body, fontSize = 11.sp)
                        Slider(
                            value = settings.buttonAlpha,
                            onValueChange = onChangeButtonAlpha,
                            valueRange = 0.25f..0.85f,
                            colors = SliderDefaults.colors(thumbColor = NeonMagenta, activeTrackColor = NeonMagenta)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("${text.robotSkinsLabel} ($totalStars ★)", color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RobotSkin.entries.forEach { skin ->
                        val unlocked = skin.id in ownedSkinIds || totalStars >= skin.starsRequired
                        val selected = settings.selectedSkin == skin
                        val bodyCol = Color(skin.bodyColorArgb)
                        Surface(
                            color = if (selected) bodyCol.copy(alpha = 0.22f) else ArenaSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) bodyCol else if (unlocked) bodyCol.copy(alpha = 0.5f) else Color(0xFF2B355B)),
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .clickable(enabled = unlocked, onClick = { onSelectSkin(skin) })
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(24.dp).clip(CircleShape).background(if (unlocked) bodyCol else Color(0xFF2B3354))
                                ) {
                                    when {
                                        !unlocked -> Icon(Icons.Rounded.Lock, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                                        selected -> Icon(Icons.Rounded.Check, null, tint = VoidMidnight, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = if (unlocked) (if (text.isRtl) skin.nameFa else skin.nameEn.substringBefore(' ')) else "${skin.starsRequired}★",
                                    color = if (unlocked) TextPrimary else NeonGold,
                                    fontFamily = body,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidMidnight),
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("settings_close_button")
                ) {
                    Text(text.close, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

// ── Pause Overlay ──────────────────────────────────────────────────────────
@Composable
fun PauseOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onLevels: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    Box(
        modifier = Modifier.fillMaxSize().background(VoidMidnight.copy(alpha = 0.72f)).safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ArenaSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.55f)),
            modifier = Modifier.widthIn(max = 380.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text.paused, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Spacer(Modifier.height(4.dp))
                val pauseSubtitle = when (hud.playMode) {
                    GamePlayMode.ENDLESS -> "${text.endless} • ${hud.endlessDistanceM}m"
                    GamePlayMode.DAILY -> "${text.dailyTitle} • ${hud.dailyDateLabel}"
                    GamePlayMode.CUSTOM -> text.editorTitle
                    GamePlayMode.STORY -> "${text.levelWord} ${hud.levelNumber} • ${if (text.isRtl) hud.levelNameFa else hud.levelNameEn}"
                }
                Text(pauseSubtitle, color = TextSecondary, fontFamily = bodyFont(text.isRtl), fontSize = 12.sp)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidMidnight),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.resume, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRestart, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.65f)), modifier = Modifier.weight(1f).height(46.dp).testTag("restart_button")) {
                        Icon(Icons.Rounded.Refresh, null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(text.restart, color = NeonMagenta, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onSettings, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.65f)), modifier = Modifier.weight(1f).height(46.dp).testTag("pause_settings_button")) {
                        Icon(Icons.Rounded.Settings, null, tint = NeonGold, modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(onClick = onLevels, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0xFF334580)), modifier = Modifier.weight(1f).height(46.dp).testTag("pause_levels_button")) {
                        Icon(Icons.Rounded.GridView, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// ── Level Complete Overlay ─────────────────────────────────────────────────
@Composable
fun LevelCompleteOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onLevels: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    Box(
        modifier = Modifier.fillMaxSize().background(VoidMidnight.copy(alpha = 0.78f)).safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ArenaSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.6.dp, NeonGold.copy(alpha = 0.75f)),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val completeTitle = when {
                    hud.playMode == GamePlayMode.DAILY -> text.dailyTitle
                    hud.playMode == GamePlayMode.CUSTOM -> text.levelComplete
                    hud.isLastStoryLevel || hud.isSecretLevel -> text.allCleared
                    else -> text.levelComplete
                }
                Text(
                    text = completeTitle,
                    color = NeonEmerald,
                    fontFamily = disp,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { idx ->
                        val earned = idx < hud.earnedStars
                        Icon(
                            imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (earned) NeonGold else TextMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(if (idx == 1) 42.dp else 34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MiniStat(text.cores, "${hud.coinsCollected}/${hud.coinsTotal}", NeonGold, text.isRtl)
                    MiniStat(text.time, formatTimeSec(hud.elapsedSec), NeonCyan, text.isRtl)
                    MiniStat(text.parTime, formatTimeSec(hud.parTimeSec), NeonMagenta, text.isRtl)
                }

                if (hud.lastBonusCoresEarned > 0) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = NeonGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.7f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Diamond, null, tint = NeonGold, modifier = Modifier.size(13.dp))
                            Text("+${hud.lastBonusCoresEarned} ${text.bonusCores}", color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                val unlockNotice = if (hud.playMode == GamePlayMode.STORY) {
                    when (hud.levelNumber) {
                        GameConfig.DOUBLE_JUMP_UNLOCK_LEVEL - 1 -> "${text.doubleJumpUnlocked} → ${text.levelWord} ${GameConfig.DOUBLE_JUMP_UNLOCK_LEVEL}"
                        GameConfig.DASH_UNLOCK_LEVEL - 1 -> "${text.dashUnlocked} → ${text.levelWord} ${GameConfig.DASH_UNLOCK_LEVEL}"
                        else -> null
                    }
                } else null
                if (unlockNotice != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(color = NeonMagenta.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f))) {
                        Text(unlockNotice, color = NeonMagenta, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)), modifier = Modifier.weight(1f).height(48.dp).testTag("complete_retry_button")) {
                        Icon(Icons.Rounded.Refresh, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(text.restart, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    when {
                        hud.playMode == GamePlayMode.DAILY -> {
                            Button(onClick = onLevels, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = VoidMidnight), modifier = Modifier.weight(1.3f).height(48.dp).testTag("complete_daily_button")) {
                                Icon(Icons.Rounded.CalendarToday, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(text.daily, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                        hud.playMode == GamePlayMode.CUSTOM -> {
                            Button(onClick = onLevels, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = VoidMidnight), modifier = Modifier.weight(1.3f).height(48.dp).testTag("complete_editor_button")) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(text.editor, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                        !hud.isSecretLevel && (!hud.isLastStoryLevel || hud.secretUnlocked) -> {
                            Button(onClick = onNextLevel, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = if (hud.isLastStoryLevel) NeonGold else NeonCyan, contentColor = VoidMidnight), modifier = Modifier.weight(1.3f).height(48.dp).testTag("next_level_button")) {
                                Text(if (hud.isLastStoryLevel) text.secretLabel else text.nextLevel, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            }
                        }
                        else -> {
                            Button(onClick = onLevels, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = VoidMidnight), modifier = Modifier.weight(1.3f).height(48.dp).testTag("complete_levels_button")) {
                                Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(text.levels, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, isRtl: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontFamily = displayFont(isRtl), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(label, color = TextMuted, fontFamily = bodyFont(isRtl), fontSize = 10.sp)
    }
}
