package uz.patrol.soundai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uz.patrol.soundai.ui.theme.LocalPatrolPalette
import uz.patrol.soundai.ui.theme.PatrolColors

/** Ekran foni: yumshoq vertikal gradient. */
@Composable
fun ScreenBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPatrolPalette.current
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.backgroundAlt, p.background, p.background)))
    ) { content() }
}

/** Shisha uslubidagi yarim shaffof karta, nozik nurli chegara bilan. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Color = PatrolColors.Cyan,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPatrolPalette.current
    val shape = RoundedCornerShape(22.dp)
    val animatedAccent by animateColorAsState(accent, tween(500), label = "cardAccent")
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.card.copy(alpha = 0.88f), p.card.copy(alpha = 0.55f))))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(animatedAccent.copy(alpha = 0.38f), animatedAccent.copy(alpha = 0.05f))),
                shape
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = PatrolColors.TextSecondary) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)
}

/** Kartalar uchun kirish animatsiyasi (ketma-ket paydo bo'lish). */
@Composable
fun Modifier.enterAnimation(index: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        a.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 48f
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = PatrolColors.Cyan,
) {
    GlassCard(modifier, accent = accent, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary, maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = PatrolColors.TextPrimary)
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(unit, style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

@Composable
fun PulsingDot(color: Color, active: Boolean, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "dot")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "dotPulse")
    Canvas(modifier.size(14.dp)) {
        val r = size.minDimension / 2
        if (active) drawCircle(color.copy(alpha = (1f - pulse) * 0.5f), radius = r * (0.5f + pulse * 0.5f))
        drawCircle(color, radius = r * 0.42f)
    }
}

/** Status pill: LIVE / STOPPED / DEMO. */
@Composable
fun StatusPill(text: String, color: Color, active: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PulsingDot(color, active)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

/** Katta animatsiyali START/STOP tugmasi. */
@Composable
fun StartStopButton(running: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "btnScale")
    val color by animateColorAsState(if (running) PatrolColors.Red else PatrolColors.Cyan, tween(450), label = "btnColor")
    val t = rememberInfiniteTransition(label = "btnRing")
    val glow by t.animateFloat(0.25f, 0.55f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "btnGlow")
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.5f }
            .border(2.dp, color.copy(alpha = if (running) glow else 0.3f), shape)
            .padding(3.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.78f))))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = PatrolColors.Navy
            )
            Spacer(Modifier.width(10.dp))
            Text(
                if (running) "MONITORINGNI TO'XTATISH" else "MONITORINGNI BOSHLASH",
                style = MaterialTheme.typography.labelLarge,
                color = PatrolColors.Navy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Bo'sh holat illyustratsiyasi: aylanuvchi radar va ikon. */
@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "empty")
    val wave by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "emptyWave")
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2
                for (k in 0..2) {
                    val f = (wave + k / 3f) % 1f
                    drawCircle(PatrolColors.Cyan.copy(alpha = (1f - f) * 0.35f), radius = maxR * f, style = Stroke(2f))
                }
                drawCircle(PatrolColors.Cyan.copy(alpha = 0.08f), radius = maxR * 0.42f)
            }
            Icon(icon, null, tint = PatrolColors.Cyan, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = PatrolColors.TextPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextSecondary, textAlign = TextAlign.Center)
    }
}

/** Kichik rangli belgi (KRITIK, DEMO va h.k.). */
@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

@Composable
fun ScreenHeader(title: String, subtitle: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = PatrolColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = PatrolColors.TextSecondary)
        }
        trailing()
    }
}
