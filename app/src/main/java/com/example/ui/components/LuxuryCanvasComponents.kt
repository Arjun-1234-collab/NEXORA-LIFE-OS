package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusSuccess
import kotlinx.coroutines.delay

enum class BreathingPattern(
    val label: String,
    val inhaleSec: Int,
    val holdSec: Int,
    val exhaleSec: Int,
    val restSec: Int = 0
) {
    RELAX_478("4-7-8 Calm", 4, 7, 8, 0),
    BOX_4444("Box 4-4-4-4", 4, 4, 4, 4),
    SIGH("Physiological Sigh", 3, 1, 6, 1)
}

/**
 * Interactive 3D Liquid-Glass Breathing Orb with champagne-gold luxury halos.
 */
@Composable
fun BreathingOrbCanvas(
    pattern: BreathingPattern,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    var phaseLabel by remember(pattern, isActive) { mutableStateOf(if (isActive) "Inhale" else "Ready") }
    var targetRadius by remember(pattern, isActive) { mutableFloatStateOf(0.56f) }
    var secondsLeft by remember(pattern, isActive) { mutableIntStateOf(pattern.inhaleSec) }

    LaunchedEffect(pattern, isActive) {
        if (!isActive) {
            phaseLabel = "Ready"
            targetRadius = 0.56f
            secondsLeft = pattern.inhaleSec
            return@LaunchedEffect
        }
        while (true) {
            phaseLabel = "Inhale Slowly"
            targetRadius = 0.94f
            for (s in pattern.inhaleSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
            if (pattern.holdSec > 0) {
                phaseLabel = "Hold Gently"
                targetRadius = 0.94f
                for (s in pattern.holdSec downTo 1) {
                    secondsLeft = s
                    delay(1000)
                }
            }
            phaseLabel = "Exhale & Release"
            targetRadius = 0.48f
            for (s in pattern.exhaleSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
            if (pattern.restSec > 0) {
                phaseLabel = "Quiet Rest"
                targetRadius = 0.48f
                for (s in pattern.restSec downTo 1) {
                    secondsLeft = s
                    delay(1000)
                }
            }
        }
    }

    val animatedRadius by animateFloatAsState(
        targetValue = targetRadius,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "breathRadius"
    )
    val glowPulse = rememberInfiniteTransition(label = "orbGlow")
    val haloScale by glowPulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "halo"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(220.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val coreR = maxR * 0.68f * animatedRadius

            // Outer fluid calm ripple halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        clay.coderTeal.copy(alpha = if (isActive) 0.28f else 0.16f),
                        clay.calmMint.copy(alpha = if (isActive) 0.16f else 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * haloScale
                ),
                radius = maxR * haloScale,
                center = center
            )
            drawCircle(
                color = clay.coderTeal.copy(alpha = if (isActive) 0.25f else 0.12f),
                radius = (coreR + 20.dp.toPx()) * haloScale,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Brushed champagne & teal orbital ring
            drawCircle(
                brush = Brush.linearGradient(listOf(clay.coderTeal, clay.calmMint, clay.metallicGold)),
                radius = coreR + 10.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // 3D liquid-glass inner sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        clay.champagneTint.copy(alpha = 0.78f),
                        clay.coderTeal.copy(alpha = 0.72f),
                        StatusSuccess.copy(alpha = 0.48f)
                    ),
                    center = Offset(center.x - coreR * 0.28f, center.y - coreR * 0.28f),
                    radius = coreR * 1.3f
                ),
                radius = coreR,
                center = center
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (clay.isDark) Color.White else clay.textPrimary
            )
            if (isActive) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${secondsLeft}s",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = clay.champagneTint
                )
            } else {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = pattern.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = clay.textMuted
                )
            }
        }
    }
}

