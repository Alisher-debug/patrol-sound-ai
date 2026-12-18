package uz.patrol.soundai.ui.statistics

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.patrol.soundai.ui.components.BarChart
import uz.patrol.soundai.ui.components.Badge
import uz.patrol.soundai.ui.components.EmptyState
import uz.patrol.soundai.ui.components.GlassCard
import uz.patrol.soundai.ui.components.ScreenHeader
import uz.patrol.soundai.ui.components.SectionLabel
import uz.patrol.soundai.ui.components.StatTile
import uz.patrol.soundai.ui.components.enterAnimation
import uz.patrol.soundai.ui.patrolViewModel
import uz.patrol.soundai.ui.theme.PatrolColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun fmt(v: Float?) = v?.let { String.format(Locale.US, "%.0f", it) } ?: "--"

@Composable
fun StatisticsRoute() {
    val vm = patrolViewModel { StatisticsViewModel(it) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportCsv(uri, context.contentResolver)
    }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.messageShown() }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("STATISTIKA", "Kunlik va haftalik shovqin tahlili")
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PatrolColors.Cyan)
                }
                !state.hasAnyData && state.totalAlerts == 0 -> EmptyState(
                    Icons.Rounded.Insights, "Statistika uchun ma'lumot yo'q",
                    "Monitoringni bir necha daqiqa ishlating — statistikalar avtomatik yig'iladi.",
                    Modifier.padding(top = 24.dp)
                )
                else -> StatisticsContent(state) {
                    val name = "patrol_sound_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".csv"
                    exportLauncher.launch(name)
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun StatisticsContent(state: StatisticsUiState, onExport: () -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.hasDemoData) {
            item {
                Row(Modifier.fillMaxWidth().widthIn(max = 640.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge("DEMO", PatrolColors.Amber)
                    Spacer(Modifier.width(8.dp))
                    Text("Statistikada DEMO (simulyatsiya) qiymatlari ham bor.", style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(0), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Bugungi maks.", fmt(state.todayMax), "dB", Icons.Rounded.TrendingUp, Modifier.weight(1f), PatrolColors.Red)
                    StatTile("Bugungi o'rtacha", fmt(state.todayAvg), "dB", Icons.Rounded.Equalizer, Modifier.weight(1f), PatrolColors.Blue)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Bugun ogohl.", state.todayAlerts.toString(), "ta", Icons.Rounded.Warning, Modifier.weight(1f), PatrolColors.Amber)
                    StatTile("Jami ogohl.", state.totalAlerts.toString(), "ta", Icons.Rounded.NotificationsActive, Modifier.weight(1f), PatrolColors.Cyan)
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(1)) {
                SectionLabel("Bugun — soatlik o'rtacha (dB taxm.)")
                Spacer(Modifier.height(12.dp))
                BarChart(
                    values = state.hourly,
                    labels = (0..23).map { if (it % 6 == 0) String.format(Locale.US, "%02d", it) else "" },
                    color = PatrolColors.Blue,
                    highlightIndex = uz.patrol.soundai.ui.TimeUtils.hourOf(System.currentTimeMillis()),
                )
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth().widthIn(max = 640.dp).enterAnimation(2)) {
                SectionLabel("Haftalik ko'rinish — kunlik o'rtacha")
                Spacer(Modifier.height(12.dp))
                BarChart(
                    values = state.weekly.map { it.avg },
                    labels = state.weekly.map { it.label },
                    color = PatrolColors.Cyan,
                    chartHeight = 120.dp,
                    highlightIndex = state.weekly.lastIndex,
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("Kun", "O'rt.", "Maks.", "Ogohl.").forEachIndexed { i, h ->
                        Text(h, Modifier.weight(if (i == 0) 1.4f else 1f), style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary)
                    }
                }
                state.weekly.asReversed().forEach { d ->
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(d.label + " " + SimpleDateFormat("dd.MM", Locale.US).format(Date(d.dayStart)), Modifier.weight(1.4f),
                            style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextPrimary)
                        Text(fmt(d.avg), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextPrimary)
                        Text(fmt(d.max), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextPrimary)
                        Text(d.alerts.toString(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                            color = if (d.alerts > 0) PatrolColors.Red else PatrolColors.TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            Button(
                onClick = onExport,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PatrolColors.Blue, contentColor = PatrolColors.TextPrimary)
            ) {
                Icon(Icons.Rounded.FileDownload, null)
                Spacer(Modifier.width(8.dp))
                Text("HISOBOTNI CSV GA EKSPORT QILISH", style = MaterialTheme.typography.labelLarge)
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
