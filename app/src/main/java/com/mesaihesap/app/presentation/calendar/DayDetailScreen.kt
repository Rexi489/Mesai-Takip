package com.mesaihesap.app.presentation.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mesaihesap.app.domain.usecase.TimeFormatUseCase
import com.mesaihesap.app.presentation.components.DualColumnTimeDropdown
import com.mesaihesap.app.presentation.theme.WorkedGreen
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailScreen(
    date: String,
    onBack: () -> Unit,
    viewModel: DayDetailViewModel = hiltViewModel()
) {
    val workDay by viewModel.workDay.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val settings by viewModel.settings.collectAsState()

    LaunchedEffect(saved) { if (saved) onBack() }

    workDay?.let { day ->
        var startTime by remember(day) { mutableStateOf(day.startTime ?: "") }
        var endTime by remember(day) { mutableStateOf(day.endTime ?: "") }
        var breakMinutes by remember(day) { mutableStateOf(day.breakMinutes) }
        var overtimeHours by remember(day) { mutableStateOf(day.overtimeHours) }
        var isSunday by remember(day) { mutableStateOf(day.isSunday) }
        var isHoliday by remember(day) { mutableStateOf(day.isHoliday) }
        var isNightShift by remember(day) { mutableStateOf(day.isNightShift) }
        var isLeave by remember(day) { mutableStateOf(day.isLeave) }
        var isReport by remember(day) { mutableStateOf(day.isReport) }
        var didNotWork by remember(day) { mutableStateOf(day.didNotWork) }
        var notes by remember(day) { mutableStateOf(day.notes) }

        val defaultStartParts = remember(settings.defaultStartTime) {
            TimeFormatUseCase.parseTime(settings.defaultStartTime)
        }
        val defaultEndParts = remember(settings.defaultEndTime) {
            TimeFormatUseCase.parseTime(settings.defaultEndTime)
        }
        val breakParts = remember(breakMinutes) {
            TimeFormatUseCase.minutesToParts(breakMinutes)
        }
        val overtimeParts = remember(overtimeHours) {
            TimeFormatUseCase.overtimeHoursToParts(overtimeHours)
        }

        val dateTitle = day.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", Locale("tr")))
            .replaceFirstChar { it.uppercase() }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(dateTitle, style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.delete() }) {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
            },
            bottomBar = {
                Button(
                    onClick = {
                        viewModel.save(
                            day.copy(
                                startTime = startTime.ifBlank { null },
                                endTime = endTime.ifBlank { null },
                                breakMinutes = breakMinutes,
                                overtimeHours = overtimeHours,
                                isSunday = isSunday,
                                isHoliday = isHoliday,
                                isNightShift = isNightShift,
                                isLeave = isLeave,
                                isReport = isReport,
                                didNotWork = didNotWork,
                                notes = notes
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Text("Kaydet", fontWeight = FontWeight.Bold)
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Normal Gün hızlı doldur butonu
                NormalGunButton(
                    dailyHours = settings.dailyHours,
                    startTime = settings.defaultStartTime,
                    endTime = settings.defaultEndTime,
                    onClick = {
                        val (start, end) = viewModel.normalGunSaatleri()
                        startTime = start
                        endTime = end
                        breakMinutes = 60
                        overtimeHours = 0.0
                        isLeave = false
                        isReport = false
                        didNotWork = false
                        isHoliday = false
                    }
                )

                SectionTitle("Çalışma Saatleri")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DualColumnTimeDropdown(
                        label = "Giriş Saati",
                        value = startTime,
                        onTimeSelected = { h, m -> startTime = TimeFormatUseCase.formatTime(h, m) },
                        modifier = Modifier.weight(1f),
                        placeholder = settings.defaultStartTime,
                        defaultFocusHour = defaultStartParts?.hour ?: 8,
                        defaultFocusMinute = defaultStartParts?.minute ?: 30,
                        onClear = { startTime = "" }
                    )
                    DualColumnTimeDropdown(
                        label = "Çıkış Saati",
                        value = endTime,
                        onTimeSelected = { h, m -> endTime = TimeFormatUseCase.formatTime(h, m) },
                        modifier = Modifier.weight(1f),
                        placeholder = settings.defaultEndTime,
                        defaultFocusHour = defaultEndParts?.hour ?: 17,
                        defaultFocusMinute = defaultEndParts?.minute ?: 0,
                        onClear = { endTime = "" }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DualColumnTimeDropdown(
                        label = "Mola Süresi",
                        value = breakParts.formatted,
                        onTimeSelected = { h, m ->
                            breakMinutes = TimeFormatUseCase.partsToMinutes(h, m)
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = "00:00",
                        defaultFocusHour = 0,
                        defaultFocusMinute = 0,
                        clearButtonLabel = "Sıfırla",
                        onClear = if (breakMinutes > 0) {
                            { breakMinutes = 0 }
                        } else {
                            null
                        }
                    )
                    DualColumnTimeDropdown(
                        label = "Fazla Mesai (saat)",
                        value = overtimeParts.formatted,
                        onTimeSelected = { h, m ->
                            overtimeHours = TimeFormatUseCase.partsToOvertimeHours(h, m)
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = "00:00",
                        defaultFocusHour = 0,
                        defaultFocusMinute = 0,
                        clearButtonLabel = "Sıfırla",
                        onClear = if (overtimeHours > 0.0) {
                            { overtimeHours = 0.0 }
                        } else {
                            null
                        }
                    )
                }

                SectionTitle("Gün Türü")
                ChipRow(
                    items = listOf(
                        "Gece Vardiyası" to isNightShift,
                        "Pazar Mesaisi" to isSunday,
                        "Resmi Tatil" to isHoliday,
                        "İzinli" to isLeave,
                        "Raporlu" to isReport,
                        "Çalışmadı" to didNotWork,
                    ),
                    onToggle = { idx, v ->
                        when (idx) {
                            0 -> isNightShift = v
                            1 -> isSunday = v
                            2 -> isHoliday = v
                            3 -> { isLeave = v; if (v) { isReport = false; didNotWork = false } }
                            4 -> { isReport = v; if (v) { isLeave = false; didNotWork = false } }
                            5 -> { didNotWork = v; if (v) { isLeave = false; isReport = false } }
                        }
                    }
                )

                SectionTitle("Notlar")
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Not ekle...") },
                    minLines = 2
                )
            }
        }
    } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun NormalGunButton(dailyHours: Double, startTime: String, endTime: String, onClick: () -> Unit) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = WorkedGreen.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Normal Mesaisiz Gün",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = WorkedGreen
                )
                Text(
                    "$startTime → $endTime  •  $dailyHours saat  •  Mola: 60 dk",
                    style = MaterialTheme.typography.bodySmall,
                    color = WorkedGreen.copy(alpha = 0.8f)
                )
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = WorkedGreen),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Uygula", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChipRow(items: List<Pair<String, Boolean>>, onToggle: (Int, Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(3).forEachIndexed { rowIdx, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { colIdx, (label, selected) ->
                    val idx = rowIdx * 3 + colIdx
                    FilterChip(
                        selected = selected,
                        onClick = { onToggle(idx, !selected) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}
