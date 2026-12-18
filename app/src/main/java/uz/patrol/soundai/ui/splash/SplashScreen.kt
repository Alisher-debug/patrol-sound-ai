package uz.patrol.soundai.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.patrol.soundai.ui.components.PatrolLogo
import uz.patrol.soundai.ui.theme.PatrolColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * 3–4 soniyalik premium ochilish animatsiyasi:
 * 1) to'q fon → 2) markazda chapdan o'ngga yuguruvchi tovush to'lqini →
 * 3) kengayuvchi radar halqalari → 4) logo (scale + fade) → 5) shior → 6) yumshoq o'tish.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val finish by rememberUpdatedState(onFinished)
    val wave = remember { Animatable(0f) }
    val radar = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.6f) }
    val logoWave = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }

    val t = rememberInfiniteTransition(label = "splash")
    val phase by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "phase")

    LaunchedEffect(Unit) {
        wave.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        launch { radar.animateTo(1f, tween(1300, easing = LinearOutSlowInEasing)) }
        delay(250)
        launch { logoAlpha.animateTo(1f, tween(550)) }
        launch { logoWave.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
        logoScale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
        tagline.animateTo(1f, tween(500))
        delay(650)
        exit.animateTo(0f, tween(380))
        finish()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exit.value; scaleX = 1f + (1f - exit.value) * 0.04f; scaleY = scaleX }
            .background(Brush.verticalGradient(listOf(PatrolColors.NavyAlt, PatrolColors.Navy, Color(0xFF02060D)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            // Markaziy nur
            drawCircle(
                Brush.radialGradient(listOf(PatrolColors.Cyan.copy(alpha = 0.18f * radar.value + 0.04f), Color.Transparent), c, size.minDimension * 0.6f)
            )
            // Radar halqalari
            val maxR = size.minDimension * 0.62f
            for (k in 0..3) {
                val f = (radar.value - k * 0.18f).coerceIn(0f, 1f)
                if (f > 0f) {
                    drawCircle(PatrolColors.Cyan.copy(alpha = (1f - f) * 0.45f + 0.05f), radius = maxR * f, center = c, style = Stroke(1.6f))
                }
            }
            // Tovush to'lqini — chapdan o'ngga chiziladi, logo chiqqach so'nadi
            val waveAlpha = 1f - logoAlpha.value * 0.75f
            if (wave.value > 0f) {
                val path = Path()
                val w = size.width
                val endX = w * wave.value
                val amp = size.minDimension * 0.07f
                var x = 0f
                path.moveTo(0f, c.y)
                while (x <= endX) {
                    val env = sin(PI * x / w).toFloat()
                    val y = c.y + amp * env * sin(x / w * 7f * PI.toFloat() * 2f + phase) * (0.6f + 0.4f * sin(x / w * 3f * PI.toFloat()))
                    path.lineTo(x, y)
                    x += 4f
                }
                drawPath(path, PatrolColors.Cyan.copy(alpha = 0.25f * waveAlpha), style = Stroke(10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, PatrolColors.Cyan.copy(alpha = waveAlpha), style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(PatrolColors.TextPrimary.copy(alpha = waveAlpha), 5f, Offset(endX, c.y))
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PatrolLogo(
                Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value; scaleY = logoScale.value
                    },
                waveProgress = logoWave.value
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "PATROL SOUND AI",
                style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 5.sp, fontWeight = FontWeight.Bold),
                color = PatrolColors.TextPrimary,
                modifier = Modifier.graphicsLayer {
                    alpha = logoAlpha.value
                    translationY = (1f - logoAlpha.value) * 24f
                }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "SMART ENVIRONMENTAL NOISE MONITORING",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.4.sp),
                color = PatrolColors.Cyan,
                modifier = Modifier.graphicsLayer {
                    alpha = tagline.value
                    translationY = (1f - tagline.value) * 16f
                }
            )
        }
    }
}
