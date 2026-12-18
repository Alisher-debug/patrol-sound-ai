package uz.patrol.soundai.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.domain.model.NoiseEvent
import uz.patrol.soundai.ui.TimeUtils
import uz.patrol.soundai.ui.components.Badge
import uz.patrol.soundai.ui.components.EmptyState
import uz.patrol.soundai.ui.components.GlassCard
import uz.patrol.soundai.ui.components.ScreenHeader
import uz.patrol.soundai.ui.patrolViewModel
import uz.patrol.soundai.ui.theme.PatrolColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun severityColor(s: AlertSeverity) = if (s == AlertSeverity.CRITICAL) PatrolColors.Red else PatrolColors.Amber
private fun severityLabel(s: AlertSeverity) = if (s == AlertSeverity.CRITICAL) "KRITIK" else "OGOHLANTIRISH"

/** History list element: either a day header or an event row. */
private sealed interface HistoryRow {
    data class Header(val dayStart: Long) : HistoryRow
    data class Item(val event: NoiseEvent) : HistoryRow
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryRoute() {
    val vm = patrolViewModel { HistoryViewModel(it) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<NoiseEvent?>(null) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("TARIX", "Shovqin ogohlantirishlari jurnali") {
            IconButton(onClick = { confirmClear = true }, enabled = state.totalCount > 0) {
                Icon(Icons.Rounded.DeleteSweep, "Tarixni tozalash",
                    tint = if (state.totalCount > 0) PatrolColors.Red else PatrolColors.TextSecondary.copy(alpha = 0.4f))
            }
        }

        // Filtrlar
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val f = state.filter
            PatrolChip("Hammasi", f.date == DateFilter.ALL) { vm.setDateFilter(DateFilter.ALL) }
            PatrolChip("Bugun", f.date == DateFilter.TODAY) { vm.setDateFilter(DateFilter.TODAY) }
            PatrolChip("7 kun", f.date == DateFilter.LAST_7_DAYS) { vm.setDateFilter(DateFilter.LAST_7_DAYS) }
            PatrolChip(
                if (f.date == DateFilter.SPECIFIC_DAY && f.specificDayStart != null)
                    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(f.specificDayStart)) else "Sana…",
                f.date == DateFilter.SPECIFIC_DAY,
                icon = true
            ) { showDatePicker = true }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val s = state.filter.severity
            PatrolChip("Barcha darajalar", s == null) { vm.setSeverity(null) }
            PatrolChip("Ogohlantirish", s == AlertSeverity.WARNING, color = PatrolColors.Amber) { vm.setSeverity(AlertSeverity.WARNING) }
            PatrolChip("Kritik", s == AlertSeverity.CRITICAL, color = PatrolColors.Red) { vm.setSeverity(AlertSeverity.CRITICAL) }
        }

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PatrolColors.Cyan)
            }
            state.events.isEmpty() -> EmptyState(
                Icons.Rounded.EventBusy,
                if (state.totalCount == 0) "Hozircha ogohlantirishlar yo'q" else "Filtrga mos yozuv topilmadi",
                if (state.totalCount == 0) "Shovqin chegaradan oshganda hodisalar shu yerda paydo bo'ladi." else "Boshqa sana yoki darajani tanlab ko'ring.",
                Modifier.padding(top = 24.dp)
            )
            else -> {
                val rows = remember(state.events) {
                    buildList {
                        var lastDay = -1L
                        state.events.forEach { e ->
                            val d = TimeUtils.startOfDay(e.timestamp)
                            if (d != lastDay) { add(HistoryRow.Header(d)); lastDay = d }
                            add(HistoryRow.Item(e))
                        }
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text("${state.events.size} ta yozuv", style = MaterialTheme.typography.labelMedium, color = PatrolColors.TextSecondary,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp))
                    }
                    items(rows, key = { r ->
                        when (r) {
                            is HistoryRow.Header -> "h${r.dayStart}"
                            is HistoryRow.Item -> "e${r.event.id}"
                        }
                    }) { r ->
                        when (r) {
                            is HistoryRow.Header -> Text(
                                SimpleDateFormat("EEEE, dd.MM.yyyy", Locale("uz")).format(Date(r.dayStart)).uppercase(),
                                style = MaterialTheme.typography.labelMedium, color = PatrolColors.Cyan,
                                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(top = 8.dp)
                            )
                            is HistoryRow.Item -> EventRow(r.event, Modifier.widthIn(max = 640.dp)) { selected = r.event }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = { Icon(Icons.Rounded.Warning, null, tint = PatrolColors.Red) },
            title = { Text("Tarixni tozalash") },
            text = { Text("Barcha ${state.totalCount} ta ogohlantirish yozuvi butunlay o'chiriladi. Bu amalni qaytarib bo'lmaydi.") },
            confirmButton = {
                TextButton(onClick = { vm.clearHistory(); confirmClear = false }) { Text("O'CHIRISH", color = PatrolColors.Red) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("BEKOR") } },
            containerColor = PatrolColors.NavyAlt,
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { utc -> vm.setSpecificDay(utcDateToLocalDayStart(utc)) }
                    showDatePicker = false
                }) { Text("TANLASH") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("BEKOR") } }
        ) { DatePicker(pickerState) }
    }

    selected?.let { e -> EventDetailsDialog(e) { selected = null } }
}