@Composable
fun LuxuryCrownBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = clay.coderTeal.copy(alpha = 0.15f),
        border = BorderStroke(1.1.dp, clay.metallicGold.copy(alpha = 0.52f)),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (clay.isDark) clay.champagneTint else clay.coderTeal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun CompoundingGrowthCanvas(
    points: List<Pair<Int, Double>>,
    modifier: Modifier = Modifier
) {
    val clay = LocalNexoraClay.current
    val maxVal = (points.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        if (points.size < 2) return@Canvas
        val padX = 16.dp.toPx()
        val padY = 14.dp.toPx()
        val chartW = (size.width - padX * 2).coerceAtLeast(10f)
        val chartH = (size.height - padY * 2).coerceAtLeast(10f)

        // Subtle horizontal 4K glass grid lines
        for (i in 0..3) {
            val gy = padY + chartH * (i / 3f)
            drawLine(
                color = clay.textMuted.copy(alpha = 0.16f),
                start = Offset(padX, gy),
                end = Offset(padX + chartW, gy),
                strokeWidth = 1.dp.toPx()
            )
        }

        val linePath = androidx.compose.ui.graphics.Path()
        val areaPath = androidx.compose.ui.graphics.Path()

        points.forEachIndexed { idx, (_, value) ->
            val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
            val normY = (value / maxVal).toFloat().coerceIn(0f, 1f)
            val y = padY + chartH * (1f - normY)
            if (idx == 0) {
                linePath.moveTo(x, y)
                areaPath.moveTo(x, padY + chartH)
                areaPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                areaPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                areaPath.lineTo(x, padY + chartH)
                areaPath.close()
            }
        }

        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                listOf(clay.accent.copy(alpha = 0.34f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = clay.accent.copy(alpha = 0.25f),
            style = Stroke(width = 8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )
        drawPath(
            path = linePath,
            brush = Brush.linearGradient(listOf(clay.metallicGold, clay.accent, clay.champagneTint)),
            style = Stroke(width = 3.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )

        points.forEachIndexed { idx, (_, value) ->
            val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
            val normY = (value / maxVal).toFloat().coerceIn(0f, 1f)
            val y = padY + chartH * (1f - normY)
            drawCircle(
                color = clay.champagneTint,
                radius = if (idx == points.lastIndex) 5.5.dp.toPx() else 3.5.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun InAppKnowledgeReaderDialog(
    title: String,
    category: String,
    description: String,
    keyTakeaways: List<String>,
    practicePrompt: String,
    internalSlug: String,
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)? = null,
    onMintFlashcard: () -> Unit,
    onAddStudyTask: () -> Unit,
    onDismiss: () -> Unit
) {
    val clay = LocalNexoraClay.current
    ClayGlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LuxuryCrownBadge(text = category.uppercase())
                    if (onToggleFavorite != null) {
                        androidx.compose.material3.TextButton(onClick = onToggleFavorite) {
                            Text(if (isFavorite) "★ Saved" else "☆ Bookmark", color = clay.accent)
                        }
                    }
                }
                Text(title, style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                ClayTagBadge(text = "IN-APP CODEX • $internalSlug", color = StatusSuccess)

                val bullets = keyTakeaways.ifEmpty {
                    listOf(
                        "Core Reference: $description",
                        "Review offline notes carefully, then test recall with a 3D Flashcard.",
                        "Connect this concept into your next 25-minute single-task Focus sprint."
                    )
                }
                ClayCard(contentPadding = PaddingValues(12.dp), accentGlow = clay.accent) {
                    Text("Key Mastery Takeaways", style = MaterialTheme.typography.labelLarge, color = clay.accent)
                    Spacer(Modifier.height(6.dp))
                    bullets.forEachIndexed { idx, point ->
                        Text("${idx + 1}. $point", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                    }
                }

                if (practicePrompt.isNotBlank()) {
                    ClayCard(contentPadding = PaddingValues(12.dp), accentGlow = StatusSuccess) {
                        Text("Interactive Action Challenge", style = MaterialTheme.typography.labelLarge, color = StatusSuccess)
                        Spacer(Modifier.height(4.dp))
                        Text(practicePrompt, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayPillButton(
                        text = "+ Mint Card",
                        onClick = onMintFlashcard,
                        filled = false,
                        modifier = Modifier.weight(1f)
                    )
                    ClayPillButton(
                        text = "+ Study Task",
                        onClick = onAddStudyTask,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            ClayPillButton(text = "Done Reading", onClick = onDismiss)
        }
    )
}
