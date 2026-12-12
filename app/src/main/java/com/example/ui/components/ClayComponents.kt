package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.BudgetBucket
import com.example.model.LifeCategory
import com.example.model.UiSurfaceStyle
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun categoryColor(category: LifeCategory): Color = when (category) {
    LifeCategory.ACADEMICS -> Color(0xFF38BDF8)
    LifeCategory.PROJECTS -> Color(0xFFA855F7)
    LifeCategory.CREATOR -> Color(0xFFF43F5E)
    LifeCategory.LEADERSHIP -> Color(0xFFF59E0B)
    LifeCategory.WELLBEING -> Color(0xFF10B981)
    LifeCategory.PERSONAL -> Color(0xFFEC4899)
}

/**
 * Living animated Liquid Glass & Morphism radial orb field behind the entire UI
 * so every card refracts real depth, ambient glow, and silk aurora waves.
 */
@Composable
fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    val clay = LocalNexoraClay.current
    val transition = rememberInfiniteTransition(label = "liquidBackdrop")
    val drift1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "drift1"
    )
    val drift2 by transition.animateFloat(
        initialValue = PI.toFloat(),
        targetValue = (3f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "drift2"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(8500, easing = LinearEasing)),
        label = "wavePhase"
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Reverse),
        label = "starShimmer"
    )

    val styleAuraMultiplier = when (clay.surfaceStyle) {
        UiSurfaceStyle.LIQUID_MORPHISM -> 1.35f
        UiSurfaceStyle.LIQUID_GLASS -> 1.10f
        UiSurfaceStyle.CLAYMORPHISM -> 0.90f
        UiSurfaceStyle.SKEUOMORPHISM -> 0.72f
        UiSurfaceStyle.NEUMORPHISM -> 0.45f
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(clay.bg)
    ) {
        val w = size.width
        val h = size.height
        val alphaScale = (if (clay.isDark) 0.27f else 0.19f) * styleAuraMultiplier

        // 1. Calm drifting ocean-teal & indigo liquid orbs
        val orb1Center = Offset(
            x = w * (0.20f + 0.14f * cos(drift1)),
            y = h * (0.16f + 0.08f * sin(drift1))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(clay.coderTeal.copy(alpha = alphaScale.coerceAtMost(0.45f)), Color.Transparent),
                center = orb1Center,
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.82f + 0.12f * cos(drift2)),
            y = h * (0.54f + 0.12f * sin(drift2))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CalmIndigo.copy(alpha = (alphaScale * 0.85f).coerceAtMost(0.40f)), Color.Transparent),
                center = orb2Center,
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = w * (0.36f + 0.10f * sin(drift1)),
            y = h * (0.86f + 0.06f * cos(drift2))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(clay.calmMint.copy(alpha = (alphaScale * 0.78f).coerceAtMost(0.38f)), Color.Transparent),
                center = orb3Center,
                radius = w * 0.70f
            ),
            radius = w * 0.70f,
            center = orb3Center
        )

        // 2. Subtle Coder Dot-Matrix Constellation Field
        val cols = 7
        val rows = 11
        val dotBaseAlpha = (if (clay.isDark) 0.09f else 0.06f) * styleAuraMultiplier
        for (r in 1 until rows) {
            for (c in 1 until cols) {
                val dx = (w / cols) * c
                val dy = (h / rows) * r + 5f * sin(wavePhase + c * 0.6f + r * 0.4f)
                val pulse = 0.5f + 0.5f * sin(wavePhase + (c + r) * 0.5f)
                drawCircle(
                    color = clay.coderTeal.copy(alpha = (dotBaseAlpha * pulse).coerceAtMost(0.24f)),
                    radius = 1.6.dp.toPx(),
                    center = Offset(dx, dy)
                )
            }
        }

        // 3. Fluidic Multi-Layer Aurora Silk Waves
        fun drawAuroraWave(
            baseY: Float,
            amplitude: Float,
            freq: Float,
            phaseOffset: Float,
            fillColors: List<Color>,
            crestColor: Color
        ) {
            val fillPath = Path()
            val crestPath = Path()
            val steps = 36
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = w * t
                val y = baseY +
                    amplitude * sin(t * freq * PI.toFloat() + wavePhase + phaseOffset) +
                    (amplitude * 0.45f) * cos(t * (freq * 1.7f) * PI.toFloat() - wavePhase * 0.8f)
                if (i == 0) {
                    crestPath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    crestPath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(fillColors, startY = baseY - amplitude, endY = h)
            )
            drawPath(
                path = crestPath,
                color = crestColor,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        drawAuroraWave(
            baseY = h * 0.34f,
            amplitude = 28.dp.toPx(),
            freq = 1.8f,
            phaseOffset = 0f,
            fillColors = listOf(
                clay.coderTeal.copy(alpha = (if (clay.isDark) 0.06f else 0.05f) * styleAuraMultiplier),
                Color.Transparent
            ),
            crestColor = clay.coderTeal.copy(alpha = (if (clay.isDark) 0.18f else 0.14f) * styleAuraMultiplier)
        )
        drawAuroraWave(
            baseY = h * 0.62f,
            amplitude = 34.dp.toPx(),
            freq = 2.2f,
            phaseOffset = 1.9f,
            fillColors = listOf(
                clay.calmMint.copy(alpha = (if (clay.isDark) 0.07f else 0.05f) * styleAuraMultiplier),
                Color.Transparent
            ),
            crestColor = clay.calmMint.copy(alpha = (if (clay.isDark) 0.16f else 0.12f) * styleAuraMultiplier)
        )
        drawAuroraWave(
            baseY = h * 0.82f,
            amplitude = 22.dp.toPx(),
            freq = 2.6f,
            phaseOffset = 3.7f,
            fillColors = listOf(
                CalmIndigo.copy(alpha = (if (clay.isDark) 0.06f else 0.04f) * styleAuraMultiplier),
                Color.Transparent
            ),
            crestColor = clay.metallicGold.copy(alpha = (if (clay.isDark) 0.14f else 0.09f) * styleAuraMultiplier)
        )

        // 4. Subtle drifting firefly bokeh
        val starCoords = listOf(
            0.12f to 0.14f, 0.84f to 0.11f, 0.62f to 0.28f,
            0.19f to 0.48f, 0.90f to 0.62f, 0.44f to 0.74f,
            0.73f to 0.89f, 0.10f to 0.91f, 0.52f to 0.16f
        )
        starCoords.forEachIndexed { idx, (sx, sy) ->
            val twinkle = 0.28f + 0.62f * ((shimmer + idx * 0.13f) % 1f)
            val center = Offset(
                w * sx + 10f * cos(drift1 + idx),
                h * sy + 10f * sin(drift2 + idx)
            )
            drawCircle(
                color = (if (idx % 3 == 0) clay.champagneTint else clay.coderTeal).copy(alpha = (if (clay.isDark) 0.24f else 0.13f) * twinkle),
                radius = (2.0f + (idx % 3)).dp.toPx(),
                center = center
            )
        }
    }
}