/** DatePicker UTC yarim tunini qaytaradi — uni mahalliy kun boshiga aylantiramiz. */
private fun utcDateToLocalDayStart(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    }.timeInMillis
}

@Composable
private fun PatrolChip(label: String, selected: Boolean, color: Color = PatrolColors.Cyan, icon: Boolean = false, onClick: () -> Unit) {
    val lead: (@Composable () -> Unit)? = if (icon) {
        { Icon(Icons.Rounded.CalendarMonth, null) }
    } else null
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = lead,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color.copy(alpha = 0.18f),
            selectedLabelColor = color,
            selectedLeadingIconColor = color,
            labelColor = PatrolColors.TextSecondary,
            iconColor = PatrolColors.TextSecondary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true, selected = selected,
            borderColor = PatrolColors.TextSecondary.copy(alpha = 0.3f),
            selectedBorderColor = color.copy(alpha = 0.6f),
        )
    )
}

@Composable
private fun EventRow(e: NoiseEvent, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = severityColor(e.severity)
    GlassCard(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick), accent = c, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(44.dp).clip(RoundedCornerShape(2.dp)).background(c))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(e.timestamp)),
                        style = MaterialTheme.typography.titleSmall, color = PatrolColors.TextPrimary)
                    Badge(severityLabel(e.severity), c)
                    if (e.isDemo) Badge("DEMO", PatrolColors.Amber)
                }
                Spacer(Modifier.height(2.dp))
                Text(String.format(Locale.US, "Chegara %.0f dB • %.1f s oshgan", e.thresholdDb, e.durationAboveMs / 1000f),
                    style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(String.format(Locale.US, "%.0f", e.levelDb), style = MaterialTheme.typography.titleLarge, color = c, fontWeight = FontWeight.Bold)
                Text("dB (EST.)", style = MaterialTheme.typography.labelSmall, color = PatrolColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun EventDetailsDialog(e: NoiseEvent, onDismiss: () -> Unit) {
    val c = severityColor(e.severity)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Warning, null, tint = c) },
        title = { Text("Hodisa #${e.id}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailLine("Sana va vaqt", SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date(e.timestamp)))
                DetailLine("Taxminiy daraja", String.format(Locale.US, "%.1f dB", e.levelDb))
                DetailLine("O'sha paytdagi chegara", String.format(Locale.US, "%.0f dB", e.thresholdDb))
                DetailLine("Chegaradan oshish", String.format(Locale.US, "%.1f dB", e.levelDb - e.thresholdDb))
                DetailLine("Davomiyligi", String.format(Locale.US, "%.1f soniya", e.durationAboveMs / 1000f))
                DetailLine("Jiddiylik", severityLabel(e.severity))
                DetailLine("Manba", if (e.isDemo) "DEMO (simulyatsiya)" else "Telefon mikrofoni")
                Text("Qiymatlar taxminiy — kalibrlangan dB(A) emas.", style = MaterialTheme.typography.bodySmall, color = PatrolColors.TextSecondary)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("YOPISH") } },
        containerColor = PatrolColors.NavyAlt,
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = PatrolColors.TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}
