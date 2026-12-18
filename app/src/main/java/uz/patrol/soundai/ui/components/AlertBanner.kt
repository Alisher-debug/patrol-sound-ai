package uz.patrol.soundai.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.patrol.soundai.domain.model.ActiveAlert
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.ui.theme.PatrolColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Yuqoridan suriladigan qizil ogohlantirish banneri. Butun ekran miltillamaydi —
 * faqat ikonka yumshoq pulslanadi (strob effektisiz).
 */
@Composable
fun AlertBanner(alert: ActiveAlert?, isDemo: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val last = remember { mutableStateOf(alert) }
    if (alert != null) last.value = alert
    AnimatedVisibility(
        visible = alert != null,
        modifier = modifier,
        enter = slideInVertically(tween(450, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(300)),
        exit = slideOutVertically(tween(350)) { -it } + fadeOut(tween(250)),
    ) {
        val a = last.value ?: return@AnimatedVisibility
        val t = rememberInfiniteTransition(label = "alertIcon")
        val pulse by t.animateFloat(0.88f, 1.12f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "alertPulse")
        val shape = RoundedCornerShape(20.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(PatrolColors.Red.copy(alpha = 0.95f), PatrolColors.Red.copy(alpha = 0.72f))))
                .border(1.dp, PatrolColors.TextPrimary.copy(alpha = 0.25f), shape)
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)
                .semantics { liveRegion = LiveRegionMode.Assertive },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .clip(CircleShape)
                    .background(PatrolColors.TextPrimary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Warning, contentDescription = "Ogohlantirish", tint = PatrolColors.TextPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    (if (isDemo) "[DEMO] " else "") + "YUQORI SHOVQIN!",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PatrolColors.TextPrimary
                )
                Text(
                    String.format(Locale.US, "Daraja: %.0f dB (taxm.)  •  Chegara: %.0f dB", a.levelDb, a.thresholdDb),
                    style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextPrimary
                )
                Text(
                    (if (a.severity == AlertSeverity.CRITICAL) "KRITIK" else "OGOHLANTIRISH") + " • " +
                        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(a.timestamp)),
                    style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextPrimary.copy(alpha = 0.85f)
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Yopish", tint = PatrolColors.TextPrimary)
            }
        }
    }
}