/**
 * Multi-Effect Luxury Card dynamically adapting across all 5 surface styles:
 * Liquid Glass, Claymorphism, Skeuomorphism, Neumorphism, and Liquid Morphism.
 * Instant spring response (zero lag) on tap.
 */
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    accentGlow: Color? = null,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val clay = LocalNexoraClay.current
    val style = clay.surfaceStyle
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 650f),
        label = "clayScale"
    )
    val glintTransition = rememberInfiniteTransition(label = "cardGlint")
    val glintOffset by glintTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "glintSweep"
    )

    val effectiveCorner = when (style) {
        UiSurfaceStyle.CLAYMORPHISM -> (cornerRadius + 6.dp).coerceAtMost(34.dp)
        UiSurfaceStyle.SKEUOMORPHISM -> (cornerRadius - 6.dp).coerceAtLeast(14.dp)
        UiSurfaceStyle.LIQUID_MORPHISM -> (cornerRadius + 4.dp).coerceAtMost(32.dp)
        else -> cornerRadius
    }
    val shape = RoundedCornerShape(effectiveCorner)
    val glowColor = accentGlow ?: clay.accent
    val topRim = if (accentGlow != null) accentGlow.copy(alpha = 0.78f) else clay.glassHighlight

    val bodyBrush = when (style) {
        UiSurfaceStyle.LIQUID_GLASS -> Brush.linearGradient(
            colors = listOf(
                (if (elevated) clay.cardElevated else clay.glassSurface).copy(alpha = if (clay.isDark) 0.84f else 0.88f),
                glowColor.copy(alpha = if (clay.isDark) 0.14f else 0.09f),
                clay.cardBase.copy(alpha = if (clay.isDark) 0.74f else 0.80f)
            ),
            start = Offset.Zero,
            end = Offset(950f, 950f)
        )
        UiSurfaceStyle.CLAYMORPHISM -> Brush.verticalGradient(
            colors = listOf(
                clay.cardElevated.copy(alpha = 0.96f),
                glowColor.copy(alpha = if (clay.isDark) 0.18f else 0.11f),
                clay.cardBase.copy(alpha = 0.95f)
            )
        )
        UiSurfaceStyle.SKEUOMORPHISM -> Brush.verticalGradient(
            colors = if (clay.isDark) listOf(
                Color(0xFF1F2B3D),
                Color(0xFF141E2C),
                Color(0xFF0E1622)
            ) else listOf(
                Color(0xFFF9FCFD),
                Color(0xFFE7EFF2),
                Color(0xFFD6E2E8)
            )
        )
        UiSurfaceStyle.NEUMORPHISM -> Brush.linearGradient(
            colors = if (clay.isDark) listOf(
                Color(0xFF131D2D),
                Color(0xFF101928)
            ) else listOf(
                Color(0xFFF3F8F9),
                Color(0xFFE5EFF2)
            ),
            start = Offset.Zero,
            end = Offset(700f, 700f)
        )
        UiSurfaceStyle.LIQUID_MORPHISM -> Brush.linearGradient(
            colors = listOf(
                glowColor.copy(alpha = if (clay.isDark) 0.22f else 0.14f),
                clay.glassSurface.copy(alpha = if (clay.isDark) 0.84f else 0.90f),
                CalmIndigo.copy(alpha = if (clay.isDark) 0.16f else 0.08f)
            ),
            start = Offset(glintOffset * 400f, 0f),
            end = Offset(900f, 900f)
        )
    }

    val shadowElevation = when (style) {
        UiSurfaceStyle.NEUMORPHISM -> if (pressed) 2.dp else if (elevated) 10.dp else 6.dp
        UiSurfaceStyle.SKEUOMORPHISM -> if (pressed) 2.dp else if (elevated) 14.dp else 8.dp
        UiSurfaceStyle.CLAYMORPHISM -> if (pressed) 4.dp else if (elevated) 24.dp else 14.dp
        else -> if (pressed) 3.dp else if (elevated) 22.dp else 12.dp
    }

    val borderStrokeWidth = when (style) {
        UiSurfaceStyle.SKEUOMORPHISM -> 2.dp
        UiSurfaceStyle.CLAYMORPHISM -> 1.8.dp
        UiSurfaceStyle.LIQUID_MORPHISM -> if (elevated) 2.dp else 1.6.dp
        UiSurfaceStyle.NEUMORPHISM -> 1.2.dp
        UiSurfaceStyle.LIQUID_GLASS -> if (elevated) 1.8.dp else 1.4.dp
    }

    val borderBrush = when (style) {
        UiSurfaceStyle.LIQUID_MORPHISM -> Brush.linearGradient(
            colors = listOf(
                glowColor,
                clay.champagneTint.copy(alpha = 0.82f),
                CalmIndigo.copy(alpha = 0.72f),
                clay.coderTeal
            ),
            start = Offset(glintOffset * 300f, 0f),
            end = Offset(850f - glintOffset * 200f, 850f)
        )
        UiSurfaceStyle.SKEUOMORPHISM -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (clay.isDark) 0.34f else 0.95f),
                clay.metallicGold.copy(alpha = 0.55f),
                Color.Black.copy(alpha = if (clay.isDark) 0.85f else 0.38f)
            )
        )
        UiSurfaceStyle.NEUMORPHISM -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (clay.isDark) 0.14f else 0.92f),
                clay.clayBottomShadow.copy(alpha = if (clay.isDark) 0.65f else 0.25f)
            ),
            start = Offset.Zero,
            end = Offset(800f, 800f)
        )
        UiSurfaceStyle.CLAYMORPHISM -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (clay.isDark) 0.32f else 0.96f),
                glowColor.copy(alpha = 0.50f),
                clay.clayBottomShadow.copy(alpha = 0.55f)
            )
        )
        UiSurfaceStyle.LIQUID_GLASS -> Brush.linearGradient(
            colors = listOf(
                topRim,
                clay.metallicGold.copy(alpha = if (elevated) 0.65f else 0.30f),
                clay.clayTopHighlight.copy(alpha = 0.28f),
                clay.clayBottomShadow.copy(alpha = 0.62f)
            ),
            start = Offset.Zero,
            end = Offset(850f, 850f)
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = clay.clayBottomShadow,
                spotColor = if (style == UiSurfaceStyle.NEUMORPHISM) clay.clayBottomShadow else glowColor.copy(alpha = if (elevated) 0.48f else 0.34f)
            )
            .clip(shape)
            .background(bodyBrush)
            .drawBehind {
                val rPx = effectiveCorner.toPx()
                when (style) {
                    UiSurfaceStyle.CLAYMORPHISM -> {
                        // Deep sculpted clay inner pillow highlight + puffy bottom occlusion
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (clay.isDark) 0.18f else 0.78f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.38f
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    clay.clayBottomShadow.copy(alpha = if (clay.isDark) 0.42f else 0.22f)
                                ),
                                startY = size.height * 0.64f,
                                endY = size.height
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                    UiSurfaceStyle.SKEUOMORPHISM -> {
                        // Top metallic catchline + machined recessed bottom groove
                        drawLine(
                            color = Color.White.copy(alpha = if (clay.isDark) 0.24f else 0.85f),
                            start = Offset(rPx * 0.4f, 3f),
                            end = Offset(size.width - rPx * 0.4f, 3f),
                            strokeWidth = 2.dp.toPx()
                        )
                        drawRoundRect(
                            color = glowColor.copy(alpha = 0.08f),
                            topLeft = Offset(3f, 3f),
                            size = Size((size.width - 6f).coerceAtLeast(1f), (size.height - 6f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius((rPx - 3f).coerceAtLeast(1f), (rPx - 3f).coerceAtLeast(1f)),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                    UiSurfaceStyle.NEUMORPHISM -> {
                        // Quiet soft matte top-left light rim
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (clay.isDark) 0.07f else 0.60f),
                            topLeft = Offset(2f, 2f),
                            size = Size((size.width - 4f).coerceAtLeast(1f), (size.height - 4f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius((rPx - 2f).coerceAtLeast(1f), (rPx - 2f).coerceAtLeast(1f)),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                    UiSurfaceStyle.LIQUID_GLASS, UiSurfaceStyle.LIQUID_MORPHISM -> {
                        // Caustic top reflection + bottom depth + diamond rim + live glint sweep
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    clay.champagneTint.copy(alpha = if (clay.isDark) 0.22f else 0.68f),
                                    glowColor.copy(alpha = if (clay.isDark) 0.06f else 0.08f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.46f
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    clay.clayBottomShadow.copy(alpha = if (clay.isDark) 0.28f else 0.14f)
                                ),
                                startY = size.height * 0.72f,
                                endY = size.height
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (clay.isDark) 0.11f else 0.44f),
                            topLeft = Offset(2f, 2f),
                            size = Size((size.width - 4f).coerceAtLeast(1f), (size.height - 4f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius((rPx - 2f).coerceAtLeast(1f), (rPx - 2f).coerceAtLeast(1f)),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        if (elevated || style == UiSurfaceStyle.LIQUID_MORPHISM) {
                            val sweepX = size.width * glintOffset
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        clay.champagneTint.copy(alpha = if (clay.isDark) 0.12f else 0.24f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX - 200f, 0f),
                                    end = Offset(sweepX + 200f, size.height)
                                ),
                                cornerRadius = CornerRadius(rPx, rPx)
                            )
                        }
                    }
                }
            }
            .border(
                width = borderStrokeWidth,
                brush = borderBrush,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = glowColor),
                            role = Role.Button,
                            onClick = onClick
                        )
                } else Modifier
            )
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Floating Morphism Dock Container (Top Bar, Bottom Dock, Rail) adapting to active UiSurfaceStyle.
 */
@Composable
fun LiquidGlassDock(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val clay = LocalNexoraClay.current
    val style = clay.surfaceStyle
    val effectiveRadius = when (style) {
        UiSurfaceStyle.SKEUOMORPHISM -> (cornerRadius - 6.dp).coerceAtLeast(16.dp)
        UiSurfaceStyle.CLAYMORPHISM -> (cornerRadius + 4.dp).coerceAtMost(34.dp)
        else -> cornerRadius
    }
    val shape = RoundedCornerShape(effectiveRadius)
    val dockBrush = when (style) {
        UiSurfaceStyle.SKEUOMORPHISM -> Brush.verticalGradient(
            if (clay.isDark) listOf(Color(0xFF202C3D), Color(0xFF121A28)) else listOf(Color(0xFFF6FAFB), Color(0xFFD8E4EA))
        )
        UiSurfaceStyle.NEUMORPHISM -> Brush.verticalGradient(
            if (clay.isDark) listOf(Color(0xFF131D2D), Color(0xFF0F1826)) else listOf(Color(0xFFF1F7F8), Color(0xFFE5EFF2))
        )
        UiSurfaceStyle.LIQUID_MORPHISM -> Brush.horizontalGradient(
            listOf(
                clay.accent.copy(alpha = if (clay.isDark) 0.16f else 0.10f),
                clay.cardElevated.copy(alpha = if (clay.isDark) 0.90f else 0.94f),
                CalmIndigo.copy(alpha = if (clay.isDark) 0.16f else 0.08f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                clay.cardElevated.copy(alpha = if (clay.isDark) 0.90f else 0.94f),
                clay.glassSurface.copy(alpha = if (clay.isDark) 0.80f else 0.84f)
            )
        )
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = if (style == UiSurfaceStyle.NEUMORPHISM) 10.dp else 18.dp,
                shape = shape,
                ambientColor = clay.clayBottomShadow,
                spotColor = clay.accent.copy(alpha = 0.36f)
            )
            .clip(shape)
            .background(dockBrush)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            clay.champagneTint.copy(alpha = if (clay.isDark) 0.12f else 0.45f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.45f
                    ),
                    cornerRadius = CornerRadius(effectiveRadius.toPx(), effectiveRadius.toPx())
                )
            }
            .border(
                width = if (style == UiSurfaceStyle.SKEUOMORPHISM) 1.8.dp else 1.4.dp,
                brush = Brush.linearGradient(
                    colors = if (style == UiSurfaceStyle.LIQUID_MORPHISM) {
                        listOf(clay.accent, clay.champagneTint.copy(alpha = 0.72f), CalmIndigo.copy(alpha = 0.65f))
                    } else {
                        listOf(clay.glassHighlight, clay.metallicGold.copy(alpha = 0.42f), clay.clayBottomShadow.copy(alpha = 0.48f))
                    }
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Tactile Sculpted Pill Button with surface-style awareness & zero-lag spring press.
 */
@Composable
fun ClayPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    filled: Boolean = true,
    accentOverride: Color? = null,
    enabled: Boolean = true
) {
    val clay = LocalNexoraClay.current
    val style = clay.surfaceStyle
    val accent = accentOverride ?: clay.accent
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.945f else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 700f),
        label = "pillScale"
    )

    val containerBrush = when {
        !enabled -> Brush.verticalGradient(listOf(clay.cardElevated.copy(alpha = 0.45f), clay.cardBase.copy(alpha = 0.45f)))
        filled -> when (style) {
            UiSurfaceStyle.SKEUOMORPHISM -> Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.72f)))
            UiSurfaceStyle.LIQUID_MORPHISM -> Brush.horizontalGradient(listOf(accent, CalmIndigo.copy(alpha = 0.88f)))
            else -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.96f), accent.copy(alpha = 0.78f)))
        }
        else -> Brush.verticalGradient(listOf(clay.cardElevated.copy(alpha = 0.88f), clay.glassSurface.copy(alpha = 0.76f)))
    }
    val contentColor = when {
        !enabled -> clay.textMuted
        filled -> if (clay.isDark && accent != AccentPlasmaViolet && accent != AccentCrimsonNeon && style != UiSurfaceStyle.LIQUID_MORPHISM) Color(0xFF061018) else Color.White
        else -> clay.textPrimary
    }
    val shape = when (style) {
        UiSurfaceStyle.SKEUOMORPHISM -> RoundedCornerShape(14.dp)
        UiSurfaceStyle.CLAYMORPHISM -> RoundedCornerShape(22.dp)
        else -> RoundedCornerShape(18.dp)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 2.dp else 8.dp,
                shape = shape,
                spotColor = if (filled) accent.copy(alpha = 0.5f) else clay.clayBottomShadow
            )
            .clip(shape)
            .background(containerBrush)
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (filled) Color.White.copy(alpha = 0.48f) else clay.glassHighlight,
                        clay.clayBottomShadow.copy(alpha = 0.45f)
                    )
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    icon()
                }
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile 3D Morphism Segmented Control adapting to active UiSurfaceStyle with instant tap spring.
 */
