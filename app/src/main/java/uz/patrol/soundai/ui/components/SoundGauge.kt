package uz.patrol.soundai.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import uz.patrol.soundai.domain.model.NoiseStatus
import uz.patrol.soundai.ui.theme.PatrolColors
import uz.patrol.soundai.ui.theme.accent
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

const val GAUGE_MIN_DB = 30f
const val GAUGE_MAX_DB = 110f
private const val START_ANGLE = 135f
private const val SWEEP = 270f

fun gaugeFraction(db: Float): Float = ((db - GAUGE_MIN_DB) / (GAUGE_MAX_DB - GAUGE_MIN_DB)).coerceIn(0f, 1f)

/**
 * Katta doiraviy o'lchagich: animatsiyali progress yoyi, chegara belgisi,
 * shkala chiziqlari va ichki radar aylanishi.
 */
@Composable
fun SoundGauge(
    levelDb: Float,
    thresholdDb: Float,
    status: NoiseStatus,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent by animateColorAsState(
        if (active) status.accent() else PatrolColors.TextSecondary, tween(600), label = "gaugeColor"
    )
    val fraction by animateFloatAsState(
        if (active) gaugeFraction(levelDb) else 0f,
        spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow), label = "gaugeFraction"
    )
    val thresholdFraction by animateFloatAsState(gaugeFraction(thresholdDb), tween(400), label = "thrFraction")
    val critical = active && status == NoiseStatus.CRITICAL

    val t = rememberInfiniteTransition(label = "gauge")
    val pulse by t.animateFloat(1f, 1.06f, infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val sweep by t.animateFloat(0f, 360f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "radar")
    val markerAlpha by animateFloatAsState(if (critical) 1f else 0.65f, tween(400), label = "marker")

    Box(
        modifier
            .aspectRatio(1f)
            .semantics {
                contentDescription = if (active) "Taxminiy shovqin ${levelDb.toInt()} desibel, chegara ${thresholdDb.toInt()}" else "Monitoring to'xtatilgan"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.06f
            val inset = stroke * 1.9f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val radius = arcSize.width / 2f
            val c = center

            // Yumshoq markaziy nur
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.16f), Color.Transparent), c, size.minDimension / 2f))

            // Shkala chiziqlari
            for (i in 0..40) {
                val f = i / 40f
                val ang = Math.toRadians((START_ANGLE + SWEEP * f).toDouble())
                val major = i % 5 == 0
                val r1 = radius + stroke * 0.95f
                val r2 = r1 + if (major) stroke * 0.7f else stroke * 0.35f
                val col = if (f <= fraction && active) accent else PatrolColors.TextSecondary
                drawLine(
                    col.copy(alpha = if (major) 0.85f else 0.35f),
                    Offset(c.x + cos(ang).toFloat() * r1, c.y + sin(ang).toFloat() * r1),
                    Offset(c.x + cos(ang).toFloat() * r2, c.y + sin(ang).toFloat() * r2),
                    strokeWidth = if (major) 3f else 1.5f,
                    cap = StrokeCap.Round
                )
            }

            // Fon yo'li
            drawArc(Color.White.copy(alpha = 0.07f), START_ANGLE, SWEEP, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            // Nur (glow) va asosiy progress
            if (fraction > 0f) {
                drawArc(accent.copy(alpha = 0.22f), START_ANGLE, SWEEP * fraction, false, topLeft, arcSize, style = Stroke(stroke * 1.9f, cap = StrokeCap.Round))
                drawArc(
                    Brush.linearGradient(listOf(PatrolColors.Blue, accent), start = Offset(0f, size.height), end = Offset(size.width, 0f)),
                    START_ANGLE, SWEEP * fraction, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }

            // Chegara belgisi
            val thrAng = Math.toRadians((START_ANGLE + SWEEP * thresholdFraction).toDouble())
            val thrColor = (if (critical) PatrolColors.Red else PatrolColors.Amber).copy(alpha = markerAlpha)
            val rIn = radius - stroke * 1.1f
            val rOut = radius + stroke * 1.1f
            drawLine(
                thrColor,
                Offset(c.x + cos(thrAng).toFloat() * rIn, c.y + sin(thrAng).toFloat() * rIn),
                Offset(c.x + cos(thrAng).toFloat() * rOut, c.y + sin(thrAng).toFloat() * rOut),
                strokeWidth = stroke * 0.32f, cap = StrokeCap.Round
            )
            drawCircle(thrColor, radius = stroke * 0.32f, center = Offset(c.x + cos(thrAng).toFloat() * (rOut + stroke * 0.6f), c.y + sin(thrAng).toFloat() * (rOut + stroke * 0.6f)))

            // Ichki radar
            val innerR = radius * 0.72f
            drawCircle(accent.copy(alpha = 0.10f), radius = innerR, center = c, style = Stroke(1.5f))
            drawCircle(accent.copy(alpha = 0.06f), radius = innerR * 0.6f, center = c, style = Stroke(1.5f))
            if (active) {
                rotate(sweep, c) {
                    drawArc(
                        Brush.sweepGradient(0f to Color.Transparent, 0.16f to accent.copy(alpha = 0.22f), 0.1601f to Color.Transparent, center = c),
                        0f, 58f, true, Offset(c.x - innerR, c.y - innerR), Size(innerR * 2, innerR * 2)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (active) String.format(Locale.US, "%.0f", levelDb) else "--",
                style = MaterialTheme.typography.displayLarge,
                color = if (critical) PatrolColors.Red else PatrolColors.TextPrimary,
                modifier = Modifier.graphicsLayer {
                    val sc = if (critical) pulse else 1f
                    scaleX = sc; scaleY = sc
                }
            )
            Text("dB (EST.)", style = MaterialTheme.typography.labelMedium, color = PatrolColors.TextSecondary)
        }
    }
}
