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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.Spacing

private const val CHART_ANIMATION_MS = 800

@Composable
private fun rememberRevealProgress(key: Any): Float {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(CHART_ANIMATION_MS, easing = FastOutSlowInEasing)) }
    return progress.value
}

@Immutable
data class ChartSegment(
    val label: String,
    val value: Int,
    val color: Color,
)

/**
 * Horizontal stacked bar showing how a total splits into categories, followed by a
 * two-column legend with counts. [contentDescription] summarises the data for screen
 * readers, which see the chart as a single element.
 */
@Composable
fun SegmentedBarChart(
    segments: List<ChartSegment>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    barHeight: Dp = 14.dp,
    showLegend: Boolean = true,
) {
    val total = segments.sumOf { it.value }.coerceAtLeast(1)
    val progress = rememberRevealProgress(segments)
    val gap = 3.dp

    Column(modifier = modifier.clearAndSetSemantics { this.contentDescription = contentDescription }) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight),
        ) {
            val visible = segments.filter { it.value > 0 }
            val gapPx = gap.toPx()
            val usable = (size.width - gapPx * (visible.size - 1).coerceAtLeast(0)) * progress
            val radius = CornerRadius(size.height / 2)
            var x = 0f
            visible.forEach { segment ->
                val width = usable * segment.value / total
                drawRoundRect(
                    color = segment.color,
                    topLeft = Offset(x, 0f),
                    size = Size(width, size.height),
                    cornerRadius = radius,
                )
                x += width + gapPx
            }
        }
        if (!showLegend) return@Column
        Spacer(Modifier.height(Spacing.lg))
        segments.chunked(2).forEach { row ->
            Row(modifier = Modifier.padding(vertical = Spacing.xs)) {
                row.forEach { segment -> LegendItem(segment, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LegendItem(segment: ChartSegment, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(segment.color, CircleShape),
        )
        Spacer(Modifier.width(Spacing.sm))
        Text(
            text = segment.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(Spacing.sm))
        Text(
            text = segment.value.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.width(Spacing.md))
    }
}

/**
 * Smoothed line chart for a short series (e.g. recent scores), with a soft gradient
 * fill and an emphasised final point. The y-axis fits the data (see [chartRange]) so
 * that trends stay visible even when all values sit in a narrow band.
 */
@Composable
fun TrendLineChart(
    values: List<Int>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 96.dp,
) {
    val progress = rememberRevealProgress(values)
    val pointFill = MaterialTheme.colorScheme.surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { this.contentDescription = contentDescription },
    ) {
        if (values.size < 2) return@Canvas
        val strokeWidth = 3.dp.toPx()
        val pad = 6.dp.toPx()
        val (minValue, maxValue) = chartRange(values)
        val range = (maxValue - minValue).coerceAtLeast(1).toFloat()
        val stepX = (size.width - pad * 2) / (values.size - 1)
        val points = values.mapIndexed { index, value ->
            val normalized = (value.coerceIn(minValue, maxValue) - minValue) / range
            Offset(x = pad + index * stepX, y = pad + (1f - normalized) * (size.height - pad * 2))
        }

        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val previous = points[i - 1]
                val current = points[i]
                val midX = (previous.x + current.x) / 2
                cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        clipRect(right = size.width * progress) {
            drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)))
            drawPath(line, lineColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
        }
        if (progress >= 1f) {
            drawCircle(pointFill, radius = 6.dp.toPx(), center = points.last())
            drawCircle(lineColor, radius = 4.dp.toPx(), center = points.last())
        }
    }
}

/**
 * Y-axis bounds for 0-100 scores: the data range padded by [padding] on each side,
 * clamped to 0..100 and never narrower than [minSpan] so small wobbles don't look dramatic.
 */
internal fun chartRange(values: List<Int>, padding: Int = 10, minSpan: Int = 30): Pair<Int, Int> {
    if (values.isEmpty()) return 0 to 100
    var low = (values.min() - padding).coerceAtLeast(0)
    var high = (values.max() + padding).coerceAtMost(100)
    if (high - low < minSpan) {
        val missing = minSpan - (high - low)
        low = (low - missing / 2).coerceAtLeast(0)
        high = (low + minSpan).coerceAtMost(100)
        low = (high - minSpan).coerceAtLeast(0)
    }
    return low to high
}

@PreviewLightDark
@Composable
private fun ChartsPreview() {
    CareerAssistantTheme {
        Column(Modifier.background(MaterialTheme.colorScheme.background)) {
            SegmentedBarChart(
                segments = listOf(
                    ChartSegment("Applied", 5, MaterialTheme.colorScheme.primary),
                    ChartSegment("Interview", 2, MaterialTheme.colorScheme.secondary),
                    ChartSegment("Offer", 1, MaterialTheme.colorScheme.tertiary),
                ),
                contentDescription = "",
            )
            TrendLineChart(values = listOf(58, 63, 61, 70, 74, 72, 81), contentDescription = "")
        }
    }
}
