package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.data.HabitAccent
import com.example.ui.theme.CadenceThemeTokens
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun habitAccentColor(accent: HabitAccent): Color = when (accent) {
    HabitAccent.VERMILION -> MaterialTheme.colorScheme.primary
    HabitAccent.FOREST -> CadenceThemeTokens.extra.success
    HabitAccent.COBALT -> CadenceThemeTokens.extra.cobalt
    HabitAccent.AMBER -> CadenceThemeTokens.extra.amber
    HabitAccent.SLATE -> CadenceThemeTokens.extra.slate
}

/**
 * Minimal animated digit-by-digit vertical odometer counter.
 * Each digit rolls independently with a crisp spring transition when its value changes.
 */
@Composable
fun RollingNumber(
    value: Int,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onBackground,
    suffix: String = "",
    modifier: Modifier = Modifier,
) {
    val digits = remember(value) { value.coerceAtLeast(0).toString() }
    val semanticsText = "$value$suffix"

    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = semanticsText },
        verticalAlignment = Alignment.Bottom,
    ) {
        digits.forEachIndexed { index, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    ) { height -> if (forward) height else -height } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = 0.9f,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                        ) { height -> if (forward) -height else height } + fadeOut(tween(140)))
                },
                label = "rolling_digit_$index",
            ) { targetChar ->
                Text(
                    text = targetChar.toString(),
                    style = style.copy(fontFeatureSettings = "tnum"),
                    color = color,
                    maxLines = 1,
                )
            }
        }
        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                style = style.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = if (style.fontSize != TextUnit.Unspecified) style.fontSize * 0.62f else TextUnit.Unspecified,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/**
 * Editorial baseline reveal + subtle tracking collapse animation for minimal headlines.
 */
@Composable
fun KineticWordReveal(
    text: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onBackground,
    delayMillis: Int = 0,
    maxLines: Int = 2,
    modifier: Modifier = Modifier,
) {
    var visible by remember(text) { mutableStateOf(false) }
    LaunchedEffect(text) {
        if (delayMillis > 0) kotlinx.coroutines.delay(delayMillis.toLong())
        visible = true
    }

    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "kinetic_word_reveal",
    )

    val baseSpacing = if (style.letterSpacing != TextUnit.Unspecified) style.letterSpacing else TextUnit.Unspecified
    Text(
        text = text,
        style = style.copy(letterSpacing = baseSpacing),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 26f
        },
    )
}

/**
 * Subtle typographic phrase cross-fade + vertical settle for streak milestones and greetings.
 */
@Composable
fun EditorialPhraseTransition(
    text: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(240))) togetherWith
                (slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(160)))
        },
        modifier = modifier,
        label = "editorial_phrase",
    ) { target ->
        Text(
            text = target,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Habit title with an animated ink strikethrough stroke gliding left-to-right on completion.
 */
@Composable
fun KineticStrikethroughTitle(
    text: String,
    completed: Boolean,
    style: TextStyle,
    activeColor: Color = MaterialTheme.colorScheme.onSurface,
    completedColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    val strikeProgress by animateFloatAsState(
        targetValue = if (completed) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "strike_progress",
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (completed) 0.58f else 1f,
        animationSpec = tween(durationMillis = 260),
        label = "title_alpha",
    )

    Text(
        text = text,
        style = style,
        color = if (completed) completedColor else activeColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .alpha(textAlpha)
            .drawWithContent {
                drawContent()
                if (strikeProgress > 0.01f) {
                    val y = size.height * 0.54f
                    drawLine(
                        color = lineColor.copy(alpha = 0.72f),
                        start = Offset(0f, y),
                        end = Offset(size.width * strikeProgress, y),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            },
    )
}

/**
 * Razor-thin architectural progress rule that sweeps smoothly left-to-right.
 */
@Composable
fun EditorialProgressRule(
    progress: Float,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = CadenceThemeTokens.extra.hairline,
    thickness: Dp = 2.5.dp,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "editorial_progress_rule",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness),
    ) {
        val strokeHeight = size.height
        drawLine(
            color = trackColor,
            start = Offset(0f, strokeHeight / 2f),
            end = Offset(size.width, strokeHeight / 2f),
            strokeWidth = strokeHeight,
            cap = StrokeCap.Round,
        )
        if (animatedProgress > 0.005f) {
            drawLine(
                color = activeColor,
                start = Offset(0f, strokeHeight / 2f),
                end = Offset(size.width * animatedProgress, strokeHeight / 2f),
                strokeWidth = strokeHeight,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Minimal breathing vermilion spark dot for live streaks & active reminders.
 */
@Composable
fun PulseSparkDot(
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 7.dp,
    active: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_dot")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                alpha = if (active) pulse else 0.35f
                val s = if (active) 0.9f + (pulse - 0.55f) * 0.45f else 1f
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(color),
    )
}

/**
 * Custom Canvas geometric arc mark mirroring the Cadence launcher icon.
 * Animates its stroke sweeps gracefully on first composition.
 */
@Composable
fun CadenceArcMark(
    size: Dp = 56.dp,
    arcColor: Color = MaterialTheme.colorScheme.onBackground,
    sparkColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val sweepFactor by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        label = "cadence_mark_sweep",
    )

    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics { contentDescription = "Cadence rhythm mark" },
    ) {
        val diameter = this.size.minDimension
        val strokeW = diameter * 0.082f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        val rings = listOf(
            Triple(0.84f, 180f, -255f),
            Triple(0.60f, 180f, -210f),
            Triple(0.36f, 180f, -155f),
        )

        rings.forEach { (scale, startAngle, fullSweep) ->
            val r = (diameter * scale) / 2f
            val topLeft = Offset(center.x - r, center.y - r)
            val arcSize = Size(r * 2f, r * 2f)
            drawArc(
                color = arcColor,
                startAngle = startAngle,
                sweepAngle = fullSweep * sweepFactor,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }

        // Vermilion streak spark at the peak of the outer arc
        val outerR = (diameter * 0.84f) / 2f
        val endRad = Math.toRadians((180f - 255f * sweepFactor).toDouble())
        val dotCenter = Offset(
            x = center.x + (outerR * cos(endRad)).toFloat(),
            y = center.y + (outerR * sin(endRad)).toFloat(),
        )
        drawCircle(
            color = sparkColor,
            radius = strokeW * 0.62f * sweepFactor.coerceIn(0f, 1f),
            center = dotCenter,
        )
    }
}
