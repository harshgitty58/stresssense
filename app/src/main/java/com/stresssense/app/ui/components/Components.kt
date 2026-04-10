package com.stresssense.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresssense.app.data.model.StressLevel
import com.stresssense.app.ui.theme.BorderColor
import com.stresssense.app.ui.theme.Surface2
import com.stresssense.app.ui.theme.StressHigh
import com.stresssense.app.ui.theme.StressLow
import com.stresssense.app.ui.theme.StressModerate
import com.stresssense.app.ui.theme.TealPrimary
import com.stresssense.app.ui.theme.TextMuted
import com.stresssense.app.ui.theme.TextPrimary
import com.stresssense.app.ui.theme.TextSecondary
import kotlin.math.min

fun StressLevel.color(): Color = when (this) {
    StressLevel.LOW -> StressLow
    StressLevel.MODERATE -> StressModerate
    StressLevel.HIGH -> StressHigh
}

fun StressLevel.label(): String = when (this) {
    StressLevel.LOW -> "LOW"
    StressLevel.MODERATE -> "MODERATE"
    StressLevel.HIGH -> "HIGH"
}

@Composable
fun StressRing(
    score: Int,
    level: StressLevel,
    modifier: Modifier = Modifier,
    ringStroke: Float = 18f,
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.coerceIn(0, 100).toFloat(),
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "stressScore",
    )

    val ringColor by animateColorAsState(
        targetValue = level.color(),
        animationSpec = tween(800),
        label = "ringColor",
    )

    Box(
        modifier = modifier.size(200.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(200.dp)) {
            val padding = ringStroke / 2f
            val diameter = min(size.width, size.height) - padding * 2f
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f,
            )
            val arcSize = Size(diameter, diameter)
            val sweep = 270f * (animatedScore / 100f)

            drawArc(
                color = ringColor.copy(alpha = 0.12f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = ringStroke, cap = StrokeCap.Round),
            )

            drawArc(
                color = ringColor,
                startAngle = 135f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = ringStroke, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${animatedScore.toInt()}",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.W300,
                    color = TextPrimary,
                ),
            )
            Text(
                text = level.label(),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = level.color(),
                    fontWeight = FontWeight.W600,
                    letterSpacing = 2.sp,
                    fontSize = 11.sp,
                ),
            )
            Text(
                text = "STRESS",
                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            )
        }
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    unit: String = "",
    accent: Color = TealPrimary,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(0.5.dp, BorderColor, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(color = TextMuted),
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.W600,
                    ),
                )
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(accent.copy(alpha = 0.6f)),
            )
        }
    }
}

@Composable
fun SparkLine(
    points: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
) {
    if (points.size < 2) return

    val minValue = points.minOrNull() ?: return
    val maxValue = points.maxOrNull() ?: return
    val range = (maxValue - minValue).coerceAtLeast(1f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stepX = w / (points.size - 1)

        val pts = points.mapIndexed { index, value ->
            Offset(
                x = index * stepX,
                y = h - ((value - minValue) / range) * h * 0.85f - h * 0.075f,
            )
        }

        if (filled) {
            val fillPath = Path().apply {
                moveTo(pts.first().x, h)
                pts.forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(color.copy(alpha = 0.35f), Color.Transparent),
                ),
            )
        }

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }

        drawPath(
            path = linePath,
            color = color,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun EcgWaveform(
    points: List<Float>,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) return

    val minValue = points.minOrNull() ?: return
    val maxValue = points.maxOrNull() ?: return
    val range = (maxValue - minValue).coerceAtLeast(0.1f)

    Canvas(
        modifier = modifier.clip(RoundedCornerShape(12.dp)),
    ) {
        val w = size.width
        val h = size.height
        val stepX = w / (points.size - 1)

        val path = Path().apply {
            points.forEachIndexed { index, value ->
                val x = index * stepX
                val y = h - ((value - minValue) / range) * h * 0.8f - h * 0.1f
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = TealPrimary,
            style = Stroke(
                width = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary),
        modifier = modifier.padding(vertical = 6.dp),
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Surface2)
            .border(0.5.dp, BorderColor, RoundedCornerShape(20.dp))
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun SeverityBadge(level: StressLevel) {
    val c = level.color()

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.copy(alpha = 0.14f))
            .border(0.5.dp, c.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = level.label(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = c,
                fontWeight = FontWeight.W600,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            ),
        )
    }
}
