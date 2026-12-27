package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.CharacterDef
import com.example.model.GameCoin
import com.example.model.GamePlatform
import com.example.model.GameSnapshot
import com.example.model.GameSpike
import com.example.model.PlatformKind
import com.example.model.SkyCloud
import com.example.ui.theme.CloudWhite
import com.example.ui.theme.HazardDark
import com.example.ui.theme.HazardHighlight
import com.example.ui.theme.HazardRed
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldDark
import com.example.ui.theme.PeachBottom
import com.example.ui.theme.PeachTop
import com.example.ui.theme.PlatCoralSide
import com.example.ui.theme.PlatCoralTop
import com.example.ui.theme.PlatCrumbleSide
import com.example.ui.theme.PlatCrumbleTop
import com.example.ui.theme.PlatGrapeSide
import com.example.ui.theme.PlatGrapeTop
import com.example.ui.theme.PlatLemonSide
import com.example.ui.theme.PlatLemonTop
import com.example.ui.theme.PlatMintSide
import com.example.ui.theme.PlatMintTop
import com.example.ui.theme.PlatMovingSide
import com.example.ui.theme.PlatMovingTop
import com.example.ui.theme.PlatSkySide
import com.example.ui.theme.PlatSkyTop
import com.example.ui.theme.SkyCyanBottom
import com.example.ui.theme.SkyCyanTop
import com.example.ui.theme.SunsetBottom
import com.example.ui.theme.SunsetTop
import com.example.ui.theme.TwilightBottom
import com.example.ui.theme.TwilightTop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val platPalettes = listOf(
    PlatMintTop to PlatMintSide,
    PlatCoralTop to PlatCoralSide,
    PlatLemonTop to PlatLemonSide,
    PlatGrapeTop to PlatGrapeSide,
    PlatSkyTop to PlatSkySide
)