@Composable
fun ClaySegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    val style = clay.surfaceStyle
    val outerRadius = when (style) {
        UiSurfaceStyle.SKEUOMORPHISM -> 14.dp
        UiSurfaceStyle.CLAYMORPHISM -> 24.dp
        else -> 20.dp
    }
    val shape = RoundedCornerShape(outerRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (style == UiSurfaceStyle.NEUMORPHISM) 4.dp else 7.dp, shape, ambientColor = clay.clayBottomShadow)
            .clip(shape)
            .background(clay.glassSurface)
            .border(1.3.dp, clay.glassHighlight.copy(alpha = 0.48f), shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val itemShape = RoundedCornerShape((outerRadius - 4.dp).coerceAtLeast(10.dp))
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.95f else 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
                label = "segScale_$idx"
            )
            val activeBrush = when (style) {
                UiSurfaceStyle.LIQUID_MORPHISM -> Brush.horizontalGradient(listOf(clay.accent, CalmIndigo.copy(alpha = 0.85f)))
                UiSurfaceStyle.SKEUOMORPHISM -> Brush.verticalGradient(listOf(clay.accent, clay.accent.copy(alpha = 0.70f)))
                else -> Brush.verticalGradient(listOf(clay.accent.copy(alpha = 0.94f), clay.accent.copy(alpha = 0.74f)))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(itemShape)
                    .background(
                        if (selected) activeBrush else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .then(
                        if (selected) Modifier.border(
                            1.1.dp,
                            Color.White.copy(alpha = 0.46f),
                            itemShape
                        ) else Modifier
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(color = clay.accent),
                        role = Role.Tab,
                        onClick = { onSelect(idx) }
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) {
                        if (clay.isDark && clay.accent != AccentPlasmaViolet && clay.accent != AccentCrimsonNeon && style != UiSurfaceStyle.LIQUID_MORPHISM) Color(0xFF061018) else Color.White
                    } else clay.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Tactile 3D Morphism Filter Chip with instant zero-lag tap response.
 */
@Composable
fun ClayFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val clay = LocalNexoraClay.current
    val style = clay.surfaceStyle
    val shape = when (style) {
        UiSurfaceStyle.SKEUOMORPHISM -> RoundedCornerShape(10.dp)
        UiSurfaceStyle.CLAYMORPHISM -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(15.dp)
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
        label = "chipScale"
    )
    val bgBrush = if (selected) {
        if (style == UiSurfaceStyle.LIQUID_MORPHISM) {
            Brush.horizontalGradient(listOf(clay.accent.copy(alpha = 0.34f), CalmIndigo.copy(alpha = 0.24f)))
        } else {
            Brush.verticalGradient(listOf(clay.accent.copy(alpha = 0.32f), clay.accent.copy(alpha = 0.14f)))
        }
    } else {
        Brush.verticalGradient(listOf(clay.cardElevated.copy(alpha = 0.80f), clay.glassSurface.copy(alpha = 0.68f)))
    }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (selected) 7.dp else 3.dp, shape, spotColor = clay.accent.copy(alpha = 0.36f))
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.2.dp,
                color = if (selected) clay.accent.copy(alpha = 0.78f) else clay.clayTopHighlight.copy(alpha = 0.45f),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = clay.accent),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides if (selected) clay.accent else clay.textMuted) {
                leadingIcon()
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) clay.accent else clay.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 3D Clay-Glass Modal Dialog replacing flat AlertDialog everywhere.
 */
