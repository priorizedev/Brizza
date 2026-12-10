package com.priorizedev.brizza.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.priorizedev.brizza.data.model.PmocEquipamento
import com.priorizedev.brizza.data.model.generateRandomId
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PmocPdfStyle
import com.priorizedev.brizza.util.PmocRotinaItem
import com.priorizedev.brizza.util.PmocRotinasHelper
import com.priorizedev.brizza.util.PmocVisitaEquipamentoSnapshot
import com.priorizedev.brizza.util.PmocVisitaHistoricoItem
import com.priorizedev.brizza.util.PmocVisitaPdfGenerator
import com.priorizedev.brizza.util.PmocVisitaRotinaSnapshot
import com.priorizedev.brizza.util.ReportUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val VisitEmeraldSolid = Color(0xFF059669)
private val VisitAmberSolid = Color(0xFFD97706)
private val VisitEmerald: Color @Composable get() = PmocEmeraldText
private val VisitEmeraldDark: Color @Composable get() = PmocEmeraldTextDark
private val VisitEmeraldLight: Color @Composable get() = PmocEmeraldBg
private val VisitEmeraldBorder: Color @Composable get() = PmocEmeraldBorder
private val VisitAmber: Color @Composable get() = PmocAmberText
private val VisitAmberLight: Color @Composable get() = PmocAmberBg

private fun triggerPmocVibration(context: Context, isFinalCompletion: Boolean = false) {
    try {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effect = if (isFinalCompletion) {
                    if (vibrator.hasAmplitudeControl()) {
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 16L, 50L, 24L),
                            intArrayOf(0, 50, 0, 80),
                            -1
                        )
                    } else {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    }
                } else {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                }
                vibrator.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (isFinalCompletion) {
                    if (vibrator.hasAmplitudeControl()) {
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 16L, 50L, 24L),
                            intArrayOf(0, 50, 0, 80),
                            -1
                        )
                    } else {
                        VibrationEffect.createWaveform(longArrayOf(0L, 16L, 50L, 24L), -1)
                    }
                } else {
                    val amp = if (vibrator.hasAmplitudeControl()) 40 else VibrationEffect.DEFAULT_AMPLITUDE
                    VibrationEffect.createOneShot(15L, amp)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                if (isFinalCompletion) {
                    vibrator.vibrate(longArrayOf(0L, 16L, 50L, 24L), -1)
                } else {
                    vibrator.vibrate(15L)
                }
            }
        }
    } catch (_: Exception) {
    }
}

private data class PmocEquipProgressSummary(
    val pmocEquipamento: PmocEquipamento,
    val totalRotinas: Int,
    val rotinasComExecucao: Int,
    val totalSlots: Int,
    val slotsConcluidos: Int,
    val proximaData: String
)

private fun computeEquipProgress(pmocEq: PmocEquipamento): PmocEquipProgressSummary {
    val rotinas = PmocRotinasHelper.decodeRotinas(pmocEq.rotinasJson)
    var totalSlots = 0
    var doneSlots = 0
    var rotinasComExecucao = 0
    val pendingDates = mutableListOf<String>()

    rotinas.forEach { r ->
        if (r.datas.isNotEmpty()) {
            totalSlots += r.datas.size
            val done = r.datas.count { it.concluido }
            doneSlots += done
            if (done > 0) rotinasComExecucao++
            r.datas.firstOrNull { !it.concluido }?.dataPrevista?.takeIf { it.isNotBlank() }?.let {
                pendingDates.add(it)
            }
        } else {
            totalSlots += 1
            if (r.concluido) {
                doneSlots += 1
                rotinasComExecucao++
            }
        }
    }

    val earliestDate = findEarliestBrDate(pendingDates)
    return PmocEquipProgressSummary(
        pmocEquipamento = pmocEq,
        totalRotinas = rotinas.size,
        rotinasComExecucao = rotinasComExecucao,
        totalSlots = totalSlots,
        slotsConcluidos = doneSlots,
        proximaData = earliestDate
    )
}

