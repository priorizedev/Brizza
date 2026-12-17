package com.priorizedev.brizza.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.api.SupabaseSyncClient
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.generateOrdemServicoId
import com.priorizedev.brizza.data.model.generateRandomNumeroOrdem
import com.priorizedev.brizza.ui.components.SignaturePad
import com.priorizedev.brizza.ui.theme.AppDanger
import com.priorizedev.brizza.ui.theme.AppInfo
import com.priorizedev.brizza.ui.theme.AppPrimary
import com.priorizedev.brizza.ui.theme.AppPurple
import com.priorizedev.brizza.ui.theme.AppSuccess
import com.priorizedev.brizza.ui.theme.AppWarning
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.ReportUtils
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdemServicoDetalhesScreen(
    ordemId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onNavigateToClientDetails: (String) -> Unit = {},
    onNavigateToEditarOrdem: (String) -> Unit = {},
    onNavigateToEquipamentoDetails: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val osState = viewModel.getOrdemServicoFlow(ordemId).collectAsStateWithLifecycle(initialValue = null)
    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val appConfiguredEquips by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val allRegisteredPecas by viewModel.pecasState.collectAsStateWithLifecycle()
    val companyName by viewModel.companyName.collectAsStateWithLifecycle()
    val companyCnpj by viewModel.companyCnpj.collectAsStateWithLifecycle()
    val companyPhone by viewModel.companyPhone.collectAsStateWithLifecycle()
    val companyEmail by viewModel.companyEmail.collectAsStateWithLifecycle()
    val companySlogan by viewModel.companySlogan.collectAsStateWithLifecycle()
    val companyLogoUrl by viewModel.companyLogoUrl.collectAsStateWithLifecycle()
    val companyLogoLocalPath by viewModel.companyLogoLocalPath.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)

    val os = osState.value
    if (os == null) {
        Scaffold(
            contentWindowInsets = WindowInsets(0.dp),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Ordem de Serviço",
                    applyStatusBarPadding = true,
                    onBackClick = onBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Carregando ordem de serviço...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val cliente = clientes.find { it.id == os.clienteId }
    val tecnico = tecnicos.find { it.id == os.tecnicoId }
    val equipamento = appConfiguredEquips.find { it.id == os.equipamentoId }
    val ambiente = remember(equipamento) {
        if (equipamento != null && equipamento.ambienteId.isNotBlank()) {
            viewModel.getAmbienteFlow(equipamento.ambienteId)
        } else {
            flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null).value

    // Editable state bound to current OS
    var statusState by remember(os.id) { mutableStateOf(os.status) }
    var prioridadeState by remember(os.id) { mutableStateOf(os.prioridade) }
    var descricaoResumidaState by remember(os.id) { mutableStateOf(os.descricaoResumida) }
    LaunchedEffect(os.id, os.descricaoResumida) {
        if (descricaoResumidaState.isBlank() && os.descricaoResumida.isNotBlank()) {
            descricaoResumidaState = os.descricaoResumida
        }
    }
    var pecasState by remember(os.id) { mutableStateOf(os.pecasTrocadas) }
    var valorState by remember(os.id) { mutableStateOf(os.valorServico.toString()) }
    var correnteState by remember(os.id) { mutableStateOf(os.correnteEletrica) }
    var temperaturaState by remember(os.id) { mutableStateOf(os.temperatura) }
    var pressaoAltaState by remember(os.id) { mutableStateOf(os.pressaoGasAlta) }
    var pressaoBaixaState by remember(os.id) { mutableStateOf(os.pressaoGasBaixa) }
    var clienteNomeAssinatura by remember(os.id) { mutableStateOf(os.assinaturaClienteNome) }
    var signatureBase64 by remember(os.id) { mutableStateOf(os.assinaturaDigital) }
    var dataConclusaoState by remember(os.id) { mutableStateOf(os.dataAgendada) }

    // Section collapse states
    var localEquipExpanded by remember { mutableStateOf(true) }
    var andamentoExpanded by remember { mutableStateOf(true) }
    var medicoesExpanded by remember { mutableStateOf(false) }
    var pecasExpanded by remember { mutableStateOf(false) }
    var fotosExpanded by remember { mutableStateOf(false) }
    var assinaturaExpanded by remember { mutableStateOf(false) }
    var preventivaExpanded by remember { mutableStateOf(false) }

    // Preventive scheduling controls
    var selectedPeriodoPreventiva by remember { mutableStateOf("3 meses") }
    var notificarClientePreventiva by remember { mutableStateOf(true) }
    var notificarAppPreventiva by remember { mutableStateOf(true) }

    // Modals & PDF selector screen
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var osForPdfSelector by remember { mutableStateOf<OrdemServico?>(null) }
    var showPartsPickerDialog by remember { mutableStateOf(false) }
    var expandedPhotoUri by remember { mutableStateOf<String?>(null) }
    var expandedPhotoLabel by remember { mutableStateOf("") }

    val statusOptions = remember {
        listOf(
            OsSelectableOption("Aberta", "Aberta", AppPrimary, Icons.Default.Build),
            OsSelectableOption("Pendente", "Pendente", AppWarning, Icons.Default.Schedule),
            OsSelectableOption("Concluída", "Concluída", AppSuccess, Icons.Default.CheckCircle),
            OsSelectableOption("Cancelada", "Cancelada", AppDanger, Icons.Default.Cancel)
        )
    }
    val priorityOptions = remember {
        listOf(
            OsSelectableOption("Baixa", "Baixa", AppPrimary, Icons.Default.KeyboardArrowDown),
            OsSelectableOption("Média", "Média", AppPrimary, Icons.Default.Flag),
            OsSelectableOption("Alta", "Alta", AppPrimary, Icons.Default.PriorityHigh)
        )
    }

    val buildUpdatedOs: () -> OrdemServico = {
        val updVal = valorState.replace(",", ".").toDoubleOrNull() ?: os.valorServico
        os.copy(
            status = statusState,
            prioridade = prioridadeState,
            descricaoResumida = descricaoResumidaState,
            pecasTrocadas = pecasState,
            valorServico = updVal,
            correnteEletrica = correnteState,
            temperatura = temperaturaState,
            pressaoGasAlta = pressaoAltaState,
            pressaoGasBaixa = pressaoBaixaState,
            assinaturaClienteNome = clienteNomeAssinatura,
            assinaturaDigital = signatureBase64,
            dataAgendada = dataConclusaoState
        )
    }

    val showDatePicker: (onDateSelected: (String) -> Unit) -> Unit = { callback ->
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                callback(String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month + 1, year))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val onAbrirSeletorPdf: () -> Unit = {
        if (cliente != null) {
            val updatedOs = buildUpdatedOs()
            viewModel.salvarOrdemServico(updatedOs)
            osForPdfSelector = updatedOs
        } else {
            Toast.makeText(context, "Cliente inválido para gerar PDF", Toast.LENGTH_SHORT).show()
        }
    }

    val launchAddDetFotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val currentFotos = os.getFotos().toMutableList()
            for (uri in uris) {
                if (currentFotos.size < 10) {
                    val localPath = SupabaseSyncClient.copyUriToLocalCache(context, uri.toString())
                    currentFotos.add(localPath)
                }
            }
            viewModel.salvarOrdemServico(os.withFotos(currentFotos))
        }
    }

    val triggerAddFotos: () -> Unit = {
        if (!viewModel.premiumAtivo.value) {
            viewModel.triggerLimitation("Limite do Plano FREE! O anexo de fotos nas Ordens de Serviço é exclusivo do plano PREMIUM.")
        } else {
            launchAddDetFotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    val focusManager = LocalFocusManager.current
    val lazyListState = rememberLazyListState()
    LaunchedEffect(lazyListState.isScrollInProgress) {
        if (lazyListState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    val currentPecasList = remember(pecasState) { deserializeSelectedPecas(pecasState) }
    val valServicoDbl = valorState.replace(",", ".").toDoubleOrNull() ?: os.valorServico
    val valPecasDbl = currentPecasList.sumOf { it.preco * it.quantidade }
    val valTotalDbl = valServicoDbl + valPecasDbl
    val allFotos = os.getFotos()
    val statusVisual = resolveOsStatusVisual(statusState)
    val aOrdemFoiConcluida = statusVisual.label == "Concluída"

    val activeOsForPdf = osForPdfSelector
    if (activeOsForPdf != null && cliente != null) {
        OrdemServicoPdfDesignScreen(
            os = activeOsForPdf,
            cliente = cliente,
            tecnico = tecnico,
            equipamento = equipamento,
            ambiente = ambiente,
            companyName = companyName,
            companyCnpj = companyCnpj,
            companyPhone = companyPhone,
            companyEmail = companyEmail,
            companySlogan = companySlogan,
            companyLogoUrl = companyLogoUrl,
            companyLogoLocalPath = companyLogoLocalPath,
            onDismiss = { osForPdfSelector = null }
        )
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            HeaderModel8ElegantBlueGradient(
                eyebrow = "ORDEM DE SERVIÇO",
                title = "OS #${os.numeroOrdem.ifBlank { os.id.take(5).uppercase() }}",
                subtitle = cliente?.nome ?: "",
                applyStatusBarPadding = true,
                backButtonTestTag = "os_details_back_button",
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = { onNavigateToEditarOrdem(os.id) },
                        modifier = Modifier.testTag("os_details_top_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar ordem",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        var detailsMenuExpanded by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = { detailsMenuExpanded = true },
                            modifier = Modifier.testTag("os_details_more_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = detailsMenuExpanded,
                            onDismissRequest = { detailsMenuExpanded = false },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                    RoundedCornerShape(16.dp)
                                ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                text = { Text("Gerar PDF (Modelos)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp) },
                                onClick = {
                                    detailsMenuExpanded = false
                                    onAbrirSeletorPdf()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                text = { Text("Editar Ordem", fontWeight = FontWeight.SemiBold, fontSize = 14.sp) },
                                onClick = {
                                    detailsMenuExpanded = false
                                    onNavigateToEditarOrdem(os.id)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                text = { Text("Duplicar Ordem", fontWeight = FontWeight.SemiBold, fontSize = 14.sp) },
                                onClick = {
                                    detailsMenuExpanded = false
                                    val newNum = generateRandomNumeroOrdem()
                                    val newId = generateOrdemServicoId()
                                    val duplicatedOs = os.copy(
                                        id = newId,
                                        numeroOrdem = newNum,
                                        status = "Aberta"
                                    )
                                    viewModel.salvarOrdemServico(duplicatedOs)
                                    Toast.makeText(context, "Ordem duplicada! Nova OS: #$newNum", Toast.LENGTH_LONG).show()
                                    onNavigateToEditarOrdem(newId)
                                }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        "Excluir ordem",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                },
                                onClick = {
                                    detailsMenuExpanded = false
                                    showDeleteConfirmDialog = true
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = if (isDark) 0.dp else 10.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onAbrirSeletorPdf,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("os_details_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PDF",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.salvarOrdemServico(buildUpdatedOs())
                            Toast.makeText(context, "Ordem atualizada com sucesso!", Toast.LENGTH_SHORT).show()
                            onBack()
                        },
                        modifier = Modifier
                            .weight(1.65f)
                            .height(50.dp)
                            .testTag("os_details_save_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Atualizar Ordem",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    },
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. HERO SUMMARY CARD (without technician, cool slate dates container)
                item(key = "hero") {
                    OsHeroSummaryCard(
                        tipoServico = os.tipoServico,
                        atividadeEspecifica = os.atividadeEspecifica,
                        status = statusState,
                        prioridade = prioridadeState,
                        dataChamado = os.dataChamado,
                        dataAgendadaOuConclusao = dataConclusaoState,
                        valorServico = valServicoDbl,
                        valorPecas = valPecasDbl,
                        onStatusPillClick = { andamentoExpanded = !andamentoExpanded }
                    )
                }

                // 2. OCORRÊNCIA / SINTOMA RELATADO
                item(key = "ocorrencia") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppWarning.copy(alpha = if (isDark) 0.18f else 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = AppWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Ocorrência / Sintoma Relatado",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = osCoolTintBg(isDark),
                                border = BorderStroke(1.dp, osCoolTintBorder(isDark)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = os.descricao.ifBlank { "Nenhuma descrição informada para este chamado." },
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    color = if (os.descricao.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // 3. DETALHES DO EQUIPAMENTO (Flat unified section: Cliente [nome], Equipamento, Ambiente abaixo, Técnico)
                item(key = "detalhes_equipamento") {
                    val btuFormatted = when (val cap = equipamento?.capacidadeBtu) {
                        null, 0 -> ""
                        else -> " • " + String.format(Locale.getDefault(), "%,d BTU/h", cap).replace(",", ".")
                    }
                    val equipHeadline = "${equipamento?.marca?.ifBlank { "Equipamento" } ?: "Não vinculado"}$btuFormatted"

                    OsDetailSectionCard(
                        title = "Detalhes do Equipamento",
                        icon = Icons.Default.AcUnit,
                        iconTint = AppPrimary,
                        expanded = localEquipExpanded,
                        onToggle = { localEquipExpanded = !localEquipExpanded },
                        headerTestTag = "os_section_detalhes_equipamento"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Cliente (nome apenas)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = AppPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "CLIENTE",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = cliente?.nome ?: "Cliente desconhecido",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { onNavigateToClientDetails(os.clienteId) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .heightIn(min = 32.dp)
                                        .testTag("os_view_client_button")
                                ) {
                                    Text("Ver ficha", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                            // Equipamento
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AcUnit,
                                            contentDescription = null,
                                            tint = AppInfo,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "EQUIPAMENTO",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = equipHeadline,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (equipamento != null) {
                                        TextButton(
                                            onClick = { onNavigateToEquipamentoDetails(equipamento.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .heightIn(min = 32.dp)
                                                .testTag("os_view_equipamento_button")
                                        ) {
                                            Text("Ver ficha", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                OsDetailInfoLine(
                                    icon = Icons.Default.QrCode,
                                    label = "TAG / Identificador",
                                    value = equipamento?.tag?.ifBlank { "Sem identificador" } ?: "Sem identificador"
                                )
                                OsDetailInfoLine(
                                    icon = Icons.Default.Info,
                                    label = "Modelo e Nº de Série",
                                    value = "${equipamento?.modelo?.ifBlank { "N/I" } ?: "N/I"}  •  Série: ${equipamento?.numeroSerie?.ifBlank { "N/I" } ?: "N/I"}"
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                            // Ambiente (logo abaixo do equipamento)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MeetingRoom,
                                    contentDescription = null,
                                    tint = AppPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AMBIENTE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = ambiente?.nome?.ifBlank { "Ambiente geral" } ?: "Ambiente geral",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                            // Técnico Responsável (dentro da seção do equipamento)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Engineering,
                                    contentDescription = null,
                                    tint = AppSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "TÉCNICO RESPONSÁVEL",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = tecnico?.nome?.ifBlank { "Não atribuído" } ?: "Não atribuído",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val extraInfo = listOfNotNull(
                                        tecnico?.creaCft?.takeIf { it.isNotBlank() }?.let { "CFT/CREA: $it" },
                                        tecnico?.telefone?.takeIf { it.isNotBlank() }
                                    ).joinToString("  •  ")
                                    if (extraInfo.isNotBlank()) {
                                        Text(
                                            text = extraInfo,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. ANDAMENTO DA OS (sem tag ao lado, Prioridade sempre na mesma cor)
                item(key = "andamento") {
                    OsDetailSectionCard(
                        title = "Andamento da OS",
                        icon = Icons.Default.Handyman,
                        iconTint = statusVisual.accent,
                        expanded = andamentoExpanded,
                        onToggle = { andamentoExpanded = !andamentoExpanded },
                        badgeText = null,
                        headerTestTag = "os_section_andamento"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Modern Status ListView selector (dynamic color by selection)
                            OsModernOptionListSelector(
                                label = "Status de Execução",
                                selectedValue = statusState,
                                options = statusOptions,
                                onSelect = { statusState = it },
                                selectorTestTag = "os_status_selector"
                            )

                            // Modern Priority ListView selector (always consistent color)
                            OsModernOptionListSelector(
                                label = "Prioridade",
                                selectedValue = prioridadeState,
                                options = priorityOptions,
                                onSelect = { prioridadeState = it },
                                selectorTestTag = "os_priority_selector",
                                fixedAccentColor = AppPrimary
                            )

                            // Dynamic Date field below Status
                            if (!statusState.equals("Cancelada", ignoreCase = true)) {
                                val dateLabel = if (aOrdemFoiConcluida) "Data de Conclusão" else "Data do Agendamento"
                                OutlinedTextField(
                                    value = dataConclusaoState,
                                    onValueChange = { dataConclusaoState = it },
                                    label = { Text(dateLabel) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showDatePicker { dataConclusaoState = it } }) {
                                            Icon(Icons.Default.DateRange, contentDescription = "Selecionar data")
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                            }

                            // Descrição resumida (coluna descricao_resumida do Supabase, texto centralizado verticalmente)
                            OutlinedTextField(
                                value = descricaoResumidaState,
                                onValueChange = { descricaoResumidaState = it },
                                label = { Text("Descrição resumida") },
                                placeholder = { Text("Breve resumo do serviço...") },
                                leadingIcon = {
                                    Icon(Icons.Default.Assignment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("os_descricao_resumida_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )
                        }
                    }
                }

                // 6. MEDIÇÕES TÉCNICAS (blank when empty, no placeholder hints)
                item(key = "medicoes") {
                    val filledMeasures = listOf(
                        "Corrente" to correnteState.takeIf { it.isNotBlank() }?.let { "$it A" },
                        "Temp." to temperaturaState.takeIf { it.isNotBlank() }?.let { "$it °C" },
                        "P. Alta" to pressaoAltaState.takeIf { it.isNotBlank() }?.let { "$it PSI" },
                        "P. Baixa" to pressaoBaixaState.takeIf { it.isNotBlank() }?.let { "$it PSI" }
                    ).filter { it.second != null }

                    OsDetailSectionCard(
                        title = "Medições Técnicas",
                        icon = Icons.Default.Speed,
                        iconTint = AppPurple,
                        expanded = medicoesExpanded,
                        onToggle = { medicoesExpanded = !medicoesExpanded },
                        badgeText = if (filledMeasures.isNotEmpty()) "${filledMeasures.size}/4" else null,
                        badgeColor = AppPurple,
                        headerTestTag = "os_section_medicoes",
                        collapsedPreview = if (filledMeasures.isNotEmpty()) {
                            {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    filledMeasures.forEach { (k, v) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = AppPurple.copy(alpha = if (isDark) 0.16f else 0.08f),
                                            border = BorderStroke(1.dp, AppPurple.copy(alpha = 0.22f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "$k:",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = v ?: "",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else null
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OsTelemetryInputTile(
                                    label = "Corrente",
                                    unit = "A",
                                    value = correnteState,
                                    icon = Icons.Default.Bolt,
                                    accentColor = AppWarning,
                                    onValueChange = { correnteState = it },
                                    modifier = Modifier.weight(1f)
                                )
                                OsTelemetryInputTile(
                                    label = "Temp.",
                                    unit = "°C",
                                    value = temperaturaState,
                                    icon = Icons.Default.AcUnit,
                                    accentColor = AppInfo,
                                    onValueChange = { temperaturaState = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OsTelemetryInputTile(
                                    label = "P. Alta",
                                    unit = "PSI",
                                    value = pressaoAltaState,
                                    icon = Icons.Default.ArrowUpward,
                                    accentColor = AppDanger,
                                    onValueChange = { pressaoAltaState = it },
                                    modifier = Modifier.weight(1f)
                                )
                                OsTelemetryInputTile(
                                    label = "P. Baixa",
                                    unit = "PSI",
                                    value = pressaoBaixaState,
                                    icon = Icons.Default.ArrowDownward,
                                    accentColor = AppPrimary,
                                    onValueChange = { pressaoBaixaState = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 7. PEÇAS E ACESSÓRIOS + RESUMO FINANCEIRO
                item(key = "pecas") {
                    val pecasBadge = if (currentPecasList.isEmpty()) {
                        "0 itens"
                    } else {
                        String.format(Locale.getDefault(), "%d • R$ %.2f", currentPecasList.size, valPecasDbl)
                    }

                    OsDetailSectionCard(
                        title = "Peças e Acessórios",
                        icon = Icons.Default.Build,
                        iconTint = AppPrimary,
                        expanded = pecasExpanded,
                        onToggle = { pecasExpanded = !pecasExpanded },
                        badgeText = pecasBadge,
                        badgeColor = if (currentPecasList.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else AppPrimary,
                        headerTestTag = "os_section_pecas"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = { showPartsPickerDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("os_add_part_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Adicionar Peça do Catálogo", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }

                            if (currentPecasList.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Nenhuma peça utilizada neste atendimento.",
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                currentPecasList.forEach { peca ->
                                    PecaCardWithDelete(
                                        peca = peca,
                                        onQuantityChange = { newQtd ->
                                            val newList = currentPecasList.map {
                                                if (it.id == peca.id) it.copy(quantidade = newQtd) else it
                                            }
                                            pecasState = serializeSelectedPecas(newList)
                                        },
                                        onDelete = {
                                            val newList = currentPecasList.filterNot { it.id == peca.id }
                                            pecasState = serializeSelectedPecas(newList)
                                        }
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = osCoolTintBg(isDark),
                                border = BorderStroke(1.dp, osCoolTintBorder(isDark)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Mão de Obra / Serviço", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            String.format(Locale.getDefault(), "R$ %.2f", valServicoDbl),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Peças Utilizadas", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            String.format(Locale.getDefault(), "R$ %.2f", valPecasDbl),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        color = osCoolTintBorder(isDark)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Total Geral", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            String.format(Locale.getDefault(), "R$ %.2f", valTotalDbl),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. FOTOS DO ATENDIMENTO
                item(key = "fotos") {
                    OsDetailSectionCard(
                        title = "Fotos do Atendimento",
                        icon = Icons.Default.PhotoLibrary,
                        iconTint = AppInfo,
                        expanded = fotosExpanded,
                        onToggle = { fotosExpanded = !fotosExpanded },
                        badgeText = "${allFotos.size}/10",
                        badgeColor = if (allFotos.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else AppInfo,
                        headerTestTag = "os_section_fotos"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (allFotos.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Nenhuma foto anexada ainda.",
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                allFotos.forEachIndexed { index, uri ->
                                    DiagnosticPhotoView(
                                        label = "${index + 1}",
                                        uri = uri,
                                        modifier = Modifier
                                            .width(76.dp)
                                            .height(98.dp),
                                        onClick = {
                                            expandedPhotoUri = uri
                                            expandedPhotoLabel = "Foto ${index + 1}"
                                        },
                                        onAddClick = triggerAddFotos,
                                        onRemoveClick = null
                                    )
                                }

                                if (allFotos.size < 10) {
                                    DiagnosticPhotoView(
                                        label = "+ Foto",
                                        uri = "",
                                        modifier = Modifier
                                            .width(76.dp)
                                            .height(98.dp),
                                        onClick = {},
                                        onAddClick = triggerAddFotos,
                                        onRemoveClick = null
                                    )
                                }
                            }

                            if (allFotos.size < 10) {
                                FilledTonalButton(
                                    onClick = triggerAddFotos,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("os_add_photos_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Adicionar Fotos", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 9. ASSINATURA DO CLIENTE
                item(key = "assinatura") {
                    val hasSignature = signatureBase64.isNotBlank()
                    OsDetailSectionCard(
                        title = "Assinatura do Cliente",
                        icon = Icons.Default.Draw,
                        iconTint = if (hasSignature) AppSuccess else AppPrimary,
                        expanded = assinaturaExpanded,
                        onToggle = { assinaturaExpanded = !assinaturaExpanded },
                        badgeText = if (hasSignature) "Assinado" else "Pendente",
                        badgeColor = if (hasSignature) AppSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        headerTestTag = "os_section_assinatura"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = clienteNomeAssinatura,
                                onValueChange = { clienteNomeAssinatura = it },
                                label = { Text("Nome do Responsável (opcional)") },
                                placeholder = { Text(cliente?.nome ?: "Quem assinou a O.S.") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )

                            SignaturePad(
                                labelText = "Assinatura Digital do Cliente",
                                onClear = { signatureBase64 = "" },
                                onSignatureCaptured = { base64 -> signatureBase64 = base64 }
                            )
                        }
                    }
                }

                // 10. PROGRAMAR PREVENTIVA
                item(key = "preventiva") {
                    OsDetailSectionCard(
                        title = "Programar Preventiva",
                        icon = Icons.Default.Schedule,
                        iconTint = if (aOrdemFoiConcluida) AppSuccess else AppWarning,
                        expanded = preventivaExpanded,
                        onToggle = { preventivaExpanded = !preventivaExpanded },
                        badgeText = if (aOrdemFoiConcluida) "Liberado" else "Bloqueado",
                        badgeColor = if (aOrdemFoiConcluida) AppSuccess else AppWarning,
                        headerTestTag = "os_section_preventiva"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!aOrdemFoiConcluida) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AppDanger.copy(alpha = if (isDark) 0.16f else 0.08f),
                                    border = BorderStroke(1.dp, AppDanger.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = AppDanger,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Operação Bloqueada",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Altere o status desta ordem para Concluída antes de agendar a próxima preventiva.",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Escolha o intervalo para o próximo agendamento preventivo:",
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("3 meses", "6 meses", "1 ano", "2 anos").forEach { period ->
                                        val isSelected = selectedPeriodoPreventiva == period
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else osCoolTintBg(isDark),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else osCoolTintBorder(isDark)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedPeriodoPreventiva = period }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = period,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                val futureDate = remember(selectedPeriodoPreventiva, dataConclusaoState, os.dataAgendada) {
                                    val df = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                    val sourceDateStr = dataConclusaoState.ifBlank { os.dataAgendada }
                                    val baseDate = try {
                                        df.parse(sourceDateStr) ?: Date()
                                    } catch (_: Exception) {
                                        Date()
                                    }
                                    val calendar = Calendar.getInstance()
                                    calendar.time = baseDate
                                    when (selectedPeriodoPreventiva) {
                                        "3 meses" -> calendar.add(Calendar.MONTH, 3)
                                        "6 meses" -> calendar.add(Calendar.MONTH, 6)
                                        "1 ano" -> calendar.add(Calendar.YEAR, 1)
                                        "2 anos" -> calendar.add(Calendar.YEAR, 2)
                                    }
                                    df.format(calendar.time)
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AppSuccess.copy(alpha = if (isDark) 0.16f else 0.10f),
                                    border = BorderStroke(1.dp, AppSuccess.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Event,
                                            contentDescription = null,
                                            tint = AppSuccess,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Próxima visita projetada: $futureDate",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text("Notificar Cliente (E-mail/Zap)", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Switch(
                                        checked = notificarClientePreventiva,
                                        onCheckedChange = { notificarClientePreventiva = it }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text("Notificar no Aplicativo", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Switch(
                                        checked = notificarAppPreventiva,
                                        onCheckedChange = { notificarAppPreventiva = it }
                                    )
                                }

                                Button(
                                    onClick = {
                                        val newOrdemId = generateOrdemServicoId()
                                        val automaticOS = OrdemServico(
                                            id = newOrdemId,
                                            clienteId = os.clienteId,
                                            tecnicoId = os.tecnicoId,
                                            equipamentoId = os.equipamentoId,
                                            tipoServico = "Preventiva",
                                            dataChamado = futureDate,
                                            dataAgendada = futureDate,
                                            descricao = "Preventiva agendada para: $futureDate. Programada a partir da conclusão da O.S. #${os.numeroOrdem}.",
                                            status = "Programada",
                                            prioridade = os.prioridade,
                                            descricaoResumida = "Prev. $selectedPeriodoPreventiva",
                                            usuarioEmail = os.usuarioEmail
                                        )
                                        viewModel.salvarOrdemServico(automaticOS)
                                        Toast.makeText(
                                            context,
                                            "Nova O.S. de Preventiva gerada para $futureDate com sucesso!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        preventivaExpanded = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("os_schedule_preventive_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AppSuccess,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Agendar Preventiva", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Parts Picker Dialog
    if (showPartsPickerDialog) {
        OsPartsPickerDialog(
            allRegisteredPecas = allRegisteredPecas,
            currentPecasList = currentPecasList,
            onDismiss = { showPartsPickerDialog = false },
            onSelectPeca = { pecaItem ->
                val existingIndex = currentPecasList.indexOfFirst { it.id == pecaItem.id }
                val newList = if (existingIndex >= 0) {
                    currentPecasList.mapIndexed { i, p ->
                        if (i == existingIndex) p.copy(quantidade = p.quantidade + 1.0) else p
                    }
                } else {
                    currentPecasList + pecaItem.copy(quantidade = 1.0)
                }
                pecasState = serializeSelectedPecas(newList)
                showPartsPickerDialog = false
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Excluir Ordem de Serviço", fontWeight = FontWeight.Bold) },
            text = { Text("Deseja realmente excluir esta ordem de serviço? Esta ação não pode ser desfeita.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.excluirOrdemServico(os)
                        Toast.makeText(context, "OS #${os.numeroOrdem} excluída com sucesso.", Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                ) {
                    Text("Excluir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancelar")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Fullscreen Photo Viewer Dialog
    if (expandedPhotoUri != null) {
        OsPhotoFullscreenDialog(
            photoUri = expandedPhotoUri!!,
            photoLabel = expandedPhotoLabel,
            onDismiss = { expandedPhotoUri = null }
        )
    }
}