@Composable
fun ClayGlassDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val clay = LocalNexoraClay.current
    Dialog(onDismissRequest = onDismissRequest) {
        ClayCard(
            elevated = true,
            accentGlow = clay.accent,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(color = clay.textPrimary)) {
                title()
            }
            Spacer(Modifier.height(12.dp))
            ProvideTextStyle(MaterialTheme.typography.bodyMedium.copy(color = clay.textPrimary)) {
                text()
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dismissButton != null) {
                    dismissButton()
                    Spacer(Modifier.width(8.dp))
                }
                confirmButton()
            }
        }
    }
}

@Composable
fun ClayTagBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun NexoraLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val clay = LocalNexoraClay.current
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f

        val hex = Path().apply {
            for (i in 0 until 6) {
                val angle = (PI / 3.0) * i - PI / 6.0
                val px = cx + r * 0.92f * cos(angle).toFloat()
                val py = cy + r * 0.92f * sin(angle).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(
            path = hex,
            brush = Brush.linearGradient(listOf(clay.accent, AccentPlasmaViolet)),
            style = Stroke(width = r * 0.17f)
        )
        drawCircle(
            color = clay.accent.copy(alpha = 0.28f),
            radius = r * 0.48f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = clay.accent,
            radius = r * 0.21f,
            center = Offset(cx, cy)
        )
    }
}