private fun findEarliestBrDate(dates: List<String>): String {
    if (dates.isEmpty()) return ""
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))
    var bestStr = ""
    var bestTime = Long.MAX_VALUE
    dates.forEach { str ->
        try {
            val t = sdf.parse(str)?.time
            if (t != null && t < bestTime) {
                bestTime = t
                bestStr = str
            }
        } catch (_: Exception) {
        }
    }
    return bestStr
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmocVisitaDetalhesScreen(
    pmocId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onStartVisit: (String, Int) -> Unit,
    onOpenCronograma: (String) -> Unit,
    onOpenAssinaturas: (String) -> Unit,
    onOpenVisitDetail: (String, String) -> Unit,
    isReadOnly: Boolean = false
) {
    val context = LocalContext.current
    val pmocState = viewModel.getPmocReportFlow(pmocId).collectAsStateWithLifecycle(initialValue = null)
    val pmoc = pmocState.value ?: return

    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val cliente = clientes.find { it.id == pmoc.clienteId }

    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val tecnico = tecnicos.find { it.id == pmoc.tecnicoId }

    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val pmocEquipamentosRaw by viewModel.getPmocEquipamentosByPmocFlow(pmocId).collectAsStateWithLifecycle(initialValue = emptyList())
    val pmocEquipamentos = remember(pmocEquipamentosRaw) {
        pmocEquipamentosRaw.sortedWith(compareBy({ it.equipamentoTag.lowercase(Locale.ROOT) }, { it.id }))
    }
    val ambientes by remember(pmoc.clienteId) {
        viewModel.getAmbientesPorClienteFlow(pmoc.clienteId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val summaries = remember(pmocEquipamentos) {
        pmocEquipamentos.map { computeEquipProgress(it) }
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
                    hora = "",
                    tecnicoNome = tecnico?.nome ?: "",
                    tecnicoRegistro = tecnico?.creaCft ?: "",
                    totalEquipamentos = pmocEquipamentos.size,
                    equipamentosConcluidos = pmocEquipamentos.count { it.ultimaVisita.isNotBlank() },
                    totalRotinasMarcadas = 0,
                    observacoesResumo = ""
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
    val inProgressVisit = remember(historicoVisitas) {
        historicoVisitas.firstOrNull { it.isEmAndamento }
    }
    // Ordem estrita sequencial: se houver visita em andamento, continua ela; senão 1 -> 2 -> ... -> 12
    val nextSequentialVisit = remember(completedVisitNumbers, inProgressVisit) {
        inProgressVisit?.numeroVisita
            ?: (1..PmocRotinasHelper.TOTAL_VISITAS_CICLO).firstOrNull { it !in completedVisitNumbers }
    }
    val allRotinasFlat = remember(pmocEquipamentos) {
        pmocEquipamentos.flatMap { PmocRotinasHelper.decodeRotinas(it.rotinasJson) }
    }
    val ultimaVisitaItem = remember(historicoVisitas) {
        historicoVisitas.firstOrNull { it.isConcluida }
    }
    val proximaVisitaData = remember(nextSequentialVisit, allRotinasFlat, pmoc.mesRef, pmoc.dataGeracao) {
        nextSequentialVisit?.let {
            PmocRotinasHelper.scheduledDateForVisit(it, allRotinasFlat, pmoc.mesRef, pmoc.dataGeracao)
        } ?: ""
    }
    val totalEquipamentos = summaries.size
    val totalSlotsGeral = summaries.sumOf { it.totalSlots }
    val slotsConcluidosGeral = summaries.sumOf { it.slotsConcluidos }
    val cycleProgress = (completedVisitNumbers.size.toFloat() / PmocRotinasHelper.TOTAL_VISITAS_CICLO.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = cycleProgress,
        animationSpec = tween(400),
        label = "pmoc_overall_progress"
    )

    val totalBtus = remember(pmocEquipamentos, equipamentos) {
        pmocEquipamentos.sumOf { pEq ->
            equipamentos.find { it.id == pEq.equipamentoId }?.capacidadeBtu ?: 0
        }
    }
    val equivalenciaTr = totalBtus / 12000.0
    val isSigned = pmoc.assinaturaDigitalTecnico.isNotEmpty() && pmoc.assinaturaDigitalCliente.isNotEmpty()
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showFullPdfDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    if (showDeleteConfirmDialog && !isReadOnly) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Excluir PMOC?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = PmocSlateTextDark
                )
            },
            text = {
                Text(
                    text = "Tem certeza que deseja excluir o plano ${pmoc.numeroPmoc}? Esta ação não pode ser desfeita.",
                    fontSize = 13.5.sp,
                    color = PmocSlateTextLabel
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.excluirPmocReport(pmoc)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("pmoc_delete_confirm_button")
                ) {
                    Text("Excluir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = false },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PmocSlateBorder)
                ) {
                    Text("Cancelar", color = PmocSlateTextDark)
                }
            }
        )
    }

    if (showFullPdfDialog) {
        PmocGerarPdfCompletoDialog(
            pmoc = pmoc,
            cliente = cliente,
            tecnico = tecnico,
            equipamentos = equipamentos,
            ambientes = ambientes,
            pmocEquipamentos = pmocEquipamentos,
            completedVisitsCount = completedVisitNumbers.size,
            lastVisitDate = ultimaVisitaItem?.data ?: pmoc.ultimaVisita.ifBlank { "Nenhuma" },
            nextScheduledDate = proximaVisitaData.ifBlank { "Ciclo concluído" },
            forcedStyle = if (isReadOnly) PmocPdfStyle.MINIMALISTA else null,
            onDismiss = { showFullPdfDialog = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Detalhes do PMOC",
                subtitle = "${pmoc.numeroPmoc} • ${cliente?.nome ?: "Cliente"}",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    Box {
                        IconButton(
                            onClick = { showHeaderMenu = !showHeaderMenu },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("pmoc_detalhes_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = Color.White
                            )
                        }

                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                    RoundedCornerShape(16.dp)
                                ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Cronograma de visitas") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.EventNote,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showHeaderMenu = false
                                    onOpenCronograma(pmoc.id)
                                },
                                modifier = Modifier.testTag("pmoc_menu_cronograma_visitas")
                            )
                            DropdownMenuItem(
                                text = { Text("Assinaturas") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Draw,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showHeaderMenu = false
                                    onOpenAssinaturas(pmoc.id)
                                },
                                modifier = Modifier.testTag("pmoc_menu_assinaturas")
                            )
                            DropdownMenuItem(
                                text = { Text("Gerar PDF") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showHeaderMenu = false
                                    showFullPdfDialog = true
                                },
                                modifier = Modifier.testTag("pmoc_menu_gerar_pdf")
                            )
                            if (!isReadOnly) {
                                HorizontalDivider(
                                    color = PmocSlateBorder.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Excluir PMOC",
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showHeaderMenu = false
                                        showDeleteConfirmDialog = true
                                    },
                                    modifier = Modifier.testTag("pmoc_menu_excluir_pmoc")
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!isReadOnly) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = PmocSlateBorder)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Button(
                                onClick = { nextSequentialVisit?.let { onStartVisit(pmoc.id, it) } },
                                enabled = pmocEquipamentos.isNotEmpty() && nextSequentialVisit != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("pmoc_iniciar_visita_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VisitEmeraldSolid,
                                    contentColor = Color.White,
                                    disabledContainerColor = PmocSlateBorder,
                                    disabledContentColor = PmocSlateTextMuted
                                )
                            ) {
                                Icon(
                                    imageVector = if (nextSequentialVisit != null) Icons.Default.PlayArrow else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        inProgressVisit != null -> "Continuar visita ${inProgressVisit.numeroVisita}"
                                        nextSequentialVisit != null -> "Iniciar Visita $nextSequentialVisit de 12"
                                        else -> "Ciclo de 12 visitas concluído"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PmocCanvasBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card de Andamento Geral + Ciclo de 12 Visitas
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(PmocIceBlueBg.copy(alpha = 0.7f), MaterialTheme.colorScheme.surface)
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "ANDAMENTO DO PMOC (12 VISITAS)",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = pmoc.numeroPmoc,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = PmocSlateTextDark
                            )
                        }
                        Surface(
                            color = if (cycleProgress >= 1f) VisitEmeraldLight else PmocIceBlueBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (cycleProgress >= 1f) VisitEmeraldBorder.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = "${(cycleProgress * 100).toInt()}%",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = if (cycleProgress >= 1f) VisitEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (cycleProgress >= 1f) VisitEmerald else MaterialTheme.colorScheme.primary,
                        trackColor = PmocSlateBorder,
                        strokeCap = StrokeCap.Round
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PmocVisitMetricBox(
                            label = "Visitas",
                            value = "${completedVisitNumbers.size}/12",
                            modifier = Modifier.weight(1f)
                        )
                        PmocVisitMetricBox(
                            label = "Equipamentos",
                            value = "$totalEquipamentos",
                            modifier = Modifier.weight(1f)
                        )
                        PmocVisitMetricBox(
                            label = "Execuções",
                            value = "$slotsConcluidosGeral/$totalSlotsGeral",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.8f))

                    // Destaque: Última visita x Próxima visita prevista (conforme cronograma)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = PmocCanvasBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = PmocSlateTextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "ÚLTIMA VISITA",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp,
                                        color = PmocSlateTextMuted
                                    )
                                }
                                Text(
                                    text = ultimaVisitaItem?.data ?: pmoc.ultimaVisita.ifBlank { "Nenhuma" },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PmocSlateTextDark,
                                    maxLines = 1
                                )
                                Text(
                                    text = ultimaVisitaItem?.let { "Visita ${it.numeroVisita} de 12" } ?: "Ainda não realizada",
                                    fontSize = 10.5.sp,
                                    color = PmocSlateTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            color = if (nextSequentialVisit != null) PmocIceBlueBg.copy(alpha = 0.7f) else VisitEmeraldLight,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (nextSequentialVisit != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                } else {
                                    VisitEmeraldBorder.copy(alpha = 0.4f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (nextSequentialVisit != null) MaterialTheme.colorScheme.primary else VisitEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "PRÓXIMA PREVISTA",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp,
                                        color = if (nextSequentialVisit != null) MaterialTheme.colorScheme.primary else VisitEmerald
                                    )
                                }
                                Text(
                                    text = proximaVisitaData.ifBlank { "Concluído" },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (nextSequentialVisit != null) MaterialTheme.colorScheme.primary else VisitEmerald,
                                    maxLines = 1
                                )
                                Text(
                                    text = nextSequentialVisit?.let { "Visita $it de 12" } ?: "Ciclo finalizado",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (nextSequentialVisit != null) PmocSlateTextLabel else VisitEmeraldDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (nextSequentialVisit != null) {
                        Text(
                            text = "Rotinas da Visita $nextSequentialVisit: ${pmocVisitPeriodicityLegend(nextSequentialVisit)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PmocSlateTextLabel
                        )
                    }

                    OutlinedButton(
                        onClick = { onOpenCronograma(pmoc.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("pmoc_ver_rotinas_visitas_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Cronograma de visitas",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Histórico de Visitas (abre tela de detalhes da visita ao tocar no card)
            PmocVisitaHistoricoSection(
                historicoVisitas = historicoVisitas,
                completedVisitsCount = completedVisitNumbers.size,
                nextVisitNumber = nextSequentialVisit,
                onSelectVisit = { visita ->
                    val visitKey = visita.id.ifBlank { "visit_${visita.numeroVisita}" }
                    onOpenVisitDetail(pmoc.id, visitKey)
                }
            )

            // Card Informações Gerais do PMOC
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrcamentoCardHeader(
                        title = "Informações do PMOC",
                        icon = Icons.Default.Info
                    )

                    PmocInfoLine(
                        icon = Icons.Default.Business,
                        label = "Cliente",
                        value = cliente?.nome ?: "Não identificado"
                    )
                    if (!cliente?.endereco.isNullOrBlank()) {
                        PmocInfoLine(
                            icon = Icons.Default.Business,
                            label = "Endereço",
                            value = cliente!!.endereco
                        )
                    }
                    HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.75f))

                    PmocInfoLine(
                        icon = Icons.Default.Person,
                        label = "Responsável Técnico",
                        value = tecnico?.let {
                            val reg = it.creaCft.takeIf { c -> c.isNotBlank() }?.let { c -> " • $c" } ?: ""
                            "${it.nome}$reg"
                        } ?: "Não vinculado"
                    )
                    HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.75f))

                    PmocInfoLine(
                        icon = Icons.Default.CalendarMonth,
                        label = "Mês de Referência",
                        value = pmoc.mesRef
                    )
                    val respInfo = remember(pmoc.responsabilidadeTecnicaJson, pmoc.tipoResponsabilidade, pmoc.artTrt) {
                        PmocRotinasHelper.decodeResponsabilidadeTecnica(
                            json = pmoc.responsabilidadeTecnicaJson,
                            fallbackTipo = pmoc.tipoResponsabilidade,
                            fallbackArtTrt = pmoc.artTrt
                        )
                    }
                    val respDisplay = PmocRotinasHelper.formatResponsabilidadeDisplay(respInfo, pmoc.artTrt)
                    if (respDisplay.isNotBlank()) {
                        val extraResp = listOfNotNull(
                            respInfo.dataEmissao.trim().takeIf { it.isNotBlank() }?.let { "Emissão: $it" },
                            respInfo.validade.trim().takeIf { it.isNotBlank() }?.let { "Validade: $it" }
                        ).joinToString(" • ")
                        PmocInfoLine(
                            icon = Icons.Default.Build,
                            label = if (respInfo.isArt) "ART (CREA)" else if (respInfo.isTrt) "TRT (CFT/CRT)" else "ART / TRT",
                            value = if (extraResp.isNotBlank()) "$respDisplay • $extraResp" else respDisplay
                        )
                    }
                    if (totalBtus > 0) {
                        HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.75f))
                        val ptBr = Locale.forLanguageTag("pt-BR")
                        PmocInfoLine(
                            icon = Icons.Default.AcUnit,
                            label = "Carga Térmica",
                            value = "${String.format(ptBr, "%,d", totalBtus)} BTU/h (${String.format(ptBr, "%.2f", equivalenciaTr)} TR)"
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenAssinaturas(pmoc.id) }
                            .testTag("pmoc_detalhes_assinatura_banner"),
                        color = if (isSigned) VisitEmeraldLight else VisitAmberLight,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSigned) VisitEmeraldBorder.copy(alpha = 0.35f) else VisitAmber.copy(alpha = 0.3f)
                        )
                    ) {
                        Text(
                            text = when {
                                isSigned -> "Documento assinado (Técnico e Cliente)"
                                isReadOnly -> "Assinatura pendente • Toque para visualizar"
                                else -> "Assinatura pendente • Toque para assinar"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSigned) VisitEmerald else VisitAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Card Lista de Equipamentos e Andamento Individual
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrcamentoCardHeader(
                        title = "Equipamentos do Plano ($totalEquipamentos)",
                        icon = Icons.Default.AcUnit
                    )

                    if (summaries.isEmpty()) {
                        Text(
                            text = "Nenhum equipamento vinculado a este PMOC.",
                            fontSize = 13.sp,
                            color = PmocSlateTextMuted
                        )
                    } else {
                        val ptBrLocale = Locale.forLanguageTag("pt-BR")
                        summaries.forEachIndexed { idx, summary ->
                            val pmocEq = summary.pmocEquipamento
                            val liveEq = equipamentos.find { it.id == pmocEq.equipamentoId }
                            val tag = (liveEq?.tag ?: pmocEq.equipamentoTag).ifBlank { "EQ-${idx + 1}" }
                            val marcaText = liveEq?.marca?.trim().orEmpty()
                                .ifBlank { pmocEq.equipamentoNome.ifBlank { "Equipamento" } }
                            val btuText = liveEq?.capacidadeBtu?.takeIf { it > 0 }?.let {
                                "${String.format(ptBrLocale, "%,d", it)} BTU"
                            } ?: ""
                            val marcaBtu = listOf(marcaText, btuText).filter { it.isNotBlank() }.joinToString(" • ")
                            val amb = liveEq?.let { eq ->
                                ambientes.find { it.id == eq.ambienteId }?.nome
                            }?.takeIf { it.isNotBlank() } ?: pmocEq.ambienteNome.ifBlank { "Sem ambiente" }

                            val eqProgress = if (summary.totalSlots > 0) {
                                (summary.slotsConcluidos.toFloat() / summary.totalSlots.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            val isEqDone = summary.totalSlots > 0 && summary.slotsConcluidos == summary.totalSlots

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = PmocCanvasBg,
                                border = BorderStroke(1.dp, PmocSlateBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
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
                                                text = marcaBtu,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PmocSlateTextDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isEqDone) {
                                            Surface(
                                                color = VisitEmeraldLight,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.padding(start = 8.dp)
                                            ) {
                                                Text(
                                                    text = "Concluído",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = VisitEmerald,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Ambiente: $amb • ${summary.totalRotinas} rotinas (${summary.slotsConcluidos}/${summary.totalSlots} execuções)",
                                        fontSize = 11.5.sp,
                                        color = PmocSlateTextMuted
                                    )

                                    LinearProgressIndicator(
                                        progress = { eqProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = if (isEqDone) VisitEmerald else MaterialTheme.colorScheme.primary,
                                        trackColor = PmocSlateBorder,
                                        strokeCap = StrokeCap.Round
                                    )

                                    if (pmocEq.ultimaVisita.isNotBlank()) {
                                        Text(
                                            text = "Última visita: ${pmocEq.ultimaVisita}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = VisitEmerald
                                        )
                                    }

                                    if (pmocEq.observacoes.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, PmocSlateBorder)
                                        ) {
                                            Text(
                                                text = "Obs.: ${pmocEq.observacoes}",
                                                fontSize = 11.5.sp,
                                                color = PmocSlateTextLabel,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (isReadOnly) {
                Spacer(modifier = Modifier.navigationBarsPadding().height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmocVisitaExecucaoScreen(
    pmocId: String,
    visitNumber: Int = 1,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onFinishVisit: () -> Unit
) {
    val safeVisitNumber = visitNumber.coerceIn(1, PmocRotinasHelper.TOTAL_VISITAS_CICLO)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val pmocState = viewModel.getPmocReportFlow(pmocId).collectAsStateWithLifecycle(initialValue = null)
    val pmoc = pmocState.value ?: return

    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val cliente = clientes.find { it.id == pmoc.clienteId }

    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val tecnico = tecnicos.find { it.id == pmoc.tecnicoId }

    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val pmocEquipamentosRaw by viewModel.getPmocEquipamentosByPmocFlow(pmocId).collectAsStateWithLifecycle(initialValue = emptyList())
    val orderedEquipamentos = remember(pmocEquipamentosRaw) {
        pmocEquipamentosRaw.sortedWith(compareBy({ it.equipamentoTag.lowercase(Locale.ROOT) }, { it.id }))
    }
    val ambientes by remember(pmoc.clienteId) {
        viewModel.getAmbientesPorClienteFlow(pmoc.clienteId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val scrollState = rememberScrollState()
    val cardsRowState = rememberLazyListState()

    var selectedEquipId by remember { mutableStateOf<String?>(null) }
    val completedEquipIds = remember { mutableStateListOf<String>() }
    val baselineRotinasMap = remember { mutableStateMapOf<String, List<PmocRotinaItem>>() }
    // Armazena índices ORIGINAIS (dentro da lista completa de rotinas do equipamento) marcados nesta visita
    val checkedRoutinesMap = remember { mutableStateMapOf<String, Set<Int>>() }
    val observationsMap = remember { mutableStateMapOf<String, String>() }

    var dataVisita by remember { mutableStateOf(PmocRotinasHelper.todayBr()) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showAddOcorrenciaDialog by remember { mutableStateOf(false) }
    var showEmptyRoutineConfirmDialog by remember { mutableStateOf(false) }
    var showAllCompletedDialog by remember { mutableStateOf(false) }
    var showPauseConfirmDialog by remember { mutableStateOf(false) }
    var hasInitializedVisitState by remember { mutableStateOf(false) }

    fun getApplicableRotinas(pEq: PmocEquipamento): List<Pair<Int, PmocRotinaItem>> {
        val allList = baselineRotinasMap[pEq.id] ?: PmocRotinasHelper.decodeRotinas(pEq.rotinasJson)
        return allList.mapIndexedNotNull { origIdx, item ->
            if (PmocRotinasHelper.appliesToVisit(item, safeVisitNumber)) {
                origIdx to item
            } else null
        }
    }

    fun buildCurrentEquipSnapshots(): List<PmocVisitaEquipamentoSnapshot> {
        return orderedEquipamentos.mapIndexed { idx, pEq ->
            val live = equipamentos.find { it.id == pEq.equipamentoId }
            val tag = (live?.tag ?: pEq.equipamentoTag).ifBlank { "EQ-${idx + 1}" }
            val amb = live?.let { eq -> ambientes.find { it.id == eq.ambienteId }?.nome }
                ?.takeIf { it.isNotBlank() } ?: pEq.ambienteNome.ifBlank { "Não informado" }
            val applicable = getApplicableRotinas(pEq)
            val checkedSet = checkedRoutinesMap[pEq.id] ?: emptySet()
            val rotSnaps = applicable.map { (origIdx, r) ->
                PmocVisitaRotinaSnapshot(
                    atividade = r.atividade,
                    periodicidade = r.periodicidade,
                    realizada = origIdx in checkedSet
                )
            }
            PmocVisitaEquipamentoSnapshot(
                equipamentoId = pEq.equipamentoId,
                tag = tag,
                nome = live?.marca?.ifBlank { pEq.equipamentoNome } ?: pEq.equipamentoNome,
                modelo = live?.modelo ?: "",
                ambiente = amb,
                capacidadeBtu = live?.capacidadeBtu ?: 0,
                fluido = live?.fluidoRefrigerante ?: "",
                numeroSerie = live?.numeroSerie ?: "",
                observacoes = observationsMap[pEq.id]?.trim() ?: pEq.observacoes,
                rotinas = rotSnaps
            )
        }
    }

    fun saveInProgressSnapshot() {
        if (orderedEquipamentos.isEmpty()) return
        val existingHistory = PmocRotinasHelper.decodeHistoricoVisitas(pmoc.historicoVisitasJson)
        // Não sobrescreve se esta visita já foi concluída
        if (existingHistory.any { it.numeroVisita == safeVisitNumber && it.isConcluida }) return

        val effectiveVisitDate = dataVisita.trim().ifBlank { PmocRotinasHelper.todayBr() }
        val nowHour = PmocRotinasHelper.nowHourBr()
        val equipSnapshots = buildCurrentEquipSnapshots()
        val totalPrevistas = equipSnapshots.sumOf { it.rotinas.size }
        val totalMarcadas = equipSnapshots.sumOf { snap -> snap.rotinas.count { it.realizada } }
        val obsResumo = equipSnapshots.mapNotNull { snap ->
            snap.observacoes.takeIf { it.isNotBlank() }?.let { "${snap.tag}: $it" }
        }.joinToString(" • ").take(260)

        val existingEntry = existingHistory.firstOrNull { it.numeroVisita == safeVisitNumber && it.isEmAndamento }
        val doneIds = completedEquipIds.filter { id -> orderedEquipamentos.any { it.id == id } }.distinct()

        val inProgressEntry = PmocVisitaHistoricoItem(
            id = existingEntry?.id?.ifBlank { generateRandomId() } ?: generateRandomId(),
            numeroVisita = safeVisitNumber,
            data = effectiveVisitDate,
            hora = nowHour,
            tecnicoNome = tecnico?.nome ?: "",
            tecnicoRegistro = tecnico?.creaCft ?: "",
            totalEquipamentos = orderedEquipamentos.size,
            equipamentosConcluidos = doneIds.size,
            totalRotinasPrevistas = totalPrevistas,
            totalRotinasMarcadas = totalMarcadas,
            observacoesResumo = obsResumo,
            status = PmocRotinasHelper.STATUS_EM_ANDAMENTO,
            equipamentosConcluidosIds = doneIds,
            equipamentos = equipSnapshots
        )

        val otherEntries = existingHistory.filterNot { it.numeroVisita == safeVisitNumber && it.isEmAndamento }
        val updatedHistoryJson = PmocRotinasHelper.encodeHistoricoVisitas(listOf(inProgressEntry) + otherEntries)
        viewModel.salvarPmocReport(pmoc.copy(historicoVisitasJson = updatedHistoryJson))
    }

    LaunchedEffect(orderedEquipamentos) {
        orderedEquipamentos.forEach { pEq ->
            if (pEq.id !in baselineRotinasMap) {
                baselineRotinasMap[pEq.id] = PmocRotinasHelper.decodeRotinas(pEq.rotinasJson)
            }
            if (pEq.id !in observationsMap) {
                observationsMap[pEq.id] = pEq.observacoes
            }
            if (pEq.id !in checkedRoutinesMap) {
                checkedRoutinesMap[pEq.id] = emptySet()
            }
        }

        if (orderedEquipamentos.isNotEmpty() && !hasInitializedVisitState) {
            val existingHistory = PmocRotinasHelper.decodeHistoricoVisitas(pmoc.historicoVisitasJson)
            val existingInProgress = existingHistory.firstOrNull {
                it.numeroVisita == safeVisitNumber && it.isEmAndamento
            }

            if (existingInProgress != null) {
                if (existingInProgress.data.isNotBlank()) {
                    dataVisita = existingInProgress.data
                }
                val validIds = orderedEquipamentos.map { it.id }.toSet()
                existingInProgress.equipamentosConcluidosIds.forEach { doneId ->
                    if (doneId in validIds && doneId !in completedEquipIds) {
                        completedEquipIds.add(doneId)
                    }
                }
                existingInProgress.equipamentos.forEach { snap ->
                    val matchEq = orderedEquipamentos.firstOrNull { it.equipamentoId == snap.equipamentoId }
                    if (matchEq != null) {
                        if (snap.observacoes.isNotBlank()) {
                            observationsMap[matchEq.id] = snap.observacoes
                        }
                        val baseList = baselineRotinasMap[matchEq.id].orEmpty()
                        val realizedNames = snap.rotinas.filter { it.realizada }.map { it.atividade }.toSet()
                        if (realizedNames.isNotEmpty()) {
                            val restoredIndices = baseList.mapIndexedNotNull { idx, item ->
                                if (item.atividade in realizedNames) idx else null
                            }.toSet()
                            checkedRoutinesMap[matchEq.id] = restoredIndices
                        }
                    }
                }
                selectedEquipId = orderedEquipamentos.firstOrNull { it.id !in completedEquipIds }?.id
                    ?: orderedEquipamentos.first().id
            } else {
                selectedEquipId = orderedEquipamentos.first().id
                // Registra imediatamente a visita como "Em andamento" até ser concluída
                saveInProgressSnapshot()
            }
            hasInitializedVisitState = true
        } else if (orderedEquipamentos.isNotEmpty() && (selectedEquipId == null || orderedEquipamentos.none { it.id == selectedEquipId })) {
            selectedEquipId = orderedEquipamentos.first().id
        }
    }

    val totalEquips = orderedEquipamentos.size
    val safeIndex = if (totalEquips > 0) {
        orderedEquipamentos.indexOfFirst { it.id == selectedEquipId }.coerceAtLeast(0)
    } else 0
    val currentPmocEq = orderedEquipamentos.getOrNull(safeIndex)
    val completedCount = orderedEquipamentos.count { it.id in completedEquipIds }
    val allCompleted = totalEquips > 0 && completedCount == totalEquips

    LaunchedEffect(selectedEquipId, orderedEquipamentos.size) {
        if (orderedEquipamentos.isNotEmpty() && safeIndex in orderedEquipamentos.indices) {
            cardsRowState.animateScrollToItem(safeIndex)
        }
    }

    val visitProgress = if (totalEquips > 0) {
        (completedCount.toFloat() / totalEquips.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedVisitProgress by animateFloatAsState(
        targetValue = visitProgress,
        animationSpec = tween(350),
        label = "pmoc_visit_progress"
    )

    fun buildUpdatedPmocEquipamento(targetEq: PmocEquipamento): PmocEquipamento {
        val effectiveVisitDate = dataVisita.trim().ifBlank { PmocRotinasHelper.todayBr() }
        val baseList = baselineRotinasMap[targetEq.id] ?: PmocRotinasHelper.decodeRotinas(targetEq.rotinasJson)
        val checkedSet = checkedRoutinesMap[targetEq.id] ?: emptySet()
        val obs = observationsMap[targetEq.id]?.trim() ?: targetEq.observacoes

        val updatedRotinas = baseList.mapIndexed { idx, baseRotina ->
            if (idx in checkedSet && PmocRotinasHelper.appliesToVisit(baseRotina, safeVisitNumber)) {
                if (baseRotina.datas.isNotEmpty()) {
                    val slotIdx = PmocRotinasHelper.slotIndexForVisit(
                        periodicidade = baseRotina.periodicidade,
                        visitNumber = safeVisitNumber,
                        datas = baseRotina.datas
                    )
                    if (slotIdx in baseRotina.datas.indices) {
                        val updatedDatas = baseRotina.datas.toMutableList()
                        val oldSlot = updatedDatas[slotIdx]
                        updatedDatas[slotIdx] = oldSlot.copy(
                            concluido = true,
                            dataRealizacao = effectiveVisitDate
                        )
                        PmocRotinasHelper.recalculateSummary(baseRotina.copy(datas = updatedDatas))
                    } else {
                        baseRotina
                    }
                } else {
                    baseRotina.copy(
                        concluido = true,
                        dataRealizacao = effectiveVisitDate
                    )
                }
            } else {
                baseRotina
            }
        }

        return targetEq.copy(
            rotinasJson = PmocRotinasHelper.encodeRotinas(updatedRotinas),
            observacoes = obs,
            ultimaVisita = effectiveVisitDate
        )
    }

    fun performConcludeCurrentEquipment() {
        val target = currentPmocEq ?: return
        if (target.id !in completedEquipIds) {
            completedEquipIds.add(target.id)
        }

        val nextAfter = orderedEquipamentos.drop(safeIndex + 1).firstOrNull { it.id !in completedEquipIds }
        val nextBefore = orderedEquipamentos.take(safeIndex).firstOrNull { it.id !in completedEquipIds }
        val nextEq = nextAfter ?: nextBefore

        val updated = buildUpdatedPmocEquipamento(target)
        viewModel.salvarPmocEquipamento(updated)
        saveInProgressSnapshot()

        val finishedAllNow = orderedEquipamentos.all { it.id in completedEquipIds }
        triggerPmocVibration(context, isFinalCompletion = finishedAllNow)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        val liveEq = equipamentos.find { it.id == target.equipamentoId }
        val tagName = (liveEq?.tag ?: target.equipamentoTag).ifBlank { "Equipamento ${safeIndex + 1}" }

        if (nextEq != null) {
            selectedEquipId = nextEq.id
            Toast.makeText(context, "$tagName concluído! Avançando para o próximo.", Toast.LENGTH_SHORT).show()
            coroutineScope.launch {
                scrollState.animateScrollTo(0)
            }
        } else {
            showAllCompletedDialog = true
            coroutineScope.launch {
                scrollState.animateScrollTo(0)
            }
        }
    }

    fun requestConcludeCurrentEquipment() {
        val target = currentPmocEq ?: return
        val applicable = getApplicableRotinas(target)
        val checkedSet = checkedRoutinesMap[target.id] ?: emptySet()
        val checkedApplicableCount = applicable.count { (origIdx, _) -> origIdx in checkedSet }

        if (applicable.isNotEmpty() && checkedApplicableCount == 0) {
            showEmptyRoutineConfirmDialog = true
        } else {
            performConcludeCurrentEquipment()
        }
    }

    fun concludeFullVisit() {
        showAllCompletedDialog = false
        val effectiveVisitDate = dataVisita.trim().ifBlank { PmocRotinasHelper.todayBr() }
        val nowHour = PmocRotinasHelper.nowHourBr()
        val updatedList = orderedEquipamentos.map { buildUpdatedPmocEquipamento(it) }
        if (updatedList.isNotEmpty()) {
            viewModel.salvarPmocEquipamentos(updatedList)
        }

        val equipSnapshots = buildCurrentEquipSnapshots()
        val totalPrevistas = equipSnapshots.sumOf { it.rotinas.size }
        val totalMarcadas = equipSnapshots.sumOf { snap -> snap.rotinas.count { it.realizada } }
        val obsResumo = equipSnapshots.mapNotNull { snap ->
            snap.observacoes.takeIf { it.isNotBlank() }?.let { "${snap.tag}: $it" }
        }.joinToString(" • ").take(260)

        val existingHistory = PmocRotinasHelper.decodeHistoricoVisitas(pmoc.historicoVisitasJson)
            .filterNot { it.numeroVisita == safeVisitNumber && it.isEmAndamento }
        val newEntry = PmocVisitaHistoricoItem(
            id = generateRandomId(),
            numeroVisita = safeVisitNumber,
            data = effectiveVisitDate,
            hora = nowHour,
            tecnicoNome = tecnico?.nome ?: "",
            tecnicoRegistro = tecnico?.creaCft ?: "",
            totalEquipamentos = totalEquips,
            equipamentosConcluidos = completedCount,
            totalRotinasPrevistas = totalPrevistas,
            totalRotinasMarcadas = totalMarcadas,
            observacoesResumo = obsResumo,
            status = PmocRotinasHelper.STATUS_CONCLUIDA,
            equipamentosConcluidosIds = completedEquipIds.toList(),
            equipamentos = equipSnapshots
        )
        val updatedHistory = listOf(newEntry) + existingHistory
        val updatedHistoryJson = PmocRotinasHelper.encodeHistoricoVisitas(updatedHistory)
        val distinctVisitsCount = updatedHistory.filter { it.isConcluida }.map { it.numeroVisita }.distinct().size

        viewModel.salvarPmocReport(
            pmoc.copy(
                ultimaVisita = effectiveVisitDate,
                totalVisitas = distinctVisitsCount.coerceAtMost(PmocRotinasHelper.TOTAL_VISITAS_CICLO),
                historicoVisitasJson = updatedHistoryJson
            )
        )
        triggerPmocVibration(context, isFinalCompletion = true)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, "Visita $safeVisitNumber de 12 concluída com sucesso!", Toast.LENGTH_LONG).show()
        onFinishVisit()
    }

    BackHandler {
        saveInProgressSnapshot()
        onBack()
    }

    // Seletor de data da visita (UTC seguro para não deslocar 1 dia em fuso horário negativo)
    if (showDatePickerDialog) {
        val utcSdf = remember {
            SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }
        val initialMillis = remember(dataVisita) {
            try {
                utcSdf.parse(dataVisita.trim())?.time ?: System.currentTimeMillis()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dataVisita = utcSdf.format(java.util.Date(millis))
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text("Confirmar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Diálogo para adicionar rotina "Sob ocorrência" SOMENTE no equipamento ativo
    if (showAddOcorrenciaDialog && currentPmocEq != null) {
        val liveEq = equipamentos.find { it.id == currentPmocEq.equipamentoId }
        val activeTag = (liveEq?.tag ?: currentPmocEq.equipamentoTag).ifBlank { "EQ-${safeIndex + 1}" }
        PmocAddOcorrenciaDialog(
            equipmentTag = activeTag,
            visitNumber = safeVisitNumber,
            onDismiss = { showAddOcorrenciaDialog = false },
            onConfirm = { desc ->
                val effectiveDate = dataVisita.trim().ifBlank { PmocRotinasHelper.todayBr() }
                val currentList = baselineRotinasMap[currentPmocEq.id]
                    ?: PmocRotinasHelper.decodeRotinas(currentPmocEq.rotinasJson)
                val newItem = PmocRotinaItem(
                    atividade = desc,
                    periodicidade = "Sob ocorrência",
                    proximaData = "",
                    datas = emptyList(),
                    dataRealizacao = effectiveDate,
                    concluido = true,
                    visitaAlvo = safeVisitNumber,
                    visitaInicio = safeVisitNumber
                )
                val newList = currentList + newItem
                val newIdx = currentList.size
                baselineRotinasMap[currentPmocEq.id] = newList
                checkedRoutinesMap[currentPmocEq.id] = (checkedRoutinesMap[currentPmocEq.id] ?: emptySet()) + newIdx
                val persistedEq = currentPmocEq.copy(rotinasJson = PmocRotinasHelper.encodeRotinas(newList))
                viewModel.salvarPmocEquipamento(persistedEq)
                saveInProgressSnapshot()
                showAddOcorrenciaDialog = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Toast.makeText(
                    context,
                    "Rotina adicionada a $activeTag na Visita $safeVisitNumber!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Diálogo de verificação caso nenhuma atividade da rotina tenha sido marcada
    if (showEmptyRoutineConfirmDialog && currentPmocEq != null) {
        val liveEq = equipamentos.find { it.id == currentPmocEq.equipamentoId }
        val tagName = (liveEq?.tag ?: currentPmocEq.equipamentoTag).ifBlank { "Equipamento ${safeIndex + 1}" }
        AlertDialog(
            onDismissRequest = { showEmptyRoutineConfirmDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VisitAmberLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = VisitAmber,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Nenhuma atividade marcada",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    color = PmocSlateTextDark
                )
            },
            text = {
                Text(
                    text = "Nenhuma atividade da rotina foi realizada para o equipamento $tagName nesta visita. Deseja continuar assim mesmo?",
                    fontSize = 13.5.sp,
                    color = PmocSlateTextLabel,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEmptyRoutineConfirmDialog = false
                        performConcludeCurrentEquipment()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VisitAmberSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("pmoc_empty_routine_confirm_button")
                ) {
                    Text("Continuar assim", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showEmptyRoutineConfirmDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PmocSlateBorder)
                ) {
                    Text("Revisar", fontWeight = FontWeight.Bold, color = PmocSlateTextLabel)
                }
            }
        )
    }

    // Diálogo bonito ao concluir TODOS os equipamentos da visita
    if (showAllCompletedDialog) {
        val totalRotinasPrevistasVisita = orderedEquipamentos.sumOf { getApplicableRotinas(it).size }
        val totalRotinasMarcadasVisita = orderedEquipamentos.sumOf { eq ->
            val checked = checkedRoutinesMap[eq.id] ?: emptySet()
            getApplicableRotinas(eq).count { (origIdx, _) -> origIdx in checked }
        }

        Dialog(
            onDismissRequest = { showAllCompletedDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header gradiente esmeralda
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF10B981))
                                )
                            )
                            .padding(vertical = 22.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "VISITA $safeVisitNumber DE 12",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TaskAlt,
                                    contentDescription = null,
                                    tint = VisitEmeraldSolid,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Text(
                                text = "Todos os equipamentos concluídos!",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Corpo do diálogo
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Você finalizou a verificação de todos os $totalEquips equipamentos previstos para esta visita. Pronto para encerrar e registrar no histórico?",
                            fontSize = 13.sp,
                            color = PmocSlateTextLabel,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = VisitEmeraldLight,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VisitEmeraldBorder.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "$totalEquips/$totalEquips",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = VisitEmerald
                                    )
                                    Text(
                                        text = "Equipamentos",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VisitEmeraldDark
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = PmocIceBlueBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "$totalRotinasMarcadasVisita/$totalRotinasPrevistasVisita",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Atividades feitas",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PmocSlateTextLabel
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { concludeFullVisit() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pmoc_dialog_concluir_visita_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VisitEmeraldSolid,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Concluir visita",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        TextButton(
                            onClick = { showAllCompletedDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Revisar equipamentos",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PmocSlateTextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPauseConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showPauseConfirmDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VisitAmberLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = null,
                        tint = VisitAmber,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Pausar visita?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    color = PmocSlateTextDark
                )
            },
            text = {
                Text(
                    text = "Seu progresso na Visita $safeVisitNumber ($completedCount/$totalEquips equipamentos concluídos) será salvo em andamento. Você poderá continuar posteriormente de onde parou.",
                    fontSize = 13.5.sp,
                    color = PmocSlateTextLabel,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPauseConfirmDialog = false
                        saveInProgressSnapshot()
                        Toast.makeText(
                            context,
                            "Visita $safeVisitNumber pausada! Você pode continuar depois.",
                            Toast.LENGTH_SHORT
                        ).show()
                        onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VisitAmberSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("pmoc_pausar_visita_confirm_button")
                ) {
                    Text("Pausar visita", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showPauseConfirmDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PmocSlateBorder)
                ) {
                    Text("Continuar aqui", fontWeight = FontWeight.Bold, color = PmocSlateTextLabel)
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Visita $safeVisitNumber de 12",
                subtitle = "${pmoc.numeroPmoc} • ${cliente?.nome ?: "Cliente"}",
                applyStatusBarPadding = true,
                onBackClick = {
                    saveInProgressSnapshot()
                    onBack()
                },
                actions = {
                    if (allCompleted) {
                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { concludeFullVisit() }
                                .testTag("pmoc_visita_concluir_header_button"),
                            color = VisitEmeraldSolid,
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Concluir visita",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { showPauseConfirmDialog = true }
                                .testTag("pmoc_visita_pausar_header_button"),
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = "Pausar visita",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (currentPmocEq != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = PmocSlateBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (allCompleted) {
                                OutlinedButton(
                                    onClick = {
                                        val updated = buildUpdatedPmocEquipamento(currentPmocEq)
                                        viewModel.salvarPmocEquipamento(updated)
                                        saveInProgressSnapshot()
                                        triggerPmocVibration(context, isFinalCompletion = false)
                                        Toast.makeText(context, "Alterações do equipamento salvas!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Salvar alterações deste equipamento",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    onClick = { concludeFullVisit() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("pmoc_concluir_visita_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VisitEmeraldSolid,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TaskAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Concluir visita",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            } else {
                                val isCurrentDone = currentPmocEq.id in completedEquipIds
                                Button(
                                    onClick = { requestConcludeCurrentEquipment() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("pmoc_concluir_equipamento_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCurrentDone) MaterialTheme.colorScheme.primary else VisitEmeraldSolid,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isCurrentDone) "Atualizar e ir para o próximo" else "Concluir equipamento",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (currentPmocEq == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(PmocCanvasBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhum equipamento vinculado a este PMOC.",
                    fontWeight = FontWeight.Medium,
                    color = PmocSlateTextMuted
                )
            }
        } else {
            val liveEq = equipamentos.find { it.id == currentPmocEq.equipamentoId }
            val tagDisplay = (liveEq?.tag ?: currentPmocEq.equipamentoTag).ifBlank { "EQ-${safeIndex + 1}" }
            val ptBrLocale = Locale.forLanguageTag("pt-BR")
            val btuText = liveEq?.capacidadeBtu?.takeIf { it > 0 }?.let {
                "${String.format(ptBrLocale, "%,d", it)} BTU"
            } ?: ""
            val marcaText = liveEq?.marca?.trim().orEmpty().ifBlank { currentPmocEq.equipamentoNome.ifBlank { "Equipamento" } }
            val marcaBtuHeader = listOf(marcaText, btuText).filter { it.isNotBlank() }.joinToString(" • ")
            val ambienteDisplay = liveEq?.let { eq ->
                ambientes.find { it.id == eq.ambienteId }?.nome
            }?.takeIf { it.isNotBlank() } ?: currentPmocEq.ambienteNome.ifBlank { "Não informado" }

            // Filtra as rotinas aplicáveis ao número da visita (1..12)
            val applicableRotinas = getApplicableRotinas(currentPmocEq)
            val checkedSet = checkedRoutinesMap[currentPmocEq.id] ?: emptySet()
            val checkedApplicableCount = applicableRotinas.count { (origIdx, _) -> origIdx in checkedSet }
            val observacaoAtual = observationsMap[currentPmocEq.id] ?: currentPmocEq.observacoes
            val isCurrentCompleted = currentPmocEq.id in completedEquipIds
            var isEquipInfoExpanded by remember(currentPmocEq.id) { mutableStateOf(false) }

            val serviceCardColor = MaterialTheme.colorScheme.surface

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(PmocCanvasBg)
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card de Progresso da Visita + Cards Compactos (TAG em cima, Status + Ícone à direita bem perto)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PmocSlateBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "PROGRESSO • VISITA $safeVisitNumber DE 12",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = PmocSlateTextMuted
                                )
                                Text(
                                    text = "Equipamento ${safeIndex + 1} de $totalEquips",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PmocSlateTextDark
                                )
                            }

                            Surface(
                                color = if (allCompleted) VisitEmeraldLight else PmocIceBlueBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (allCompleted) VisitEmeraldBorder.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                )
                            ) {
                                Text(
                                    text = "$completedCount/$totalEquips concluídos",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allCompleted) VisitEmerald else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animatedVisitProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (allCompleted) VisitEmerald else MaterialTheme.colorScheme.primary,
                            trackColor = PmocSlateBorder,
                            strokeCap = StrokeCap.Round
                        )

                        LazyRow(
                            state = cardsRowState,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(orderedEquipamentos, key = { _, eq -> eq.id }) { idx, eqItem ->
                                val itemLive = equipamentos.find { it.id == eqItem.equipamentoId }
                                val itemTag = (itemLive?.tag ?: eqItem.equipamentoTag).ifBlank { "EQ-${idx + 1}" }

                                val isSelected = eqItem.id == currentPmocEq.id
                                val isDone = eqItem.id in completedEquipIds

                                val cardBg by animateColorAsState(
                                    targetValue = when {
                                        isDone && isSelected -> VisitEmeraldLight
                                        isDone -> VisitEmeraldLight.copy(alpha = 0.65f)
                                        isSelected -> PmocIceBlueBg
                                        else -> PmocCanvasBg
                                    },
                                    label = "eq_card_bg"
                                )
                                val cardBorder by animateColorAsState(
                                    targetValue = when {
                                        isDone -> VisitEmeraldBorder
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> PmocSlateBorder
                                    },
                                    label = "eq_card_border"
                                )

                                val statusColor = when {
                                    isDone -> VisitEmerald
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> PmocSlateTextMuted
                                }

                                Surface(
                                    modifier = Modifier
                                        .widthIn(min = 78.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedEquipId = eqItem.id
                                            coroutineScope.launch { scrollState.animateScrollTo(0) }
                                        }
                                        .testTag("pmoc_visita_equip_card_$idx"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = cardBg,
                                    border = BorderStroke(if (isSelected || isDone) 1.5.dp else 1.dp, cardBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = itemTag,
                                            style = TextStyle(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                lineHeight = 14.sp,
                                                color = when {
                                                    isDone -> VisitEmerald
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    else -> PmocSlateTextDark
                                                },
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    isDone -> "Concluído"
                                                    isSelected -> "Atual"
                                                    else -> "Pendente"
                                                },
                                                style = TextStyle(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 12.sp,
                                                    color = statusColor,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                )
                                            )
                                            Icon(
                                                imageVector = when {
                                                    isDone -> Icons.Default.CheckCircle
                                                    isSelected -> Icons.Default.PlayCircle
                                                    else -> Icons.Default.RadioButtonUnchecked
                                                },
                                                contentDescription = if (isDone) "Concluído" else "Pendente",
                                                tint = statusColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Campo de Data da Visita (inicia com a data atual e permite edição ou calendário)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PmocSlateBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PmocIceBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        OutlinedTextField(
                            value = dataVisita,
                            onValueChange = { input ->
                                if (input.length <= 10) dataVisita = input
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pmoc_visita_data_input"),
                            label = { Text("Data da visita", fontSize = 11.5.sp) },
                            placeholder = { Text("dd/MM/aaaa", fontSize = 12.5.sp) },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showDatePickerDialog = true },
                                    modifier = Modifier.testTag("pmoc_visita_data_picker_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = "Selecionar data no calendário",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = PmocSlateBorder,
                                focusedContainerColor = PmocCanvasBg,
                                unfocusedContainerColor = PmocCanvasBg,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }

                // Card Compacto & Expansível do Equipamento Atual:
                // Formato inicial: [TAG]  Marca • BTU / Ambiente (centralizados verticalmente)  [v]
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pmoc_visita_equip_info_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isCurrentCompleted) VisitEmeraldBorder.copy(alpha = 0.5f) else PmocSlateBorder
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    val accentColor = if (isCurrentCompleted) VisitEmeraldSolid else MaterialTheme.colorScheme.primary
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawRect(
                                    color = accentColor,
                                    size = Size(4.dp.toPx(), size.height)
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isEquipInfoExpanded = !isEquipInfoExpanded }
                                .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = accentColor,
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Text(
                                    text = tagDisplay,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = marcaBtuHeader,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PmocSlateTextDark,
                                        lineHeight = 17.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ambienteDisplay,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = PmocSlateTextMuted,
                                        lineHeight = 15.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = if (isEquipInfoExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isEquipInfoExpanded) "Recolher informações" else "Ver informações completas",
                                tint = PmocSlateTextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = isEquipInfoExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 14.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = PmocSlateTrack)
                                if (liveEq != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PmocEquipMiniSpec(
                                            label = "Modelo",
                                            value = liveEq.modelo.ifBlank { "N/I" },
                                            modifier = Modifier.weight(1f)
                                        )
                                        PmocEquipMiniSpec(
                                            label = "Tipo",
                                            value = liveEq.tipo.ifBlank { "N/I" },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PmocEquipMiniSpec(
                                            label = "Fluido",
                                            value = liveEq.fluidoRefrigerante.ifBlank { "N/I" },
                                            modifier = Modifier.weight(1f)
                                        )
                                        PmocEquipMiniSpec(
                                            label = "Nº Série",
                                            value = liveEq.numeroSerie.ifBlank { "N/I" },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PmocEquipMiniSpec(
                                            label = "Sistema / Ciclo",
                                            value = "${liveEq.sistema.ifBlank { "-" }} • ${liveEq.ciclo.ifBlank { "-" }}",
                                            modifier = Modifier.weight(1f)
                                        )
                                        PmocEquipMiniSpec(
                                            label = "Tensão",
                                            value = liveEq.tensao.takeIf { it.isNotBlank() }?.let { "${it}V" } ?: "N/I",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Equipamento: ${currentPmocEq.equipamentoNome.ifBlank { tagDisplay }}",
                                        fontSize = 12.sp,
                                        color = PmocSlateTextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Checklist de Manutenção (filtrado pela Visita 1..12; sem container principal; cards brancos no tema light)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Checklist da Visita $safeVisitNumber",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PmocSlateTextDark
                                )
                                Surface(
                                    color = PmocIceBlueBg,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "$checkedApplicableCount/${applicableRotinas.size}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = pmocVisitPeriodicityLegend(safeVisitNumber),
                                fontSize = 11.sp,
                                color = PmocSlateTextMuted
                            )
                        }

                        if (applicableRotinas.isNotEmpty()) {
                            val allCheckedNow = checkedApplicableCount == applicableRotinas.size
                            TextButton(
                                onClick = {
                                    val applicableIds = applicableRotinas.map { it.first }.toSet()
                                    checkedRoutinesMap[currentPmocEq.id] = if (allCheckedNow) {
                                        checkedSet - applicableIds
                                    } else {
                                        checkedSet + applicableIds
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("pmoc_visita_marcar_todas_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (allCheckedNow) "Desmarcar" else "Marcar todas",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (applicableRotinas.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = serviceCardColor,
                            border = BorderStroke(1.dp, PmocSlateBorder)
                        ) {
                            Text(
                                text = "Nenhuma rotina programada para a Visita $safeVisitNumber neste equipamento.",
                                fontSize = 13.sp,
                                color = PmocSlateTextMuted,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        applicableRotinas.forEachIndexed { displayIdx, (origIdx, rotina) ->
                            val isChecked = origIdx in checkedSet
                            val slotIdx = PmocRotinasHelper.slotIndexForVisit(
                                periodicidade = rotina.periodicidade,
                                visitNumber = safeVisitNumber,
                                datas = rotina.datas
                            )
                            val scheduledDate = rotina.datas.getOrNull(slotIdx)?.dataPrevista
                                ?: rotina.proximaData

                            val toggleRoutine: () -> Unit = {
                                val updated = if (isChecked) checkedSet - origIdx else checkedSet + origIdx
                                checkedRoutinesMap[currentPmocEq.id] = updated
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = toggleRoutine)
                                    .testTag("pmoc_visita_rotina_item_$displayIdx"),
                                shape = RoundedCornerShape(14.dp),
                                color = serviceCardColor,
                                border = BorderStroke(
                                    width = if (isChecked) 1.5.dp else 1.dp,
                                    color = if (isChecked) VisitEmeraldBorder else PmocSlateBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { toggleRoutine() },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = VisitEmeraldSolid,
                                            checkmarkColor = Color.White
                                        )
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = rotina.atividade,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmocSlateTextDark,
                                            lineHeight = 17.sp
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val (_, periodBg, periodFg) = pmocPeriodicityColors(rotina.periodicidade)
                                            Surface(
                                                color = periodBg,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = rotina.periodicidade.uppercase(),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = periodFg,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }

                                            val isOcorrencia = PmocRotinasHelper.isSobOcorrencia(rotina.periodicidade)
                                            if (isOcorrencia) {
                                                val scopeLabel = when {
                                                    rotina.visitaAlvo > 0 -> "Somente Visita ${rotina.visitaAlvo}"
                                                    rotina.visitaInicio > 0 -> "Visita ${rotina.visitaInicio} em diante"
                                                    else -> ""
                                                }
                                                if (scopeLabel.isNotBlank()) {
                                                    Text(
                                                        text = scopeLabel,
                                                        fontSize = 10.5.sp,
                                                        color = PmocSlateTextMuted
                                                    )
                                                }
                                            } else if (scheduledDate.isNotBlank()) {
                                                Text(
                                                    text = "Prev.: $scheduledDate",
                                                    fontSize = 10.5.sp,
                                                    color = PmocSlateTextMuted
                                                )
                                            }
                                        }
                                    }

                                    if (PmocRotinasHelper.isSobOcorrencia(rotina.periodicidade)) {
                                        IconButton(
                                            onClick = {
                                                val currentList = baselineRotinasMap[currentPmocEq.id]
                                                    ?: PmocRotinasHelper.decodeRotinas(currentPmocEq.rotinasJson)
                                                if (origIdx in currentList.indices) {
                                                    val newList = currentList.toMutableList().apply { removeAt(origIdx) }
                                                    baselineRotinasMap[currentPmocEq.id] = newList
                                                    val oldChecked = checkedRoutinesMap[currentPmocEq.id] ?: emptySet()
                                                    val remappedChecked = oldChecked.mapNotNull { idx ->
                                                        when {
                                                            idx == origIdx -> null
                                                            idx > origIdx -> idx - 1
                                                            else -> idx
                                                        }
                                                    }.toSet()
                                                    checkedRoutinesMap[currentPmocEq.id] = remappedChecked
                                                    val persistedEq = currentPmocEq.copy(
                                                        rotinasJson = PmocRotinasHelper.encodeRotinas(newList)
                                                    )
                                                    viewModel.salvarPmocEquipamento(persistedEq)
                                                    saveInProgressSnapshot()
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    Toast.makeText(context, "Rotina sob ocorrência removida.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("pmoc_visita_remove_ocorrencia_$displayIdx")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(PmocDangerBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Excluir rotina sob ocorrência",
                                                    tint = PmocDangerText,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Botão para adicionar rotina "Sob ocorrência" SOMENTE no equipamento ativo
                    OutlinedButton(
                        onClick = { showAddOcorrenciaDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("pmoc_visita_add_ocorrencia_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = serviceCardColor,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Adicionar rotina sob ocorrência ($tagDisplay)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Card Observações do Equipamento
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PmocSlateBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrcamentoCardHeader(
                            title = "Observações do Equipamento",
                            icon = Icons.AutoMirrored.Filled.Notes
                        )
                        OutlinedTextField(
                            value = observacaoAtual,
                            onValueChange = { observationsMap[currentPmocEq.id] = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pmoc_visita_observacoes_input"),
                            placeholder = {
                                Text(
                                    text = "Registre observações técnicas, medições, anomalias ou recomendações...",
                                    fontSize = 12.5.sp,
                                    color = PmocSlateTextSubtle
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = PmocSlateBorder,
                                focusedContainerColor = PmocCanvasBg,
                                unfocusedContainerColor = PmocCanvasBg,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PmocVisitMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PmocSlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = PmocSlateTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PmocSlateTextDark,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun PmocInfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp).size(15.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = PmocSlateTextMuted
            )
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PmocSlateTextDark
            )
        }
    }
}

@Composable
private fun PmocEquipMiniSpec(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = PmocCanvasBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, PmocSlateBorder.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = PmocSlateTextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = PmocSlateTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
