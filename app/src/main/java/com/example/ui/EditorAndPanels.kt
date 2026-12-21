package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AchievementId
import com.example.game.DailyAndEndlessGenerator
import com.example.game.GameConfig
import com.example.game.HudSnapshot
import com.example.game.LocalizedText
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidMidnight
import com.example.ui.theme.bodyFont
import com.example.ui.theme.displayFont

// ── Achievements Screen ────────────────────────────────────────────────────
@Composable
fun AchievementsOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    onBack: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val body = bodyFont(text.isRtl)
    val unlocked = hud.unlockedAchievements

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidMidnight.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("achievements_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, text.menu, tint = TextPrimary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(text.achievements, color = NeonGold, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                }
                Surface(
                    color = ArenaSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${unlocked.size} / ${AchievementId.entries.size}",
                        color = NeonGold,
                        fontFamily = disp,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(AchievementId.entries) { ach ->
                    val isDone = ach in unlocked
                    Surface(
                        color = if (isDone) ArenaSurfaceElevated.copy(alpha = 0.96f) else ArenaSurface.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, if (isDone) NeonGold.copy(alpha = 0.78f) else Color(0xFF283359))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) NeonGold.copy(alpha = 0.2f) else Color(0xFF1A2242))
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isDone) NeonGold else TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (text.isRtl) ach.titleFa else ach.titleEn,
                                    color = if (isDone) TextPrimary else TextMuted,
                                    fontFamily = disp,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (text.isRtl) ach.descFa else ach.descEn,
                                    color = TextSecondary.copy(alpha = if (isDone) 0.9f else 0.55f),
                                    fontFamily = body,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isDone) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Daily Challenge Hub & Local Top-5 Leaderboard ──────────────────────────