@Composable
fun ProgressRingCanvas(
    progress: Float,
    label: String,
    subLabel: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 110.dp,
    accent: Color = LocalNexoraClay.current.accent
) {
    val clay = LocalNexoraClay.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "ringProgress"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(ringSize)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.13f
            val inset = Offset(stroke / 2f, stroke / 2f)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            // Recessed 3D track trough
            drawArc(
                color = clay.clayBottomShadow.copy(alpha = 0.35f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke + 3.dp.toPx(), cap = StrokeCap.Round),
                topLeft = inset,
                size = arcSize
            )
            drawArc(
                color = clay.textMuted.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                topLeft = inset,
                size = arcSize
            )
            // Soft outer neon/champagne halo under active arc
            drawArc(
                color = accent.copy(alpha = 0.24f),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = stroke + 6.dp.toPx(), cap = StrokeCap.Round),
                topLeft = inset,
                size = arcSize
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(accent, clay.champagneTint, AccentPlasmaViolet, accent)),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                topLeft = inset,
                size = arcSize
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = clay.textPrimary
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = clay.textMuted
            )
        }
    }
}

@Composable
fun PomodoroRingCanvas(
    fractionRemaining: Float,
    timeFormatted: String,
    modeLabel: String,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    val animated by animateFloatAsState(
        targetValue = fractionRemaining.coerceIn(0f, 1f),
        label = "pomoArc"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(230.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 20.dp.toPx()
            val pad = stroke / 2f + 8.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)

            drawCircle(
                color = clay.cardElevated,
                radius = size.minDimension / 2f - 4.dp.toPx(),
                style = Stroke(width = 4.dp.toPx())
            )
            drawArc(
                color = clay.textMuted.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                topLeft = Offset(pad, pad),
                size = arcSize
            )
            drawArc(
                brush = Brush.linearGradient(listOf(clay.accent, AccentPlasmaViolet)),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                topLeft = Offset(pad, pad),
                size = arcSize
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ClayTagBadge(
                text = if (isRunning) "ACTIVE • $modeLabel" else modeLabel,
                color = clay.accent
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = timeFormatted,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = clay.textPrimary
            )
        }
    }
}

