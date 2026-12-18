package uz.patrol.soundai.ui.dashboard

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import uz.patrol.soundai.domain.model.MonitorError
import uz.patrol.soundai.domain.model.MonitorSource
import uz.patrol.soundai.domain.model.NoiseStatus
import uz.patrol.soundai.data.repository.MonitoringRepository
import uz.patrol.soundai.service.SoundMonitorService
import uz.patrol.soundai.ui.TimeUtils
import uz.patrol.soundai.ui.components.AlertBanner
import uz.patrol.soundai.ui.components.GlassCard
import uz.patrol.soundai.ui.components.LiveGraph
import uz.patrol.soundai.ui.components.PatrolLogo
import uz.patrol.soundai.ui.components.SectionLabel
import uz.patrol.soundai.ui.components.SoundGauge
import uz.patrol.soundai.ui.components.StartStopButton
import uz.patrol.soundai.ui.components.StatTile
import uz.patrol.soundai.ui.components.StatusPill
import uz.patrol.soundai.ui.components.enterAnimation
import uz.patrol.soundai.ui.findActivity
import uz.patrol.soundai.ui.openAppSettings
import uz.patrol.soundai.ui.patrolViewModel
import uz.patrol.soundai.ui.theme.PatrolColors
import uz.patrol.soundai.ui.theme.accent
import java.util.Locale

