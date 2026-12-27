package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CharacterDef
import com.example.model.CritterExpression
import com.example.model.CritterSpecies
import com.example.ui.theme.CloudWhite
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldDark
import com.example.ui.theme.PlumInk
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile glossy cartoon action button with a soft 3D bottom lip and press bounce.
 */
@Composable
fun CartoonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    shadowColor: Color = Color(0xFFD92E5A),
    contentColor: Color = CloudWhite,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    height: Dp = 56.dp,
    testTag: String = "cartoon_button",
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipHeight by animateDpAsState(
        targetValue = if (pressed && enabled) 1.dp else 5.dp,
        animationSpec = spring(stiffness = 700f),
        label = "lip_height"
    )
    val yOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 4.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "press_offset"
    )
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = height)
            .testTag(testTag)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = CloudWhite.copy(alpha = 0.35f)),
                onClick = onClick
            )
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipHeight)
                .background(
                    if (enabled) shadowColor else Color(0xFFB5BDD1),
                    shape
                )
        )
        // Top glossy face
        Box(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .height(height - 5.dp)
                .offset(y = yOffset)
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (enabled) {
                            listOf(
                                lerpColor(containerColor, CloudWhite, 0.22f),
                                containerColor
                            )
                        } else {
                            listOf(Color(0xFFD6DCEB), Color(0xFFC5CCE0))
                        }
                    ),
                    shape = shape
                )
                .border(
                    width = 2.dp,
                    color = CloudWhite.copy(alpha = 0.45f),
                    shape = shape
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (enabled) contentColor else PlumInk.copy(alpha = 0.45f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CoinPill(
    coins: Long,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = CloudWhite.copy(alpha = 0.94f),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .border(2.dp, HoneyGold.copy(alpha = 0.7f), CircleShape)
                .padding(
                    horizontal = if (compact) 10.dp else 12.dp,
                    vertical = if (compact) 5.dp else 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 18.dp else 22.dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0xFFFFEE88), HoneyGold, HoneyGoldDark)),
                        CircleShape
                    )
                    .border(1.5.dp, HoneyGoldDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "Coins",
                    tint = Color(0xFFFFF8D6),
                    modifier = Modifier.size(if (compact) 12.dp else 15.dp)
                )
            }
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (compact) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = PlumInk
            )
        }
    }
}

/**
 * Reusable animated Canvas sprite for displaying any critter in cards, avatars, and leaderboard rows.
 */
@Composable
fun CritterAvatarCanvas(
    character: CharacterDef,
    modifier: Modifier = Modifier,
    expression: CritterExpression = CritterExpression.HAPPY,
    bobPhase: Float = 0f
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.34f
        val cx = size.width * 0.5f
        val cy = size.height * 0.55f + sin(bobPhase) * size.height * 0.03f
        drawCritter(
            character = character,
            cx = cx,
            cy = cy,
            radius = radius,
            squashX = 1f,
            squashY = 1f,
            rotationDeg = sin(bobPhase * 0.7f) * 3f,
            expression = expression
        )
    }
}

/**
 * Draws any of the 6 expressive cartoon critters with species ears/crests, gloss, blush, and feet.
 */