@Composable
fun GameCanvasRenderer(
    snapshot: GameSnapshot,
    character: CharacterDef,
    modifier: Modifier = Modifier
) {
    val popupPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Shake offset in pixels
        val shakeMag = snapshot.screenShake * h * 0.018f
        val shakeX = if (shakeMag > 0.2f) sin(snapshot.worldTime * 80f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0.2f) cos(snapshot.worldTime * 95f) * shakeMag else 0f

        // 1. Dynamic sky gradient transitioning across score tiers
        val skyPair = computeSkyColors(snapshot.score)
        drawRect(
            brush = Brush.verticalGradient(colors = listOf(skyPair.first, skyPair.second)),
            size = size
        )

        // Glowing cartoon sun + soft halo rays
        val sunCenter = Offset(w * 0.80f, h * 0.16f)
        val sunR = h * 0.072f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF8D0).copy(alpha = 0.55f),
                    Color(0xFFFFE585).copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = sunR * 2.8f
            ),
            radius = sunR * 2.8f,
            center = sunCenter
        )
        drawCircle(color = Color(0xFFFFF2A6), radius = sunR, center = sunCenter)
        drawCircle(color = Color(0xFFFFFBE0), radius = sunR * 0.72f, center = sunCenter)

        // Twinkling sky sparkles on higher tiers
        val starAlpha = ((snapshot.score - 12f) / 18f).coerceIn(0f, 0.85f)
        if (starAlpha > 0.02f) {
            for (i in 0 until 14) {
                val sx = ((i * 0.193f) % 1f) * w
                val sy = ((i * 0.071f + 0.05f) % 0.42f) * h
                val twinkle = 0.5f + 0.5f * sin(snapshot.worldTime * 3.5f + i * 1.4f)
                drawStarShape(
                    center = Offset(sx, sy),
                    outerRadius = (4f + (i % 3) * 2.5f) * (0.7f + twinkle * 0.5f),
                    color = CloudWhite.copy(alpha = starAlpha * twinkle)
                )
            }
        }

        // 2. Fluffy parallax clouds
        snapshot.clouds.forEach { cloud ->
            drawCloud(cloud, h)
        }

        // 3. Soft layered candy-sky parallax hills near bottom
        drawParallaxHills(w, h, snapshot.scrollOffset, skyPair.second)

        // Apply world shake to foreground actors
        drawContext.canvas.save()
        drawContext.canvas.translate(shakeX, shakeY)

        // 4. Platforms
        snapshot.platforms.forEach { plat ->
            drawPlatform(plat, h, snapshot.worldTime)
        }

        // 5. Spikes
        snapshot.spikes.forEach { spike ->
            drawSpike(spike, h)
        }

        // 6. Floating Coins
        snapshot.coins.forEach { coin ->
            if (!coin.collected) {
                drawCoin(coin, h, snapshot.worldTime)
            }
        }

        // 7. Particles (jump trails, coin sparkles, landing puffs)
        snapshot.particles.forEach { p ->
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val px = p.x * h
            val py = p.y * h
            val pr = p.radius * h * (0.45f + alpha * 0.7f)
            if (p.isStar) {
                drawStarShape(Offset(px, py), pr * 1.45f, p.color.copy(alpha = alpha))
            } else {
                drawCircle(p.color.copy(alpha = alpha), radius = pr, center = Offset(px, py))
            }
        }

        // 8. Ground shadow beneath player when hovering above a platform
        drawPlayerShadow(snapshot, h)

        // 9. Active Player Critter
        drawCritter(
            character = character,
            cx = snapshot.playerX * h,
            cy = snapshot.playerY * h,
            radius = snapshot.playerRadius * h,
            squashX = snapshot.squashX,
            squashY = snapshot.squashY,
            rotationDeg = snapshot.rotationDeg,
            expression = snapshot.expression
        )

        // 10. Floating "+1" / combo popups
        snapshot.popups.forEach { pop ->
            val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
            popupPaint.textSize = h * 0.030f
            popupPaint.color = Color(0xFF1E2440).copy(alpha = alpha * 0.6f).toArgb()
            drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x * h + 2f, pop.y * h + 3f, popupPaint)
            popupPaint.color = pop.color.copy(alpha = alpha).toArgb()
            drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x * h, pop.y * h, popupPaint)
        }

        drawContext.canvas.restore()

        // 11. Subtle hit flash on game over
        if (snapshot.deathFlash > 0.01f) {
            drawRect(
                color = HazardRed.copy(alpha = snapshot.deathFlash * 0.25f),
                size = size
            )
        }
    }
}

private fun computeSkyColors(score: Long): Pair<Color, Color> {
    val tier = ((score / 12f) % 4f)
    return when {
        tier < 1f -> lerpColor(SkyCyanTop, PeachTop, tier) to lerpColor(SkyCyanBottom, PeachBottom, tier)
        tier < 2f -> lerpColor(PeachTop, SunsetTop, tier - 1f) to lerpColor(PeachBottom, SunsetBottom, tier - 1f)
        tier < 3f -> lerpColor(SunsetTop, TwilightTop, tier - 2f) to lerpColor(SunsetBottom, TwilightBottom, tier - 2f)
        else -> lerpColor(TwilightTop, SkyCyanTop, tier - 3f) to lerpColor(TwilightBottom, SkyCyanBottom, tier - 3f)
    }
}

private fun DrawScope.drawCloud(cloud: SkyCloud, h: Float) {
    val cx = cloud.x * h
    val cy = cloud.y * h
    val r = h * 0.042f * cloud.scale
    val col = CloudWhite.copy(alpha = cloud.alpha)
    drawCircle(col, radius = r, center = Offset(cx, cy))
    drawCircle(col, radius = r * 0.80f, center = Offset(cx - r * 0.9f, cy + r * 0.20f))
    drawCircle(col, radius = r * 0.78f, center = Offset(cx + r * 0.9f, cy + r * 0.20f))
    drawRoundRect(
        color = col,
        topLeft = Offset(cx - r * 1.35f, cy + r * 0.05f),
        size = Size(r * 2.7f, r * 0.92f),
        cornerRadius = CornerRadius(r * 0.45f)
    )
}

