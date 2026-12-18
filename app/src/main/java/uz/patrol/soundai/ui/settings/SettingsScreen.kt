package uz.patrol.soundai.ui.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.domain.model.AppSettings
import uz.patrol.soundai.domain.model.ThemeMode
import uz.patrol.soundai.notifications.AlertVibrator
import uz.patrol.soundai.notifications.NotificationHelper
import uz.patrol.soundai.ui.components.GlassCard
import uz.patrol.soundai.ui.components.ScreenHeader
import uz.patrol.soundai.ui.components.SectionLabel
import uz.patrol.soundai.ui.openNotificationSettings
import uz.patrol.soundai.ui.patrolViewModel
import uz.patrol.soundai.ui.theme.PatrolColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsRoute(onOpenAbout: () -> Unit) {
    val vm = patrolViewModel { SettingsViewModel(it) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val live by vm.liveState.collectAsStateWithLifecycle()
    val s = settings
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("SOZLAMALAR", "Ogohlantirish va kalibrlash parametrlari")
        if (s == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PatrolColors.Cyan) }
        } else {
            SettingsContent(s, vm, live.isRunning, onOpenAbout)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(s: AppSettings, vm: SettingsViewModel, monitoring: Boolean, onOpenAbout: () -> Unit) {
    val context = LocalContext.current
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var notifAllowed by remember { mutableStateOf(NotificationHelper.canPostNotifications(context)) }

    fun runTestAlert() {
        val vibrated = if (s.vibrationEnabled) AlertVibrator.vibrateAlert(context) else false
        val notified = if (s.notificationsEnabled)
            NotificationHelper.showAlert(context, s.thresholdDb + 6f, s.thresholdDb, AlertSeverity.WARNING, isDemo = true) else false
        val msg = buildString {
            append("Sinov: ")
            append(if (s.vibrationEnabled) (if (vibrated) "tebranish ✓" else "tebranish mavjud emas") else "tebranish o'chiq")
            append(", ")
            append(if (s.notificationsEnabled) (if (notified) "bildirishnoma ✓" else "bildirishnoma ruxsati yo'q") else "bildirishnoma o'chiq")
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifAllowed = NotificationHelper.canPostNotifications(context)
        if (!granted) context.openNotificationSettings()
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // Chegara
        item {
            var local by remember(s.thresholdDb) { mutableFloatStateOf(s.thresholdDb) }
            SettingCard {
                SectionLabel("Shovqin chegarasi")
                ValueText(String.format(Locale.US, "%.0f dB", local), "taxminiy", PatrolColors.Cyan)
                Slider(
                    value = local,
                    onValueChange = { local = it.roundToInt().toFloat() },
                    onValueChangeFinished = { vm.setThreshold(local) },
                    valueRange = AppSettings.MIN_THRESHOLD..AppSettings.MAX_THRESHOLD,
                    steps = (AppSettings.MAX_THRESHOLD - AppSettings.MIN_THRESHOLD).toInt() - 1,
                    colors = sliderColors(PatrolColors.Cyan),
                )
                RangeHint("40 dB", "100 dB")
                if (monitoring) Hint("O'zgarish monitoring davomida darhol qo'llanadi.")
            }
        }
        // Davomiylik va cooldown
        item {
            var dur by remember(s.alertDurationSec) { mutableFloatStateOf(s.alertDurationSec.toFloat()) }
            var cool by remember(s.cooldownSec) { mutableFloatStateOf(s.cooldownSec.toFloat()) }
            SettingCard {
                SectionLabel("Ogohlantirish davomiyligi")
                ValueText("${dur.roundToInt()} s", "chegaradan uzluksiz yuqori", PatrolColors.Amber)
                Slider(
                    value = dur, onValueChange = { dur = it.roundToInt().toFloat() },
                    onValueChangeFinished = { vm.setAlertDuration(dur.roundToInt()) },
                    valueRange = 1f..10f, steps = 8, colors = sliderColors(PatrolColors.Amber)
                )
                Spacer(Modifier.height(10.dp))
                SectionLabel("Takroriy ogohlantirish oralig'i")
                ValueText("${cool.roundToInt()} s", "cooldown", PatrolColors.Amber)
                Slider(
                    value = cool, onValueChange = { cool = (it / 5f).roundToInt() * 5f },
                    onValueChangeFinished = { vm.setCooldown(cool.roundToInt()) },
                    valueRange = 10f..120f, steps = 21, colors = sliderColors(PatrolColors.Amber)
                )
                RangeHint("10 s", "120 s")
            }
        }
        // Kalibrlash
        item {
            var cal by remember(s.calibrationOffsetDb) { mutableFloatStateOf(s.calibrationOffsetDb) }
            SettingCard {
                SectionLabel("Kalibrlash ofseti")
                ValueText(String.format(Locale.US, "%+.1f dB", cal), "barcha o'lchovlarga qo'shiladi", PatrolColors.Blue)
                Slider(
                    value = cal, onValueChange = { cal = (it * 2f).roundToInt() / 2f },
                    onValueChangeFinished = { vm.setCalibration(cal) },
                    valueRange = -20f..20f, steps = 79, colors = sliderColors(PatrolColors.Blue)
                )
                RangeHint("-20 dB", "+20 dB")
                Hint("Telefon yoniga sertifikatlangan shovqin o'lchagich qo'ying. Ikkala ko'rsatkich farqini shu yerga kiriting. Telefon mikrofoni professional dB(A) aniqligini bermaydi.")
                TextButton(onClick = { cal = 0f; vm.setCalibration(0f) }) { Text("0 GA QAYTARISH") }
            }
        }
        // Ogohlantirish turlari
        item {
            SettingCard {
                SectionLabel("Ogohlantirish usullari")
                ToggleRow(Icons.Rounded.Vibration, "Tebranish", "VibrationEffect naqshi", s.vibrationEnabled, PatrolColors.Cyan, vm::setVibration)
                ToggleRow(Icons.Rounded.NotificationsActive, "Bildirishnomalar", "Yuqori ustuvorlikdagi Android bildirishnomasi", s.notificationsEnabled, PatrolColors.Cyan, vm::setNotifications)
                if (s.notificationsEnabled && !notifAllowed) {
                    Hint("Android bildirishnoma ruxsati o'chirilgan.")
                    TextButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else context.openNotificationSettings()
                    }) { Text("RUXSAT BERISH") }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { runTestAlert() }, modifier = Modifier.fillMaxWidth()) {
                    Text("OGOHLANTIRISHNI SINASH")
                }
            }
        }
        // Rejim va mavzu
        item {
            SettingCard {
                SectionLabel("Rejim va mavzu")
                ToggleRow(
                    Icons.Rounded.Science, "DEMO rejimi",
                    if (monitoring) "Monitoringni to'xtatib o'zgartiring" else "Mikrofonsiz simulyatsiya qilingan qiymatlar",
                    s.demoMode, PatrolColors.Amber, vm::setDemoMode, enabled = !monitoring
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DarkMode, null, tint = PatrolColors.Cyan)
                    Spacer(Modifier.width(10.dp))
                    Text("Mavzu", style = MaterialTheme.typography.titleSmall, color = PatrolColors.TextPrimary)
                }
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val options = listOf(ThemeMode.NAVY to "Tungi ko'k", ThemeMode.AMOLED to "AMOLED qora")
                    options.forEachIndexed { i, (mode, label) ->
                        SegmentedButton(
                            selected = s.themeMode == mode,
                            onClick = { vm.setTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = PatrolColors.Cyan.copy(alpha = 0.18f),
                                activeContentColor = PatrolColors.Cyan,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = PatrolColors.TextSecondary,
                            )
                        ) { Text(label) }
                    }
                }
            }
        }
        // Boshqa
        item {
            SettingCard {
                NavRow(Icons.Rounded.Info, "Ilova haqida", "Versiya, maxfiylik, mikrofon ishlatilishi", onOpenAbout)
                NavRow(Icons.Rounded.RestartAlt, "Standart sozlamalar", "Barcha parametrlarni boshlang'ich holatga qaytarish") { confirmReset = true }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Standart sozlamalarni tiklash") },
            text = { Text("Chegara 70 dB, davomiylik 2 s, cooldown 30 s, kalibrlash 0 dB bo'ladi. Tarix o'chirilmaydi.") },
            confirmButton = { TextButton(onClick = { vm.resetDefaults(); confirmReset = false }) { Text("TIKLASH") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("BEKOR") } },
            containerColor = PatrolColors.NavyAlt,
        )
    }
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().widthIn(max = 640.dp)) { content() }
}

@Composable
private fun ValueText(value: String, caption: String, color: Color) {
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"), color = color)
        Spacer(Modifier.width(8.dp))
        Text(caption, style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary, modifier = Modifier.padding(bottom = 5.dp))
    }
}

@Composable
private fun RangeHint(min: String, max: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(min, style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(max, style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary)
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun sliderColors(c: Color) = SliderDefaults.colors(
    thumbColor = c, activeTrackColor = c, inactiveTrackColor = c.copy(alpha = 0.18f),
    activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
)

@Composable
private fun ToggleRow(
    icon: ImageVector, title: String, subtitle: String, checked: Boolean, accent: Color,
    onChange: (Boolean) -> Unit, enabled: Boolean = true,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = accent)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PatrolColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = PatrolColors.Navy)
        )
    }
}

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = PatrolColors.Cyan)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PatrolColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = PatrolColors.TextSecondary)
    }
}
