package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CalendarViewMode {
    MENSAL,
    SEMANAL,
    DIARIO
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CalendarioScreen(
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onNavigateToOrdemDetalhes: (String) -> Unit,
    onNavigateToOrdemForm: (ordemId: String?, data: String?) -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val ordens by viewModel.ordensServicoState.collectAsStateWithLifecycle()
    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val ambientes by viewModel.ambientesState.collectAsStateWithLifecycle()
    val diasBloqueados by viewModel.diasBloqueadosState.collectAsStateWithLifecycle()

    val blockedDatesSet = remember(diasBloqueados) {
        diasBloqueados.map { it.data }.toSet()
    }

    var dayForOptions by remember { mutableStateOf<String?>(null) }

    // Mode state: MENSAL, SEMANAL, DIARIO
    var calendarViewMode by remember { mutableStateOf(CalendarViewMode.MENSAL) }
    var menuExpanded by remember { mutableStateOf(false) }

    // Calendar state: current viewed month/year
    var currentYear by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var currentMonth by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH)) } // 0-based

    // Selected date: defaults to today
    val todayCal = remember { Calendar.getInstance() }
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
    val todayMonth = todayCal.get(Calendar.MONTH)
    val todayYear = todayCal.get(Calendar.YEAR)

    var selectedDay by remember { mutableStateOf(todayDay) }
    var selectedMonth by remember { mutableStateOf(todayMonth) }
    var selectedYear by remember { mutableStateOf(todayYear) }

    // Status filter for selected day: "Todas", "Abertas", "Pendentes", "Concluídas"
    var statusFilter by remember { mutableStateOf("Todas") }

    // Helper: Parse date from OrdemServico
    fun parseOrdemDate(os: OrdemServico): Triple<Int, Int, Int>? {
        val candidates = listOf(os.dataAgendada, os.dataChamado)
        for (dateStr in candidates) {
            if (dateStr.isBlank()) continue
            val brMatch = Regex("""(\d{2})/(\d{2})/(\d{4})""").find(dateStr)
            if (brMatch != null) {
                val (d, m, y) = brMatch.destructured
                return Triple(d.toInt(), m.toInt() - 1, y.toInt())
            }
            val isoMatch = Regex("""(\d{4})-(\d{2})-(\d{2})""").find(dateStr)
            if (isoMatch != null) {
                val (y, m, d) = isoMatch.destructured
                return Triple(d.toInt(), m.toInt() - 1, y.toInt())
            }
        }
        // Fallback to dataCriacao
        if (os.dataCriacao > 0) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = os.dataCriacao
            return Triple(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH), cal.get(Calendar.YEAR))
        }
        return null
    }

    // Map of ordens by date key "dd/MM/yyyy"
    val ordensByDate = remember(ordens) {
        val map = mutableMapOf<String, MutableList<OrdemServico>>()
        for (os in ordens) {
            val dateTriple = parseOrdemDate(os)
            if (dateTriple != null) {
                val key = String.format(Locale.US, "%02d/%02d/%04d", dateTriple.first, dateTriple.second + 1, dateTriple.third)
                map.getOrPut(key) { mutableListOf() }.add(os)
            }
        }
        map
    }

    // Helper: Selected date string
    val selectedDateStr = remember(selectedDay, selectedMonth, selectedYear) {
        String.format(Locale.US, "%02d/%02d/%04d", selectedDay, selectedMonth + 1, selectedYear)
    }

    // Ordens for selected day
    val ordensForSelectedDay = remember(ordensByDate, selectedDateStr, statusFilter) {
        val list = ordensByDate[selectedDateStr] ?: emptyList()
        when (statusFilter) {
            "Abertas" -> list.filter { it.status.equals("Aberta", ignoreCase = true) || it.status.equals("Em Andamento", ignoreCase = true) || it.status.equals("Programada", ignoreCase = true) }
            "Pendentes" -> list.filter { it.status.equals("Pendente", ignoreCase = true) }
            "Concluídas" -> list.filter { it.status.equals("Concluída", ignoreCase = true) || it.status.equals("Concluida", ignoreCase = true) }
            else -> list
        }
    }

    // Total ordens in currently displayed month
    val ordensInCurrentMonthCount = remember(ordensByDate, currentMonth, currentYear) {
        var count = 0
        for ((key, list) in ordensByDate) {
            val parts = key.split("/")
            if (parts.size == 3) {
                val m = parts[1].toIntOrNull()?.minus(1)
                val y = parts[2].toIntOrNull()
                if (m == currentMonth && y == currentYear) {
                    count += list.size
                }
            }
        }
        count
    }

    // Month details calculation
    val daysInMonth = remember(currentMonth, currentYear) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, currentYear)
        cal.set(Calendar.MONTH, currentMonth)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val firstDayOfWeek = remember(currentMonth, currentYear) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, currentYear)
        cal.set(Calendar.MONTH, currentMonth)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.get(Calendar.DAY_OF_WEEK) // 1 = Sunday, 2 = Monday...
    }

    val monthName = remember(currentMonth, currentYear) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, currentYear)
        cal.set(Calendar.MONTH, currentMonth)
        val sdf = SimpleDateFormat("MMMM yyyy", Locale("pt", "BR"))
        sdf.format(cal.time).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("pt", "BR")) else it.toString() }
    }

    val selectedDatePretty = remember(selectedDay, selectedMonth, selectedYear) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, selectedYear)
        cal.set(Calendar.MONTH, selectedMonth)
        cal.set(Calendar.DAY_OF_MONTH, selectedDay)
        val sdf = SimpleDateFormat("EEEE, dd 'de' MMMM", Locale("pt", "BR"))
        val formatted = sdf.format(cal.time)
            .replace("-feira", "")
            .replace("-Feira", "")
            .replace(" feira", "")
            .replace(" Feira", "")
        formatted.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("pt", "BR")) else it.toString() }
    }

    // Days in current week (for SEMANAL mode)
    val weekDays = remember(selectedDay, selectedMonth, selectedYear) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, selectedYear)
        cal.set(Calendar.MONTH, selectedMonth)
        cal.set(Calendar.DAY_OF_MONTH, selectedDay)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sunday
        cal.add(Calendar.DAY_OF_MONTH, -(dayOfWeek - 1))
        val list = mutableListOf<Triple<Int, Int, Int>>() // (day, month, year)
        for (i in 0 until 7) {
            list.add(Triple(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH), cal.get(Calendar.YEAR)))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    val weekRangeLabel = remember(weekDays) {
        if (weekDays.isEmpty()) "" else {
            val start = weekDays.first()
            val end = weekDays.last()
            val calEnd = Calendar.getInstance().apply { set(end.third, end.second, end.first) }
            val sdfMonth = SimpleDateFormat("MMMM yyyy", Locale("pt", "BR"))
            "${start.first} a ${end.first} de ${sdfMonth.format(calEnd.time)}"
        }
    }

    fun jumpToToday() {
        val today = Calendar.getInstance()
        currentYear = today.get(Calendar.YEAR)
        currentMonth = today.get(Calendar.MONTH)
        selectedDay = today.get(Calendar.DAY_OF_MONTH)
        selectedMonth = today.get(Calendar.MONTH)
        selectedYear = today.get(Calendar.YEAR)
    }

    fun prevMonth() {
        if (currentMonth == 0) {
            currentMonth = 11
            currentYear -= 1
        } else {
            currentMonth -= 1
        }
    }

    fun nextMonth() {
        if (currentMonth == 11) {
            currentMonth = 0
            currentYear += 1
        } else {
            currentMonth += 1
        }
    }

    fun prevWeek() {
        val cal = Calendar.getInstance()
        cal.set(selectedYear, selectedMonth, selectedDay)
        cal.add(Calendar.DAY_OF_MONTH, -7)
        selectedDay = cal.get(Calendar.DAY_OF_MONTH)
        selectedMonth = cal.get(Calendar.MONTH)
        selectedYear = cal.get(Calendar.YEAR)
        currentMonth = selectedMonth
        currentYear = selectedYear
    }

    fun nextWeek() {
        val cal = Calendar.getInstance()
        cal.set(selectedYear, selectedMonth, selectedDay)
        cal.add(Calendar.DAY_OF_MONTH, 7)
        selectedDay = cal.get(Calendar.DAY_OF_MONTH)
        selectedMonth = cal.get(Calendar.MONTH)
        selectedYear = cal.get(Calendar.YEAR)
        currentMonth = selectedMonth
        currentYear = selectedYear
    }

    fun prevDay() {
        val cal = Calendar.getInstance()
        cal.set(selectedYear, selectedMonth, selectedDay)
        cal.add(Calendar.DAY_OF_MONTH, -1)
        selectedDay = cal.get(Calendar.DAY_OF_MONTH)
        selectedMonth = cal.get(Calendar.MONTH)
        selectedYear = cal.get(Calendar.YEAR)
        currentMonth = selectedMonth
        currentYear = selectedYear
    }

    fun nextDay() {
        val cal = Calendar.getInstance()
        cal.set(selectedYear, selectedMonth, selectedDay)
        cal.add(Calendar.DAY_OF_MONTH, 1)
        selectedDay = cal.get(Calendar.DAY_OF_MONTH)
        selectedMonth = cal.get(Calendar.MONTH)
        selectedYear = cal.get(Calendar.YEAR)
        currentMonth = selectedMonth
        currentYear = selectedYear
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Calendário",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    // Button to create OS
                    IconButton(
                        onClick = { onNavigateToOrdemForm(null, selectedDateStr) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = "Agendar Ordem",
                            tint = Color.White
                        )
                    }

                    // 3 dots overflow menu
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Opções do calendário",
                                tint = Color.White
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surface)
                                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Hoje") },
                                onClick = {
                                    menuExpanded = false
                                    jumpToToday()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Today, contentDescription = null)
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Exibir mensal",
                                        fontWeight = if (calendarViewMode == CalendarViewMode.MENSAL) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    calendarViewMode = CalendarViewMode.MENSAL
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.CalendarMonth,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = if (calendarViewMode == CalendarViewMode.MENSAL) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                } else null
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Exibir semanal",
                                        fontWeight = if (calendarViewMode == CalendarViewMode.SEMANAL) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    calendarViewMode = CalendarViewMode.SEMANAL
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.ViewWeek,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = if (calendarViewMode == CalendarViewMode.SEMANAL) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                } else null
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Exibir diário",
                                        fontWeight = if (calendarViewMode == CalendarViewMode.DIARIO) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    calendarViewMode = CalendarViewMode.DIARIO
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.ViewDay,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = if (calendarViewMode == CalendarViewMode.DIARIO) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                } else null
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            when (calendarViewMode) {
                CalendarViewMode.MENSAL -> {
                    // MENSAL VIEW
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White
                            ),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                // Month Selector Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { prevMonth() },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = "Mês anterior",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = monthName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Toque em um dia para ver as ordens",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = { nextMonth() },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Próximo mês",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Days of Week Row
                                val daysOfWeek = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    daysOfWeek.forEachIndexed { idx, dayLabel ->
                                        val isWeekend = idx == 0 || idx == 6
                                        Text(
                                            text = dayLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isWeekend) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Month Grid (Rows of 7 days)
                                val emptyDaysBefore = firstDayOfWeek - 1 // 0 for Sunday
                                val totalCells = ((emptyDaysBefore + daysInMonth + 6) / 7) * 7

                                val rows = totalCells / 7
                                for (r in 0 until rows) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceAround
                                    ) {
                                        for (c in 0 until 7) {
                                            val dayIndex = r * 7 + c
                                            val dayNumber = dayIndex - emptyDaysBefore + 1

                                            if (dayNumber in 1..daysInMonth) {
                                                val cellDateKey = String.format(Locale.US, "%02d/%02d/%04d", dayNumber, currentMonth + 1, currentYear)
                                                val cellOrdens = ordensByDate[cellDateKey] ?: emptyList()
                                                val isCellSelected = (dayNumber == selectedDay && currentMonth == selectedMonth && currentYear == selectedYear)
                                                val isToday = (dayNumber == todayDay && currentMonth == todayMonth && currentYear == todayYear)

                                                val isPastDay = when {
                                                    currentYear < todayYear -> true
                                                    currentYear > todayYear -> false
                                                    currentMonth < todayMonth -> true
                                                    currentMonth > todayMonth -> false
                                                    else -> dayNumber < todayDay
                                                }

                                                val dotColor = if (isPastDay) {
                                                    val allConcluidas = cellOrdens.all {
                                                        it.status.equals("Concluída", true) || it.status.equals("Concluida", true)
                                                    }
                                                    if (allConcluidas) Color(0xFF22C55E) else Color(0xFFEAB308)
                                                } else {
                                                    if (isCellSelected) Color.White else Color(0xFF0189FB)
                                                }

                                                val isCellBlocked = blockedDatesSet.contains(cellDateKey)

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .padding(2.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            when {
                                                                isCellSelected -> MaterialTheme.colorScheme.primary
                                                                isCellBlocked -> if (isDark) Color(0xFF451A1A).copy(alpha = 0.7f) else Color(0xFFFEE2E2)
                                                                cellOrdens.isNotEmpty() -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                                                else -> Color.Transparent
                                                            }
                                                        )
                                                        .then(
                                                            when {
                                                                isToday && !isCellSelected -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                                                isCellBlocked && !isCellSelected -> Modifier.border(1.dp, if (isDark) Color(0xFFEF4444).copy(alpha = 0.6f) else Color(0xFFFCA5A5), RoundedCornerShape(10.dp))
                                                                else -> Modifier
                                                            }
                                                        )
                                                        .combinedClickable(
                                                            onClick = {
                                                                selectedDay = dayNumber
                                                                selectedMonth = currentMonth
                                                                selectedYear = currentYear
                                                            },
                                                            onLongClick = {
                                                                selectedDay = dayNumber
                                                                selectedMonth = currentMonth
                                                                selectedYear = currentYear
                                                                dayForOptions = cellDateKey
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        if (isCellBlocked) {
                                                            Icon(
                                                                imageVector = Icons.Default.Lock,
                                                                contentDescription = "Bloqueado",
                                                                tint = if (isCellSelected) Color.White else Color(0xFFEF4444),
                                                                modifier = Modifier.size(9.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = dayNumber.toString(),
                                                            fontSize = 13.sp,
                                                            fontWeight = if (isCellSelected || isToday || cellOrdens.isNotEmpty() || isCellBlocked) FontWeight.Bold else FontWeight.Normal,
                                                            color = when {
                                                                isCellSelected -> Color.White
                                                                isToday -> MaterialTheme.colorScheme.primary
                                                                isCellBlocked -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                                                cellOrdens.isNotEmpty() -> MaterialTheme.colorScheme.onSurface
                                                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                                            }
                                                        )

                                                        if (cellOrdens.isNotEmpty()) {
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(dotColor)
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                // Empty cell for alignment
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Legend Row: Dias anteriores (Verde/Amarelo), Hoje/Futuro (Azul) e Bloqueado (Vermelho)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).background(Color(0xFF22C55E), CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Concluída", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).background(Color(0xFFEAB308), CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pendente", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).background(Color(0xFF0189FB), CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Futuro", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            "Bloqueado",
                                            fontSize = 10.sp,
                                            color = if (isDark) Color(0xFFF87171) else Color(0xFFEF4444),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                CalendarViewMode.SEMANAL -> {
                    // SEMANAL VIEW
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White
                            ),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Week Navigator
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { prevWeek() },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = "Semana anterior",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "Visão Semanal",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = weekRangeLabel,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    IconButton(
                                        onClick = { nextWeek() },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Próxima semana",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // 7 Days Strip
                                val weekDayNames = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    weekDays.forEachIndexed { idx, (d, m, y) ->
                                        val isSelected = (d == selectedDay && m == selectedMonth && y == selectedYear)
                                        val isToday = (d == todayDay && m == todayMonth && y == todayYear)
                                        val cellDateKey = String.format(Locale.US, "%02d/%02d/%04d", d, m + 1, y)
                                        val dayOrdens = ordensByDate[cellDateKey] ?: emptyList()

                                        val isPastDay = when {
                                            y < todayYear -> true
                                            y > todayYear -> false
                                            m < todayMonth -> true
                                            m > todayMonth -> false
                                            else -> d < todayDay
                                        }

                                        val dotColor = if (isPastDay) {
                                            val allConcluidas = dayOrdens.all {
                                                it.status.equals("Concluída", true) || it.status.equals("Concluida", true)
                                            }
                                            if (allConcluidas) Color(0xFF22C55E) else Color(0xFFEAB308)
                                        } else {
                                            if (isSelected) Color.White else Color(0xFF0189FB)
                                        }

                                        val isWeekDayBlocked = blockedDatesSet.contains(cellDateKey)

                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .combinedClickable(
                                                    onClick = {
                                                        selectedDay = d
                                                        selectedMonth = m
                                                        selectedYear = y
                                                        currentMonth = m
                                                        currentYear = y
                                                    },
                                                    onLongClick = {
                                                        selectedDay = d
                                                        selectedMonth = m
                                                        selectedYear = y
                                                        currentMonth = m
                                                        currentYear = y
                                                        dayForOptions = cellDateKey
                                                    }
                                                ),
                                            shape = RoundedCornerShape(12.dp),
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                isWeekDayBlocked -> if (isDark) Color(0xFF451A1A).copy(alpha = 0.7f) else Color(0xFFFEE2E2)
                                                dayOrdens.isNotEmpty() -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                                else -> if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFF8FAFC)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primary
                                                    isWeekDayBlocked -> if (isDark) Color(0xFFEF4444).copy(alpha = 0.6f) else Color(0xFFFCA5A5)
                                                    else -> if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f) else Color(0xFFE2E8F0)
                                                }
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = weekDayNames.getOrElse(idx) { "" },
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        isSelected -> Color.White.copy(alpha = 0.85f)
                                                        idx == 0 || idx == 6 -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                if (isWeekDayBlocked) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = "Bloqueado",
                                                        tint = if (isSelected) Color.White else Color(0xFFEF4444),
                                                        modifier = Modifier.size(9.dp)
                                                    )
                                                }
                                                Text(
                                                    text = d.toString(),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = when {
                                                        isSelected -> Color.White
                                                        isToday -> MaterialTheme.colorScheme.primary
                                                        isWeekDayBlocked -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                                        else -> MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                                if (dayOrdens.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.5.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Legend Row: Dias anteriores (Verde/Amarelo), Hoje/Futuro (Azul) e Bloqueado (Vermelho)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).background(Color(0xFF22C55E), CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Concluída", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).background(Color(0xFFEAB308), CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pendente", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).background(Color(0xFF0189FB), CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Futuro", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            "Bloqueado",
                                            fontSize = 10.sp,
                                            color = if (isDark) Color(0xFFF87171) else Color(0xFFEF4444),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                CalendarViewMode.DIARIO -> {
                    // DIARIO VIEW
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White
                            ),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Day Navigator
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { prevDay() },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = "Dia anterior",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        val isToday = (selectedDay == todayDay && selectedMonth == todayMonth && selectedYear == todayYear)
                                        if (isToday) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            ) {
                                                Text(
                                                    text = "HOJE",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = selectedDatePretty,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    IconButton(
                                        onClick = { nextDay() },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Próximo dia",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Day Metrics Chips
                                val dayList = ordensByDate[selectedDateStr] ?: emptyList()
                                val countAberta = dayList.count { it.status.equals("Aberta", true) || it.status.equals("Em Andamento", true) || it.status.equals("Programada", true) }
                                val countPendente = dayList.count { it.status.equals("Pendente", true) }
                                val countConcluida = dayList.count { it.status.equals("Concluída", true) || it.status.equals("Concluida", true) }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) Color(0xFF2B2110) else Color(0xFFFEF3C7),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF785116) else Color(0xFFFBBF24))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = countAberta.toString(),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 16.sp,
                                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFF92400E)
                                            )
                                            Text(
                                                text = "Abertas",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) Color(0xFF2D1619) else Color(0xFFFEE2E2),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF7F2A33) else Color(0xFFFECACA))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = countPendente.toString(),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 16.sp,
                                                color = if (isDark) Color(0xFFF87171) else Color(0xFF991B1B)
                                            )
                                            Text(
                                                text = "Pendentes",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) Color(0xFF0D2820) else Color(0xFFDCFCE7),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF1A5745) else Color(0xFFA7F3D0))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = countConcluida.toString(),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 16.sp,
                                                color = if (isDark) Color(0xFF34D399) else Color(0xFF166534)
                                            )
                                            Text(
                                                text = "Concluídas",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF166534)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section Header for Selected Day
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    val isSelectedDayBlocked = blockedDatesSet.contains(selectedDateStr)

                    if (isSelectedDayBlocked) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) Color(0xFF451A1A).copy(alpha = 0.5f) else Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFFEF4444).copy(alpha = 0.4f) else Color(0xFFFECACA)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp).background(Color(0xFFEF4444).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(20.dp))
                                    }
                                    Column {
                                        Text("Dia Bloqueado", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B))
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.desbloquearDia(selectedDateStr) { success, errorMsg ->
                                            if (success) {
                                                Toast.makeText(context, "Dia $selectedDateStr desbloqueado e sincronizado no Supabase!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Desbloqueado localmente. Supabase: ${errorMsg ?: "Falha ao sincronizar"}", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Desbloquear", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (calendarViewMode == CalendarViewMode.DIARIO) "Ordens agendadas para o dia" else selectedDatePretty,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${ordensForSelectedDay.size} ordens",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { dayForOptions = selectedDateStr },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "Opções do dia",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Quick button to create OS on this day
                            Button(
                                onClick = { onNavigateToOrdemForm(null, selectedDateStr) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Agendar OS", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Redesigned Filter chips if there are orders
                    val allDayOrders = ordensByDate[selectedDateStr] ?: emptyList()
                    if (allDayOrders.isNotEmpty()) {
                        val countAll = allDayOrders.size
                        val countAbertas = allDayOrders.count { it.status.equals("Aberta", true) || it.status.equals("Em Andamento", true) || it.status.equals("Programada", true) }
                        val countPendentes = allDayOrders.count { it.status.equals("Pendente", true) }
                        val countConcluidas = allDayOrders.count { it.status.equals("Concluída", true) || it.status.equals("Concluida", true) }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            val filterOptions = listOf(
                                Triple("Todas", countAll, MaterialTheme.colorScheme.primary),
                                Triple("Abertas", countAbertas, if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)),
                                Triple("Pendentes", countPendentes, if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)),
                                Triple("Concluídas", countConcluidas, if (isDark) Color(0xFF34D399) else Color(0xFF059669))
                            )

                            filterOptions.forEach { (label, count, filterColor) ->
                                val isSelected = statusFilter == label
                                val solidBadgeColor = when (label) {
                                    "Abertas" -> Color(0xFF0284C7)
                                    "Pendentes" -> Color(0xFFD97706)
                                    "Concluídas" -> Color(0xFF059669)
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Surface(
                                    onClick = { statusFilter = label },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isSelected) filterColor.copy(alpha = if (isDark) 0.2f else 0.15f) else (if (isDark) Color(0xFF161E2E) else Color(0xFFF1F5F9)),
                                    border = BorderStroke(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        if (isSelected) filterColor else (if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                                    ),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .background(if (isSelected) filterColor else filterColor.copy(alpha = 0.6f), CircleShape)
                                        )
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) filterColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) solidBadgeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = count.toString(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // List of Orders on Selected Day
            if (ordensForSelectedDay.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFF8FAFC)
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventAvailable,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "Nenhuma Ordem de Serviço Agendada",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Não há atendimentos programados para ${selectedDateStr}. Toque em 'Agendar OS' para criar uma nova ordem.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { onNavigateToOrdemForm(null, selectedDateStr) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Agendar para este dia", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(ordensForSelectedDay) { os ->
                    val cliente = clientes.find { it.id == os.clienteId }
                    val tecnico = tecnicos.find { it.id == os.tecnicoId }
                    val equipamento = equipamentos.find { it.id == os.equipamentoId }
                    val ambiente = ambientes.find { it.id == equipamento?.ambienteId }

                    CalendarioOrdemCard(
                        ordem = os,
                        clienteNome = cliente?.nome ?: "Cliente não identificado",
                        tecnicoNome = tecnico?.nome ?: "Técnico a definir",
                        equipamentoInfo = if (equipamento != null) "${equipamento.tipo} ${equipamento.marca} (${equipamento.tag})" else "Equipamento geral",
                        ambienteNome = ambiente?.nome ?: "",
                        isDark = isDark,
                        onClick = { onNavigateToOrdemDetalhes(os.id) }
                    )
                }
            }
        }
    }

    if (dayForOptions != null) {
        val targetDate = dayForOptions!!
        val isDayBlocked = blockedDatesSet.contains(targetDate)
        val dayOrders = ordensByDate[targetDate] ?: emptyList()
        val hasOrders = dayOrders.isNotEmpty()

        AlertDialog(
            onDismissRequest = { dayForOptions = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = if (isDark) Color(0xFF1E293B) else Color.White,
            tonalElevation = 6.dp,
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            if (isDayBlocked) (if (isDark) Color(0xFFEF4444).copy(alpha = 0.25f) else Color(0xFFEF4444).copy(alpha = 0.15f))
                            else (if (isDark) Color(0xFF38BDF8).copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDayBlocked) Icons.Default.Lock else Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = if (isDayBlocked) (if (isDark) Color(0xFFF87171) else Color(0xFFEF4444)) else (if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary),
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Dia $targetDate",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (isDayBlocked) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.5f) else Color(0xFFEF4444).copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "🚫 DIA BLOQUEADO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFEF4444),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (hasOrders) "${dayOrders.size} ordens" else "Nenhuma ordem de serviço",
                            fontSize = 12.sp,
                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Option 1: Adicionar Ordem
                    Surface(
                        onClick = {
                            val selected = targetDate
                            dayForOptions = null
                            onNavigateToOrdemForm(null, selected)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) Color(0xFF0F172A) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(if (isDark) Color(0xFF0284C7) else MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(
                                    "Adicionar Ordem de Serviço",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = if (isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Agendar nova O.S. para esta data",
                                    fontSize = 11.5.sp,
                                    color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Option 2: Bloquear / Desbloquear Dia
                    if (isDayBlocked) {
                        Surface(
                            onClick = {
                                dayForOptions = null
                                viewModel.desbloquearDia(targetDate) { success, errorMsg ->
                                    if (success) {
                                        Toast.makeText(context, "Dia $targetDate desbloqueado e sincronizado no Supabase!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Desbloqueado localmente. Supabase: ${errorMsg ?: "Falha ao sincronizar"}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) Color(0xFF064E3B).copy(alpha = 0.35f) else Color(0xFF10B981).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF059669) else Color(0xFF10B981).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(Color(0xFF10B981), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(
                                        "Desbloquear Dia",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                                    )
                                    Text(
                                        "Liberar dia para novos agendamentos",
                                        fontSize = 11.5.sp,
                                        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        // Not blocked yet: check if has orders
                        if (hasOrders) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF334155).copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(if (isDark) Color(0xFF334155) else Color.Gray.copy(alpha = 0.2f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Block,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF94A3B8) else Color.Gray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            "Bloquear Dia (Indisponível)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = if (isDark) Color(0xFF94A3B8) else Color.Gray
                                        )
                                        Text(
                                            "Não é possível bloquear: possui ${dayOrders.size} ordens",
                                            fontSize = 11.sp,
                                            color = if (isDark) Color(0xFF64748B) else Color.Gray
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = {
                                    dayForOptions = null
                                    viewModel.bloquearDia(targetDate, "Bloqueado pelo usuário") { success, errorMsg ->
                                        if (success) {
                                            Toast.makeText(context, "Dia $targetDate bloqueado e salvo no Supabase!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Bloqueado localmente. Supabase: ${errorMsg ?: "Falha ao salvar"}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.35f) else Color(0xFFEF4444).copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFFDC2626) else Color(0xFFEF4444).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFFEF4444), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    Column {
                                        Text(
                                            "Bloquear Dia",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                                        )
                                        Text(
                                            "Impedir agendamentos nesta data",
                                            fontSize = 11.5.sp,
                                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { dayForOptions = null }) {
                    Text(
                        "Fechar",
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary
                    )
                }
            }
        )
    }
}

@Composable
private fun CalendarioOrdemCard(
    ordem: OrdemServico,
    clienteNome: String,
    tecnicoNome: String,
    equipamentoInfo: String,
    ambienteNome: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val isAberta = ordem.status.equals("Aberta", true) || ordem.status.equals("Em Andamento", true) || ordem.status.equals("Programada", true)
    val isPendente = ordem.status.equals("Pendente", true)
    val isConcluida = ordem.status.equals("Concluída", true) || ordem.status.equals("Concluida", true)

    val statusColor = when {
        isConcluida -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        isPendente -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
        isAberta -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        else -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    }

    val statusBg = when {
        isConcluida -> if (isDark) Color(0xFF0D2820) else Color(0xFFDCFCE7)
        isPendente -> if (isDark) Color(0xFF2D1619) else Color(0xFFFEE2E2)
        isAberta -> if (isDark) Color(0xFF2B2110) else Color(0xFFFEF3C7)
        else -> if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: OS number + Service Type + Status Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "#${ordem.numeroOrdem.ifBlank { ordem.id.take(6) }}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ordem.tipoServico.ifBlank { "Manutenção" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg
                ) {
                    Text(
                        text = ordem.status.uppercase(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.5.sp,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Client and Address/Location
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = clienteNome,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Equipment & Environment
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AcUnit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (ambienteNome.isNotBlank()) "$equipamentoInfo • $ambienteNome" else equipamentoInfo,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Technician Assigned & Priority
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = tecnicoNome,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (ordem.prioridade.isNotBlank()) {
                    val prioColor = when (ordem.prioridade.lowercase()) {
                        "alta", "urgente" -> Color(0xFFEF4444)
                        "média", "media" -> Color(0xFFF59E0B)
                        else -> Color(0xFF10B981)
                    }
                    Text(
                        text = "Prioridade: ${ordem.prioridade}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = prioColor
                    )
                }
            }

            // Description summary if available
            if (ordem.descricaoResumida.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = ordem.descricaoResumida,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