private fun DrawScope.drawParallaxHills(w: Float, h: Float, scrollOffset: Float, tint: Color) {
    val farColor = lerpColor(tint, Color(0xFF9EDBFF), 0.35f).copy(alpha = 0.55f)
    val nearColor = lerpColor(tint, Color(0xFF7BE8C8), 0.38f).copy(alpha = 0.60f)

    val farShift = (scrollOffset * h * 0.14f) % (w * 0.9f)
    val farPath = Path().apply {
        moveTo(-farShift - w * 0.5f, h)
        var x = -farShift - w * 0.5f
        while (x < w + w * 0.9f) {
            quadraticTo(x + w * 0.22f, h * 0.78f, x + w * 0.45f, h * 0.88f)
            quadraticTo(x + w * 0.68f, h * 0.95f, x + w * 0.90f, h * 0.86f)
            x += w * 0.90f
        }
        lineTo(w + 20f, h)
        close()
    }
    drawPath(farPath, farColor)

    val nearShift = (scrollOffset * h * 0.26f) % (w * 0.72f)
    val nearPath = Path().apply {
        moveTo(-nearShift - w * 0.4f, h)
        var x = -nearShift - w * 0.4f
        while (x < w + w * 0.8f) {
            quadraticTo(x + w * 0.18f, h * 0.86f, x + w * 0.36f, h * 0.93f)
            quadraticTo(x + w * 0.54f, h * 0.99f, x + w * 0.72f, h * 0.92f)
            x += w * 0.72f
        }
        lineTo(w + 20f, h)
        close()
    }
    drawPath(nearPath, nearColor)
}

private fun DrawScope.drawPlatform(plat: GamePlatform, h: Float, worldTime: Float) {
    val jitter = if (plat.kind == PlatformKind.CRUMBLE && plat.steppedOn && !plat.fallen) {
        sin(worldTime * 55f) * h * 0.004f
    } else {
        0f
    }
    val x = plat.x * h + jitter
    val y = (plat.y + plat.bounceOffset) * h
    val pw = plat.width * h
    val ph = plat.height * h
    val corner = CornerRadius(ph * 0.52f)

    val (topCol, sideCol) = when (plat.kind) {
        PlatformKind.MOVING_VERTICAL -> PlatMovingTop to PlatMovingSide
        PlatformKind.CRUMBLE -> PlatCrumbleTop to PlatCrumbleSide
        PlatformKind.STANDARD -> platPalettes[plat.colorIndex % platPalettes.size]
    }

    // Soft drop shadow beneath floating ledge
    drawRoundRect(
        color = Color(0xFF1E2440).copy(alpha = 0.16f),
        topLeft = Offset(x + 2f, y + ph * 0.42f),
        size = Size(pw, ph * 1.15f),
        cornerRadius = corner
    )

    // Side/bottom thick candy bevel
    drawRoundRect(
        color = sideCol,
        topLeft = Offset(x, y + ph * 0.28f),
        size = Size(pw, ph * 0.96f),
        cornerRadius = corner
    )

    // Top glossy deck
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(lerpColor(topCol, CloudWhite, 0.28f), topCol),
            startY = y,
            endY = y + ph
        ),
        topLeft = Offset(x, y),
        size = Size(pw, ph * 0.92f),
        cornerRadius = corner
    )

    // Subtle specular highlight strip across top edge
    drawRoundRect(
        color = CloudWhite.copy(alpha = 0.55f),
        topLeft = Offset(x + pw * 0.08f, y + ph * 0.14f),
        size = Size(pw * 0.84f, ph * 0.18f),
        cornerRadius = CornerRadius(ph * 0.12f)
    )

    // Decorative indicator for moving or crumbling platforms
    if (plat.kind == PlatformKind.MOVING_VERTICAL) {
        val midX = x + pw * 0.5f
        val midY = y + ph * 0.54f
        drawCircle(CloudWhite.copy(alpha = 0.85f), radius = ph * 0.14f, center = Offset(midX, midY))
        drawCircle(CloudWhite.copy(alpha = 0.65f), radius = ph * 0.09f, center = Offset(midX - ph * 0.42f, midY))
        drawCircle(CloudWhite.copy(alpha = 0.65f), radius = ph * 0.09f, center = Offset(midX + ph * 0.42f, midY))
    } else if (plat.kind == PlatformKind.CRUMBLE) {
        // Dashed crack lines
        val crackColor = sideCol.copy(alpha = 0.65f)
        drawLine(crackColor, Offset(x + pw * 0.30f, y + 2f), Offset(x + pw * 0.35f, y + ph * 0.62f), strokeWidth = 3f)
        drawLine(crackColor, Offset(x + pw * 0.68f, y + 2f), Offset(x + pw * 0.63f, y + ph * 0.68f), strokeWidth = 3f)
    }

    // Crisp cartoon border
    drawRoundRect(
        color = Color(0xFF1E2440).copy(alpha = 0.25f),
        topLeft = Offset(x, y),
        size = Size(pw, ph * 1.24f),
        cornerRadius = corner,
        style = Stroke(width = 2.5f)
    )
}

