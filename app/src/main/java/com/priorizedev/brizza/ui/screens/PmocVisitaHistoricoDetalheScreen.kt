package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PmocPdfStyle
import com.priorizedev.brizza.util.PmocRotinasHelper
import com.priorizedev.brizza.util.PmocVisitaHistoricoItem
import com.priorizedev.brizza.util.PmocVisitaPdfGenerator
import com.priorizedev.brizza.util.ReportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val DetailEmeraldSolid = Color(0xFF059669)
private val DetailAmberSolid = Color(0xFFD97706)
private val DetailEmerald: Color @Composable get() = PmocEmeraldText
private val DetailEmeraldDark: Color @Composable get() = PmocEmeraldTextDark
private val DetailEmeraldLight: Color @Composable get() = PmocEmeraldBg
private val DetailEmeraldBorder: Color @Composable get() = PmocEmeraldBorder
private val DetailAmber: Color @Composable get() = PmocAmberText
private val DetailAmberLight: Color @Composable get() = PmocAmberBg
private val DetailAmberBorder: Color @Composable get() = PmocAmberBorder

private data class VisitRoutineDetailRow(
    val atividade: String,
    val periodicidade: String,
    val realizada: Boolean,
    val dataRealizacao: String,
    val dataPrevista: String
)

private data class VisitEquipmentDetailBlock(
    val tag: String,
    val marca: String,
    val btuText: String,
    val ambiente: String,
    val dataExecucao: String,
    val observacoes: String,
    val rotinas: List<VisitRoutineDetailRow>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmocVisitaHistoricoDetalheScreen(
    pmocId: String,
    visitaId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onContinueVisit: (String, Int) -> Unit,
    isReadOnly: Boolean = false
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val cardBgColor = MaterialTheme.colorScheme.surface

    val pmocState = viewModel.getPmocReportFlow(pmocId).collectAsStateWithLifecycle(initialValue = null)
    val pmoc = pmocState.value ?: return

    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val cliente = clientes.find { it.id == pmoc.clienteId }

    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val tecnico = tecnicos.find { it.id == pmoc.tecnicoId }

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
                    tecnicoNome = tecnico?.nome ?: "",
                    tecnicoRegistro = tecnico?.creaCft ?: "",
                    totalEquipamentos = pmocEquipamentos.size,
                    equipamentosConcluidos = pmocEquipamentos.count { it.ultimaVisita.isNotBlank() },
                    status = PmocRotinasHelper.STATUS_CONCLUIDA
                )
            )
        } else {
            emptyList()
        }
    }

    val visita = remember(historicoVisitas, visitaId) {
        historicoVisitas.firstOrNull { it.id == visitaId }
            ?: visitaId.removePrefix("visit_").toIntOrNull()?.let { num ->
                historicoVisitas.firstOrNull { it.numeroVisita == num }
            }
            ?: historicoVisitas.firstOrNull()
    }

    var isGeneratingPdf by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showVisitPdfStyleDialog by remember { mutableStateOf(false) }
    var selectedVisitPdfStyle by remember { mutableStateOf(PmocPdfStyle.PADRAO) }

    if (visita == null) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Detalhes da Visita",
                    subtitle = pmoc.numeroPmoc,
                    applyStatusBarPadding = true,
                    onBackClick = onBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(PmocCanvasBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Visita não encontrada no histórico.",
                    fontSize = 14.sp,
                    color = PmocSlateTextMuted
                )
            }
        }
        return
    }

    val ptBrLocale = remember { Locale.forLanguageTag("pt-BR") }

    val equipmentBlocks = remember(visita, pmocEquipamentos, equipamentos, ambientes) {
        val pmocEqByEquipId = pmocEquipamentos.associateBy { it.equipamentoId }
        val pmocEqByTag = pmocEquipamentos.associateBy { it.equipamentoTag.lowercase(Locale.ROOT) }

        if (visita.equipamentos.isNotEmpty()) {
            visita.equipamentos.mapIndexed { idx, snap ->
                val liveEq = equipamentos.find { it.id == snap.equipamentoId }
                val matchedPmocEq = pmocEqByEquipId[snap.equipamentoId]
                    ?: pmocEqByTag[snap.tag.lowercase(Locale.ROOT)]
                val decodedRotinas = matchedPmocEq?.let { PmocRotinasHelper.decodeRotinas(it.rotinasJson) }.orEmpty()

                val tag = snap.tag.ifBlank { liveEq?.tag ?: "EQ-${idx + 1}" }
                val marca = snap.nome.ifBlank { liveEq?.marca ?: "Equipamento" }
                val btuVal = if (snap.capacidadeBtu > 0) snap.capacidadeBtu else (liveEq?.capacidadeBtu ?: 0)
                val btuText = if (btuVal > 0) "${String.format(ptBrLocale, "%,d", btuVal)} BTU" else ""
                val amb = snap.ambiente.ifBlank {
                    liveEq?.let { eq -> ambientes.find { it.id == eq.ambienteId }?.nome }
                        ?: matchedPmocEq?.ambienteNome
                        ?: "Não informado"
                }

                val routineRows = snap.rotinas.map { rSnap ->
                    val matchedRotina = decodedRotinas.firstOrNull {
                        it.atividade.equals(rSnap.atividade, ignoreCase = true)
                    }
                    val slotIdx = matchedRotina?.let {
                        PmocRotinasHelper.slotIndexForVisit(it.periodicidade, visita.numeroVisita, it.datas)
                    } ?: -1
                    val slot = matchedRotina?.datas?.getOrNull(slotIdx)
                    val realizedDate = when {
                        rSnap.realizada && !slot?.dataRealizacao.isNullOrBlank() -> slot!!.dataRealizacao
                        rSnap.realizada && !matchedRotina?.dataRealizacao.isNullOrBlank() -> matchedRotina!!.dataRealizacao
                        rSnap.realizada -> visita.data
                        else -> ""
                    }
                    val plannedDate = slot?.dataPrevista?.takeIf { it.isNotBlank() }
                        ?: matchedRotina?.proximaData.orEmpty()

                    VisitRoutineDetailRow(
                        atividade = rSnap.atividade,
                        periodicidade = rSnap.periodicidade.ifBlank { "Mensal" },
                        realizada = rSnap.realizada,
                        dataRealizacao = realizedDate,
                        dataPrevista = plannedDate
                    )
                }

                val eqExecDate = routineRows.firstOrNull { it.realizada && it.dataRealizacao.isNotBlank() }?.dataRealizacao
                    ?: matchedPmocEq?.ultimaVisita?.takeIf { it.isNotBlank() && visita.isConcluida }
                    ?: visita.data

                VisitEquipmentDetailBlock(
                    tag = tag,
                    marca = marca,
                    btuText = btuText,
                    ambiente = amb,
                    dataExecucao = eqExecDate,
                    observacoes = snap.observacoes,
                    rotinas = routineRows
                )
            }
        } else {
            // Fallback para visitas antigas sem snapshot detalhado
            pmocEquipamentos.mapIndexed { idx, pEq ->
                val liveEq = equipamentos.find { it.id == pEq.equipamentoId }
                val tag = (liveEq?.tag ?: pEq.equipamentoTag).ifBlank { "EQ-${idx + 1}" }
                val marca = liveEq?.marca?.ifBlank { pEq.equipamentoNome } ?: pEq.equipamentoNome.ifBlank { "Equipamento" }
                val btuVal = liveEq?.capacidadeBtu ?: 0
                val btuText = if (btuVal > 0) "${String.format(ptBrLocale, "%,d", btuVal)} BTU" else ""
                val amb = liveEq?.let { eq -> ambientes.find { it.id == eq.ambienteId }?.nome }
                    ?.takeIf { it.isNotBlank() } ?: pEq.ambienteNome.ifBlank { "Não informado" }

                val rotinas = PmocRotinasHelper.decodeRotinas(pEq.rotinasJson)
                    .filter { PmocRotinasHelper.appliesToVisit(it, visita.numeroVisita) }
                    .map { r ->
                        val slotIdx = PmocRotinasHelper.slotIndexForVisit(r.periodicidade, visita.numeroVisita, r.datas)
                        val slot = r.datas.getOrNull(slotIdx)
                        val done = slot?.concluido ?: r.concluido
                        val realizedDate = if (done) {
                            slot?.dataRealizacao?.takeIf { it.isNotBlank() }
                                ?: r.dataRealizacao.takeIf { it.isNotBlank() }
                                ?: visita.data
                        } else ""
                        val plannedDate = slot?.dataPrevista?.takeIf { it.isNotBlank() } ?: r.proximaData
                        VisitRoutineDetailRow(
                            atividade = r.atividade,
                            periodicidade = r.periodicidade.ifBlank { "Mensal" },
                            realizada = done,
                            dataRealizacao = realizedDate,
                            dataPrevista = plannedDate
                        )
                    }

                VisitEquipmentDetailBlock(
                    tag = tag,
                    marca = marca,
                    btuText = btuText,
                    ambiente = amb,
                    dataExecucao = pEq.ultimaVisita.ifBlank { visita.data },
                    observacoes = pEq.observacoes,
                    rotinas = rotinas
                )
            }
        }
    }

    val totalRotinas = remember(equipmentBlocks) {
        equipmentBlocks.sumOf { it.rotinas.size }
    }
    val totalRealizadas = remember(equipmentBlocks) {
        equipmentBlocks.sumOf { block -> block.rotinas.count { it.realizada } }
    }
    val totalEquipsDisplay = visita.totalEquipamentos.coerceAtLeast(equipmentBlocks.size)
    val equipsConcluidosDisplay = visita.equipamentosConcluidos.coerceAtMost(totalEquipsDisplay)
    val tecnicoDisplay = remember(visita, tecnico) {
        val nome = visita.tecnicoNome.ifBlank { tecnico?.nome.orEmpty() }.ifBlank { "Não informado" }
        val reg = visita.tecnicoRegistro.ifBlank { tecnico?.creaCft.orEmpty() }
        if (reg.isNotBlank()) "$nome • $reg" else nome
    }
    val isInProgress = visita.isEmAndamento

    fun triggerGenerateVisitPdf(style: PmocPdfStyle) {
        if (isGeneratingPdf) return
        isGeneratingPdf = true
        coroutineScope.launch {
            val file = withContext(Dispatchers.IO) {
                PmocVisitaPdfGenerator.generateVisitPdf(
                    context = context,
                    pmoc = pmoc,
                    visita = visita,
                    cliente = cliente,
                    tecnico = tecnico,
                    equipamentos = equipamentos,
                    ambientes = ambientes,
                    pmocEquipamentos = pmocEquipamentos,
                    style = style
                )
            }
            isGeneratingPdf = false
            if (file != null) {
                ReportUtils.sharePdf(context, file)
            } else {
                Toast.makeText(
                    context,
                    "Erro ao gerar PDF da visita.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    if (showVisitPdfStyleDialog && !isReadOnly) {
        AlertDialog(
            onDismissRequest = { showVisitPdfStyleDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Gerar PDF da Visita ${visita.numeroVisita}",
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PmocSlateTextDark
                    )
                    Text(
                        text = "Escolha o modelo visual do relatório",
                        fontSize = 12.sp,
                        color = PmocSlateTextMuted
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VisitaPdfStyleOptionCard(
                        title = "PDF Padrão",
                        subtitle = "Layout completo com cabeçalho colorido e cards destacados",
                        selected = selectedVisitPdfStyle == PmocPdfStyle.PADRAO,
                        onClick = { selectedVisitPdfStyle = PmocPdfStyle.PADRAO },
                        modifier = Modifier.testTag("pmoc_visita_pdf_style_padrao")
                    )
                    VisitaPdfStyleOptionCard(
                        title = "PDF Minimalista",
                        subtitle = "Modelo moderno, limpo e elegante igual ao PMOC completo",
                        selected = selectedVisitPdfStyle == PmocPdfStyle.MINIMALISTA,
                        onClick = { selectedVisitPdfStyle = PmocPdfStyle.MINIMALISTA },
                        modifier = Modifier.testTag("pmoc_visita_pdf_style_minimalista")
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showVisitPdfStyleDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PmocSlateBorder)
                ) {
                    Text("Cancelar", fontWeight = FontWeight.Bold, color = PmocSlateTextLabel)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVisitPdfStyleDialog = false
                        triggerGenerateVisitPdf(selectedVisitPdfStyle)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("pmoc_visita_pdf_style_confirm")
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedVisitPdfStyle == PmocPdfStyle.MINIMALISTA) "Gerar Minimalista" else "Gerar Padrão",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    if (isGeneratingPdf) {
        AlertDialog(
            onDismissRequest = {},
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Gerando PDF da visita...",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PmocSlateTextDark
                    )
                }
            },
            confirmButton = {}
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Visita ${visita.numeroVisita}",
                subtitle = "${pmoc.numeroPmoc} • ${cliente?.nome ?: "Cliente"}",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    if (!isInProgress) {
                        Box {
                            IconButton(
                                onClick = { showHeaderMenu = !showHeaderMenu },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pmoc_visita_detalhe_menu_button")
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
                                    text = { Text("Gerar PDF da visita") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = null
                                        )
                                    },
                                    enabled = !isGeneratingPdf,
                                    onClick = {
                                        showHeaderMenu = false
                                        if (isReadOnly) {
                                            triggerGenerateVisitPdf(PmocPdfStyle.MINIMALISTA)
                                        } else {
                                            showVisitPdfStyleDialog = true
                                        }
                                    },
                                    modifier = Modifier.testTag("pmoc_visita_detalhe_menu_gerar_pdf")
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (isInProgress && !isReadOnly) {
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
                                onClick = { onContinueVisit(pmoc.id, visita.numeroVisita) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("pmoc_historico_detalhe_continuar_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DetailAmberSolid,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Continuar Visita ${visita.numeroVisita}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Resumo da Visita
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pmoc_historico_detalhe_resumo_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "VISITA ${visita.numeroVisita}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = pmocVisitPeriodicityLegend(visita.numeroVisita),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PmocSlateTextDark
                            )
                        }

                        Surface(
                            color = if (isInProgress) DetailAmberLight else DetailEmeraldLight,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isInProgress) DetailAmberBorder.copy(alpha = 0.45f)
                                else DetailEmeraldBorder.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isInProgress) Icons.Default.Schedule else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isInProgress) DetailAmber else DetailEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isInProgress) "Em andamento" else "Concluída",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isInProgress) DetailAmber else DetailEmerald
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = PmocSlateTrack)

                    // Data da conclusão, Responsável técnico e Cliente
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PmocIceBlueBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                Text(
                                    text = "Data da conclusão da visita",
                                    style = TextStyle(
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        color = PmocSlateTextMuted,
                                        fontWeight = FontWeight.Medium,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Text(
                                    text = visita.data.ifBlank { "-" },
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PmocSlateTextDark,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PmocIceBlueBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                Text(
                                    text = "Responsável técnico",
                                    style = TextStyle(
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        color = PmocSlateTextMuted,
                                        fontWeight = FontWeight.Medium,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Text(
                                    text = tecnicoDisplay,
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PmocSlateTextDark,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PmocIceBlueBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Business,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                Text(
                                    text = "Cliente",
                                    style = TextStyle(
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        color = PmocSlateTextMuted,
                                        fontWeight = FontWeight.Medium,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Text(
                                    text = cliente?.nome?.ifBlank { "Não informado" } ?: "Não informado",
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PmocSlateTextDark,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // KPIs da Visita
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = PmocCanvasBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "$equipsConcluidosDisplay/$totalEquipsDisplay",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Equipamentos",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PmocSlateTextMuted
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            color = DetailEmeraldLight,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DetailEmeraldBorder.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "$totalRealizadas/$totalRotinas",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DetailEmerald
                                )
                                Text(
                                    text = "Rotinas feitas",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = DetailEmeraldDark
                                )
                            }
                        }
                    }
                }
            }

            // Título da seção de Equipamentos & Rotinas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Checklist,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "ROTINAS POR EQUIPAMENTO (${equipmentBlocks.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (equipmentBlocks.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    border = BorderStroke(1.dp, PmocSlateBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = "Nenhum detalhe de equipamento registrado para esta visita.",
                        fontSize = 13.sp,
                        color = PmocSlateTextMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val equipContainerBg = PmocSlateTrack
                equipmentBlocks.forEachIndexed { eqIdx, block ->
                    val doneCount = block.rotinas.count { it.realizada }
                    val allEqDone = block.rotinas.isNotEmpty() && doneCount == block.rotinas.size
                    val tagAccent = if (allEqDone) DetailEmeraldSolid else MaterialTheme.colorScheme.primary

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pmoc_historico_detalhe_equip_$eqIdx"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = equipContainerBg),
                        border = BorderStroke(1.dp, PmocSlateBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Cabeçalho do equipamento: [TAG] Marca • BTU / Ambiente embaixo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = tagAccent,
                                    shape = RoundedCornerShape(9.dp)
                                ) {
                                    Text(
                                        text = block.tag,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val titleLine = listOf(block.marca, block.btuText)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    Text(
                                        text = titleLine.ifBlank { block.tag },
                                        style = TextStyle(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PmocSlateTextDark,
                                            lineHeight = 16.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AcUnit,
                                            contentDescription = null,
                                            tint = PmocSlateTextMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = block.ambiente,
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = PmocSlateTextMuted,
                                                lineHeight = 14.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Linha Data de execução + quantidade "5/5" alinhada à direita
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (block.dataExecucao.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = PmocSlateTextMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Data de execução: ${block.dataExecucao}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmocSlateTextLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                Surface(
                                    color = if (allEqDone) DetailEmeraldLight else PmocIceBlueBg,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (allEqDone) DetailEmeraldBorder.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    )
                                ) {
                                    Text(
                                        text = "$doneCount/${block.rotinas.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (allEqDone) DetailEmerald else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = PmocSlateBorder)

                            if (block.rotinas.isEmpty()) {
                                Text(
                                    text = "Nenhuma rotina prevista para este equipamento nesta visita.",
                                    fontSize = 12.sp,
                                    color = PmocSlateTextMuted
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    block.rotinas.forEach { rotina ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = cardBgColor,
                                            border = BorderStroke(1.dp, PmocSlateBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (rotina.realizada) {
                                                            Icons.Default.CheckCircle
                                                        } else {
                                                            Icons.Default.RadioButtonUnchecked
                                                        },
                                                        contentDescription = if (rotina.realizada) "Realizada" else "Não realizada",
                                                        tint = if (rotina.realizada) DetailEmerald else PmocSlateTextSubtle,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }

                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = rotina.atividade,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = if (rotina.realizada) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (rotina.realizada) PmocSlateTextDark else PmocSlateTextMuted,
                                                        lineHeight = 16.5.sp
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
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = periodFg,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }

                                                        if (!rotina.realizada) {
                                                            Text(
                                                                text = "Não realizada",
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                color = PmocSlateTextMuted
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (block.observacoes.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = cardBgColor,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder)
                                ) {
                                    Text(
                                        text = "Observações: ${block.observacoes}",
                                        fontSize = 11.5.sp,
                                        color = PmocSlateTextLabel,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(
                modifier = if (isInProgress) {
                    Modifier.height(6.dp)
                } else {
                    Modifier.navigationBarsPadding().height(12.dp)
                }
            )
        }
    }
}

@Composable
private fun VisitaPdfStyleOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PmocIceBlueBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else PmocSlateBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = CircleShape
                    )
                    .border(
                        width = if (selected) 0.dp else 1.5.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else PmocSlateTextMuted,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PmocSlateTextDark
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = PmocSlateTextMuted,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

