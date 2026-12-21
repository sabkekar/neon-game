package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.CrumbleState
import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GameScreenPhase
import com.example.game.LaserState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

private data class BgStar(val x: Float, val y: Float, val r: Float, val twinkle: Float)

/**
 * Fixed-logical-resolution (640x360) neon platformer renderer with:
 * 3-layer parallax sky, springs, crumble platforms, blinking lasers, Boss drone,
 * glowing ghost afterimage trail, and custom robot skins.
 */
@Composable
fun GameCanvas(
    engine: GameEngine,
    renderTick: Long,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        List(72) { idx ->
            BgStar(
                x = ((idx * 173 + 41) % 640).toFloat(),
                y = ((idx * 97 + 19) % 300).toFloat(),
                r = 0.8f + (idx % 3) * 0.65f,
                twinkle = idx * 0.83f
            )
        }
    }
    val reusablePath = remember { Path() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val _tick = renderTick

        val logicalW = GameConfig.LOGICAL_WIDTH
        val logicalH = GameConfig.LOGICAL_HEIGHT
        val scale = min(size.width / logicalW, size.height / logicalH)
        val offsetX = (size.width - logicalW * scale) * 0.5f
        val offsetY = (size.height - logicalH * scale) * 0.5f

        val levelAccent = Color(engine.currentLevel.accentColorArgb)
        val camX = engine.cameraX + engine.shakeOffsetX
        val camY = engine.cameraY + engine.shakeOffsetY
        val time = engine.worldTime

        val theme = engine.currentLevel.theme
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(theme.skyTop), Color(theme.skyMid), Color(theme.skyBot))
            ),
            size = size
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(levelAccent.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.72f),
                radius = size.maxDimension * 0.65f
            ),
            size = size
        )

        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            drawParallaxLayers(stars, camX, time, levelAccent, Color(theme.cityCol), Color(theme.midCol), logicalW, logicalH)

            withTransform({
                translate(left = -camX, top = -camY)
            }) {
                // Tile map (# solid, ^ spikes)
                drawTileMap(engine, camX, camY, logicalW, logicalH, levelAccent, reusablePath)

                // Visible glowing plasma abyss along open bottom-row pits
                drawAbyssHazard(engine, camX, logicalW, time)

                // Crumble / Fragile Blocks (D)
                val T = GameConfig.TILE_SIZE
                for (cb in engine.crumbleBlocks) {
                    when (cb.state) {
                        CrumbleState.SOLID -> {
                            drawRoundRect(Color(0xFF2B200B), Offset(cb.x + 1f, cb.y + 1f), Size(T - 2f, T - 2f), CornerRadius(3f))
                            drawRoundRect(Color(0xFFFFC845), Offset(cb.x + 1f, cb.y + 1f), Size(T - 2f, T - 2f), CornerRadius(3f), style = Stroke(width = 1.6f))
                            drawLine(Color(0xFFFFC845).copy(alpha = 0.65f), Offset(cb.x + 5f, cb.y + 8f), Offset(cb.x + 14f, cb.y + 15f), strokeWidth = 1.2f)
                            drawLine(Color(0xFFFFC845).copy(alpha = 0.65f), Offset(cb.x + 14f, cb.y + 15f), Offset(cb.x + 19f, cb.y + 9f), strokeWidth = 1.2f)
                        }
                        CrumbleState.SHAKING -> {
                            val jx = sin(time * 62f) * 2.1f
                            drawRoundRect(Color(0xFF471C0B), Offset(cb.x + 1f + jx, cb.y + 1f), Size(T - 2f, T - 2f), CornerRadius(3f))
                            drawRoundRect(Color(0xFFFF4B6E), Offset(cb.x + 1f + jx, cb.y + 1f), Size(T - 2f, T - 2f), CornerRadius(3f), style = Stroke(width = 1.8f))
                        }
                        CrumbleState.GONE -> {
                            drawRoundRect(
                                Color(0xFFFFC845).copy(alpha = 0.25f),
                                Offset(cb.x + 2f, cb.y + 2f),
                                Size(T - 4f, T - 4f),
                                CornerRadius(3f),
                                style = Stroke(width = 1.2f, pathEffect = dashEffect)
                            )
                        }
                    }
                }

                // Spring Bounce Pads (B)
                for (s in engine.springs) {
                    val compress = (s.compressTimer / 0.25f).coerceIn(0f, 1f) * 4f
                    val topY = s.y - 10f + compress
                    drawRoundRect(Color(0xFF103324), Offset(s.x - 10f, topY), Size(20f, 10f - compress), CornerRadius(3f))
                    drawLine(Color(0xFF39FFB0), Offset(s.x - 11f, topY), Offset(s.x + 11f, topY), strokeWidth = 3f)
                    drawLine(Color(0xFF39FFB0).copy(alpha = 0.7f), Offset(s.x - 6f, s.y - 1f), Offset(s.x + 6f, topY + 2f), strokeWidth = 1.8f)
                    drawLine(Color(0xFF39FFB0).copy(alpha = 0.7f), Offset(s.x + 6f, s.y - 1f), Offset(s.x - 6f, topY + 2f), strokeWidth = 1.8f)
                }

                // Timed Blinking Lasers (L)
                for (l in engine.lasers) {
                    drawRect(Color(0xFF361224), Offset(l.x - 6f, l.topY), Size(12f, 6f))
                    drawRect(Color(0xFFFF204E), Offset(l.x - 6f, l.topY), Size(12f, 6f), style = Stroke(width = 1.2f))
                    drawRect(Color(0xFF361224), Offset(l.x - 6f, l.bottomY - 6f), Size(12f, 6f))
                    drawRect(Color(0xFFFF204E), Offset(l.x - 6f, l.bottomY - 6f), Size(12f, 6f), style = Stroke(width = 1.2f))
                    when (l.state) {
                        LaserState.OFF -> Unit
                        LaserState.WARN -> {
                            drawLine(
                                color = Color(0xFFFFC845).copy(alpha = 0.55f + sin(time * 36f) * 0.35f),
                                start = Offset(l.x, l.topY + 6f),
                                end = Offset(l.x, l.bottomY - 6f),
                                strokeWidth = 1.8f,
                                pathEffect = dashEffect
                            )
                        }
                        LaserState.ON -> {
                            drawLine(
                                color = Color(0xFFFF204E).copy(alpha = 0.32f),
                                start = Offset(l.x, l.topY + 6f),
                                end = Offset(l.x, l.bottomY - 6f),
                                strokeWidth = 11f
                            )
                            drawLine(
                                color = Color(0xFFFF204E),
                                start = Offset(l.x, l.topY + 6f),
                                end = Offset(l.x, l.bottomY - 6f),
                                strokeWidth = 4.6f
                            )
                            drawLine(
                                color = Color(0xFFFFEFF4),
                                start = Offset(l.x, l.topY + 6f),
                                end = Offset(l.x, l.bottomY - 6f),
                                strokeWidth = 1.8f
                            )
                        }
                    }
                }

                // Checkpoints (C)
                for (i in engine.checkpoints.indices) {
                    val cp = engine.checkpoints[i]
                    val col = if (cp.activated) Color(0xFF39FFB0) else Color(0xFF6B7CA8)
                    val poleTopY = cp.y - 28f
                    drawLine(col, Offset(cp.x, cp.y), Offset(cp.x, poleTopY), strokeWidth = 2.4f)
                    if (cp.activated) {
                        val pulseR = 11f + sin(time * 6f) * 2.5f
                        drawCircle(col.copy(alpha = 0.32f), radius = pulseR, center = Offset(cp.x, poleTopY + 3f))
                    }
                    reusablePath.reset()
                    reusablePath.moveTo(cp.x, poleTopY)
                    reusablePath.lineTo(cp.x + 12f, poleTopY + 5f + sin(time * 5f + i) * 1.2f)
                    reusablePath.lineTo(cp.x, poleTopY + 10f)
                    reusablePath.close()
                    drawPath(reusablePath, color = col)
                }

                // Exit Portal (X) — shows crimson lock aura while Level 8 boss lives
                drawExitPortal(
                    engine.portalX,
                    engine.portalY,
                    time,
                    levelAccent,
                    locked = engine.boss.active && engine.boss.alive
                )

                // Moving Platforms (M)
                for (mp in engine.movingPlatforms) {
                    val px = mp.x - mp.width * 0.5f
                    val py = mp.y - mp.height * 0.5f
                    drawRoundRect(Color(0xFFFF2EC4).copy(alpha = 0.22f), Offset(px - 2f, py - 2f), Size(mp.width + 4f, mp.height + 4f), CornerRadius(5f))
                    drawRoundRect(Color(0xFF21103A), Offset(px, py), Size(mp.width, mp.height), CornerRadius(3f))
                    drawRoundRect(Color(0xFFFF2EC4), Offset(px, py), Size(mp.width, mp.height), CornerRadius(3f), style = Stroke(width = 1.6f))
                    drawCircle(Color(0xFF00F0FF).copy(alpha = 0.55f), radius = 3.2f, center = Offset(px + 10f, py + mp.height + 1.5f))
                    drawCircle(Color(0xFF00F0FF).copy(alpha = 0.55f), radius = 3.2f, center = Offset(px + mp.width - 10f, py + mp.height + 1.5f))
                }

                // Energy Cores / Coins (o)
                for (c in engine.coins) {
                    if (c.collected) continue
                    val cy = c.y + sin(c.bobPhase) * 3f
                    val pulse = 1f + sin(c.bobPhase * 1.5f) * 0.14f
                    drawCircle(Color(0xFFFFC845).copy(alpha = 0.25f), radius = 10f * pulse, center = Offset(c.x, cy))
                    reusablePath.reset()
                    reusablePath.moveTo(c.x, cy - 7f * pulse)
                    reusablePath.lineTo(c.x + 5.5f * pulse, cy)
                    reusablePath.lineTo(c.x, cy + 7f * pulse)
                    reusablePath.lineTo(c.x - 5.5f * pulse, cy)
                    reusablePath.close()
                    drawPath(reusablePath, color = Color(0xFFFFC845))
                    drawPath(reusablePath, color = Color(0xFFFFF7C2), style = Stroke(width = 1.2f))
                }

                // Patrolling Enemies (E)
                for (e in engine.patrolEnemies) {
                    if (!e.alive) continue
                    val cx = e.x + e.width * 0.5f
                    val cy = e.y + e.height * 0.5f
                    drawCircle(Color(0xFFFF4B6E).copy(alpha = 0.2f), radius = 14f, center = Offset(cx, cy))
                    drawRoundRect(Color(0xFF2E0818), Offset(e.x, e.y), Size(e.width, e.height), CornerRadius(4f))
                    drawRoundRect(Color(0xFFFF4B6E), Offset(e.x, e.y), Size(e.width, e.height), CornerRadius(4f), style = Stroke(width = 1.8f))
                    drawCircle(Color(0xFFFFE5EE), radius = 2.6f, center = Offset(cx + (if (e.vx >= 0f) 3f else -3f), cy - 1f))
                    drawCircle(Color(0xFFFF4B6E), radius = 2.4f, center = Offset(e.x + 4f, e.y + e.height))
                    drawCircle(Color(0xFFFF4B6E), radius = 2.4f, center = Offset(e.x + e.width - 4f, e.y + e.height))
                }

                // Flying Enemies (F)
                for (i in engine.flyingEnemies.indices) {
                    val f = engine.flyingEnemies[i]
                    if (!f.alive) continue
                    val wingFlap = sin(time * 16f + i) * 5f
                    drawCircle(Color(0xFFAEFF3E).copy(alpha = 0.2f), radius = 14f, center = Offset(f.x, f.y))
                    drawLine(Color(0xFFAEFF3E), Offset(f.x - 14f, f.y - wingFlap), Offset(f.x - 4f, f.y), strokeWidth = 2.2f)
                    drawLine(Color(0xFFAEFF3E), Offset(f.x + 4f, f.y), Offset(f.x + 14f, f.y - wingFlap), strokeWidth = 2.2f)
                    drawCircle(Color(0xFF152908), radius = f.radius, center = Offset(f.x, f.y))
                    drawCircle(Color(0xFFAEFF3E), radius = f.radius, center = Offset(f.x, f.y), style = Stroke(width = 1.8f))
                    drawCircle(Color(0xFFFF4B6E), radius = 2.8f, center = Offset(f.x + f.dir * 2.5f, f.y))
                }

                // Level 8 Boss Overlord Drone (K)
                if (engine.boss.active && engine.boss.alive) {
                    val b = engine.boss
                    val r = GameConfig.BOSS_RADIUS
                    val mainCol = if (b.hitFlash > 0f) Color.White else Color(0xFFFF204E)
                    drawCircle(mainCol.copy(alpha = 0.26f), radius = r * 1.75f, center = Offset(b.x, b.y))
                    // Orbiting shield rings
                    for (k in 0 until 4) {
                        val a = time * 2.8f + k * (PI.toFloat() * 0.5f)
                        drawCircle(Color(0xFFFF2EC4), radius = 4f, center = Offset(b.x + cos(a) * (r + 8f), b.y + sin(a) * (r + 8f)))
                    }
                    reusablePath.reset()
                    val step = (PI * 2.0 / 6).toFloat()
                    for (k in 0 until 6) {
                        val a = time * 0.8f + k * step
                        val vx = b.x + cos(a) * r
                        val vy = b.y + sin(a) * r
                        if (k == 0) reusablePath.moveTo(vx, vy) else reusablePath.lineTo(vx, vy)
                    }
                    reusablePath.close()
                    drawPath(reusablePath, Color(0xFF280514))
                    drawPath(reusablePath, mainCol, style = Stroke(width = 2.8f))
                    drawCircle(Color(0xFFFFE5EE), radius = 6f, center = Offset(b.x + b.dir * 3f, b.y))
                    drawCircle(mainCol, radius = 2.8f, center = Offset(b.x + b.dir * 4f, b.y))
                }

                // Boss energy orbs
                for (o in engine.bossOrbs) {
                    if (!o.active) continue
                    drawCircle(Color(0xFFFF2EC4).copy(alpha = 0.35f), radius = o.radius * 1.8f, center = Offset(o.x, o.y))
                    drawCircle(Color(0xFFFFE1F4), radius = o.radius * 0.75f, center = Offset(o.x, o.y))
                }

                // Glowing Ghost Afterimage Trail
                for (t in engine.trail) {
                    if (!t.active) continue
                    val alpha = (t.life / t.maxLife).coerceIn(0f, 1f) * 0.42f
                    drawRoundRect(
                        color = Color(t.colorArgb).copy(alpha = alpha),
                        topLeft = Offset(t.x, t.y),
                        size = Size(GameConfig.PLAYER_WIDTH, GameConfig.PLAYER_HEIGHT - 3f),
                        cornerRadius = CornerRadius(4f)
                    )
                }

                // Neon Robot Player (with Custom Skin!)
                if (!engine.player.dead && engine.phase != GameScreenPhase.MENU && engine.phase != GameScreenPhase.LEVEL_SELECT) {
                    drawNeonRobot(engine, time)
                }

                // Particles
                for (pt in engine.particles) {
                    if (!pt.active) continue
                    val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                    val s = pt.size * (0.4f + alpha * 0.6f)
                    drawRect(
                        color = Color(pt.colorArgb).copy(alpha = alpha),
                        topLeft = Offset(pt.x - s * 0.5f, pt.y - s * 0.5f),
                        size = Size(s, s)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawParallaxLayers(
    stars: List<BgStar>,
    camX: Float,
    time: Float,
    accent: Color,
    cityCol: Color,
    midCol: Color,
    logicalW: Float,
    logicalH: Float
) {
    val sScroll = (camX * 0.08f) % logicalW
    for (st in stars) {
        var sx = st.x - sScroll
        if (sx < 0f) sx += logicalW
        val alpha = 0.35f + 0.45f * (sin(time * 2.2f + st.twinkle) * 0.5f + 0.5f)
        drawCircle(Color(0xFFD6E9FF).copy(alpha = alpha), st.r, Offset(sx, st.y))
    }

    val farStep = 92f
    val farScroll = (camX * 0.20f) % farStep
    var i = 0
    var fx = -farScroll - farStep
    while (fx < logicalW + farStep) {
        val h = 70f + ((i * 53 + 17) % 110)
        val w = 52f + ((i * 29) % 28)
        drawRect(cityCol.copy(alpha = 0.85f), Offset(fx, logicalH - h), Size(w, h))
        drawLine(accent.copy(alpha = 0.16f), Offset(fx, logicalH - h), Offset(fx + w, logicalH - h), strokeWidth = 1.2f)
        fx += farStep
        i++
    }

    val midStep = 148f
    val midScroll = (camX * 0.40f) % midStep
    var mx = -midScroll - midStep
    var mIdx = 0
    while (mx < logicalW + midStep) {
        val h = 42f + ((mIdx * 37) % 68)
        drawRect(midCol.copy(alpha = 0.65f), Offset(mx, logicalH - h), Size(34f, h))
        drawLine(Color(0xFFFF2EC4).copy(alpha = 0.14f), Offset(mx + 17f, logicalH - h + 8f), Offset(mx + 17f, logicalH - 6f), strokeWidth = 1f)
        mx += midStep
        mIdx++
    }
}

private fun DrawScope.drawTileMap(
    engine: GameEngine,
    camX: Float,
    camY: Float,
    logicalW: Float,
    logicalH: Float,
    accent: Color,
    path: Path
) {
    val T = GameConfig.TILE_SIZE
    val minC = floor(camX / T).toInt().coerceAtLeast(0)
    val maxC = floor((camX + logicalW) / T).toInt().coerceAtMost(engine.mapCols - 1)
    val minR = floor(camY / T).toInt().coerceAtLeast(0)
    val maxR = floor((camY + logicalH) / T).toInt().coerceAtMost(engine.mapRows - 1)

    for (r in minR..maxR) {
        val y = r * T
        for (c in minC..maxC) {
            val ch = engine.tileAt(c, r)
            val x = c * T
            when (ch) {
                '#' -> {
                    drawRect(Color(0xFF101736), Offset(x, y), Size(T, T))
                    drawRect(Color(0xFF1B2758), Offset(x + 3f, y + 3f), Size(T - 6f, T - 6f), style = Stroke(width = 0.8f))
                    if (r > 0 && !engine.isSolidTile(c, r - 1)) drawLine(accent, Offset(x, y + 1f), Offset(x + T, y + 1f), strokeWidth = 2.2f)
                    if (r < engine.mapRows - 1 && !engine.isSolidTile(c, r + 1)) drawLine(accent.copy(alpha = 0.55f), Offset(x, y + T - 1f), Offset(x + T, y + T - 1f), strokeWidth = 1.4f)
                    if (c > 0 && !engine.isSolidTile(c - 1, r)) drawLine(accent.copy(alpha = 0.7f), Offset(x + 1f, y), Offset(x + 1f, y + T), strokeWidth = 1.6f)
                    if (c < engine.mapCols - 1 && !engine.isSolidTile(c + 1, r)) drawLine(accent.copy(alpha = 0.7f), Offset(x + T - 1f, y), Offset(x + T - 1f, y + T), strokeWidth = 1.6f)
                }
                '^' -> {
                    path.reset()
                    path.moveTo(x + 2f, y + T)
                    path.lineTo(x + T * 0.28f, y + 6f)
                    path.lineTo(x + T * 0.5f, y + T)
                    path.lineTo(x + T * 0.72f, y + 6f)
                    path.lineTo(x + T - 2f, y + T)
                    path.close()
                    drawPath(path, Color(0xFFFF204E))
                    drawPath(path, Color(0xFFFFDCE5), style = Stroke(width = 1.1f))
                }
            }
        }
    }
}

private fun DrawScope.drawAbyssHazard(
    engine: GameEngine,
    camX: Float,
    logicalW: Float,
    time: Float
) {
    val T = GameConfig.TILE_SIZE
    val bottomRow = engine.mapRows - 1
    if (bottomRow < 0) return
    val baseY = engine.mapRows * T
    val minC = floor(camX / T).toInt().coerceAtLeast(0)
    val maxC = floor((camX + logicalW) / T).toInt().coerceAtMost(engine.mapCols - 1)
    val pulse = 0.55f + 0.35f * (sin(time * 5.2f) * 0.5f + 0.5f)
    for (c in minC..maxC) {
        if (!engine.isSolidTile(c, bottomRow)) {
            val x = c * T
            val wave = sin(time * 6f + c * 0.7f) * 1.6f
            drawRect(
                color = Color(0xFFFF204E).copy(alpha = 0.26f * pulse),
                topLeft = Offset(x, baseY - 14f + wave),
                size = Size(T, 18f - wave)
            )
            drawLine(
                color = Color(0xFFFF204E).copy(alpha = 0.85f * pulse),
                start = Offset(x, baseY - 3f + wave),
                end = Offset(x + T, baseY - 3f - wave * 0.5f),
                strokeWidth = 2.0f
            )
        }
    }
}

private fun DrawScope.drawExitPortal(px: Float, py: Float, time: Float, accent: Color, locked: Boolean) {
    val pulse = 1f + sin(time * 4.5f) * 0.08f
    if (locked) {
        drawCircle(Color(0xFFFF204E).copy(alpha = 0.22f), radius = 18f, center = Offset(px, py))
        drawCircle(Color(0xFFFF204E), radius = 13f, center = Offset(px, py), style = Stroke(width = 2.4f))
        drawLine(Color(0xFFFF204E), Offset(px - 8f, py - 8f), Offset(px + 8f, py + 8f), strokeWidth = 2.2f)
        drawLine(Color(0xFFFF204E), Offset(px + 8f, py - 8f), Offset(px - 8f, py + 8f), strokeWidth = 2.2f)
        return
    }
    drawCircle(accent.copy(alpha = 0.16f), radius = 24f * pulse, center = Offset(px, py))
    drawCircle(Color(0xFFFF2EC4).copy(alpha = 0.24f), radius = 17f * pulse, center = Offset(px, py))
    drawCircle(accent, radius = 14f * pulse, center = Offset(px, py), style = Stroke(width = 2.6f))
    drawCircle(Color(0xFFFF2EC4), radius = 9.5f * pulse, center = Offset(px, py), style = Stroke(width = 2f))
    val twoPi = (PI * 2.0).toFloat()
    for (k in 0 until 4) {
        val a = time * 3.2f + twoPi * k / 4f
        drawCircle(Color.White, radius = 2f, center = Offset(px + cos(a) * 14f * pulse, py + sin(a) * 14f * pulse))
    }
}

private fun DrawScope.drawNeonRobot(engine: GameEngine, time: Float) {
    val p = engine.player
    val cx = p.x + p.width * 0.5f
    val bottomY = p.y + p.height
    val bodyColor = Color(engine.activeSkin.bodyColorArgb)
    val accentColor = Color(engine.activeSkin.accentColorArgb)
    val isDashing = p.dashTimer > 0f
    val hasDoubleGlow = p.maxJumps >= 2 && p.jumpsRemaining >= 1

    withTransform({
        translate(left = cx, top = bottomY)
        scale(scaleX = p.squashX, scaleY = p.squashY, pivot = Offset.Zero)
        translate(left = -cx, top = -bottomY)
    }) {
        val glowColor = when {
            isDashing -> accentColor
            hasDoubleGlow -> Color(0xFFFF2EC4)
            else -> bodyColor
        }
        drawCircle(glowColor.copy(alpha = if (isDashing) 0.36f else 0.18f), radius = if (isDashing) 19f else 15f, center = Offset(cx, p.y + p.height * 0.5f))

        val antTipX = cx - p.facing * 2f
        val antTipY = p.y - 5.5f + sin(time * 8f) * 0.8f
        drawLine(bodyColor, Offset(cx, p.y), Offset(antTipX, antTipY), strokeWidth = 1.6f)
        drawCircle(accentColor, radius = 2.2f, center = Offset(antTipX, antTipY))

        val legSwing = if (p.onGround && abs(p.vx) > 10f) sin(p.runAnim) * 3f else 0f
        drawLine(bodyColor, Offset(cx - 4f, p.y + p.height - 4f), Offset(cx - 4f + legSwing, p.y + p.height), strokeWidth = 2.6f)
        drawLine(bodyColor, Offset(cx + 4f, p.y + p.height - 4f), Offset(cx + 4f - legSwing, p.y + p.height), strokeWidth = 2.6f)

        drawRoundRect(Color(0xFF071329), Offset(p.x, p.y), Size(p.width, p.height - 3f), CornerRadius(4f))
        drawRoundRect(if (isDashing) Color.White else bodyColor, Offset(p.x, p.y), Size(p.width, p.height - 3f), CornerRadius(4f), style = Stroke(width = 1.8f))

        val visorShift = if (p.facing > 0) 1.6f else -1.6f
        drawRoundRect(Color(0xFF020712), Offset(p.x + 2.5f + visorShift * 0.4f, p.y + 4f), Size(p.width - 5f, 7f), CornerRadius(2f))
        drawCircle(if (isDashing) accentColor else bodyColor, radius = 1.6f, center = Offset(cx - 2.6f + visorShift, p.y + 7.5f))
        drawCircle(if (isDashing) accentColor else bodyColor, radius = 1.6f, center = Offset(cx + 2.6f + visorShift, p.y + 7.5f))

        if (engine.hasActiveShield) {
            val sr = 16.5f + sin(time * 7f) * 1.4f
            drawCircle(
                color = Color(0xFF39FFB0).copy(alpha = 0.16f),
                radius = sr,
                center = Offset(cx, p.y + p.height * 0.5f)
            )
            drawCircle(
                color = Color(0xFF39FFB0).copy(alpha = 0.85f),
                radius = sr,
                center = Offset(cx, p.y + p.height * 0.5f),
                style = Stroke(width = 1.6f)
            )
        }
    }
}