private fun DrawScope.drawSpike(spike: GameSpike, h: Float) {
    val x = spike.x * h
    val y = spike.y * h
    val sw = spike.width * h
    val sh = spike.height * h
    val toothW = sw * 0.5f

    for (i in 0..1) {
        val tx = x + i * toothW
        val path = Path().apply {
            moveTo(tx, y + 2f)
            lineTo(tx + toothW * 0.5f, y - sh)
            lineTo(tx + toothW, y + 2f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(HazardHighlight, HazardRed, HazardDark),
                startY = y - sh,
                endY = y
            )
        )
        drawPath(
            path = path,
            color = Color(0xFF1E2440).copy(alpha = 0.7f),
            style = Stroke(width = 2.5f)
        )
    }
}

private fun DrawScope.drawCoin(coin: GameCoin, h: Float, worldTime: Float) {
    val cx = coin.x * h
    val cy = coin.y * h
    val r = h * 0.024f
    val spinScale = (0.65f + 0.35f * cos(worldTime * 4.2f + coin.bobPhase).let { it * it }).coerceIn(0.45f, 1f)

    // Soft glow
    drawCircle(
        color = HoneyGold.copy(alpha = 0.28f),
        radius = r * 1.55f,
        center = Offset(cx, cy)
    )
    // Rim & face
    drawOval(
        color = HoneyGoldDark,
        topLeft = Offset(cx - r * spinScale, cy - r),
        size = Size(r * 2f * spinScale, r * 2f)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF7A8), HoneyGold, HoneyGoldDark),
            center = Offset(cx - r * 0.2f * spinScale, cy - r * 0.2f),
            radius = r * 1.2f
        ),
        topLeft = Offset(cx - r * 0.84f * spinScale, cy - r * 0.84f),
        size = Size(r * 1.68f * spinScale, r * 1.68f)
    )
    if (spinScale > 0.62f) {
        drawStarShape(
            center = Offset(cx, cy),
            outerRadius = r * 0.48f,
            color = Color(0xFFFFF9D9)
        )
    }
}

private fun DrawScope.drawPlayerShadow(snapshot: GameSnapshot, h: Float) {
    val plat = snapshot.platforms.firstOrNull { p ->
        !p.fallen &&
            snapshot.playerX >= p.x - 0.02f &&
            snapshot.playerX <= p.x + p.width + 0.02f &&
            p.y >= snapshot.playerY
    } ?: return
    val dist = (plat.y - (snapshot.playerY + snapshot.playerRadius)).coerceAtLeast(0f)
    val fade = (1f - dist * 2.8f).coerceIn(0f, 1f)
    if (fade <= 0.05f) return
    val sw = snapshot.playerRadius * h * (0.95f + fade * 0.55f)
    drawOval(
        color = Color(0xFF1E2440).copy(alpha = 0.20f * fade),
        topLeft = Offset(snapshot.playerX * h - sw * 0.5f, (plat.y + plat.bounceOffset) * h - h * 0.004f),
        size = Size(sw, h * 0.012f)
    )
}
