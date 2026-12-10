package com.priorizedev.brizza.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.PmocEquipamento
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PmocCompletoPdfGenerator
import com.priorizedev.brizza.util.PmocPdfStyle
import com.priorizedev.brizza.util.PmocRotinasHelper
import com.priorizedev.brizza.util.PmocVisitaHistoricoItem
import com.priorizedev.brizza.util.ReportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val CompEmeraldSolid = Color(0xFF059669)
private val CompEmerald: Color @Composable get() = PmocEmeraldText
private val CompEmeraldLight: Color @Composable get() = PmocEmeraldBg
private val CompEmeraldBorder: Color @Composable get() = PmocEmeraldBorder
private val CompAmber: Color @Composable get() = PmocAmberText
private val CompAmberLight: Color @Composable get() = PmocAmberBg
private val CompAmberBorder: Color @Composable get() = PmocAmberBorder
private val CompPdfRed: Color @Composable get() = PmocDangerText

internal fun pmocVisitPeriodicityLegend(visitNumber: Int): String {
    val labels = mutableListOf("Mensal")
    if (visitNumber in listOf(3, 6, 9, 12)) labels.add("Trimestral")
    if (visitNumber in listOf(1, 7)) labels.add("Semestral")
    if (visitNumber == 12) labels.add("Anual")
    return labels.joinToString(" • ")
}

/**
 * Seção de Histórico de Visitas no mesmo container Card padrão da página,
 * com cards limpos sem selo 01/02, exibindo apenas "Visita X", data logo abaixo,
 * equipamentos em seguida e o status (Concluído ou Em andamento).
 */