@Composable
fun DailyHubOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    onPlayDaily: () -> Unit,
    onBack: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val body = bodyFont(text.isRtl)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidMidnight.copy(alpha = 0.86f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ArenaSurface.copy(alpha = 0.97f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, NeonEmerald.copy(alpha = 0.65f)),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("daily_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, text.menu, tint = TextPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CalendarToday, null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                        Text(text.dailyTitle, color = NeonEmerald, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    }
                    Spacer(Modifier.width(48.dp))
                }

                Text(hud.dailyDateLabel, color = TextSecondary, fontFamily = disp, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))

                Surface(
                    color = ArenaSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text.dailyLeaderboard, color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        if (hud.dailyTopTimes.isEmpty()) {
                            Text(text.noRunsYet, color = TextMuted, fontFamily = body, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                        } else {
                            hud.dailyTopTimes.forEachIndexed { idx, timeSec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("#${idx + 1}", color = if (idx == 0) NeonGold else TextSecondary, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(formatTimeSec(timeSec), color = if (idx == 0) NeonEmerald else TextPrimary, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onPlayDaily,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = VoidMidnight),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("daily_play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.playDaily, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}

// ── Endless Runner Game Over Overlay ───────────────────────────────────────
@Composable
fun EndlessOverOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val isNewBest = hud.endlessDistanceM > 0 && hud.endlessDistanceM >= hud.endlessBestM
    Box(
        modifier = Modifier.fillMaxSize().background(VoidMidnight.copy(alpha = 0.80f)).safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ArenaSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, if (isNewBest) NeonGold else NeonCyan.copy(alpha = 0.65f)),
            modifier = Modifier.widthIn(max = 380.dp)
        ) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.DirectionsRun, null, tint = NeonCyan, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(4.dp))
                Text(text.endlessOver, color = NeonCrimson, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                if (isNewBest) {
                    Spacer(Modifier.height(6.dp))
                    Text(text.newBest, color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${hud.endlessDistanceM}m", color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                        Text(text.distance, color = TextMuted, fontFamily = bodyFont(text.isRtl), fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${hud.endlessBestM}m", color = NeonGold, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                        Text(text.best, color = TextMuted, fontFamily = bodyFont(text.isRtl), fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${hud.coinsCollected}", color = NeonEmerald, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                        Text(text.cores, color = TextMuted, fontFamily = bodyFont(text.isRtl), fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onMenu, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(text.menu, color = TextSecondary, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidMidnight),
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("endless_retry_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(text.restart, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ── Touch-Friendly Tile Level Editor ───────────────────────────────────────
private data class EditorBrush(val char: Char, val label: String, val color: Color)

@Composable
fun LevelEditorOverlay(
    initialMap: List<String>,
    text: LocalizedText,
    onSave: (List<String>) -> Unit,
    onTestPlay: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val clipboard = LocalClipboardManager.current
    val grid = remember(initialMap) {
        mutableStateListOf<CharArray>().apply {
            for (r in 0 until GameConfig.EDITOR_ROWS) {
                val src = initialMap.getOrNull(r) ?: ""
                add(CharArray(GameConfig.EDITOR_COLS) { c -> if (c < src.length) src[c] else ' ' })
            }
        }
    }
    var selectedBrush by remember { mutableStateOf('#') }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val brushes = remember {
        listOf(
            EditorBrush('#', "#", NeonCyan),
            EditorBrush('^', "^", NeonCrimson),
            EditorBrush('o', "o", NeonGold),
            EditorBrush('E', "E", NeonCoral),
            EditorBrush('F', "F", NeonLime),
            EditorBrush('B', "B", NeonEmerald),
            EditorBrush('D', "D", Color(0xFFFFA94D)),
            EditorBrush('L', "L", NeonMagenta),
            EditorBrush('M', "M", NeonViolet),
            EditorBrush('C', "C", NeonEmerald),
            EditorBrush('P', "P", NeonCyan),
            EditorBrush('X', "X", NeonMagenta),
            EditorBrush(' ', "✕", TextMuted)
        )
    }

    fun exportLines(): List<String> = grid.map { String(it) }

    fun paintCell(r: Int, c: Int) {
        // Ensure unique P and X markers so player always has a valid start & portal
        if (selectedBrush == 'P' || selectedBrush == 'X') {
            for (rr in 0 until GameConfig.EDITOR_ROWS) {
                for (cc in 0 until GameConfig.EDITOR_COLS) {
                    if (grid[rr][cc] == selectedBrush) grid[rr][cc] = ' '
                }
            }
        }
        val copy = grid[r].copyOf()
        copy[c] = selectedBrush
        grid[r] = copy
        statusMsg = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidMidnight.copy(alpha = 0.94f))
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, text.menu, tint = TextPrimary)
                    }
                    Text(text.editorTitle, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    if (statusMsg != null) {
                        Spacer(Modifier.width(10.dp))
                        Text(statusMsg ?: "", color = NeonEmerald, fontFamily = bodyFont(text.isRtl), fontSize = 11.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(exportLines().joinToString("\n")))
                        statusMsg = text.editorCopiedMsg
                    }) {
                        Icon(Icons.Rounded.ContentCopy, text.editorCopy, tint = TextSecondary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = {
                        val starter = DailyAndEndlessGenerator.createStarterCustomMap()
                        for (r in 0 until GameConfig.EDITOR_ROWS) {
                            val src = starter[r]
                            grid[r] = CharArray(GameConfig.EDITOR_COLS) { c -> src[c] }
                        }
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, text.editorClear, tint = NeonCoral, modifier = Modifier.size(20.dp))
                    }
                    OutlinedButton(
                        onClick = { onSave(exportLines()); statusMsg = text.editorSavedMsg },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Rounded.Save, null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(text.editorSave, color = NeonEmerald, fontFamily = disp, fontSize = 11.sp)
                    }
                    Button(
                        onClick = { onTestPlay(exportLines()) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidMidnight),
                        modifier = Modifier.height(40.dp).testTag("editor_play_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(text.editorPlay, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Tile Palette Bar
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                brushes.forEach { b ->
                    val selected = selectedBrush == b.char
                    Surface(
                        color = if (selected) b.color.copy(alpha = 0.28f) else ArenaSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) b.color else Color(0xFF283359)),
                        modifier = Modifier.size(width = 40.dp, height = 34.dp).clickable { selectedBrush = b.char }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(b.label, color = b.color, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Scrollable Paint Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF070A18))
                    .border(1.dp, Color(0xFF243266), RoundedCornerShape(10.dp))
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    for (r in 0 until GameConfig.EDITOR_ROWS) {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            val rowChars = grid[r]
                            for (c in 0 until GameConfig.EDITOR_COLS) {
                                val ch = rowChars[c]
                                val cellColor = when (ch) {
                                    '#' -> Color(0xFF1A2A5E)
                                    '^' -> NeonCrimson.copy(alpha = 0.7f)
                                    'o' -> NeonGold.copy(alpha = 0.8f)
                                    'E' -> NeonCoral.copy(alpha = 0.8f)
                                    'F' -> NeonLime.copy(alpha = 0.8f)
                                    'B' -> NeonEmerald.copy(alpha = 0.8f)
                                    'D' -> Color(0xFFFFA94D).copy(alpha = 0.75f)
                                    'L' -> NeonMagenta.copy(alpha = 0.75f)
                                    'M' -> NeonViolet.copy(alpha = 0.8f)
                                    'C' -> NeonEmerald.copy(alpha = 0.65f)
                                    'P' -> NeonCyan
                                    'X' -> NeonMagenta
                                    else -> Color(0xFF0E142B)
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(cellColor)
                                        .clickable { paintCell(r, c) }
                                ) {
                                    if (ch != ' ' && ch != '#') {
                                        Text(ch.toString(), color = VoidMidnight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
