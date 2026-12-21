package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ControlSettings
import com.example.game.GameConfig
import com.example.game.HudSnapshot
import com.example.game.LocalizedText
import com.example.game.MissionId
import com.example.game.RobotSkin
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidMidnight
import com.example.ui.theme.bodyFont
import com.example.ui.theme.displayFont

// ── Daily Login Streak + 3 Daily Missions Overlay ──────────────────────────
@Composable
fun MissionsOverlay(
    hud: HudSnapshot,
    text: LocalizedText,
    onClaimStreak: () -> Unit,
    onClaimMission: (MissionId) -> Unit,
    onBack: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val body = bodyFont(text.isRtl)
    val rewards = remember { listOf(10, 15, 20, 25, 30, 40, 55) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidMidnight.copy(alpha = 0.90f))
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("missions_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, text.menu, tint = TextPrimary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.TaskAlt, null, tint = NeonEmerald, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.missions, color = NeonEmerald, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                }
                WalletPill(hud.walletCores, disp)
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Daily Streak Card (Day 1..7)
                Surface(
                    color = ArenaSurfaceElevated.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.4.dp, NeonGold.copy(alpha = if (!hud.dailyStreakClaimed) 0.85f else 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CardGiftcard, null, tint = NeonGold, modifier = Modifier.size(18.dp))
                                Text(text.dailyStreakTitle, color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Button(
                                onClick = onClaimStreak,
                                enabled = !hud.dailyStreakClaimed,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonGold,
                                    contentColor = VoidMidnight,
                                    disabledContainerColor = ArenaSurface,
                                    disabledContentColor = TextMuted
                                ),
                                modifier = Modifier.height(40.dp).testTag("claim_streak_button")
                            ) {
                                Text(
                                    text = if (hud.dailyStreakClaimed) text.claimed else text.claim,
                                    fontFamily = disp,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rewards.forEachIndexed { idx, amount ->
                                val day = idx + 1
                                val nextDay = if (hud.dailyStreakDay in 1..6) hud.dailyStreakDay + 1 else 1
                                val isCurrent = !hud.dailyStreakClaimed && day == nextDay
                                val isDone = if (hud.dailyStreakClaimed) day <= hud.dailyStreakDay else (hud.dailyStreakDay in 1..6 && day <= hud.dailyStreakDay)
                                Surface(
                                    color = when {
                                        isCurrent -> NeonGold.copy(alpha = 0.24f)
                                        isDone -> NeonEmerald.copy(alpha = 0.16f)
                                        else -> ArenaSurface
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        if (isCurrent) 1.6.dp else 1.dp,
                                        when {
                                            isCurrent -> NeonGold
                                            isDone -> NeonEmerald.copy(alpha = 0.65f)
                                            else -> Color(0xFF283359)
                                        }
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        Text("${text.dayWord} $day", color = if (isCurrent) NeonGold else TextMuted, fontFamily = disp, fontSize = 8.5.sp)
                                        Spacer(Modifier.height(2.dp))
                                        Text("+$amount", color = if (isDone) NeonEmerald else TextPrimary, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // 3 Daily Mission Cards
                hud.dailyMissions.forEach { mission ->
                    val pct = (mission.progress.toFloat() / mission.id.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Surface(
                        color = ArenaSurfaceElevated.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, if (mission.completed && !mission.claimed) NeonEmerald else Color(0xFF2A3660)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (text.isRtl) mission.id.titleFa else mission.id.titleEn,
                                        color = TextPrimary,
                                        fontFamily = body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${mission.progress}/${mission.id.target}",
                                        color = if (mission.completed) NeonEmerald else TextSecondary,
                                        fontFamily = disp,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = if (mission.completed) NeonEmerald else NeonCyan,
                                    trackColor = ArenaSurface,
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }

                            if (mission.claimed) {
                                Icon(Icons.Rounded.CheckCircle, text.claimed, tint = NeonEmerald, modifier = Modifier.size(26.dp))
                            } else {
                                Button(
                                    onClick = { onClaimMission(mission.id) },
                                    enabled = mission.completed,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonEmerald,
                                        contentColor = VoidMidnight,
                                        disabledContainerColor = ArenaSurface,
                                        disabledContentColor = NeonGold.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier.height(42.dp).testTag("claim_mission_${mission.id.name}")
                                ) {
                                    Icon(Icons.Rounded.Diamond, null, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (mission.completed) "${text.claim} +${mission.id.rewardCores}" else "+${mission.id.rewardCores}",
                                        fontFamily = disp,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── In-Game Core Shop (Boosts + Core-Unlockable Robot Skins) ───────────────
@Composable
fun ShopOverlay(
    hud: HudSnapshot,
    settings: ControlSettings,
    text: LocalizedText,
    onBuyShield: () -> Boolean,
    onBuyExtraLife: () -> Boolean,
    onBuyOrEquipSkin: (RobotSkin) -> Boolean,
    onBack: () -> Unit
) {
    val disp = displayFont(text.isRtl)
    val body = bodyFont(text.isRtl)
    var feedback by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidMidnight.copy(alpha = 0.90f))
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("shop_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, text.menu, tint = TextPrimary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.ShoppingBag, null, tint = NeonGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.shop, color = NeonGold, fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    if (feedback != null) {
                        Spacer(Modifier.width(12.dp))
                        Text(feedback ?: "", color = NeonCoral, fontFamily = body, fontSize = 11.sp)
                    }
                }
                WalletPill(hud.walletCores, disp)
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Consumable Boosts Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BoostCard(
                        title = text.shieldBoost,
                        desc = text.shieldDesc,
                        ownedCount = hud.shieldCharges,
                        cost = GameConfig.SHOP_SHIELD_COST,
                        accent = NeonEmerald,
                        icon = { Icon(Icons.Rounded.Shield, null, tint = NeonEmerald, modifier = Modifier.size(22.dp)) },
                        buyLabel = text.buyLabel,
                        isRtl = text.isRtl,
                        tag = "buy_shield_button",
                        modifier = Modifier.weight(1f),
                        onBuy = {
                            if (!onBuyShield()) feedback = text.notEnoughCores else feedback = null
                        }
                    )
                    BoostCard(
                        title = text.extraLifeBoost,
                        desc = text.extraLifeDesc,
                        ownedCount = hud.extraLifeCharges,
                        cost = GameConfig.SHOP_EXTRA_LIFE_COST,
                        accent = NeonCoral,
                        icon = { Icon(Icons.Rounded.Favorite, null, tint = NeonCoral, modifier = Modifier.size(22.dp)) },
                        buyLabel = text.buyLabel,
                        isRtl = text.isRtl,
                        tag = "buy_life_button",
                        modifier = Modifier.weight(1f),
                        onBuy = {
                            if (!onBuyExtraLife()) feedback = text.notEnoughCores else feedback = null
                        }
                    )
                }

                // Robot Skins Section
                Text(text.robotSkinsLabel, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RobotSkin.entries.forEach { skin ->
                        val unlocked = skin.id in hud.ownedSkinIds
                        val active = settings.selectedSkin == skin
                        val bodyCol = Color(skin.bodyColorArgb)
                        Surface(
                            color = if (active) bodyCol.copy(alpha = 0.22f) else ArenaSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) bodyCol else Color(0xFF2B355B)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shop_skin_${skin.id}")
                                .clickable {
                                    if (!onBuyOrEquipSkin(skin)) feedback = text.notEnoughCores else feedback = null
                                }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(28.dp).clip(CircleShape).background(bodyCol)
                                ) {
                                    if (active) Icon(Icons.Rounded.Check, null, tint = VoidMidnight, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (text.isRtl) skin.nameFa else skin.nameEn.substringBefore(' '),
                                    color = TextPrimary,
                                    fontFamily = body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(4.dp))
                                if (active) {
                                    Text(text.equippedLabel, color = NeonEmerald, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                                } else if (unlocked) {
                                    Text(text.equipLabel, color = NeonCyan, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Rounded.Diamond, null, tint = NeonGold, modifier = Modifier.size(11.dp))
                                        Text("${skin.coreCost}", color = NeonGold, fontFamily = disp, fontWeight = FontWeight.Bold, fontSize = 10.sp)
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

@Composable
private fun BoostCard(
    title: String,
    desc: String,
    ownedCount: Int,
    cost: Int,
    accent: Color,
    icon: @Composable () -> Unit,
    buyLabel: String,
    isRtl: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onBuy: () -> Unit
) {
    Surface(
        color = ArenaSurfaceElevated.copy(alpha = 0.95f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    icon()
                    Text(title, color = TextPrimary, fontFamily = displayFont(isRtl), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                if (ownedCount > 0) {
                    Surface(color = accent.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                        Text("×$ownedCount", color = accent, fontFamily = displayFont(isRtl), fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                    }
                }
            }
            Text(desc, color = TextSecondary, fontFamily = bodyFont(isRtl), fontSize = 11.sp, maxLines = 2)
            Button(
                onClick = onBuy,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidMidnight),
                modifier = Modifier.fillMaxWidth().height(42.dp).testTag(tag)
            ) {
                Icon(Icons.Rounded.Diamond, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("$buyLabel • $cost", fontFamily = displayFont(isRtl), fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
fun WalletPill(cores: Int, font: androidx.compose.ui.text.font.FontFamily) {
    Surface(
        color = ArenaSurfaceElevated.copy(alpha = 0.9f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, NeonGold.copy(alpha = 0.65f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Rounded.Diamond, null, tint = NeonGold, modifier = Modifier.size(15.dp))
            Text("$cores", color = NeonGold, fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }
}