@Composable
internal fun PmocVisitaHistoricoSection(
    historicoVisitas: List<PmocVisitaHistoricoItem>,
    completedVisitsCount: Int,
    nextVisitNumber: Int?,
    onSelectVisit: (PmocVisitaHistoricoItem) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pmoc_historico_visitas_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, PmocSlateBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabeçalho no mesmo estilo dos demais cards da página
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PmocIceBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = "HISTÓRICO DE VISITAS",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        color = if (completedVisitsCount >= PmocRotinasHelper.TOTAL_VISITAS_CICLO) {
                            CompEmeraldLight
                        } else {
                            PmocIceBlueBg
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "$completedVisitsCount/${PmocRotinasHelper.TOTAL_VISITAS_CICLO}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (completedVisitsCount >= PmocRotinasHelper.TOTAL_VISITAS_CICLO) {
                                CompEmerald
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                HorizontalDivider(color = PmocSlateTrack)
            }

            if (historicoVisitas.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PmocCanvasBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PmocSlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PmocIceBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Nenhuma visita registrada",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextDark
                            )
                            Text(
                                text = if (nextVisitNumber != null) {
                                    "Toque em Iniciar Visita $nextVisitNumber de 12 para começar."
                                } else {
                                    "Nenhuma visita realizada até o momento."
                                },
                                fontSize = 11.5.sp,
                                color = PmocSlateTextMuted,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            } else {
                val visitItemBg = MaterialTheme.colorScheme.surface
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    historicoVisitas.forEachIndexed { idx, visita ->
                        val isInProgress = visita.isEmAndamento
                        val badgeBg = if (isInProgress) CompAmberLight else CompEmeraldLight
                        val badgeFg = if (isInProgress) CompAmber else CompEmerald
                        val barColor = if (isInProgress) CompAmberBorder else CompEmeraldBorder
                        val equipProgress = if (visita.totalEquipamentos > 0) {
                            (visita.equipamentosConcluidos.toFloat() / visita.totalEquipamentos.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectVisit(visita) }
                                .testTag("pmoc_visita_historico_item_$idx"),
                            color = visitItemBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                // Barrinha vertical colorida à esquerda (verde = concluída, amarela = em andamento)
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(barColor)
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Esquerda: Visita X -> Data bem próxima -> Equipamentos abaixo da data
                                        Column(
                                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Visita ${visita.numeroVisita}",
                                                style = TextStyle(
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    lineHeight = 17.sp,
                                                    color = PmocSlateTextDark,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1
                                            )

                                            if (visita.data.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CalendarMonth,
                                                        contentDescription = null,
                                                        tint = PmocSlateTextMuted,
                                                        modifier = Modifier.size(12.5.dp)
                                                    )
                                                    Text(
                                                        text = visita.data,
                                                        style = TextStyle(
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            lineHeight = 15.sp,
                                                            color = PmocSlateTextLabel,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                        ),
                                                        maxLines = 1
                                                    )
                                                }
                                            }

                                            if (visita.totalEquipamentos > 0) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${visita.equipamentosConcluidos}/${visita.totalEquipamentos} equipamentos",
                                                    style = TextStyle(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        lineHeight = 14.sp,
                                                        color = PmocSlateTextMuted,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        // Direita: Selo de status (Concluído ou Em andamento) sem setinha
                                        Surface(
                                            color = badgeBg,
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isInProgress) CompAmberBorder.copy(alpha = 0.45f)
                                                else CompEmeraldBorder.copy(alpha = 0.35f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isInProgress) Icons.Default.Schedule else Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = badgeFg,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (isInProgress) "Em andamento" else "Concluído",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeFg
                                                )
                                            }
                                        }
                                    }

                                    if (isInProgress && visita.totalEquipamentos > 0) {
                                        LinearProgressIndicator(
                                            progress = { equipProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                            color = CompAmberBorder,
                                            trackColor = PmocSlateTrack,
                                            strokeCap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tela cheia: Cronograma de Visitas (grade 2x2 com as 12 visitas).
 * Mostra número da visita, status via ícone (V / bolinha / cadeado),
 * quantidade de rotinas e data prevista ou concluída.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmocCronogramaVisitasScreen(
    pmocId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onSelectVisit: (String, Int) -> Unit
) {
    val cardBgColor = MaterialTheme.colorScheme.surface
    val pmocState = viewModel.getPmocReportFlow(pmocId).collectAsStateWithLifecycle(initialValue = null)
    val pmoc = pmocState.value ?: return

    val pmocEquipamentosRaw by viewModel.getPmocEquipamentosByPmocFlow(pmocId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val pmocEquipamentos = remember(pmocEquipamentosRaw) {
        pmocEquipamentosRaw.sortedWith(compareBy({ it.equipamentoTag.lowercase(Locale.ROOT) }, { it.id }))
    }
    val decodedRotinasByEq = remember(pmocEquipamentos) {
        pmocEquipamentos.map { PmocRotinasHelper.decodeRotinas(it.rotinasJson) }
    }
    val allRotinasFlat = remember(decodedRotinasByEq) {
        decodedRotinasByEq.flatten()
    }

    val historicoVisitas = remember(pmoc.historicoVisitasJson, pmoc.ultimaVisita, pmoc.totalVisitas) {
        val decoded = PmocRotinasHelper.decodeHistoricoVisitas(pmoc.historicoVisitasJson)
        if (decoded.isNotEmpty()) {
            decoded
        } else if (pmoc.ultimaVisita.isNotBlank()) {
            listOf(
                PmocVisitaHistoricoItem(
                    id = "legacy_last_visit",
                    numeroVisita = pmoc.totalVisitas.coerceIn(1, PmocRotinasHelper.TOTAL_VISITAS_CICLO),
                    data = pmoc.ultimaVisita,
                    status = PmocRotinasHelper.STATUS_CONCLUIDA
                )
            )
        } else {
            emptyList()
        }
    }

    val completedVisitNumbers = remember(historicoVisitas) {
        historicoVisitas.filter { it.isConcluida }
            .map { it.numeroVisita }
            .filter { it in 1..PmocRotinasHelper.TOTAL_VISITAS_CICLO }
            .toSet()
    }
    val inProgressVisitNumber = remember(historicoVisitas) {
        historicoVisitas.firstOrNull { it.isEmAndamento }?.numeroVisita
    }
    val currentVisitNumber = remember(completedVisitNumbers, inProgressVisitNumber) {
        inProgressVisitNumber ?: (1..PmocRotinasHelper.TOTAL_VISITAS_CICLO).firstOrNull { it !in completedVisitNumbers }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Cronograma de Visitas",
                subtitle = pmoc.numeroPmoc,
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PmocCanvasBg)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items((1..PmocRotinasHelper.TOTAL_VISITAS_CICLO).toList(), key = { it }) { vNum ->
                val isDone = vNum in completedVisitNumbers
                val isInProgress = vNum == inProgressVisitNumber
                val isCurrent = vNum == currentVisitNumber
                val isLocked = !isDone && !isCurrent

                val completedRecord = historicoVisitas.firstOrNull { it.numeroVisita == vNum && it.isConcluida }
                val inProgressRecord = historicoVisitas.firstOrNull { it.numeroVisita == vNum && it.isEmAndamento }
                val plannedDate = PmocRotinasHelper.scheduledDateForVisit(
                    visitNumber = vNum,
                    allRotinas = allRotinasFlat,
                    mesRef = pmoc.mesRef,
                    baseTimestamp = pmoc.dataGeracao
                )
                val displayDate = when {
                    isDone -> completedRecord?.data?.takeIf { it.isNotBlank() } ?: plannedDate
                    isInProgress -> inProgressRecord?.data?.takeIf { it.isNotBlank() } ?: plannedDate
                    else -> plannedDate
                }
                val dateLabel = when {
                    isDone -> "Concluída"
                    isInProgress -> "Em andamento"
                    else -> "Prevista"
                }

                val rotinasCount = remember(decodedRotinasByEq, vNum) {
                    decodedRotinasByEq.sumOf { eqList ->
                        eqList.count { PmocRotinasHelper.appliesToVisit(it, vNum) }
                    }
                }

                val headerBg = when {
                    isDone -> CompEmeraldSolid
                    isCurrent -> MaterialTheme.colorScheme.primary
                    else -> Color(0xFF64748B)
                }
                val cardBorder = when {
                    isDone -> CompEmeraldBorder.copy(alpha = 0.45f)
                    isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else -> PmocSlateBorder
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectVisit(pmoc.id, vNum) }
                        .testTag("pmoc_cronograma_grid_visita_$vNum"),
                    shape = RoundedCornerShape(16.dp),
                    color = cardBgColor,
                    border = BorderStroke(if (isCurrent || isDone) 1.3.dp else 1.dp, cardBorder),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Faixa superior colorida: Verde (concluída), Azul (atual), Cinza (futura) + ícone branco
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(headerBg)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Visita $vNum",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Icon(
                                imageVector = when {
                                    isDone -> Icons.Default.Check
                                    isCurrent -> Icons.Default.RadioButtonUnchecked
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = when {
                                    isDone -> "Visita concluída"
                                    isCurrent -> "Visita atual"
                                    else -> "Visita futura"
                                },
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Corpo do card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // Quantidade de rotinas
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = null,
                                    tint = headerBg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$rotinasCount ${if (rotinasCount == 1) "rotina" else "rotinas"}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PmocSlateTextLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            HorizontalDivider(color = PmocSlateTrack)

                            // Data prevista ou concluída
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = dateLabel.uppercase(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp,
                                    color = when {
                                        isDone -> CompEmerald
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        else -> PmocSlateTextMuted
                                    }
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (isLocked) PmocSlateTextSubtle else PmocSlateTextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = displayDate,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLocked) PmocSlateTextMuted else PmocSlateTextDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tela cheia: Rotinas da Visita (somente leitura) com os mini cards V1..V12,
 * "VISITA X DE 12" em caixa alta azul e periodicidades em preto bem próximas abaixo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmocCronogramaRotinasScreen(
    pmocId: String,
    initialVisitNumber: Int = 1,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    isReadOnly: Boolean = false
) {
    val isDarkTheme = isPmocDarkTheme()
    val pmocState = viewModel.getPmocReportFlow(pmocId).collectAsStateWithLifecycle(initialValue = null)
    val pmoc = pmocState.value ?: return

    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val pmocEquipamentosRaw by viewModel.getPmocEquipamentosByPmocFlow(pmocId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val pmocEquipamentos = remember(pmocEquipamentosRaw) {
        pmocEquipamentosRaw.sortedWith(compareBy({ it.equipamentoTag.lowercase(Locale.ROOT) }, { it.id }))
    }
    val ambientes by remember(pmoc.clienteId) {
        viewModel.getAmbientesPorClienteFlow(pmoc.clienteId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val historicoVisitas = remember(pmoc.historicoVisitasJson, pmoc.ultimaVisita, pmoc.totalVisitas) {
        val decoded = PmocRotinasHelper.decodeHistoricoVisitas(pmoc.historicoVisitasJson)
        if (decoded.isNotEmpty()) {
            decoded
        } else if (pmoc.ultimaVisita.isNotBlank()) {
            listOf(
                PmocVisitaHistoricoItem(
                    id = "legacy_last_visit",
                    numeroVisita = pmoc.totalVisitas.coerceIn(1, PmocRotinasHelper.TOTAL_VISITAS_CICLO),
                    data = pmoc.ultimaVisita,
                    status = PmocRotinasHelper.STATUS_CONCLUIDA
                )
            )
        } else {
            emptyList()
        }
    }

    val completedVisitNumbers = remember(historicoVisitas) {
        historicoVisitas.filter { it.isConcluida }
            .map { it.numeroVisita }
            .filter { it in 1..PmocRotinasHelper.TOTAL_VISITAS_CICLO }
            .toSet()
    }
    val inProgressVisitNumber = remember(historicoVisitas) {
        historicoVisitas.firstOrNull { it.isEmAndamento }?.numeroVisita
    }
    val nextVisitNumber = remember(completedVisitNumbers, inProgressVisitNumber) {
        inProgressVisitNumber ?: (1..PmocRotinasHelper.TOTAL_VISITAS_CICLO).firstOrNull { it !in completedVisitNumbers }
    }

    var previewVisit by remember(initialVisitNumber) {
        mutableIntStateOf(
            initialVisitNumber.coerceIn(1, PmocRotinasHelper.TOTAL_VISITAS_CICLO)
        )
    }
    val pillsRowState = rememberLazyListState()

    LaunchedEffect(previewVisit) {
        val targetIndex = (previewVisit - 1).coerceIn(0, PmocRotinasHelper.TOTAL_VISITAS_CICLO - 1)
        pillsRowState.animateScrollToItem(targetIndex)
    }

    val allRotinasFlat = remember(pmocEquipamentos) {
        pmocEquipamentos.flatMap { PmocRotinasHelper.decodeRotinas(it.rotinasJson) }
    }
    val scheduledDate = remember(previewVisit, allRotinasFlat, pmoc.mesRef, pmoc.dataGeracao) {
        PmocRotinasHelper.scheduledDateForVisit(previewVisit, allRotinasFlat, pmoc.mesRef, pmoc.dataGeracao)
    }
    val completedRecord = remember(previewVisit, historicoVisitas) {
        historicoVisitas.firstOrNull { it.numeroVisita == previewVisit && it.isConcluida }
    }

    val isDone = previewVisit in completedVisitNumbers
    val isInProgress = previewVisit == inProgressVisitNumber
    val isCurrent = previewVisit == nextVisitNumber
    val displayDate = if (isDone) {
        completedRecord?.data?.takeIf { it.isNotBlank() } ?: scheduledDate
    } else {
        scheduledDate
    }

    val periodicityTextColor = if (isDarkTheme) PmocSlateTextDark else Color.Black

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Rotinas da Visita",
                subtitle = pmoc.numeroPmoc,
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PmocCanvasBg)
        ) {
            // Faixa superior com mini cards V1..V12 e resumo da visita selecionada
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyRow(
                        state = pillsRowState,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed((1..PmocRotinasHelper.TOTAL_VISITAS_CICLO).toList()) { _, vNum ->
                            val vDone = vNum in completedVisitNumbers
                            val vSelected = vNum == previewVisit
                            val vCurrent = vNum == nextVisitNumber
                            val vLocked = !vDone && !vCurrent

                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { previewVisit = vNum }
                                    .testTag("pmoc_preview_visit_tab_$vNum"),
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    vSelected -> MaterialTheme.colorScheme.primary
                                    vDone -> CompEmeraldLight
                                    vCurrent -> PmocIceBlueBg
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (vSelected || vCurrent) 1.5.dp else 1.dp,
                                    color = when {
                                        vSelected -> MaterialTheme.colorScheme.primary
                                        vDone -> CompEmeraldBorder
                                        vCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        else -> PmocSlateBorder
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "V$vNum",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when {
                                            vSelected -> Color.White
                                            vDone -> CompEmerald
                                            vCurrent -> MaterialTheme.colorScheme.primary
                                            else -> PmocSlateTextDark
                                        }
                                    )
                                    when {
                                        vDone -> Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Visita concluída",
                                            tint = if (vSelected) Color.White else CompEmerald,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        vCurrent -> Icon(
                                            imageVector = Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "Visita atual",
                                            tint = if (vSelected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        vLocked -> Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Visita futura",
                                            tint = if (vSelected) Color.White.copy(alpha = 0.85f) else PmocSlateTextSubtle,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Linha de título: VISITA X DE 12 em CAIXA ALTA + AZUL, e periodicidades em PRETO bem perto abaixo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = if (isDone) {
                                    "VISITA $previewVisit DE 12 • $displayDate"
                                } else {
                                    "VISITA $previewVisit DE 12 • PREVISTA: $displayDate"
                                },
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.3.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pmocVisitPeriodicityLegend(previewVisit),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 15.sp,
                                    color = periodicityTextColor,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }

                        Surface(
                            color = when {
                                isDone -> CompEmeraldLight
                                isInProgress -> CompAmberLight
                                isCurrent -> PmocIceBlueBg
                                else -> PmocSlateTrack
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isDone -> CompEmeraldBorder.copy(alpha = 0.4f)
                                    isInProgress -> CompAmberBorder.copy(alpha = 0.45f)
                                    isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                    else -> PmocSlateBorder
                                }
                            )
                        ) {
                            Text(
                                text = when {
                                    isDone -> "Concluída"
                                    isInProgress -> "Em andamento"
                                    isCurrent -> "Atual"
                                    else -> "Futura"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isDone -> CompEmerald
                                    isInProgress -> CompAmber
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    else -> PmocSlateTextMuted
                                },
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Aviso para visita futura: "Conclua a visita X para liberar a visita Y."
                    if (!isDone && !isCurrent) {
                        val prerequisiteVisit = (previewVisit - 1).coerceAtLeast(1)
                        Surface(
                            color = CompAmberLight,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CompAmber.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = CompAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isReadOnly) {
                                        "Visita prevista após a conclusão da visita $prerequisiteVisit."
                                    } else {
                                        "Conclua a visita $prerequisiteVisit para liberar a visita $previewVisit."
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CompAmber
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = PmocSlateBorder)

            // Lista de equipamentos e suas rotinas na visita selecionada
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(pmocEquipamentos, key = { _, eq -> eq.id }) { idx, pEq ->
                    val live = equipamentos.find { it.id == pEq.equipamentoId }
                    val tag = (live?.tag ?: pEq.equipamentoTag).ifBlank { "EQ-${idx + 1}" }
                    val amb = live?.let { eq -> ambientes.find { it.id == eq.ambienteId }?.nome }
                        ?.takeIf { it.isNotBlank() } ?: pEq.ambienteNome.ifBlank { "Sem ambiente" }
                    val rotinasVisita = remember(pEq.rotinasJson, previewVisit) {
                        PmocRotinasHelper.decodeRotinas(pEq.rotinasJson).filter {
                            PmocRotinasHelper.appliesToVisit(it, previewVisit)
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, PmocSlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "$amb • ${rotinasVisita.size} rotinas",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PmocSlateTextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (rotinasVisita.isEmpty()) {
                                Text(
                                    text = "Sem rotinas previstas para esta visita.",
                                    fontSize = 11.5.sp,
                                    color = PmocSlateTextMuted
                                )
                            } else {
                                rotinasVisita.forEach { r ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "• ${r.atividade}",
                                            fontSize = 12.sp,
                                            color = PmocSlateTextLabel,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                        Surface(
                                            color = PmocSlateTrack,
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Text(
                                                text = r.periodicidade,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PmocSlateTextMuted,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Diálogo no padrão visual do PMOC para adicionar uma atividade "Sob ocorrência"
 * durante a visita, aplicada exclusivamente ao equipamento ativo na visita atual.
 */
@Composable
internal fun PmocAddOcorrenciaDialog(
    equipmentTag: String,
    visitNumber: Int,
    onDismiss: () -> Unit,
    onConfirm: (descricao: String) -> Unit
) {
    var descricao by remember { mutableStateOf("") }
    val headerEndColor = MaterialTheme.colorScheme.surface

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, PmocSlateBorder),
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Cabeçalho no mesmo padrão dos diálogos do Novo PMOC
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(PmocIceBlueBg, headerEndColor)
                            )
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "ROTINA SOB OCORRÊNCIA",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = "Nova Rotina na Visita",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PmocSlateTextDark,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = PmocSlateTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = PmocSlateBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Identificação do equipamento ativo e escopo exclusivo da visita
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = PmocIceBlueBg.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Equipamento: $equipmentTag • Somente Visita $visitNumber",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Campo de descrição no padrão PMOC
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Descrição da Atividade *",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextLabel
                        )
                        PmocMultilineTextField(
                            value = descricao,
                            onValueChange = { descricao = it },
                            placeholder = "Ex.: Troca de capacitor, desobstrução de dreno, reaperto elétrico...",
                            minHeightDp = 88,
                            modifier = Modifier.testTag("pmoc_visita_ocorrencia_input")
                        )
                    }

                    // Botões de ação no padrão PMOC
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(0.42f)
                                .height(48.dp)
                                .testTag("pmoc_visita_ocorrencia_cancel_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PmocSlateTextDark)
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                val clean = descricao.trim()
                                if (clean.isNotEmpty()) {
                                    onConfirm(clean)
                                }
                            },
                            enabled = descricao.trim().isNotEmpty(),
                            modifier = Modifier
                                .weight(0.58f)
                                .height(48.dp)
                                .testTag("pmoc_visita_ocorrencia_confirm_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Adicionar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PmocOcorrenciaScopeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else PmocSlateBorder
    val bgColor = if (selected) PmocIceBlueBg.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = PmocSlateTextSubtle
                )
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else PmocSlateTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = PmocSlateTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private enum class FullPdfStage {
    SUMMARY,
    GENERATING,
    READY,
    ERROR
}

/**
 * Fluxo completo de geração do PDF Completo do PMOC:
 * 1) Resumo do conteúdo (visitas realizadas detalhadas + visitas previstas + equipamentos)
 * 2) Loading animado de ~6 segundos enquanto gera o arquivo em segundo plano
 * 3) Tela de conclusão com botão para compartilhar o PDF no padrão do app
 */
@Composable
internal fun PmocGerarPdfCompletoDialog(
    pmoc: PmocReport,
    cliente: Cliente?,
    tecnico: Tecnico?,
    equipamentos: List<Equipamento>,
    ambientes: List<Ambiente>,
    pmocEquipamentos: List<PmocEquipamento>,
    completedVisitsCount: Int,
    lastVisitDate: String,
    nextScheduledDate: String,
    forcedStyle: PmocPdfStyle? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var stage by remember { mutableStateOf(FullPdfStage.SUMMARY) }
    var selectedStyle by remember(forcedStyle) { mutableStateOf(forcedStyle ?: PmocPdfStyle.PADRAO) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusMessage by remember { mutableStateOf("Coletando dados do PMOC e equipamentos...") }
    var generatedFile by remember { mutableStateOf<File?>(null) }

    val remainingVisitsCount = (PmocRotinasHelper.TOTAL_VISITAS_CICLO - completedVisitsCount).coerceAtLeast(0)
    val effectiveStyle = forcedStyle ?: selectedStyle
    val selectedStyleLabel = if (effectiveStyle == PmocPdfStyle.MINIMALISTA) "PDF Minimalista" else "PDF Padrão"

    LaunchedEffect(stage) {
        if (stage == FullPdfStage.GENERATING) {
            progress = 0f
            val chosenStyle = effectiveStyle
            val pdfDeferred = async(Dispatchers.IO) {
                PmocCompletoPdfGenerator.generateCompletePmocPdf(
                    context = context,
                    pmoc = pmoc,
                    cliente = cliente,
                    tecnico = tecnico,
                    equipamentos = equipamentos,
                    ambientes = ambientes,
                    pmocEquipamentos = pmocEquipamentos,
                    style = chosenStyle
                )
            }

            // Loading fluido de ~6 segundos com mensagens de etapa
            val totalSteps = 60
            val stepDelayMs = 100L
            for (step in 1..totalSteps) {
                delay(stepDelayMs)
                val fraction = step.toFloat() / totalSteps.toFloat()
                progress = fraction
                statusMessage = when {
                    fraction < 0.25f -> "Organizando cliente, ambientes e equipamentos..."
                    fraction < 0.55f -> "Montando o cronograma completo das 12 visitas..."
                    fraction < 0.82f -> "Compilando visitas realizadas e rotinas executadas..."
                    else -> if (forcedStyle != null) {
                        "Finalizando layout e assinaturas do PMOC..."
                    } else {
                        "Finalizando layout ($selectedStyleLabel) e assinaturas..."
                    }
                }
            }

            val resultFile = pdfDeferred.await()
            generatedFile = resultFile
            stage = if (resultFile != null) FullPdfStage.READY else FullPdfStage.ERROR
        }
    }

    Dialog(
        onDismissRequest = {
            if (stage != FullPdfStage.GENERATING) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = stage != FullPdfStage.GENERATING,
            dismissOnClickOutside = stage != FullPdfStage.GENERATING,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, PmocSlateBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            when (stage) {
                FullPdfStage.SUMMARY -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Relatório Completo do PMOC",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${pmoc.numeroPmoc} • ${cliente?.nome ?: "Cliente"}",
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = CompEmeraldLight,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CompEmeraldBorder.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "$completedVisitsCount de 12",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = CompEmerald
                                        )
                                        Text(
                                            text = "Visitas realizadas",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmocSlateTextLabel
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = PmocIceBlueBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "$remainingVisitsCount de 12",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Visitas previstas",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmocSlateTextLabel
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = PmocCanvasBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PmocSlateBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "• Cliente, Resp. Técnico, Ambientes e ${pmocEquipamentos.size} equipamentos",
                                        fontSize = 11.8.sp,
                                        color = PmocSlateTextLabel
                                    )
                                    Text(
                                        text = "• Cronograma completo de todas as 12 visitas (realizadas e previstas)",
                                        fontSize = 11.8.sp,
                                        color = PmocSlateTextLabel
                                    )
                                    Text(
                                        text = "• Visitas realizadas com rotinas detalhadas e assinaturas",
                                        fontSize = 11.8.sp,
                                        color = PmocSlateTextLabel
                                    )
                                    Text(
                                        text = "• Última visita: $lastVisitDate  |  Próxima: $nextScheduledDate",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Escolha do modelo de PDF: exibida apenas quando não há modelo fixo (ex.: área técnica)
                            if (forcedStyle == null) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Escolha o modelo do PDF",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PmocSlateTextDark
                                    )

                                    PmocOcorrenciaScopeCard(
                                        title = "Gerar PDF Padrão",
                                        subtitle = "Layout completo com cabeçalho colorido e cards destacados",
                                        selected = selectedStyle == PmocPdfStyle.PADRAO,
                                        onClick = { selectedStyle = PmocPdfStyle.PADRAO },
                                        modifier = Modifier.testTag("pmoc_pdf_style_padrao")
                                    )

                                    PmocOcorrenciaScopeCard(
                                        title = "Gerar PDF Minimalista",
                                        subtitle = "Modelo moderno, limpo e elegante com todos os mesmos itens",
                                        selected = selectedStyle == PmocPdfStyle.MINIMALISTA,
                                        onClick = { selectedStyle = PmocPdfStyle.MINIMALISTA },
                                        modifier = Modifier.testTag("pmoc_pdf_style_minimalista")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder)
                                ) {
                                    Text("Cancelar", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PmocSlateTextLabel)
                                }
                                Button(
                                    onClick = { stage = FullPdfStage.GENERATING },
                                    modifier = Modifier
                                        .weight(0.58f)
                                        .height(48.dp)
                                        .testTag("pmoc_pdf_completo_confirm_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            forcedStyle != null -> "Gerar PDF"
                                            selectedStyle == PmocPdfStyle.MINIMALISTA -> "Gerar Minimalista"
                                            else -> "Gerar Padrão"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                FullPdfStage.GENERATING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(PmocIceBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(64.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = PmocSlateTrack,
                                strokeWidth = 4.dp
                            )
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Text(
                            text = if (forcedStyle != null) "Gerando PDF do PMOC..." else "Gerando $selectedStyleLabel...",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PmocSlateTextDark,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = statusMessage,
                            fontSize = 12.5.sp,
                            color = PmocSlateTextMuted,
                            textAlign = TextAlign.Center,
                            minLines = 2
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = PmocSlateTrack,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }

                FullPdfStage.READY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(CompEmeraldLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TaskAlt,
                                contentDescription = null,
                                tint = CompEmerald,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Text(
                            text = "PDF gerado com sucesso!",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PmocSlateTextDark,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (forcedStyle != null) {
                                "O relatório completo do PMOC ${pmoc.numeroPmoc} está pronto para envio ou visualização."
                            } else {
                                "O relatório completo ($selectedStyleLabel) do PMOC ${pmoc.numeroPmoc} está pronto para envio ou visualização."
                            },
                            fontSize = 12.5.sp,
                            color = PmocSlateTextMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )

                        Button(
                            onClick = {
                                generatedFile?.let { file ->
                                    ReportUtils.sharePdf(context, file)
                                }
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pmoc_pdf_completo_share_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CompEmeraldSolid,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Compartilhar PDF", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Fechar", fontWeight = FontWeight.SemiBold, color = PmocSlateTextMuted)
                        }
                    }
                }

                FullPdfStage.ERROR -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Não foi possível gerar o PDF",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextDark
                        )
                        Text(
                            text = "Ocorreu um erro ao montar o arquivo do relatório. Tente novamente.",
                            fontSize = 12.5.sp,
                            color = PmocSlateTextMuted,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PmocSlateBorder)
                            ) {
                                Text("Fechar", color = PmocSlateTextLabel)
                            }
                            Button(
                                onClick = { stage = FullPdfStage.GENERATING },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Tentar novamente")
                            }
                        }
                    }
                }
            }
        }
    }
}