fun DrawScope.drawCritter(
    character: CharacterDef,
    cx: Float,
    cy: Float,
    radius: Float,
    squashX: Float,
    squashY: Float,
    rotationDeg: Float,
    expression: CritterExpression
) {
    val outline = Color(0xFF1E2440).copy(alpha = 0.85f)
    val strokeW = (radius * 0.11f).coerceAtLeast(2f)

    withTransform({
        translate(cx, cy)
        rotate(rotationDeg, pivot = Offset.Zero)
        scale(squashX, squashY, pivot = Offset(0f, radius * 0.75f))
    }) {
        // Tiny feet
        val footColor = character.shadowColor
        drawOval(
            color = footColor,
            topLeft = Offset(-radius * 0.62f, radius * 0.62f),
            size = Size(radius * 0.48f, radius * 0.34f)
        )
        drawOval(
            color = footColor,
            topLeft = Offset(radius * 0.14f, radius * 0.62f),
            size = Size(radius * 0.48f, radius * 0.34f)
        )

        // Species back features (ears, gills, tail, crest)
        when (character.species) {
            CritterSpecies.BUNNY -> {
                // Tall cute floppy bunny ears
                drawRoundRect(
                    color = character.bodyColor,
                    topLeft = Offset(-radius * 0.68f, -radius * 1.55f),
                    size = Size(radius * 0.46f, radius * 0.95f),
                    cornerRadius = CornerRadius(radius * 0.25f)
                )
                drawRoundRect(
                    color = character.accentColor,
                    topLeft = Offset(-radius * 0.56f, -radius * 1.38f),
                    size = Size(radius * 0.22f, radius * 0.62f),
                    cornerRadius = CornerRadius(radius * 0.12f)
                )
                drawRoundRect(
                    color = character.bodyColor,
                    topLeft = Offset(radius * 0.22f, -radius * 1.55f),
                    size = Size(radius * 0.46f, radius * 0.95f),
                    cornerRadius = CornerRadius(radius * 0.25f)
                )
                drawRoundRect(
                    color = character.accentColor,
                    topLeft = Offset(radius * 0.34f, -radius * 1.38f),
                    size = Size(radius * 0.22f, radius * 0.62f),
                    cornerRadius = CornerRadius(radius * 0.12f)
                )
            }
            CritterSpecies.CAT -> {
                // Pointed cat ears
                val leftEar = Path().apply {
                    moveTo(-radius * 0.85f, -radius * 0.15f)
                    lineTo(-radius * 0.72f, -radius * 1.18f)
                    lineTo(-radius * 0.12f, -radius * 0.68f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(radius * 0.85f, -radius * 0.15f)
                    lineTo(radius * 0.72f, -radius * 1.18f)
                    lineTo(radius * 0.12f, -radius * 0.68f)
                    close()
                }
                drawPath(leftEar, character.bodyColor)
                drawPath(rightEar, character.bodyColor)
                drawPath(leftEar, outline, style = Stroke(strokeW * 0.8f))
                drawPath(rightEar, outline, style = Stroke(strokeW * 0.8f))
            }
            CritterSpecies.FOX -> {
                // Big fox ears + fluffy tail hint
                drawOval(
                    color = character.accentColor,
                    topLeft = Offset(-radius * 1.30f, radius * 0.02f),
                    size = Size(radius * 0.55f, radius * 0.36f)
                )
                val leftEar = Path().apply {
                    moveTo(-radius * 0.90f, -radius * 0.10f)
                    lineTo(-radius * 0.84f, -radius * 1.28f)
                    lineTo(-radius * 0.10f, -radius * 0.65f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(radius * 0.90f, -radius * 0.10f)
                    lineTo(radius * 0.84f, -radius * 1.28f)
                    lineTo(radius * 0.10f, -radius * 0.65f)
                    close()
                }
                drawPath(leftEar, character.bodyColor)
                drawPath(rightEar, character.bodyColor)
                drawPath(leftEar, outline, style = Stroke(strokeW * 0.8f))
                drawPath(rightEar, outline, style = Stroke(strokeW * 0.8f))
            }
            CritterSpecies.CHICK -> {
                // Cute golden feather tuft
                drawOval(
                    color = character.bodyColor,
                    topLeft = Offset(-radius * 0.28f, -radius * 1.20f),
                    size = Size(radius * 0.38f, radius * 0.50f)
                )
                drawOval(
                    color = character.accentColor,
                    topLeft = Offset(radius * 0.04f, -radius * 1.12f),
                    size = Size(radius * 0.28f, radius * 0.40f)
                )
            }
            CritterSpecies.AXOLOTL -> {
                // Adorable pink frilly axolotl gills
                listOf(-0.28f, 0.0f, 0.28f).forEach { dy ->
                    drawLine(
                        color = character.accentColor,
                        start = Offset(-radius * 0.80f, radius * dy),
                        end = Offset(-radius * 1.28f, radius * (dy - 0.12f)),
                        strokeWidth = radius * 0.22f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = character.accentColor,
                        start = Offset(radius * 0.80f, radius * dy),
                        end = Offset(radius * 1.28f, radius * (dy - 0.12f)),
                        strokeWidth = radius * 0.22f,
                        cap = StrokeCap.Round
                    )
                }
            }
            CritterSpecies.SLIME -> {
                // Tiny happy arm nubs
                drawOval(
                    color = character.bodyColor,
                    topLeft = Offset(-radius * 1.15f, -radius * 0.04f),
                    size = Size(radius * 0.42f, radius * 0.32f)
                )
                drawOval(
                    color = character.bodyColor,
                    topLeft = Offset(radius * 0.73f, -radius * 0.04f),
                    size = Size(radius * 0.42f, radius * 0.32f)
                )
            }
        }

        // Main plump body with soft gradient
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(character.highlightColor, character.bodyColor, character.shadowColor),
                center = Offset(-radius * 0.28f, -radius * 0.35f),
                radius = radius * 1.45f
            ),
            radius = radius,
            center = Offset.Zero
        )

        // Crisp dark cartoon outline
        drawCircle(
            color = outline,
            radius = radius,
            center = Offset.Zero,
            style = Stroke(width = strokeW)
        )

        // Glossy specular shine bubble
        drawOval(
            color = CloudWhite.copy(alpha = 0.65f),
            topLeft = Offset(-radius * 0.56f, -radius * 0.68f),
            size = Size(radius * 0.42f, radius * 0.24f)
        )
        drawCircle(
            color = CloudWhite.copy(alpha = 0.55f),
            radius = radius * 0.08f,
            center = Offset(-radius * 0.12f, -radius * 0.64f)
        )

        // Fox belly/muzzle fluff
        if (character.species == CritterSpecies.FOX) {
            drawOval(
                color = character.accentColor.copy(alpha = 0.92f),
                topLeft = Offset(-radius * 0.52f, radius * 0.12f),
                size = Size(radius * 1.04f, radius * 0.68f)
            )
        }

        // Rosy blush cheeks
        drawOval(
            color = character.cheekColor.copy(alpha = 0.72f),
            topLeft = Offset(-radius * 0.66f, radius * 0.06f),
            size = Size(radius * 0.34f, radius * 0.20f)
        )
        drawOval(
            color = character.cheekColor.copy(alpha = 0.72f),
            topLeft = Offset(radius * 0.32f, radius * 0.06f),
            size = Size(radius * 0.34f, radius * 0.20f)
        )

        // Expressive eyes
        val eyeY = -radius * 0.12f
        val leftEyeX = -radius * 0.32f
        val rightEyeX = radius * 0.32f

        when (expression) {
            CritterExpression.BONK -> {
                // Funny X eyes
                listOf(leftEyeX, rightEyeX).forEach { ex ->
                    val s = radius * 0.13f
                    drawLine(outline, Offset(ex - s, eyeY - s), Offset(ex + s, eyeY + s), strokeWidth = strokeW, cap = StrokeCap.Round)
                    drawLine(outline, Offset(ex + s, eyeY - s), Offset(ex - s, eyeY + s), strokeWidth = strokeW, cap = StrokeCap.Round)
                }
            }
            CritterExpression.EXCITED -> {
                // Happy crescent arc eyes
                listOf(leftEyeX, rightEyeX).forEach { ex ->
                    drawArc(
                        color = outline,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(ex - radius * 0.16f, eyeY - radius * 0.12f),
                        size = Size(radius * 0.32f, radius * 0.28f),
                        style = Stroke(strokeW * 1.15f, cap = StrokeCap.Round)
                    )
                }
            }
            else -> {
                // Big glossy dark eyes with sparkle dots
                val eyeR = radius * 0.19f
                listOf(leftEyeX, rightEyeX).forEach { ex ->
                    drawCircle(outline, radius = eyeR, center = Offset(ex, eyeY))
                    drawCircle(CloudWhite, radius = eyeR * 0.42f, center = Offset(ex - eyeR * 0.28f, eyeY - eyeR * 0.28f))
                    drawCircle(CloudWhite, radius = eyeR * 0.20f, center = Offset(ex + eyeR * 0.32f, eyeY + eyeR * 0.26f))
                }
            }
        }

        // Mouth or beak
        if (character.species == CritterSpecies.CHICK) {
            val beak = Path().apply {
                moveTo(-radius * 0.16f, radius * 0.14f)
                lineTo(radius * 0.16f, radius * 0.14f)
                lineTo(0f, radius * 0.38f)
                close()
            }
            drawPath(beak, character.accentColor)
            drawPath(beak, outline, style = Stroke(strokeW * 0.55f))
        } else {
            when (expression) {
                CritterExpression.WHOA, CritterExpression.BONK -> {
                    drawCircle(
                        color = Color(0xFF8C1D40),
                        radius = radius * 0.12f,
                        center = Offset(0f, radius * 0.24f)
                    )
                }
                else -> {
                    drawArc(
                        color = outline,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(-radius * 0.18f, radius * 0.04f),
                        size = Size(radius * 0.36f, radius * 0.26f),
                        style = Stroke(strokeW * 0.85f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

fun DrawScope.drawStarShape(center: Offset, outerRadius: Float, color: Color) {
    val path = Path()
    val innerRadius = outerRadius * 0.45f
    val points = 5
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-PI / 2 + i * PI / points).toFloat()
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

fun lerpColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k
    )
}