private fun hasMic(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private fun hasNotif(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

fun statusText(status: NoiseStatus) = when (status) {
    NoiseStatus.NORMAL -> "SHOVQIN ME’YOR DOIRASIDA"
    NoiseStatus.WARNING -> "SHOVQIN OSHMOQDA"
    NoiseStatus.CRITICAL -> "YUQORI SHOVQIN ANIQLANDI"
}

fun errorText(error: MonitorError) = when (error) {
    MonitorError.PERMISSION_DENIED -> "Mikrofon ruxsati berilmagan. Monitoring uchun ruxsat bering yoki DEMO rejimidan foydalaning."
    MonitorError.MIC_UNAVAILABLE -> "Mikrofon mavjud emas yoki boshqa ilova (qo'ng'iroq, diktofon) tomonidan band. Keyinroq qayta urinib ko'ring."
    MonitorError.INIT_FAILED -> "Mikrofonni ishga tushirib bo'lmadi. Qurilmani qayta ishga tushirib ko'ring."
    MonitorError.SERVICE_START_FAILED -> "Fon xizmatini ishga tushirib bo'lmadi. Ilova ochiq turganda qayta urinib ko'ring."
}

@Composable
fun DashboardRoute() {
    val vm = patrolViewModel { DashboardViewModel(it) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showRationale by rememberSaveable { mutableStateOf(false) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var pendingDemo by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (pendingDemo || hasMic(context)) {
            vm.clearError()
            SoundMonitorService.start(context, pendingDemo)
        } else {
            vm.reportPermissionDenied()
            val activity = context.findActivity()
            permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestStart(demo: Boolean) {
        pendingDemo = demo
        val perms = buildList {
            if (!demo && !hasMic(context)) add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotif(context)) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        when {
            !demo && !hasMic(context) -> showRationale = true
            perms.isNotEmpty() -> launcher.launch(perms.toTypedArray())
            else -> { vm.clearError(); SoundMonitorService.start(context, demo) }
        }
    }

    if (showRationale) {
        MicPermissionDialog(
            onAllow = {
                showRationale = false
                val perms = buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
                }
                launcher.launch(perms.toTypedArray())
            },
            onDemo = {
                showRationale = false
                vm.setDemoMode(true)
                requestStart(demo = true)
            },
            onDismiss = { showRationale = false }
        )
    }

    // Banner: kamida 12 s ko'rinadi, shovqin hali yuqori bo'lsa — pasayguncha qoladi.
    val alertTs = state.live.activeAlert?.timestamp
    LaunchedEffect(alertTs) {
        if (alertTs != null) {
            delay(12_000)
            while (vm.uiState.value.live.status == NoiseStatus.CRITICAL && vm.uiState.value.live.isRunning) delay(1_000)
            vm.dismissAlert()
        }
    }

    DashboardScreen(
        state = state,
        onStartStop = {
            if (state.live.isRunning) SoundMonitorService.stop(context) else requestStart(state.settings.demoMode)
        },
        onDemoChange = vm::setDemoMode,
        onDismissAlert = vm::dismissAlert,
        onDismissError = vm::clearError,
        onOpenSettings = { context.openAppSettings() },
        showOpenSettings = permanentlyDenied,
    )
}

@Composable
private fun MicPermissionDialog(onAllow: () -> Unit, onDemo: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Mic, null, tint = PatrolColors.Cyan) },
        title = { Text("Mikrofon ruxsati kerak") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PATROL SOUND AI atrof-muhit shovqin darajasini o'lchash uchun telefon mikrofonidan foydalanadi.")
                Text("• Ovoz yozib olinmaydi va saqlanmaydi.\n• Suhbatlar tinglanmaydi.\n• Faqat dB qiymatlari hisoblanadi va ogohlantirish vaqtlari qurilmada saqlanadi.\n• Hech narsa internetga yuborilmaydi.")
                Text("Monitoring vaqtida Android mikrofon indikatori ko'rinib turadi.", color = PatrolColors.TextSecondary)
            }
        },
        confirmButton = { TextButton(onClick = onAllow) { Text("RUXSAT BERISH") } },
        dismissButton = {
            Row {
                TextButton(onClick = onDemo) { Text("DEMO") }
                TextButton(onClick = onDismiss) { Text("BEKOR") }
            }
        },
        containerColor = PatrolColors.NavyAlt,
    )
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onStartStop: () -> Unit,
    onDemoChange: (Boolean) -> Unit,
    onDismissAlert: () -> Unit,
    onDismissError: () -> Unit,
    onOpenSettings: () -> Unit,
    showOpenSettings: Boolean,
) {
    val live = state.live
    val isDemoActive = live.isRunning && live.source == MonitorSource.DEMO
    val threshold = state.settings.thresholdDb
    val accentColor by animateColorAsState(
        if (live.isRunning) live.status.accent() else PatrolColors.Cyan, tween(600), label = "dashAccent"
    )
    val now by produceState(System.currentTimeMillis(), live.isRunning) {
        while (live.isRunning) {
            value = System.currentTimeMillis()
            delay(1_000)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // ---- Sarlavha ----
        item {
            Row(Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PatrolLogo(Modifier.size(44.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("PATROL SOUND AI", style = MaterialTheme.typography.titleMedium, color = PatrolColors.TextPrimary, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (live.isRunning && !live.interrupted) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            null, tint = PatrolColors.TextSecondary, modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (state.settings.demoMode || isDemoActive) "DEMO — SIMULYATSIYA" else "PHONE MICROPHONE",
                            style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary
                        )
                    }
                }
                when {
                    isDemoActive -> StatusPill("DEMO", PatrolColors.Amber, true)
                    live.isRunning -> StatusPill("LIVE", PatrolColors.Green, true)
                    else -> StatusPill("STOPPED", PatrolColors.TextSecondary, false)
                }
            }
        }

        // ---- Ogohlantirish banneri ----
        item {
            AlertBanner(
                alert = live.activeAlert,
                isDemo = isDemoActive,
                onDismiss = onDismissAlert,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)
            )
        }

        // ---- Xato / uzilish ----
        item {
            AnimatedVisibility(live.error != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                val err = live.error
                if (err != null) {
                    GlassCard(Modifier.fillMaxWidth(), accent = PatrolColors.Red) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MicOff, null, tint = PatrolColors.Red)
                            Spacer(Modifier.width(10.dp))
                            Text(errorText(err), style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextPrimary, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            if (err == MonitorError.PERMISSION_DENIED && showOpenSettings) {
                                TextButton(onClick = onOpenSettings) { Text("SOZLAMALARNI OCHISH") }
                            }
                            TextButton(onClick = onDismissError) { Text("YOPISH") }
                        }
                    }
                }
            }
        }
        item {
            AnimatedVisibility(live.isRunning && live.interrupted, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                GlassCard(Modifier.fillMaxWidth(), accent = PatrolColors.Amber) {
                    Text(
                        "Mikrofon vaqtincha band (qo'ng'iroq yoki boshqa ilova). Monitoring avtomatik davom etadi…",
                        style = MaterialTheme.typography.bodyMedium, color = PatrolColors.Amber
                    )
                }
            }
        }

        // ---- Asosiy o'lchagich ----
        item {
            GlassCard(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(0), accent = accentColor) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    SoundGauge(
                        levelDb = live.currentDb,
                        thresholdDb = threshold,
                        status = live.status,
                        active = live.isRunning,
                        modifier = Modifier.fillMaxWidth(0.86f).widthIn(max = 340.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (live.isRunning) statusText(live.status) else "MONITORING TO'XTATILGAN",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (live.isRunning) accentColor else PatrolColors.TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        String.format(Locale.US, "Chegara: %.0f dB (taxm.)", threshold) + if (isDemoActive) "  •  DEMO qiymatlar" else "",
                        style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary
                    )
                }
            }
        }

        // ---- Jonli grafik ----
        item {
            GlassCard(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(1), accent = accentColor) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Jonli grafik", Modifier.weight(1f))
                    Text("— — chegara", style = MaterialTheme.typography.labelSmall, color = PatrolColors.Amber)
                }
                Spacer(Modifier.height(10.dp))
                LiveGraph(
                    values = live.recentLevels,
                    thresholdDb = threshold,
                    color = accentColor,
                    maxPoints = MonitoringRepository.GRAPH_POINTS,
                    modifier = Modifier.fillMaxWidth().height(130.dp)
                )
                if (!live.isRunning && live.recentLevels.isEmpty()) {
                    Text("Monitoringni boshlang — grafik shu yerda paydo bo'ladi.", style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary)
                }
            }
        }

        // ---- Statistika plitkalari ----
        item {
            val fmt = { v: Float -> if (live.recentLevels.isEmpty()) "--" else String.format(Locale.US, "%.0f", v) }
            Column(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Joriy", if (live.isRunning) fmt(live.currentDb) else "--", "dB", Icons.Rounded.GraphicEq, Modifier.weight(1f), accentColor)
                    StatTile("Maksimal", fmt(live.maxDb), "dB", Icons.Rounded.TrendingUp, Modifier.weight(1f), PatrolColors.Red)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("O'rtacha", fmt(live.avgDb), "dB", Icons.Rounded.Equalizer, Modifier.weight(1f), PatrolColors.Blue)
                    StatTile("Chegara", String.format(Locale.US, "%.0f", threshold), "dB", Icons.Rounded.Speed, Modifier.weight(1f), PatrolColors.Amber)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        "Davomiylik",
                        if (live.isRunning && live.startedAt > 0) TimeUtils.formatDuration(now - live.startedAt) else "--:--",
                        "", Icons.Rounded.Timer, Modifier.weight(1f), PatrolColors.Cyan
                    )
                    StatTile("Bugun ogohl.", state.alertsToday.toString(), "ta", Icons.Rounded.NotificationsActive, Modifier.weight(1f), PatrolColors.Red)
                }
            }
        }

        // ---- DEMO almashtirgich ----
        item {
            GlassCard(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(3), accent = PatrolColors.Amber, contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Science, null, tint = PatrolColors.Amber)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("DEMO rejimi", style = MaterialTheme.typography.titleSmall, color = PatrolColors.TextPrimary)
                        Text(
                            if (live.isRunning) "O'zgartirish uchun monitoringni to'xtating" else "Mikrofonsiz simulyatsiya qilingan qiymatlar",
                            style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = state.settings.demoMode,
                        onCheckedChange = onDemoChange,
                        enabled = !live.isRunning,
                        colors = SwitchDefaults.colors(checkedTrackColor = PatrolColors.Amber, checkedThumbColor = PatrolColors.Navy)
                    )
                }
            }
        }

        // ---- START / STOP ----
        item {
            StartStopButton(
                running = live.isRunning,
                onClick = onStartStop,
                modifier = Modifier.widthIn(max = 640.dp).padding(top = 4.dp)
            )
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