@Composable
fun WellbeingTrendCanvas(
    moods: List<Int>,
    energies: List<Int>,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(clay.cardElevated.copy(alpha = 0.55f))
            .border(1.dp, clay.glassHighlight.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        val count = maxOf(moods.size, energies.size)
        if (count < 2) return@Canvas
        val stepX = size.width / (count - 1).coerceAtLeast(1)

        fun drawSeries(values: List<Int>, color: Color) {
            val path = Path()
            values.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = size.height - ((v.coerceIn(1, 5) - 1) / 4f) * (size.height * 0.8f) - size.height * 0.1f
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(color = color, radius = 4.5.dp.toPx(), center = Offset(x, y))
            }
            drawPath(path = path, color = color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }

        for (i in 0..2) {
            val gy = size.height * (0.2f + i * 0.3f)
            drawLine(
                color = clay.textMuted.copy(alpha = 0.15f),
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1.dp.toPx()
            )
        }
        drawSeries(energies, StatusWarning)
        drawSeries(moods, clay.accent)
    }
}

@Composable
fun BudgetAllocationBar(
    totalsByBucket: Map<BudgetBucket, Double>,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    val grandTotal = totalsByBucket.values.sum().coerceAtLeast(0.01)
    val colors = mapOf(
        BudgetBucket.NEEDS to Color(0xFF38BDF8),
        BudgetBucket.WANTS to Color(0xFFF59E0B),
        BudgetBucket.SAVINGS to Color(0xFF10B981),
        BudgetBucket.SHARING to Color(0xFFA855F7)
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(clay.cardElevated)
            .border(1.dp, clay.glassHighlight.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
    ) {
        var xOffset = 0f
        BudgetBucket.entries.forEach { bucket ->
            val v = totalsByBucket[bucket] ?: 0.0
            val w = ((v / grandTotal).toFloat()) * size.width
            if (w > 0f) {
                drawRoundRect(
                    color = colors[bucket] ?: clay.accent,
                    topLeft = Offset(xOffset, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                xOffset += w
            }
        }
    }
}

/**
 * Fluidic spring-animated card entrance for silky staggered reveals.
 */
@Composable
fun FluidEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (delayMillis > 0) kotlinx.coroutines.delay(delayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 280f)
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            scaleX = 0.96f + 0.04f * p
            scaleY = 0.96f + 0.04f * p
            translationY = (1f - p) * 24f
        }
    ) {
        content()
    }
}

