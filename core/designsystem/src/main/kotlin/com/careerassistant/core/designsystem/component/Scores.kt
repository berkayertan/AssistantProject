package com.careerassistant.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.R
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.color
import com.careerassistant.core.designsystem.theme.scoreFraction

private const val SCORE_ANIMATION_MS = 900

/** Animates from 0 to [target] on first composition and on every change. */
@Composable
private fun animatedFraction(target: Float): Float {
    val animatable = remember { Animatable(0f) }
    LaunchedEffect(target) {
        animatable.animateTo(target, tween(SCORE_ANIMATION_MS, easing = FastOutSlowInEasing))
    }
    return animatable.value
}

/**
 * Circular gauge for a 0-100 score with the number in the middle.
 * Colors default to the score's [ScoreTone].
 */
@Composable
fun ScoreRing(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    strokeWidth: Dp = 10.dp,
    color: Color = ScoreTone.fromScore(score).color,
    trackColor: Color = color.copy(alpha = 0.16f),
    numberStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    numberColor: Color = MaterialTheme.colorScheme.onSurface,
    showOutOf: Boolean = true,
) {
    val fraction = animatedFraction(scoreFraction(score))
    val toneLabel = stringResource(ScoreTone.fromScore(score).labelRes)
    val description = stringResource(R.string.core_designsystem_score_content_description, score, toneLabel)

    Box(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val inset = strokeWidth.toPx() / 2
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
            drawArc(color, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = score.coerceIn(0, 100).toString(), style = numberStyle, color = numberColor)
            if (showOutOf) {
                Text(
                    text = stringResource(R.string.core_designsystem_score_out_of),
                    style = MaterialTheme.typography.labelSmall,
                    color = numberColor.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/** A thin rounded progress track. [fraction] is clamped to 0..1 and animated. */
@Composable
fun ProgressTrack(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = color.copy(alpha = 0.16f),
) {
    val animated = animatedFraction(fraction.coerceIn(0f, 1f))
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** Labelled horizontal bar for a category score, e.g. "ATS compatibility  84". */
@Composable
fun ScoreBar(
    label: String,
    score: Int,
    modifier: Modifier = Modifier,
    color: Color = ScoreTone.fromScore(score).color,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(text = score.coerceIn(0, 100).toString(), style = MaterialTheme.typography.labelLarge, color = color)
        }
        Spacer(Modifier.height(Spacing.xs + Spacing.xxs))
        ProgressTrack(fraction = scoreFraction(score), color = color, height = 6.dp)
    }
}

@PreviewLightDark
@Composable
private fun ScoresPreview() {
    CareerAssistantTheme {
        Column(Modifier.background(MaterialTheme.colorScheme.background)) {
            ScoreRing(score = 78)
            ScoreBar(label = "ATS compatibility", score = 84)
            ScoreBar(label = "Keywords", score = 58)
        }
    }
}
