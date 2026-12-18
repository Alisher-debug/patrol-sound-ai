package uz.patrol.soundai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import uz.patrol.soundai.ui.theme.PatrolColors

/**
 * PATROL SOUND AI original logotipi (Canvas): qalqon, radar halqalari va tovush to'lqini.
 * Dizayn 100x100 birlikli maydonda chizilgan va o'lchamga moslab masshtablanadi.
 * @param waveProgress 0..1 — to'lqin chizig'i qancha qismi chizilganini boshqaradi (splash uchun).
 */
@Composable
fun PatrolLogo(
    modifier: Modifier = Modifier,
    color: Color = PatrolColors.Cyan,
    waveColor: Color = PatrolColors.TextPrimary,
    waveProgress: Float = 1f,
) {
    Canvas(modifier) {
        val s = size.minDimension / 100f
        val dx = (size.width - 100f * s) / 2f
        val dy = (size.height - 100f * s) / 2f
        fun p(x: Float, y: Float) = Offset(x * s, y * s)

        translate(dx, dy) {
            val center = p(50f, 54f)
            // Radar halqalari
            drawCircle(color.copy(alpha = 0.16f), radius = 30f * s, center = center, style = Stroke(1.4f * s))
            drawCircle(color.copy(alpha = 0.28f), radius = 19f * s, center = center, style = Stroke(1.4f * s))

            // Qalqon
            val shield = Path().apply {
                moveTo(50f * s, 6f * s)
                lineTo(88f * s, 20f * s)
                lineTo(88f * s, 50f * s)
                cubicTo(88f * s, 74f * s, 70f * s, 89f * s, 50f * s, 96f * s)
                cubicTo(30f * s, 89f * s, 12f * s, 74f * s, 12f * s, 50f * s)
                lineTo(12f * s, 20f * s)
                close()
            }
            drawPath(shield, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0.03f)), startY = 0f, endY = 100f * s))
            drawPath(shield, color, style = Stroke(width = 4f * s, join = StrokeJoin.Round))

            // Tovush to'lqini (EKG ko'rinishida)
            val wave = Path().apply {
                val pts = listOf(22f to 54f, 33f to 54f, 39f to 41f, 46f to 67f, 53f to 34f, 60f to 72f, 66f to 47f, 71f to 54f, 80f to 54f)
                moveTo(pts[0].first * s, pts[0].second * s)
                for (i in 1 until pts.size) lineTo(pts[i].first * s, pts[i].second * s)
            }
            val toDraw = if (waveProgress >= 1f) wave else {
                val pm = PathMeasure().apply { setPath(wave, false) }
                Path().also { pm.getSegment(0f, pm.length * waveProgress.coerceIn(0f, 1f), it, true) }
            }
            drawPath(toDraw, color.copy(alpha = 0.35f), style = Stroke(width = 9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(toDraw, waveColor, style = Stroke(width = 4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