/**
 * Animated Multi-Harmonic Fluid Wave Synthesizer Canvas for Calm Coding & Focus Flow.
 */
@Composable
fun FluidWaveformCanvas(
    isPlaying: Boolean,
    intensity: Float = 0.7f,
    speedMultiplier: Float = 1.0f,
    primaryColor: Color = LocalNexoraClay.current.coderTeal,
    secondaryColor: Color = LocalNexoraClay.current.calmMint,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    val transition = rememberInfiniteTransition(label = "fluidWaveSynth")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            tween(durationMillis = (3400 / speedMultiplier.coerceIn(0.4f, 2.5f)).toInt(), easing = LinearEasing)
        ),
        label = "synthPhase"
    )
    val animatedAmp by animateFloatAsState(
        targetValue = if (isPlaying) intensity.coerceIn(0.15f, 1.2f) else 0.22f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
        label = "ampSpring"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(clay.codeSurface.copy(alpha = 0.85f))
            .border(1.2.dp, primaryColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
    ) {
        val midY = size.height / 2f
        val maxAmp = size.height * 0.34f * animatedAmp

        // Subtle terminal oscilloscope center hairline
        drawLine(
            color = clay.textMuted.copy(alpha = 0.16f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )

        fun renderHarmonic(freq: Float, phaseShift: Float, ampFactor: Float, strokeColor: Color, strokeWidthDp: Dp) {
            val path = Path()
            val steps = 64
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val envelope = sin(t * PI).toFloat() // smooth tapered edges
                val y = midY + (maxAmp * ampFactor * envelope) *
                    sin(t * freq * (2f * PI).toFloat() + phase + phaseShift)
                val x = size.width * t
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = strokeColor.copy(alpha = 0.22f),
                style = Stroke(width = (strokeWidthDp + 4.dp).toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = strokeWidthDp.toPx(), cap = StrokeCap.Round)
            )
        }

        renderHarmonic(2.0f, 0f, 1.0f, primaryColor, 2.5.dp)
        renderHarmonic(3.2f, 1.4f, 0.72f, secondaryColor, 2.dp)
        renderHarmonic(4.6f, 2.8f, 0.45f, clay.metallicGold.copy(alpha = 0.82f), 1.4.dp)
    }
}

/**
 * Blinking Calm-Coder Terminal Ticker line (`> nexora://flow ... _`).
 */
@Composable
fun TypingCodeTicker(
    statusText: String,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    val pulseTransition = rememberInfiniteTransition(label = "cursorBlink")
    val cursorAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(580, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cursorAlpha"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(clay.codeSurface.copy(alpha = 0.88f))
            .border(1.dp, clay.coderTeal.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(clay.calmMint.copy(alpha = cursorAlpha))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = statusText,
            style = NexoraCodeTextStyle,
            color = clay.coderTeal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Text(
            text = " _",
            style = NexoraCodeTextStyle.copy(fontWeight = FontWeight.Bold),
            color = clay.metallicGold.copy(alpha = cursorAlpha)
        )
    }
}
