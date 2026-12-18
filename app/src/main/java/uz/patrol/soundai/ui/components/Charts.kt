package uz.patrol.soundai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.patrol.soundai.ui.theme.PatrolColors

/**
 * Real vaqt grafigi: o'ngdan chapga suriladigan chiziq, gradient to'ldirish
 * va chegara uchun punktir chiziq.
 */
@Composable
fun LiveGraph(
    values: List<Float>,
    thresholdDb: Float,
    color: Color,
    maxPoints: Int,
    modifier: Modifier = Modifier,
) {
    val lineColor by animateColorAsState(color, tween(500), label = "graphColor")
    Canvas(modifier) {
        val minDb = GAUGE_MIN_DB
        val maxDb = GAUGE_MAX_DB
        fun y(v: Float) = size.height * (1f - ((v - minDb) / (maxDb - minDb)).coerceIn(0f, 1f))

        for (db in listOf(40f, 60f, 80f, 100f)) {
            drawLine(PatrolColors.TextSecondary.copy(alpha = 0.10f), Offset(0f, y(db)), Offset(size.width, y(db)), 1f)
        }
        drawLine(
            PatrolColors.Amber.copy(alpha = 0.85f), Offset(0f, y(thresholdDb)), Offset(size.width, y(thresholdDb)),
            strokeWidth = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
        )
        if (values.size < 2) return@Canvas

        val step = size.width / (maxPoints - 1).coerceAtLeast(1)
        val startX = size.width - step * (values.size - 1)
        val line = Path()
        values.forEachIndexed { i, v ->
            val x = startX + i * step
            if (i == 0) line.moveTo(x, y(v)) else line.lineTo(x, y(v))
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(startX, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.32f), Color.Transparent)))
        drawPath(line, lineColor, style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val last = values.last()
        drawCircle(lineColor.copy(alpha = 0.3f), 12f, Offset(size.width, y(last)))
        drawCircle(lineColor, 6f, Offset(size.width, y(last)))
    }
}

/** Animatsiyali ustunli diagramma (soatlik/haftalik). null — ma'lumot yo'q. */
@Composable
fun BarChart(
    values: List<Float?>,
    labels: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 140.dp,
    minValue: Float = GAUGE_MIN_DB,
    maxValue: Float = GAUGE_MAX_DB,
    referenceLine: Float? = null,
    highlightIndex: Int? = null,
) {
    val progress = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { progress.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) }
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(chartHeight)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val barW = slot * 0.58f
            fun h(v: Float) = size.height * ((v - minValue) / (maxValue - minValue)).coerceIn(0.02f, 1f)
            referenceLine?.let {
                val y = size.height - h(it)
                drawLine(PatrolColors.Amber.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
            values.forEachIndexed { i, v ->
                val x = i * slot + (slot - barW) / 2f
                // Bo'sh joy belgisi
                drawRoundRect(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Size(barW, size.height), CornerRadius(barW / 2.5f))
                if (v != null) {
                    val bh = h(v) * progress.value
                    val c = if (i == highlightIndex) PatrolColors.Cyan else color
                    drawRoundRect(
                        Brush.verticalGradient(listOf(c, c.copy(alpha = 0.35f)), startY = size.height - bh, endY = size.height),
                        Offset(x, size.height - bh), Size(barW, bh), CornerRadius(barW / 2.5f)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            labels.forEach { l ->
                Text(
                    l, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                    color = PatrolColors.TextSecondary, textAlign = TextAlign.Center, maxLines = 1
                )
            }
        }
    }
}
