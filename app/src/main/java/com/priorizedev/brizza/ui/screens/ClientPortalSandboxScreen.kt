package com.priorizedev.brizza.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.priorizedev.brizza.data.api.SupabaseSyncClient
import com.priorizedev.brizza.data.model.*
import com.priorizedev.brizza.ui.components.EquipamentoDetalhesFotosCard
import com.priorizedev.brizza.ui.components.EquipamentoDetalhesSectionCard
import com.priorizedev.brizza.ui.components.EtiquetaFullscreenViewerDialog
import com.priorizedev.brizza.ui.components.HeaderSaveSquareButton
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PmocCompletoPdfGenerator
import com.priorizedev.brizza.util.PmocPdfStyle
import com.priorizedev.brizza.util.ReportUtils
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

enum class ClientPortalTab {
    INICIO,
    APARELHOS,
    SERVICOS,
    SOLICITACOES,
    PERFIL
}

enum class ClientQuickModal {
    DOCUMENTOS_OS,
    GARANTIAS,
    ORCAMENTOS,
    NOTIFICACOES
}

/**
 * Tela Container do Portal do Cliente no Sandbox (Área de Testes)
 */
@Composable
fun ClientPortalSandboxScreen(
    viewModel: ClimaGestViewModel,
    onBackToTestArea: () -> Unit,
    isDirectClientSession: Boolean = false
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = false

    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val ambientes by viewModel.ambientesState.collectAsStateWithLifecycle()
    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val ordens by viewModel.ordensServicoState.collectAsStateWithLifecycle()
    val pmocs by viewModel.pmocReportsState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val programasPreventivos by viewModel.programasPreventivosState.collectAsStateWithLifecycle()
    val orcamentos by viewModel.orcamentosState.collectAsStateWithLifecycle()
    val allChamados by viewModel.chamadosClientesState.collectAsStateWithLifecycle()

    val compName by viewModel.companyName.collectAsStateWithLifecycle()
    val compCnpj by viewModel.companyCnpj.collectAsStateWithLifecycle()
    val compPhone by viewModel.companyPhone.collectAsStateWithLifecycle()
    val compEmail by viewModel.companyEmail.collectAsStateWithLifecycle()
    val currentUserId by viewModel.userId.collectAsStateWithLifecycle()
    val currentUserName by viewModel.userName.collectAsStateWithLifecycle()
    val currentUserEmail by viewModel.userEmail.collectAsStateWithLifecycle()

    // Cliente ativo na sessão simulada ou sessão direta de Conta Cliente
    var loggedClient by remember { mutableStateOf<Cliente?>(null) }
    var currentTab by remember { mutableStateOf(ClientPortalTab.INICIO) }

    val directResolvedClient = remember(isDirectClientSession, clientes, currentUserEmail, currentUserName, currentUserId) {
        if (!isDirectClientSession) null
        else {
            val cleanEmail = currentUserEmail.trim()
            if (cleanEmail.isBlank()) null
            else {
                // 1. Prioriza cliente com acesso ativo vinculado exclusivamente por emailAcesso
                clientes.firstOrNull { it.acessoAtivo && it.emailAcesso.equals(cleanEmail, ignoreCase = true) }
                    // 2. Cliente com emailAcesso cadastrado por técnico
                    ?: clientes.firstOrNull { it.emailAcesso.equals(cleanEmail, ignoreCase = true) && !it.usuarioEmail.equals(cleanEmail, ignoreCase = true) }
                    // 3. Qualquer cliente com emailAcesso correspondente
                    ?: clientes.firstOrNull { it.emailAcesso.equals(cleanEmail, ignoreCase = true) }
                    // 4. Qualquer cliente com usuarioEmail
                    ?: clientes.firstOrNull { it.usuarioEmail.equals(cleanEmail, ignoreCase = true) }
                    // 5. Placeholder se ainda não vinculado
                    ?: Cliente(
                        id = currentUserId.ifBlank { "cliente_direto" },
                        nome = currentUserName.ifBlank { cleanEmail.substringBefore("@").ifBlank { "Cliente" } },
                        nomeCompleto = currentUserName.ifBlank { "Cliente" },
                        documento = "",
                        telefone = "",
                        email = cleanEmail,
                        emailAcesso = cleanEmail,
                        acessoAtivo = false,
                        endereco = "",
                        usuarioEmail = cleanEmail
                    )
            }
        }
    }

    LaunchedEffect(isDirectClientSession, currentUserEmail) {
        if (isDirectClientSession && currentUserEmail.isNotBlank()) {
            viewModel.triggerAutoSync()
        }
    }

    val effectiveLoggedClient = if (isDirectClientSession) directResolvedClient else loggedClient

    // Filtros e sub-modais
    var selectedAmbienteFilterId by remember { mutableStateOf<String?>(null) }
    var aparelhosSubMode by remember { mutableStateOf("EQUIPAMENTOS") } // "EQUIPAMENTOS" ou "AMBIENTES"
    var servicosSubFilter by remember { mutableStateOf("TODOS") } // "TODOS", "REALIZADOS", "ANDAMENTO", "DOCUMENTOS"
    var activeQuickModal by remember { mutableStateOf<ClientQuickModal?>(null) }
    var selectedEquipamentoDetail by remember { mutableStateOf<Equipamento?>(null) }
    var selectedOrdemServicoDetail by remember { mutableStateOf<OrdemServico?>(null) }
    var selectedClientChamadoId by remember { mutableStateOf<String?>(null) }
    var showNewChamadoDialog by remember { mutableStateOf(false) }
    var showAcessoPendenteDialog by remember { mutableStateOf(false) }
    var showChamadoEnviadoDialog by remember { mutableStateOf(false) }
    var ultimoChamadoEnviadoCodigo by remember { mutableStateOf("") }
    var showTecnicoInfoScreen by remember { mutableStateOf(false) }
    var showDocumentosScreen by remember { mutableStateOf(false) }
    var preselectedEquipamentoForChamado by remember { mutableStateOf<Equipamento?>(null) }
    var isManualRefreshingClient by remember { mutableStateOf(false) }
    var isClientOsTableView by remember { mutableStateOf(false) }

    val onClientRefreshAction: () -> Unit = {
        if (!isManualRefreshingClient) {
            isManualRefreshingClient = true
            val cli = effectiveLoggedClient
            if (cli != null) {
                viewModel.syncClientData(cli.id, cli.usuarioEmail, cli.emailAcesso) {
                    viewModel.syncWithSupabase { _, _ ->
                        isManualRefreshingClient = false
                    }
                }
            } else {
                viewModel.syncWithSupabase { _, _ ->
                    isManualRefreshingClient = false
                }
            }
        }
    }

    BackHandler(enabled = !isDirectClientSession || selectedEquipamentoDetail != null || selectedOrdemServicoDetail != null || selectedClientChamadoId != null || showNewChamadoDialog || showAcessoPendenteDialog || showChamadoEnviadoDialog || showTecnicoInfoScreen || showDocumentosScreen || activeQuickModal != null || currentTab != ClientPortalTab.INICIO) {
        when {
            selectedOrdemServicoDetail != null -> selectedOrdemServicoDetail = null
            selectedEquipamentoDetail != null -> selectedEquipamentoDetail = null
            selectedClientChamadoId != null -> selectedClientChamadoId = null
            showNewChamadoDialog -> showNewChamadoDialog = false
            showAcessoPendenteDialog -> showAcessoPendenteDialog = false
            showChamadoEnviadoDialog -> showChamadoEnviadoDialog = false
            showTecnicoInfoScreen -> showTecnicoInfoScreen = false
            showDocumentosScreen -> showDocumentosScreen = false
            activeQuickModal != null -> activeQuickModal = null
            currentTab != ClientPortalTab.INICIO -> currentTab = ClientPortalTab.INICIO
            !isDirectClientSession && loggedClient != null -> loggedClient = null
            else -> onBackToTestArea()
        }
    }

    if (effectiveLoggedClient == null) {
        ClientSimulatedLoginScreen(
            isDark = isDark,
            clientes = clientes,
            onClientSelected = { client ->
                loggedClient = client
                currentTab = ClientPortalTab.INICIO
                selectedAmbienteFilterId = null
                Toast.makeText(context, "Conectado como ${client.nome}", Toast.LENGTH_SHORT).show()
            },
            onSeedDemoData = {
                viewModel.seedTestDataWithSync { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            },
            onBackToSandbox = onBackToTestArea
        )
    } else {
        val client = effectiveLoggedClient
        val isAcessoLiberado = client.acessoAtivo
        val clientAmbientes = remember(ambientes, client.id, isAcessoLiberado) {
            if (!isAcessoLiberado) emptyList() else ambientes.filter { it.clienteId == client.id }
        }
        val clientEquipamentos = remember(equipamentos, client.id, isAcessoLiberado) {
            if (!isAcessoLiberado) emptyList() else equipamentos.filter { it.clienteId == client.id }
        }
        val clientOrdens = remember(ordens, client.id, isAcessoLiberado) {
            if (!isAcessoLiberado) emptyList() else ordens.filter { it.clienteId == client.id }
        }
        val clientPmocs = remember(pmocs, client.id, isAcessoLiberado) {
            if (!isAcessoLiberado) emptyList() else pmocs.filter { it.clienteId == client.id }
        }
        val clientProgramas = remember(programasPreventivos, client.id, isAcessoLiberado) {
            if (!isAcessoLiberado) emptyList() else programasPreventivos.filter { it.clienteId == client.id && !it.cancelado }
        }
        val clientOrcamentos = remember(orcamentos, client.id, isAcessoLiberado) {
            if (!isAcessoLiberado) emptyList() else orcamentos.filter { it.clienteId == client.id }
        }
        val clientChamados = remember(allChamados, client.id, isAcessoLiberado) {
            if (!isAcessoLiberado) emptyList() else allChamados.filter { it.clienteId == client.id }
        }

        val exportOsPdf: (OrdemServico) -> Unit = { os ->
            val equip = clientEquipamentos.find { it.id == os.equipamentoId }
            val amb = clientAmbientes.find { it.id == equip?.ambienteId }
            val tec = tecnicos.find { it.id == os.tecnicoId }
            val pdf = ReportUtils.generateOrdemServicoPdf(
                context = context,
                os = os,
                cliente = client,
                tecnico = tec,
                equipamento = equip,
                ambiente = amb,
                modelo = "B"
            )
            if (pdf != null) {
                ReportUtils.sharePdf(context, pdf)
            } else {
                Toast.makeText(context, "Erro ao gerar PDF da OS.", Toast.LENGTH_SHORT).show()
            }
        }

        val allPmocEquipamentos by viewModel.pmocEquipamentosState.collectAsStateWithLifecycle()

        val exportPmocPdf: (PmocReport) -> Unit = { pmoc ->
            val tec = tecnicos.find { it.id == pmoc.tecnicoId }
            val pmocEquips = allPmocEquipamentos.filter { it.pmocId == pmoc.id }
            coroutineScope.launch {
                val pdf = withContext(Dispatchers.IO) {
                    PmocCompletoPdfGenerator.generateCompletePmocPdf(
                        context = context,
                        pmoc = pmoc,
                        cliente = client,
                        tecnico = tec,
                        equipamentos = clientEquipamentos,
                        ambientes = clientAmbientes,
                        pmocEquipamentos = pmocEquips,
                        style = PmocPdfStyle.MINIMALISTA
                    )
                }
                if (pdf != null) {
                    ReportUtils.sharePdf(context, pdf)
                } else {
                    Toast.makeText(context, "Erro ao gerar PDF do PMOC.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        if (showAcessoPendenteDialog) {
            AlertDialog(
                onDismissRequest = { showAcessoPendenteDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        text = "Solicitação Indisponível",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Text(
                        text = "Sua conta ainda não está vinculada a um técnico. Assim que o vínculo for realizado e seus equipamentos estiverem disponíveis, você poderá solicitar atendimentos pelo Brizza.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showAcessoPendenteDialog = false },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Entendido", fontWeight = FontWeight.Bold)
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }

        if (showChamadoEnviadoDialog) {
            AlertDialog(
                onDismissRequest = { showChamadoEnviadoDialog = false },
                icon = {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = "Solicitação Enviada!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Sua solicitação de atendimento foi enviada com sucesso! Nossa equipe técnica já foi notificada e entrará em contato com você em breve para alinhar os detalhes da visita.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ultimoChamadoEnviadoCodigo.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1))
                            ) {
                                Text(
                                    text = "Chamado #$ultimoChamadoEnviadoCodigo",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showChamadoEnviadoDialog = false },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Entendido", fontWeight = FontWeight.Bold)
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }

        if (showNewChamadoDialog) {
            ClientSolicitarAtendimentoScreen(
                client = client,
                equipamentos = clientEquipamentos,
                ambientes = clientAmbientes,
                initialEquipamento = preselectedEquipamentoForChamado,
                isDark = isDark,
                onDismiss = {
                    showNewChamadoDialog = false
                    preselectedEquipamentoForChamado = null
                },
                onSubmitChamado = { chosenEquip, tipoServico, descricao, obs, fotos ->
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val dataHoje = sdf.format(Date())
                    val newChamado = ChamadoCliente(
                        id = generateRandomId(),
                        clienteId = client.id,
                        tecnicoId = currentUserId,
                        equipamentoId = chosenEquip?.id ?: "",
                        ambienteId = chosenEquip?.ambienteId ?: "",
                        status = "SOLICITADO",
                        tipo = tipoServico,
                        descricao = descricao.trim(),
                        obs = obs.trim(),
                        dataSolicitacao = dataHoje,
                        dataCriacao = System.currentTimeMillis(),
                        usuarioEmail = client.usuarioEmail
                    ).withFotos(fotos)

                    viewModel.salvarChamadoCliente(newChamado)
                    showNewChamadoDialog = false
                    preselectedEquipamentoForChamado = null
                    ultimoChamadoEnviadoCodigo = newChamado.id.take(5).uppercase()
                    showChamadoEnviadoDialog = true
                    Toast.makeText(
                        context,
                        "Sua solicitação foi enviada com sucesso! Em breve entraremos em contato com você.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        } else if (selectedOrdemServicoDetail != null) {
            val currentOs = selectedOrdemServicoDetail!!
            val osEquip = clientEquipamentos.find { it.id == currentOs.equipamentoId }
            val osAmb = clientAmbientes.find { it.id == osEquip?.ambienteId }
            val osTec = tecnicos.find { it.id == currentOs.tecnicoId }

            ClientOrdemServicoDetalhesScreen(
                ordem = currentOs,
                cliente = client,
                equipamento = osEquip,
                ambiente = osAmb,
                tecnico = osTec,
                isDark = isDark,
                onBack = { selectedOrdemServicoDetail = null },
                onExportPdf = { exportOsPdf(currentOs) }
            )
        } else if (selectedEquipamentoDetail != null) {
            val equip = selectedEquipamentoDetail!!
            val equipAmbiente = clientAmbientes.find { it.id == equip.ambienteId }
            val equipOrdens = clientOrdens.filter { it.equipamentoId == equip.id }

            ClientEquipamentoDetalhesScreen(
                equipamento = equip,
                cliente = client,
                ambiente = equipAmbiente,
                ordens = equipOrdens,
                tecnicos = tecnicos,
                isDark = isDark,
                onBack = { selectedEquipamentoDetail = null },
                onExportOrdemPdf = exportOsPdf,
                onOrdemClick = { os -> selectedOrdemServicoDetail = os },
                onRequestAtendimento = {
                    if (!client.acessoAtivo) {
                        showAcessoPendenteDialog = true
                    } else {
                        preselectedEquipamentoForChamado = equip
                        selectedEquipamentoDetail = null
                        showNewChamadoDialog = true
                    }
                }
            )
        } else if (showTecnicoInfoScreen) {
            ClientTecnicoInfoScreen(
                client = client,
                compName = compName,
                compCnpj = compCnpj,
                compPhone = compPhone,
                compEmail = compEmail,
                currentUserEmail = currentUserEmail,
                isDark = isDark,
                onBack = { showTecnicoInfoScreen = false }
            )
        } else if (showDocumentosScreen) {
            ClientDocumentosPmocFlowScreen(
                client = client,
                clientPmocs = clientPmocs,
                isAcessoAtivo = isAcessoLiberado,
                viewModel = viewModel,
                onClose = { showDocumentosScreen = false }
            )
        } else {
            val headerTitle = when (currentTab) {
                ClientPortalTab.INICIO -> "Painel do Cliente"
                ClientPortalTab.APARELHOS -> "Meus Aparelhos"
                ClientPortalTab.SERVICOS -> "Ordens de Serviço"
                ClientPortalTab.SOLICITACOES -> if (selectedClientChamadoId != null) "Detalhes da Solicitação" else "Minhas Solicitações"
                ClientPortalTab.PERFIL -> "Meu Perfil"
            }

            Scaffold(
                contentWindowInsets = WindowInsets(0.dp),
                topBar = {
                    if (currentTab == ClientPortalTab.INICIO) {
                        ClientHomeDashboardHeader(
                            isDark = isDark,
                            onNavigateToPerfil = { currentTab = ClientPortalTab.PERFIL }
                        )
                    } else {
                        ClientStandardAppHeader(
                            title = headerTitle,
                            showBackButton = true,
                            onBack = {
                                if (currentTab == ClientPortalTab.SOLICITACOES && selectedClientChamadoId != null) {
                                    selectedClientChamadoId = null
                                } else if (currentTab == ClientPortalTab.APARELHOS && selectedAmbienteFilterId != null) {
                                    selectedAmbienteFilterId = null
                                    aparelhosSubMode = "AMBIENTES"
                                } else {
                                    currentTab = ClientPortalTab.INICIO
                                }
                            },
                            actions = {
                                if (currentTab == ClientPortalTab.SERVICOS) {
                                    IconButton(onClick = { isClientOsTableView = !isClientOsTableView }) {
                                        Icon(
                                            imageVector = if (isClientOsTableView) Icons.Default.ViewList else Icons.Default.TableChart,
                                            contentDescription = "Alternar formato de exibição",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    ClientPortalBottomNavBar(
                        currentTab = currentTab,
                        onTabSelected = { tab ->
                            currentTab = tab
                            selectedClientChamadoId = null
                            if (tab != ClientPortalTab.APARELHOS) {
                                selectedAmbienteFilterId = null
                            }
                        },
                        isDark = isDark
                    )
                },
                containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        ClientPortalTab.INICIO -> {
                            ClientHomeDashboardScreen(
                                client = client,
                                ambientes = clientAmbientes,
                                equipamentos = clientEquipamentos,
                                ordens = clientOrdens,
                                pmocs = clientPmocs,
                                programas = clientProgramas,
                                orcamentos = clientOrcamentos,
                                chamados = clientChamados,
                                isDark = isDark,
                                onClickEquipamentosCard = {
                                    aparelhosSubMode = "EQUIPAMENTOS"
                                    selectedAmbienteFilterId = null
                                    currentTab = ClientPortalTab.APARELHOS
                                },
                                onClickServicosRealizadosCard = {
                                    servicosSubFilter = "REALIZADOS"
                                    currentTab = ClientPortalTab.SERVICOS
                                },
                                onClickManutencoesRecomendadasCard = {
                                    servicosSubFilter = "TODOS"
                                    currentTab = ClientPortalTab.SERVICOS
                                },
                                onClickSolicitacoesAndamentoCard = {
                                    currentTab = ClientPortalTab.SOLICITACOES
                                },
                                onClickSolicitarAtendimento = {
                                    if (!client.acessoAtivo) {
                                        showAcessoPendenteDialog = true
                                    } else {
                                        preselectedEquipamentoForChamado = null
                                        showNewChamadoDialog = true
                                    }
                                },
                                onQuickMeusEquipamentos = {
                                    aparelhosSubMode = "EQUIPAMENTOS"
                                    selectedAmbienteFilterId = null
                                    currentTab = ClientPortalTab.APARELHOS
                                },
                                onQuickOrdensServicos = {
                                    servicosSubFilter = "TODOS"
                                    currentTab = ClientPortalTab.SERVICOS
                                },
                                onQuickMinhasSolicitacoes = {
                                    currentTab = ClientPortalTab.SOLICITACOES
                                },
                                onQuickDocumentos = {
                                    showDocumentosScreen = true
                                },
                                onQuickTecnicoInfo = {
                                    showTecnicoInfoScreen = true
                                },
                                isRefreshing = isManualRefreshingClient,
                                onRefresh = onClientRefreshAction
                            )
                        }
                        ClientPortalTab.APARELHOS -> {
                            ClientAparelhosAndAmbientesScreen(
                                ambientes = clientAmbientes,
                                equipamentos = clientEquipamentos,
                                subMode = aparelhosSubMode,
                                onSubModeChange = { aparelhosSubMode = it },
                                initialAmbienteFilterId = selectedAmbienteFilterId,
                                onClearAmbienteFilter = { selectedAmbienteFilterId = null },
                                onSelectAmbiente = { amb ->
                                    selectedAmbienteFilterId = amb.id
                                    aparelhosSubMode = "EQUIPAMENTOS"
                                },
                                isDark = isDark,
                                isAcessoAtivo = client.acessoAtivo,
                                onEquipamentoClick = { equip ->
                                    selectedEquipamentoDetail = equip
                                },
                                onRequestChamadoForEquipamento = { equip ->
                                    if (!client.acessoAtivo) {
                                        showAcessoPendenteDialog = true
                                    } else {
                                        preselectedEquipamentoForChamado = equip
                                        showNewChamadoDialog = true
                                    }
                                }
                            )
                        }
                        ClientPortalTab.SERVICOS -> {
                            ClientServicosScreen(
                                client = client,
                                ordens = clientOrdens,
                                pmocs = clientPmocs,
                                equipamentos = clientEquipamentos,
                                ambientes = clientAmbientes,
                                tecnicos = tecnicos,
                                initialFilter = servicosSubFilter,
                                onFilterChange = { servicosSubFilter = it },
                                isDark = isDark,
                                isAcessoAtivo = client.acessoAtivo,
                                isTableView = isClientOsTableView,
                                onExportOrdemPdf = exportOsPdf,
                                onExportPmocPdf = exportPmocPdf,
                                onOrdemClick = { os -> selectedOrdemServicoDetail = os },
                                onRequestChamado = {
                                    if (!client.acessoAtivo) {
                                        showAcessoPendenteDialog = true
                                    } else {
                                        preselectedEquipamentoForChamado = null
                                        showNewChamadoDialog = true
                                    }
                                }
                            )
                        }
                        ClientPortalTab.SOLICITACOES -> {
                            ClientMinhasSolicitacoesScreen(
                                chamados = clientChamados,
                                equipamentos = clientEquipamentos,
                                ambientes = clientAmbientes,
                                selectedChamadoId = selectedClientChamadoId,
                                onSelectChamadoId = { selectedClientChamadoId = it },
                                isDark = isDark,
                                isAcessoAtivo = client.acessoAtivo,
                                onRequestChamado = {
                                    if (!client.acessoAtivo) {
                                        showAcessoPendenteDialog = true
                                    } else {
                                        preselectedEquipamentoForChamado = null
                                        showNewChamadoDialog = true
                                    }
                                }
                            )
                        }
                        ClientPortalTab.PERFIL -> {
                            ClientPerfilScreen(
                                client = client,
                                viewModel = viewModel,
                                isDark = isDark,
                                isDirectClientSession = isDirectClientSession,
                                onLogout = onBackToTestArea
                            )
                        }
                    }
                }
            }
        }

        // Modal de Documentos e OS / Garantias / Orçamentos / Notificações
        if (activeQuickModal != null) {
            ClientQuickAccessModalDialog(
                modalType = activeQuickModal!!,
                client = client,
                equipamentos = clientEquipamentos,
                ordens = clientOrdens,
                pmocs = clientPmocs,
                programas = clientProgramas,
                orcamentos = clientOrcamentos,
                isDark = isDark,
                onDismiss = { activeQuickModal = null },
                onExportOrdemPdf = exportOsPdf,
                onExportPmocPdf = exportPmocPdf
            )
        }
    }
}

/**
 * CABEÇALHO DA TELA INICIAL DO CLIENTE — IDÊNTICO AO PAINEL DO TÉCNICO ("Painel do Cliente")
 */
@Composable
fun ClientHomeDashboardHeader(
    isDark: Boolean = false,
    onNavigateToPerfil: () -> Unit
) {
    val homeHeaderView = LocalView.current
    if (!homeHeaderView.isInEditMode) {
        SideEffect {
            val window = (homeHeaderView.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                WindowCompat.getInsetsController(window, homeHeaderView).isAppearanceLightStatusBars = !isDark
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isDark) Color(0xFF0B0F19) else MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "BRIZZA APP PRO",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Painel do Cliente",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF161E2E) else MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF243249) else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            CircleShape
                        )
                        .clickable { onNavigateToPerfil() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Perfil",
                        tint = if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * CABEÇALHO DAS DEMAIS TELAS DA ÁREA DO CLIENTE — MOSTRA O TÍTULO DA TELA E BOTÃO DE VOLTAR
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientStandardAppHeader(
    title: String,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    HeaderModel8ElegantBlueGradient(
        title = title,
        applyStatusBarPadding = true,
        showBackButton = showBackButton,
        onBackClick = onBack,
        actions = actions
    )
}

/**
 * TELA INICIAL (HOME DASHBOARD) DA ÁREA DO CLIENTE — SEGUINDO FIELMENTE A IMAGEM ENVIADA
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientHomeDashboardScreen(
    client: Cliente,
    ambientes: List<Ambiente>,
    equipamentos: List<Equipamento>,
    ordens: List<OrdemServico>,
    pmocs: List<PmocReport>,
    programas: List<ProgramaPreventivo>,
    orcamentos: List<Orcamento>,
    chamados: List<ChamadoCliente> = emptyList(),
    isDark: Boolean,
    onClickEquipamentosCard: () -> Unit,
    onClickServicosRealizadosCard: () -> Unit,
    onClickManutencoesRecomendadasCard: () -> Unit,
    onClickSolicitacoesAndamentoCard: () -> Unit,
    onClickSolicitarAtendimento: () -> Unit,
    onQuickMeusEquipamentos: () -> Unit,
    onQuickOrdensServicos: () -> Unit,
    onQuickMinhasSolicitacoes: () -> Unit,
    onQuickDocumentos: () -> Unit,
    onQuickTecnicoInfo: () -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val pullToRefreshState = rememberPullToRefreshState()
    val firstName = remember(client.nome) {
        client.nome.trim().split(" ").firstOrNull()?.ifBlank { "Cliente" } ?: "Cliente"
    }

    val equipamentosCount = equipamentos.size
    val servicosRealizadosCount = remember(ordens) {
        ordens.count {
            it.status.equals("Concluída", ignoreCase = true) ||
                    it.status.equals("Concluído", ignoreCase = true) ||
                    it.status.equals("Concluido", ignoreCase = true)
        }
    }
    val solicitacoesAndamentoCount = remember(chamados) {
        chamados.count {
            it.status.equals("SOLICITADO", ignoreCase = true) ||
                    it.status.equals("ABERTO", ignoreCase = true) ||
                    it.status.equals("PENDENTE", ignoreCase = true)
        }
    }
    val manutencoesRecomendadasCount = remember(ordens) {
        ordens.count {
            it.status.equals("Aberta", ignoreCase = true) ||
                    it.status.equals("Em Andamento", ignoreCase = true) ||
                    it.status.equals("Pendente", ignoreCase = true) ||
                    it.status.equals("Programada", ignoreCase = true)
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullToRefreshState,
        indicator = {
            if (isRefreshing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF0189FB),
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
        // 1. SAUDAÇÃO: "Olá, Carlos!" + Subtítulo
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        style = SpanStyle(
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append("Olá, ")
                    }
                    withStyle(
                        style = SpanStyle(
                            color = if (isDark) Color(0xFF38BDF8) else Color(0xFF1E56C5),
                            fontWeight = FontWeight.ExtraBold
                        )
                    ) {
                        append("$firstName!")
                    }
                },
                fontSize = 28.sp,
                lineHeight = 34.sp
            )
        }

        // 2. GRID 2x2 DE CARDS DE RESUMO MODERNOS E ELEGANTES (SEM QUEBRA DE TEXTO)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Equipamentos (Azul suave)
                ClientModernSummaryCard(
                    count = equipamentosCount,
                    label = "Equipamentos",
                    icon = Icons.Default.Air,
                    accentColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF2563EB),
                    bgColor = if (isDark) Color(0xFF161E2E) else Color(0xFFF0F6FE),
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_resumo_equipamentos"),
                    onClick = onClickEquipamentosCard
                )

                // Card 2: Serviços realizados (Verde suave)
                ClientModernSummaryCard(
                    count = servicosRealizadosCount,
                    label = "Serviços realizados",
                    icon = Icons.Default.FactCheck,
                    accentColor = if (isDark) Color(0xFF34D399) else Color(0xFF16A34A),
                    bgColor = if (isDark) Color(0xFF161E2E) else Color(0xFFF0FDF4),
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_resumo_servicos"),
                    onClick = onClickServicosRealizadosCard
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 3: Manutenções recomendadas (Âmbar suave)
                ClientModernSummaryCard(
                    count = manutencoesRecomendadasCount,
                    label = "Manutenções\nrecomendadas",
                    icon = Icons.Default.DateRange,
                    accentColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                    bgColor = if (isDark) Color(0xFF161E2E) else Color(0xFFFFFBEB),
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_resumo_manutencoes"),
                    onClick = onClickManutencoesRecomendadasCard
                )

                // Card 4: Solicitações em andamento (Roxo/Lilás suave)
                ClientModernSummaryCard(
                    count = solicitacoesAndamentoCount,
                    label = "Solicitações\nem andamento",
                    icon = Icons.Default.Build,
                    accentColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                    bgColor = if (isDark) Color(0xFF161E2E) else Color(0xFFF5F3FF),
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_resumo_solicitacoes"),
                    onClick = onClickSolicitacoesAndamentoCard
                )
            }
        }

        // 3. BOTÃO PRINCIPAL AZUL: "Solicitar atendimento" (Menor e bordas menos redondas)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = RoundedCornerShape(14.dp),
                    spotColor = Color(0xFF1E40AF).copy(alpha = 0.25f)
                )
                .clip(RoundedCornerShape(14.dp))
                .clickable { onClickSolicitarAtendimento() }
                .testTag("btn_solicitar_atendimento"),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF1E56C5),
                                Color(0xFF2563EB),
                                Color(0xFF1D4ED8)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Handyman,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(Color.White.copy(alpha = 0.35f))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Solicitar atendimento",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. SEÇÃO: "Acesso rápido" (GRID 3x2)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Acesso rápido",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) Color.White else Color(0xFF0F172A)
            )

            // Linha 1 de Acesso Rápido
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClientQuickAccessTile(
                    title = "Meus\nequipamentos",
                    icon = Icons.Default.Air,
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    onClick = onQuickMeusEquipamentos
                )
                ClientQuickAccessTile(
                    title = "Ordens de\nserviços",
                    icon = Icons.Default.Assignment,
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    onClick = onQuickOrdensServicos
                )
                ClientQuickAccessTile(
                    title = "Minhas\nsolicitações",
                    icon = Icons.Default.SupportAgent,
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    onClick = onQuickMinhasSolicitacoes
                )
            }

            // Linha 2 de Acesso Rápido
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClientQuickAccessTile(
                    title = "Documentos",
                    icon = Icons.Default.FolderShared,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("client_home_documentos_tile"),
                    enabled = true,
                    onClick = onQuickDocumentos
                )
                ClientQuickAccessTile(
                    title = "Meu\nTécnico",
                    icon = Icons.Default.Engineering,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("client_home_tecnico_tile"),
                    enabled = true,
                    onClick = onQuickTecnicoInfo
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
}

/**
 * CARD DE RESUMO REFORMULADO: MODERNO, ELEGANTE E COM LAYOUT FLUIDO SEM QUEBRA DE TEXTO
 */
@Composable
fun ClientModernSummaryCard(
    count: Int,
    label: String,
    icon: ImageVector,
    accentColor: Color,
    bgColor: Color,
    isDark: Boolean = MaterialTheme.colorScheme.background == Color(0xFF0B0F19),
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF161E2E) else bgColor,
        border = BorderStroke(
            1.dp,
            if (isDark) accentColor.copy(alpha = 0.28f) else accentColor.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isDark) accentColor.copy(alpha = 0.06f) else Color.Transparent
                )
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) accentColor.copy(alpha = 0.18f) else accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Default.ArrowForwardIos,
                    contentDescription = null,
                    tint = if (isDark) accentColor.copy(alpha = 0.65f) else accentColor.copy(alpha = 0.35f),
                    modifier = Modifier.size(11.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$count",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) Color.White else Color(0xFF0F172A),
                    lineHeight = 27.sp
                )
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF475569),
                    lineHeight = 15.sp,
                    maxLines = 2
                )
            }
        }
    }
}

/**
 * TILE DE ACESSO RÁPIDO (GRID 3x2) COM BORDAS CINZA CLARO FINAS
 */
@Composable
fun ClientQuickAccessTile(
    title: String,
    icon: ImageVector,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val alpha = if (enabled) 1f else 0.45f
    Surface(
        modifier = modifier
            .height(98.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) {
            if (enabled) Color(0xFF161E2E) else Color(0xFF111827)
        } else {
            if (enabled) Color.White else Color(0xFFF1F5F9)
        },
        border = BorderStroke(
            1.dp,
            if (isDark) {
                if (enabled) Color(0xFF243249) else Color(0xFF1E293B)
            } else {
                Color(0xFFE2E8F0).copy(alpha = alpha)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isDark) {
                    if (enabled) Color(0xFF38BDF8) else Color(0xFF475569)
                } else {
                    Color(0xFF2563EB).copy(alpha = alpha)
                },
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) {
                    if (enabled) Color(0xFFF1F5F9) else Color(0xFF64748B)
                } else {
                    Color(0xFF1E293B).copy(alpha = alpha)
                },
                textAlign = TextAlign.Center,
                lineHeight = 14.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!enabled) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Em breve",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF64748B) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

/**
 * BARRA INFERIOR DE 5 ABAS (Início, Aparelhos, Serviços, Agenda, Perfil)
 */
@Composable
fun ClientPortalBottomNavBar(
    currentTab: ClientPortalTab,
    onTabSelected: (ClientPortalTab) -> Unit,
    isDark: Boolean
) {
    Surface(
        color = if (isDark) Color(0xFF161E2E) else Color.White,
        shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(68.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClientBottomBarItem(
                label = "Início",
                icon = Icons.Default.Home,
                selected = currentTab == ClientPortalTab.INICIO,
                isDark = isDark,
                onClick = { onTabSelected(ClientPortalTab.INICIO) }
            )
            ClientBottomBarItem(
                label = "Aparelhos",
                icon = Icons.Default.Air,
                selected = currentTab == ClientPortalTab.APARELHOS,
                isDark = isDark,
                onClick = { onTabSelected(ClientPortalTab.APARELHOS) }
            )
            ClientBottomBarItem(
                label = "Serviços",
                icon = Icons.Default.Assignment,
                selected = currentTab == ClientPortalTab.SERVICOS,
                isDark = isDark,
                onClick = { onTabSelected(ClientPortalTab.SERVICOS) }
            )
            ClientBottomBarItem(
                label = "Solicitações",
                icon = Icons.Default.SupportAgent,
                selected = currentTab == ClientPortalTab.SOLICITACOES,
                isDark = isDark,
                onClick = { onTabSelected(ClientPortalTab.SOLICITACOES) }
            )
            ClientBottomBarItem(
                label = "Perfil",
                icon = Icons.Default.PersonOutline,
                selected = currentTab == ClientPortalTab.PERFIL,
                isDark = isDark,
                onClick = { onTabSelected(ClientPortalTab.PERFIL) }
            )
        }
    }
}

@Composable
fun RowScope.ClientBottomBarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val activeColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF2563EB)
    val inactiveColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeColor else inactiveColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeColor else inactiveColor,
                maxLines = 1
            )
        }
        // Barra indicadora inferior azul sob o item ativo (igual à imagem)
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(3.5.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(if (selected) activeColor else Color.Transparent)
        )
    }
}

/**
 * ABA 2: APARELHOS & AMBIENTES DO CLIENTE
 * No mesmo estilo do design da tela cliente da parte do técnico (com TabRow e cards idênticos)
 */
@Composable
fun ClientAparelhosAndAmbientesScreen(
    ambientes: List<Ambiente>,
    equipamentos: List<Equipamento>,
    subMode: String,
    onSubModeChange: (String) -> Unit,
    initialAmbienteFilterId: String?,
    onClearAmbienteFilter: () -> Unit,
    onSelectAmbiente: (Ambiente) -> Unit,
    isDark: Boolean,
    isAcessoAtivo: Boolean = false,
    onEquipamentoClick: (Equipamento) -> Unit,
    onRequestChamadoForEquipamento: (Equipamento) -> Unit
) {
    val filteredEquipamentos = remember(equipamentos, initialAmbienteFilterId) {
        equipamentos.filter { equip ->
            initialAmbienteFilterId == null || equip.ambienteId == initialAmbienteFilterId
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // TabRow: Ambientes e Máquinas idêntico à tela do técnico
        val selectedTabIndex = if (subMode == "AMBIENTES") 0 else 1
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = Color(0xFF0189FB)
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { onSubModeChange("AMBIENTES") },
                text = { Text("Ambientes (${ambientes.size})") }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { onSubModeChange("EQUIPAMENTOS") },
                text = { Text("Máquinas (${equipamentos.size})") }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(16.dp)
        ) {
            if (subMode == "AMBIENTES") {
                // LISTA DE AMBIENTES (Cards no mesmo estilo da tela do técnico)
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ambientes Cadastrados",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (ambientes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HomeWork,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (!isAcessoAtivo || ambientes.isEmpty()) {
                                        "Nenhum ambiente cadastrado. Eles aparecerão aqui assim que seu acesso estiver vinculado a um técnico. 😊"
                                    } else {
                                        "Nenhum ambiente cadastrado."
                                    },
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ambientes) { ambiente ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectAmbiente(ambiente) },
                                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDark) Color(0xFF161E2E) else MaterialTheme.colorScheme.surface
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.HomeWork,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(end = 12.dp)
                                                    .size(24.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = ambiente.nome,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Área: ${ambiente.areaM2} m² | Carga: ${ambiente.cargaTermicaBtu} BTU/h",
                                                    fontSize = 12.sp,
                                                    color = if (isDark) Color(0xFF94A3B8) else Color.Gray
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Ver Detalhes",
                                            tint = Color.Gray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // LISTA DE MÁQUINAS (Cards no mesmo estilo da tela do técnico, sem busca e sem filtros)
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Máquinas do Cliente",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Indicador de filtro ativo por ambiente (caso tenha clicado em um ambiente específico)
                    if (initialAmbienteFilterId != null) {
                        val ambName = ambientes.find { it.id == initialAmbienteFilterId }?.nome ?: "Ambiente"
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HomeWork,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ambiente: $ambName",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(onClick = onClearAmbienteFilter, modifier = Modifier.size(20.dp)) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Limpar filtro",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (filteredEquipamentos.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DevicesOther,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (!isAcessoAtivo || filteredEquipamentos.isEmpty()) {
                                        "Nenhum equipamento encontrado. Assim que seu cadastro estiver vinculado a um técnico, seus equipamentos aparecerão aqui. 😊"
                                    } else {
                                        "Nenhum equipamento registrado."
                                    },
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredEquipamentos) { equipamento ->
                                val localAmbNome = if (equipamento.ambienteId.isBlank()) {
                                    "Sem ambiente"
                                } else {
                                    ambientes.find { it.id == equipamento.ambienteId }?.nome ?: "Sem ambiente"
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEquipamentoClick(equipamento) },
                                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDark) Color(0xFF161E2E) else MaterialTheme.colorScheme.surface
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${equipamento.marca} • ${equipamento.capacidadeBtu} BTU/h",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = equipamento.tag,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                                Text(
                                                    text = "Gás: ${if (equipamento.fluidoRefrigerante.isNotBlank()) equipamento.fluidoRefrigerante else "R-410A"}",
                                                    fontSize = 12.sp,
                                                    color = if (isDark) Color(0xFF94A3B8) else Color.Gray
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Local: $localAmbNome",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        // Status Badge idêntico ao da tela do técnico
                                        val badgeColor = when (equipamento.status.lowercase()) {
                                            "ativo" -> (if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)) to (if (isDark) Color(0xFF34D399) else Color(0xFF047857))
                                            "inativo" -> (if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)) to (if (isDark) Color(0xFF94A3B8) else Color(0xFF0F172A))
                                            "manutenção", "manutencao" -> (if (isDark) Color(0xFF451A03) else Color(0xFFFEF7E0)) to (if (isDark) Color(0xFFFBBF24) else Color(0xFF92400E))
                                            else -> (if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)) to (if (isDark) Color(0xFF34D399) else Color(0xFF047857))
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(badgeColor.first)
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(badgeColor.second)
                                                )
                                                Text(
                                                    text = equipamento.status.uppercase(),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeColor.second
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
}

/**
 * ABA 3: ORDENS DE SERVIÇO DO CLIENTE (MESMO DESIGN DA TELA DE ORDENS DE SERVIÇO DA ÁREA DE TÉCNICOS)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientServicosScreen(
    client: Cliente,
    ordens: List<OrdemServico>,
    pmocs: List<PmocReport>,
    equipamentos: List<Equipamento>,
    ambientes: List<Ambiente>,
    tecnicos: List<Tecnico>,
    initialFilter: String,
    onFilterChange: (String) -> Unit,
    isDark: Boolean,
    isAcessoAtivo: Boolean = false,
    isTableView: Boolean = false,
    onExportOrdemPdf: (OrdemServico) -> Unit,
    onExportPmocPdf: (PmocReport) -> Unit,
    onOrdemClick: (OrdemServico) -> Unit = {},
    onRequestChamado: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var isFilterExpanded by remember { mutableStateOf(false) }
    var selectedTypeFilter by remember { mutableStateOf("Todos") }
    var selectedStatusFilter by remember(initialFilter) {
        mutableStateOf(
            when (initialFilter) {
                "REALIZADOS" -> "Concluída"
                "ANDAMENTO" -> "Em Andamento"
                else -> "Todos"
            }
        )
    }

    val statusFilters = listOf("Todos", "Aberta", "Programada", "Em Andamento", "Pendente", "Concluída", "Cancelada")
    val typeFilters = listOf("Todos", "Corretiva", "Preventiva", "Instalação")

    val hasActiveFilters = selectedStatusFilter != "Todos" || selectedTypeFilter != "Todos"

    val filteredOrdens = remember(ordens, searchQuery, selectedStatusFilter, selectedTypeFilter, equipamentos, ambientes, tecnicos) {
        ordens.filter { os ->
            val equip = equipamentos.find { it.id == os.equipamentoId }
            val amb = ambientes.find { it.id == equip?.ambienteId }
            val tec = tecnicos.find { it.id == os.tecnicoId }

            val matchesSearch = searchQuery.isBlank() ||
                    os.numeroOrdem.contains(searchQuery, ignoreCase = true) ||
                    os.tipoServico.contains(searchQuery, ignoreCase = true) ||
                    os.atividadeEspecifica.contains(searchQuery, ignoreCase = true) ||
                    os.descricao.contains(searchQuery, ignoreCase = true) ||
                    (equip?.tag?.contains(searchQuery, ignoreCase = true) == true) ||
                    (equip?.marca?.contains(searchQuery, ignoreCase = true) == true) ||
                    (amb?.nome?.contains(searchQuery, ignoreCase = true) == true) ||
                    (tec?.nome?.contains(searchQuery, ignoreCase = true) == true)

            val matchesStatus = when (selectedStatusFilter) {
                "Todos" -> true
                "Concluída" -> os.status.equals("Concluída", true) || os.status.equals("Concluído", true) || os.status.equals("Concluido", true)
                "Em Andamento" -> if (initialFilter == "ANDAMENTO") {
                    !os.status.equals("Concluída", true) && !os.status.equals("Concluído", true) && !os.status.equals("Cancelada", true)
                } else {
                    os.status.equals("Em Andamento", true)
                }
                else -> os.status.equals(selectedStatusFilter, ignoreCase = true)
            }

            val matchesType = selectedTypeFilter == "Todos" || os.tipoServico.equals(selectedTypeFilter, ignoreCase = true)

            matchesSearch && matchesStatus && matchesType
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Barra de Pesquisa + Botão de Filtro (Idêntico à tela de Ordens de Serviço do técnico)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Pesquise OS, máquina ou ambiente", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0),
                        focusedContainerColor = if (isDark) Color(0xFF161E2E) else Color.White,
                        unfocusedContainerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    )
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isFilterExpanded || hasActiveFilters) MaterialTheme.colorScheme.primaryContainer else (if (isDark) Color(0xFF161E2E) else Color.White),
                    border = BorderStroke(1.dp, if (isFilterExpanded || hasActiveFilters) MaterialTheme.colorScheme.primary else (if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))),
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { isFilterExpanded = !isFilterExpanded }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filtros",
                            tint = if (isFilterExpanded || hasActiveFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Painel de Filtros Expansível (Idêntico à tela de Ordens de Serviço do técnico)
            AnimatedVisibility(
                visible = isFilterExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Filtrar por Status:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (hasActiveFilters) {
                                Text(
                                    text = "Limpar Filtros",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.clickable {
                                        selectedStatusFilter = "Todos"
                                        selectedTypeFilter = "Todos"
                                        onFilterChange("TODOS")
                                    }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(statusFilters) { status ->
                                FilterChip(
                                    selected = selectedStatusFilter == status,
                                    onClick = {
                                        selectedStatusFilter = status
                                        onFilterChange("TODOS")
                                    },
                                    label = { Text(status, fontSize = 12.sp) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        Text("Filtrar por Tipo de Serviço:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(typeFilters) { type ->
                                FilterChip(
                                    selected = selectedTypeFilter == type,
                                    onClick = { selectedTypeFilter = type },
                                    label = { Text(type, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredOrdens.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assignment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (!isAcessoAtivo || filteredOrdens.isEmpty()) {
                                "Nenhum serviço disponível no momento. Assim que seu vínculo com um técnico for realizado, suas informações aparecerão aqui. 😊"
                            } else {
                                "Nenhuma Ordem de Serviço encontrada."
                            },
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredOrdens, key = { it.id }) { os ->
                        val equipamento = equipamentos.find { it.id == os.equipamentoId }
                        val ambiente = ambientes.find { it.id == equipamento?.ambienteId }
                        val tecnico = tecnicos.find { it.id == os.tecnicoId }

                        val statusIndicatorColor = when (os.status.lowercase()) {
                            "aberta" -> Color(0xFF0189FB)
                            "programada" -> Color(0xFF8B5CF6)
                            "em andamento", "pendente" -> Color(0xFFF59E0B)
                            "concluída", "concluído", "concluido" -> Color(0xFF10B981)
                            else -> Color(0xFF64748B)
                        }

                        if (isTableView) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOrdemClick(os) },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(statusIndicatorColor)
                                        )
                                        Text(
                                            text = "#${os.numeroOrdem.ifEmpty { os.id.take(4).uppercase() }}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    val btuVal = equipamento?.capacidadeBtu ?: 0
                                    val btuText = if (btuVal > 0) " $btuVal" else ""
                                    val equipText = if (equipamento != null) "${equipamento.marca}$btuText" else "Sem Equipamento"

                                    Text(
                                        text = equipText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        } else {
                            val statusColors = when (os.status.lowercase()) {
                                "concluída", "concluído", "concluido" -> listOf(Color(0xFF388E3C), Color(0xFF4CAF50))
                                "em andamento" -> listOf(Color(0xFFF57C00), Color(0xFFFF9800))
                                "pendente" -> listOf(Color(0xFFD32F2F), Color(0xFFF44336))
                                "programada" -> listOf(Color(0xFF7B1FA2), Color(0xFF9C27B0))
                                else -> listOf(Color(0xFF0189FB), Color(0xFF2FA4FF))
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOrdemClick(os) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    // Barra lateral colorida de acordo com o status
                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .fillMaxHeight()
                                            .background(Brush.verticalGradient(statusColors))
                                    )

                                    Column(
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .weight(1f)
                                    ) {
                                        // LINHA 1: Tipo de Serviço e Status
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val cleanTipo = when {
                                                os.tipoServico.uppercase() == "PROGRAMADA" -> "Programada"
                                                os.tipoServico.contains(" - ") -> os.tipoServico.substringBefore(" - ").trim()
                                                os.tipoServico.contains(" • ") -> os.tipoServico.substringBefore(" • ").trim()
                                                else -> os.tipoServico.trim()
                                            }
                                            Text(
                                                text = cleanTipo,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                lineHeight = 16.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp)
                                            )

                                            StatusBadge(status = os.status)
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        // LINHA 2: Apenas OS
                                        Text(
                                            text = "OS: #${os.numeroOrdem.ifEmpty { os.id.take(4).uppercase() }}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            lineHeight = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        Spacer(modifier = Modifier.height(1.dp))

                                        // LINHA 3: Máquina e Ambiente
                                        Text(
                                            text = if (equipamento != null) {
                                                "${equipamento.marca} ${equipamento.capacidadeBtu} BTU/h${if (ambiente != null) " • ${ambiente.nome}" else ""}"
                                            } else {
                                                "Máquina não especificada"
                                            },
                                            fontSize = 11.5.sp,
                                            lineHeight = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )

                                        // LINHA 4: Data e Técnico
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val isCompleted = os.status.equals("Concluída", ignoreCase = true) ||
                                                    os.status.equals("Concluído", ignoreCase = true) ||
                                                    os.status.equals("Concluido", ignoreCase = true)
                                            val dateLabel = if (isCompleted) "Fim:" else "Visita:"
                                            val dateValue = if (isCompleted) {
                                                os.dataAgendada.ifEmpty { os.dataChamado.ifEmpty { "A definir" } }
                                            } else {
                                                os.dataChamado.ifEmpty { os.dataAgendada.ifEmpty { "A definir" } }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (isCompleted) Icons.Default.EventAvailable else Icons.Default.Event,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = if (isCompleted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "$dateLabel $dateValue",
                                                    fontSize = 11.sp,
                                                    lineHeight = 13.sp,
                                                    fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isCompleted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Handyman,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = tecnico?.nome ?: "A definir",
                                                    fontSize = 11.sp,
                                                    lineHeight = 13.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // FAB para Solicitar Atendimento (idêntico à tela de Ordens de Serviço)
        ExtendedFloatingActionButton(
            onClick = onRequestChamado,
            containerColor = Color(0xFF0189FB),
            contentColor = Color.White,
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Solicitar Atendimento", fontWeight = FontWeight.Bold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("client_new_os_fab")
        )
    }
}

/**
 * ABA 4: MINHAS SOLICITAÇÕES (MOSTRA TODAS AS SOLICITAÇÕES DO CLIENTE)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientMinhasSolicitacoesScreen(
    chamados: List<ChamadoCliente>,
    equipamentos: List<Equipamento>,
    ambientes: List<Ambiente>,
    selectedChamadoId: String?,
    onSelectChamadoId: (String?) -> Unit,
    isDark: Boolean,
    isAcessoAtivo: Boolean,
    onRequestChamado: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("TODAS") } // "TODAS", "PENDENTES", "ACEITAS", "RECUSADAS"
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }

    val selectedChamado = remember(chamados, selectedChamadoId) {
        chamados.find { it.id == selectedChamadoId }
    }

    val pendentesCount = remember(chamados) {
        chamados.count { it.status.equals("SOLICITADO", ignoreCase = true) }
    }
    val aceitasCount = remember(chamados) {
        chamados.count { it.status.equals("ACEITA", ignoreCase = true) }
    }
    val recusadasCount = remember(chamados) {
        chamados.count { it.status.equals("RECUSADA", ignoreCase = true) }
    }

    val filteredChamados = remember(chamados, selectedFilter) {
        chamados.filter { ch ->
            when (selectedFilter) {
                "PENDENTES" -> ch.status.equals("SOLICITADO", ignoreCase = true)
                "ACEITAS" -> ch.status.equals("ACEITA", ignoreCase = true)
                "RECUSADAS" -> ch.status.equals("RECUSADA", ignoreCase = true)
                else -> true
            }
        }
    }

    if (selectedChamado != null) {
        val chamado = selectedChamado
        val equipamento = equipamentos.find { it.id == chamado.equipamentoId }
        val ambiente = ambientes.find { it.id == chamado.ambienteId }
        val fotos = chamado.getFotos()
        val cardBg = if (isDark) Color(0xFF161E2E) else Color.White
        val borderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Cabeçalho Tipo e Status
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Tipo de Solicitação",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = chamado.tipo,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Status Atual",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        ChamadoStatusBadge(status = chamado.status)
                    }
                }
            }

            // 2. Equipamento e Ambiente
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Kitchen,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Equipamento e Ambiente",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF1F5F9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (equipamento != null) {
                                    "${equipamento.tag} • ${equipamento.marca} ${equipamento.modelo}".trim()
                                } else if (chamado.tipo.equals("Instalação", ignoreCase = true)) {
                                    "Instalação de novo equipamento"
                                } else {
                                    "Equipamento não especificado"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (equipamento != null) {
                                Text(
                                    text = "Capacidade: ${equipamento.capacidadeBtu} BTUs • Tipo: ${equipamento.tipo}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (ambiente != null) "Ambiente: ${ambiente.nome}" else "Ambiente não especificado",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (chamado.dataSolicitacao.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Solicitado em: ${chamado.dataSolicitacao}",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. Descrição e Observações
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Descrição da Solicitação",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = chamado.descricao.ifBlank { "Nenhuma descrição informada." },
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (chamado.obs.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Observações Adicionais",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = chamado.obs,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 4. Fotos Anexadas
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, borderColor)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Fotos Anexadas (${fotos.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (fotos.isNotEmpty()) {
                            Text(
                                text = "Toque para ampliar",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (fotos.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HideImage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Nenhuma foto foi anexada nesta solicitação.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            fotos.forEachIndexed { idx, url ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { previewPhotoUri = url }
                                ) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Foto ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Barra de Filtros com visual moderno e pílulas estilizadas
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    val filters = listOf(
                        Triple("PENDENTES", "Pendentes", pendentesCount),
                        Triple("ACEITAS", "Aceitas", aceitasCount),
                        Triple("RECUSADAS", "Recusadas", recusadasCount),
                        Triple("TODAS", "Todas", chamados.size)
                    )
                    items(filters) { (key, label, count) ->
                        val isSelected = selectedFilter == key
                        val accentColor = when (key) {
                            "PENDENTES" -> Color(0xFF0189FB)
                            "ACEITAS" -> Color(0xFF10B981)
                            "RECUSADAS" -> Color(0xFFEF4444)
                            else -> MaterialTheme.colorScheme.primary
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) {
                                accentColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                            } else {
                                if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.dp else 0.75.dp,
                                color = if (isSelected) accentColor else if (isDark) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedFilter = key }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                                )

                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        if (isDark) Color.White else accentColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
                                    modifier = Modifier.padding(start = 2.dp)
                                ) {
                                    Text(
                                        text = "$count",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!isAcessoAtivo || filteredChamados.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp, vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                modifier = Modifier.size(50.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (!isAcessoAtivo) {
                                    "Nenhuma solicitação disponível no momento. Assim que seu vínculo com um técnico for realizado, suas solicitações aparecerão aqui. 😊"
                                } else {
                                    "Você ainda não possui solicitações registradas neste filtro."
                                },
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 88.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredChamados, key = { it.id }) { chamado ->
                            val equipamento = equipamentos.find { it.id == chamado.equipamentoId }
                            val ambiente = ambientes.find { it.id == chamado.ambienteId }

                            val statusColors = when (chamado.status.uppercase()) {
                                "ACEITA" -> listOf(Color(0xFF10B981), Color(0xFF059669))
                                "RECUSADA" -> listOf(Color(0xFFEF4444), Color(0xFFDC2626))
                                else -> listOf(Color(0xFF0189FB), Color(0xFF2563EB))
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectChamadoId(chamado.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(Brush.verticalGradient(statusColors))
                                    )

                                    Column(
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                            .weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Linha 1: Tipo + Status
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = chamado.tipo,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }

                                            ChamadoStatusBadge(status = chamado.status)
                                        }

                                        // Linha 2: Equipamento e Ambiente + Setinha para a direita
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF1F5F9),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Default.Kitchen,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(12.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = if (equipamento != null) {
                                                                "${equipamento.tag} • ${equipamento.marca} (${equipamento.capacidadeBtu} BTUs)"
                                                            } else if (chamado.tipo.equals("Instalação", ignoreCase = true)) {
                                                                "Instalação de novo equipamento"
                                                            } else {
                                                                "Equipamento não especificado"
                                                            },
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }

                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Default.Place,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(11.dp),
                                                            tint = MaterialTheme.colorScheme.secondary
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = if (ambiente != null) "Ambiente: ${ambiente.nome}" else "Ambiente não especificado",
                                                            fontSize = 10.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }

                                            // Setinha discreta para a direita indicando toque para ver detalhes
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ChevronRight,
                                                    contentDescription = "Ver Detalhes",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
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

            ExtendedFloatingActionButton(
                onClick = onRequestChamado,
                containerColor = Color(0xFF0189FB),
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Solicitar Atendimento", fontWeight = FontWeight.Bold) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("client_new_solicitacao_fab")
            )
        }
    }

    if (!previewPhotoUri.isNullOrBlank()) {
        Dialog(onDismissRequest = { previewPhotoUri = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = Uri.parse(previewPhotoUri),
                        contentDescription = "Visualizar Foto",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp, max = 500.dp),
                        contentScale = ContentScale.Fit
                    )
                    IconButton(
                        onClick = { previewPhotoUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * TELA DE INFORMAÇÕES DO USUÁRIO RESPONSÁVEL (QUE CONCEDEU O ACESSO) E DA EMPRESA
 */
@Composable
fun ClientTecnicoInfoScreen(
    client: Cliente,
    compName: String,
    compCnpj: String,
    compPhone: String,
    compEmail: String,
    currentUserEmail: String,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isVinculado = client.acessoAtivo &&
            client.usuarioEmail.isNotBlank() &&
            !client.usuarioEmail.equals(currentUserEmail, ignoreCase = true)

    var remoteResponsavelNome by remember { mutableStateOf("") }
    var remoteResponsavelEmail by remember { mutableStateOf("") }
    var remoteEmpresaNome by remember { mutableStateOf("") }
    var remoteEmpresaCnpj by remember { mutableStateOf("") }
    var remoteEmpresaTelefone by remember { mutableStateOf("") }
    var remoteEmpresaEmail by remember { mutableStateOf("") }
    var remoteEmpresaSlogan by remember { mutableStateOf("") }

    LaunchedEffect(isVinculado, client.usuarioEmail) {
        if (isVinculado) {
            try {
                val remoteUser = SupabaseSyncClient.fetchUsuarioByEmail(client.usuarioEmail)
                if (remoteUser != null) {
                    if (remoteUser.nome.isNotBlank()) remoteResponsavelNome = remoteUser.nome
                    if (remoteUser.email.isNotBlank()) remoteResponsavelEmail = remoteUser.email
                }
            } catch (_: Exception) {}
            try {
                val remoteEmp = SupabaseSyncClient.fetchEmpresa(client.usuarioEmail)
                if (remoteEmp != null) {
                    if (remoteEmp.nome.isNotBlank()) remoteEmpresaNome = remoteEmp.nome
                    if (remoteEmp.cnpj.isNotBlank()) remoteEmpresaCnpj = remoteEmp.cnpj
                    if (remoteEmp.telefone.isNotBlank()) remoteEmpresaTelefone = remoteEmp.telefone
                    if (remoteEmp.email.isNotBlank()) remoteEmpresaEmail = remoteEmp.email
                    if (remoteEmp.slogan.isNotBlank()) remoteEmpresaSlogan = remoteEmp.slogan
                }
            } catch (_: Exception) {}
        }
    }

    val displayNomeResponsavel = remoteResponsavelNome
        .ifBlank { client.usuarioEmail.substringBefore("@") }

    val displayEmailResponsavel = remoteResponsavelEmail
        .ifBlank { client.usuarioEmail }

    val displayEmpresa = remoteEmpresaNome.ifBlank { compName }
    val displayCnpj = remoteEmpresaCnpj.ifBlank { compCnpj }
    val displayTelefone = remoteEmpresaTelefone.ifBlank { compPhone }
    val displayEmailEmpresa = remoteEmpresaEmail
        .ifBlank { compEmail }
        .ifBlank { displayEmailResponsavel }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            ClientStandardAppHeader(
                title = "Dados do Técnico",
                showBackButton = true,
                onBack = onBack
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        if (!client.acessoAtivo) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Engineering,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Técnico ainda não vinculado",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "As informações do técnico responsável só podem ser exibidas quando sua conta estiver vinculada a um profissional. Assim que o vínculo for realizado, os dados e o contato aparecerão aqui. 😊",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            val cardBg = if (isDark) Color(0xFF161E2E) else Color.White
            val borderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Card 1: Usuário Responsável (que concedeu o acesso)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Usuário Responsável",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "ACESSO LIBERADO",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF047857)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Responsável pelo Acesso",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = displayNomeResponsavel,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (displayEmailResponsavel.isNotBlank()) {
                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "E-mail do Usuário Responsável",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = displayEmailResponsavel,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Informações da Empresa
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Informações da Empresa",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Empresa Prestadora",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = displayEmpresa.ifBlank { "Não informada" },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (remoteEmpresaSlogan.isNotBlank()) {
                                    Text(
                                        text = remoteEmpresaSlogan,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (displayCnpj.isNotBlank()) {
                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("CNPJ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(displayCnpj, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        if (displayTelefone.isNotBlank()) {
                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Telefone / WhatsApp da Empresa", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(displayTelefone, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        if (displayEmailEmpresa.isNotBlank()) {
                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("E-mail da Empresa", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(displayEmailEmpresa, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                // Botão para Entrar em Contato
                Button(
                    onClick = {
                        val cleanPhone = displayTelefone.filter { it.isDigit() }
                        if (cleanPhone.isNotBlank()) {
                            val waUri = Uri.parse("https://wa.me/55$cleanPhone")
                            val intent = Intent(Intent.ACTION_VIEW, waUri)
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Telefone: $displayTelefone", Toast.LENGTH_LONG).show()
                                }
                            }
                        } else if (displayEmailEmpresa.isNotBlank()) {
                            try {
                                val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$displayEmailEmpresa"))
                                context.startActivity(emailIntent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "E-mail: $displayEmailEmpresa", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            Toast.makeText(context, "Nenhum telefone ou e-mail configurado pela empresa.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_entrar_em_contato_tecnico")
                ) {
                    Icon(
                        imageVector = if (displayTelefone.isNotBlank()) Icons.Default.Chat else Icons.Default.Email,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Entrar em Contato",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * ABA 5: PERFIL DO CLIENTE
 * Mesmo design da tela de perfil do técnico, com campos:
 * nome (com opção de editar), email, aparência do aplicativo, fale conosco, termos de uso e versão do aplicativo.
 */
@Composable
fun ClientPerfilScreen(
    client: Cliente,
    viewModel: ClimaGestViewModel,
    isDark: Boolean,
    isDirectClientSession: Boolean = false,
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val currentUserName by viewModel.userName.collectAsStateWithLifecycle()
    val currentUserEmail by viewModel.userEmail.collectAsStateWithLifecycle()

    var showEditNameDialog by remember { mutableStateOf(false) }
    var editNameInput by remember { mutableStateOf("") }
    var showContactDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    val displayName = currentUserName.ifBlank { client.nome.ifBlank { "Cliente" } }
    val displayEmail = currentUserEmail.ifBlank { client.email.ifBlank { client.emailAcesso } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // 1. Identificação do Usuário: Card com gradiente, avatar com inicial, nome + botão editar, email
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (displayName.isNotEmpty()) displayName.take(1).uppercase() else "C",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            editNameInput = displayName
                            showEditNameDialog = true
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Alterar Nome",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (displayEmail.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = displayEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }
        }

        // 2. Seção: Suporte e Preferências
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(title = "PREFERÊNCIAS E INFORMAÇÕES")

            ProfileItemRow(
                icon = Icons.Default.Assignment,
                title = "Termos de Uso",
                subtitle = "Políticas de privacidade e conformidade LGPD",
                onClick = { showTermsDialog = true }
            )

            // Card da Versão do Aplicativo (mesmo design do técnico)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Versão do Aplicativo",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = com.priorizedev.brizza.BuildConfig.VERSION_NAME,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val isUpdateNeeded = remember(appConfig) {
                        val cfg = appConfig ?: return@remember false
                        val server = cfg.latestVersion
                        val installed = com.priorizedev.brizza.BuildConfig.VERSION_NAME
                        val cleanInst = installed.replace(Regex("[^0-9.]"), "").trim()
                        val cleanServ = server.replace(Regex("[^0-9.]"), "").trim()
                        if (cleanInst.isEmpty() || cleanServ.isEmpty() || cleanInst == cleanServ) return@remember false

                        val currentParts = cleanInst.split(".").map { it.toIntOrNull() ?: 0 }
                        val latestParts = cleanServ.split(".").map { it.toIntOrNull() ?: 0 }
                        val maxLength = maxOf(currentParts.size, latestParts.size)
                        var updateRequired = false
                        for (i in 0 until maxLength) {
                            val curr = currentParts.getOrElse(i) { 0 }
                            val lat = latestParts.getOrElse(i) { 0 }
                            if (lat > curr) {
                                updateRequired = true
                                break
                            }
                            if (curr > lat) break
                        }
                        updateRequired
                    }

                    if (isUpdateNeeded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NewReleases,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Atualização Disponível: v${appConfig?.latestVersion ?: ""}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (!appConfig?.changelog.isNullOrBlank()) {
                                        Text(
                                            text = appConfig?.changelog.orEmpty(),
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val downloadUrl = appConfig?.downloadUrl?.trim().orEmpty()
                                    if (downloadUrl.isNotBlank() && (downloadUrl.startsWith("http://") || downloadUrl.startsWith("https://"))) {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Não foi possível abrir o link: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.priorizedev.brizza"))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.priorizedev.brizza"))
                                            context.startActivity(intent)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Atualizar Aplicativo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 4. Seção: Sair da Conta (mesmo design do botão do perfil do técnico)
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { showExitConfirmDialog = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ExitToApp,
                contentDescription = "Sair"
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Sair da Conta",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
    }

    // Dialog: Alterar Nome
    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = {
                Text(
                    text = "Alterar Nome",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Digite seu novo nome para exibição:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = editNameInput,
                        onValueChange = { editNameInput = it },
                        label = { Text("Nome Completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newName = editNameInput.trim()
                        if (newName.isNotBlank()) {
                            viewModel.updateProfile(
                                name = newName,
                                email = displayEmail
                            )
                            if (client.id.isNotBlank()) {
                                viewModel.salvarCliente(client.copy(nome = newName, nomeCompleto = newName))
                            }
                            Toast.makeText(context, "Nome atualizado com sucesso!", Toast.LENGTH_SHORT).show()
                            showEditNameDialog = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancelar")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Fale Conosco removido para login de cliente


    // Dialog: Termos de Uso
    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = {
                Text(
                    text = "Termos de Uso e Privacidade",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier
                                .testTag("client_terms_online_link_card")
                                .clickable {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://appbrizza.com.br/termos-de-uso"))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Não foi possível abrir o link.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Launch,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Termos de Uso Online",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Clique para abrir no navegador",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }

                    Text(
                        text = "POLÍTICA DE PRIVACIDADE E TERMOS DE USO",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "1. INFORMAÇÕES GERAIS\n" +
                                "O Brizza é uma plataforma desenvolvida para gestão de serviços de climatização, facilitando a comunicação entre clientes e técnicos autorizados.\n\n" +
                                "2. DADOS COLETADOS\n" +
                                "Coletamos apenas informações necessárias para a prestação dos serviços: nome, e-mail e dados relativos aos aparelhos e chamados técnicos solicitados.\n\n" +
                                "3. SEGURANÇA E LGPD\n" +
                                "Seus dados são armazenados de forma segura e não são comercializados a terceiros em conformidade com a Lei Geral de Proteção de Dados (LGPD).\n\n" +
                                "4. CONTATO\n" +
                                "Para qualquer dúvida ou solicitação: priorizedev@gmail.com",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Entendido", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Dialog: Confirmação de Logout
    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = {
                Text(
                    text = "Encerrar Sessão?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Tem certeza que deseja sair da sua conta? Você precisará fazer login novamente para acessar seus dados.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Sair", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text("Cancelar")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

/**
 * MODAL PARA OS ITENS DE ACESSO RÁPIDO (Documentos e OS, Garantias, Orçamentos, Notificações)
 */
@Composable
fun ClientQuickAccessModalDialog(
    modalType: ClientQuickModal,
    client: Cliente,
    equipamentos: List<Equipamento>,
    ordens: List<OrdemServico>,
    pmocs: List<PmocReport>,
    programas: List<ProgramaPreventivo>,
    orcamentos: List<Orcamento>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onExportOrdemPdf: (OrdemServico) -> Unit,
    onExportPmocPdf: (PmocReport) -> Unit
) {
    val title = when (modalType) {
        ClientQuickModal.DOCUMENTOS_OS -> "Documentos, Laudos PMOC e O.S."
        ClientQuickModal.GARANTIAS -> "Garantias de Equipamentos e Serviços"
        ClientQuickModal.ORCAMENTOS -> "Meus Orçamentos"
        ClientQuickModal.NOTIFICACOES -> "Avisos e Notificações"
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDark) Color(0xFF161E2E) else Color.White
            ),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (modalType) {
                        ClientQuickModal.DOCUMENTOS_OS -> {
                            item {
                                Text("Laudos PMOC (${pmocs.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (pmocs.isEmpty()) {
                                item {
                                    Text("Nenhum laudo PMOC emitido ainda.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                items(pmocs) { pmoc ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("PMOC ${pmoc.numeroPmoc}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text("Referência: ${pmoc.mesRef}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            FilledTonalButton(
                                                onClick = { onExportPmocPdf(pmoc) },
                                                modifier = Modifier.height(32.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                            ) {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Ordens de Serviço (${ordens.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (ordens.isEmpty()) {
                                item {
                                    Text("Nenhuma O.S. disponível para download.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                items(ordens) { os ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("OS #${os.numeroOrdem} • ${os.tipoServico}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text("Status: ${os.status}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            FilledTonalButton(
                                                onClick = { onExportOrdemPdf(os) },
                                                modifier = Modifier.height(32.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                            ) {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ClientQuickModal.GARANTIAS -> {
                            if (equipamentos.isEmpty()) {
                                item {
                                    Text("Nenhum equipamento cadastrado para verificação de garantia.", fontSize = 12.5.sp)
                                }
                            } else {
                                items(equipamentos) { eq ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${eq.tag} • ${eq.marca} ${eq.modelo}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFF10B981).copy(alpha = 0.15f)
                                                ) {
                                                    Text(
                                                        text = "GARANTIA ATIVA",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF047857),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Instalação: ${eq.dataInstalacao.ifBlank { "Conforme nota fiscal / cadastro" }}",
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Cobertura técnica de 90 dias sobre serviços executados.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ClientQuickModal.ORCAMENTOS -> {
                            if (orcamentos.isEmpty()) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Nenhum orçamento pendente", fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "Quando a equipe técnica enviar um orçamento para aprovação, ele aparecerá aqui.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                items(orcamentos) { orc ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Orçamento #${orc.numeroOrcamento}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                                ClientOsStatusBadge(status = orc.status)
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = String.format(Locale.getDefault(), "Valor Total: R$ %.2f", orc.valorTotal),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            val visibleObs = com.priorizedev.brizza.util.OrcamentoAvulsoHelper.getVisibleObservacoes(orc)
                                            if (visibleObs.isNotBlank()) {
                                                Text(visibleObs, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ClientQuickModal.NOTIFICACOES -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF0F172A) else Color(0xFFEAF3FE),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF2563EB))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Você possui ${equipamentos.size} equipamento(s) monitorado(s) no seu painel Brizza Cliente.",
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            items(ordens.take(5)) { os ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Atualização de O.S. #${os.numeroOrdem}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("Status atual: ${os.status} • ${os.tipoServico}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
 * TELA DE LOGIN SIMULADO DO CLIENTE
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientSimulatedLoginScreen(
    isDark: Boolean,
    clientes: List<Cliente>,
    onClientSelected: (Cliente) -> Unit,
    onSeedDemoData: () -> Unit,
    onBackToSandbox: () -> Unit
) {
    var inputQuery by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun tryLoginWithInput() {
        val clean = inputQuery.trim()
        if (clean.isBlank()) {
            errorMessage = "Digite o CPF/CNPJ ou o código do cliente."
            return
        }

        val digitsOnly = clean.filter { it.isDigit() }

        val found = clientes.firstOrNull { c ->
            val cDocDigits = c.documento.filter { it.isDigit() }
            (digitsOnly.isNotBlank() && cDocDigits == digitsOnly) ||
                    c.documento.equals(clean, ignoreCase = true) ||
                    c.id.equals(clean, ignoreCase = true) ||
                    c.nome.contains(clean, ignoreCase = true)
        }

        if (found != null) {
            errorMessage = null
            onClientSelected(found)
        } else {
            errorMessage = "Cliente não encontrado para '$clean'. Utilize o código ou selecione abaixo."
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Portal do Cliente",
                applyStatusBarPadding = true,
                onBackClick = onBackToSandbox,
                actions = {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "SANDBOX",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Acesso Exclusivo do Cliente",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Simule o login do cliente por CPF/CNPJ ou selecione um cliente cadastrado para visualizar o novo Dashboard.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Identifique-se para acessar",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = inputQuery,
                        onValueChange = {
                            inputQuery = it
                            errorMessage = null
                        },
                        label = { Text("CPF, CNPJ ou Código do Cliente") },
                        placeholder = { Text("Ex: 12.345.678/0001-99 ou Nome") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (inputQuery.isNotBlank()) {
                                IconButton(onClick = { inputQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpar")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = errorMessage != null
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = { tryLoginWithInput() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Entrar no Painel do Cliente", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF161E2E).copy(alpha = 0.6f) else Color.White
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Acesso Rápido para Teste",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${clientes.size} cadastrado(s)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (clientes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Nenhum cliente cadastrado no banco de dados.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FilledTonalButton(
                                onClick = onSeedDemoData,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gerar Cliente e Equipamentos de Demonstração", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            clientes.take(6).forEach { client ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onClientSelected(client) },
                                    color = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = client.nome,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (client.documento.isNotBlank()) "Doc: ${client.documento}" else "ID: ${client.id}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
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
 * TELA DEDICADA: FICHA DO EQUIPAMENTO NA ÁREA DO CLIENTE
 * (Com o mesmo design da Ficha do Equipamento da área de técnicos)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientEquipamentoDetalhesScreen(
    equipamento: Equipamento,
    cliente: Cliente,
    ambiente: Ambiente?,
    ordens: List<OrdemServico>,
    tecnicos: List<Tecnico>,
    isDark: Boolean,
    onBack: () -> Unit,
    onExportOrdemPdf: (OrdemServico) -> Unit,
    onOrdemClick: ((OrdemServico) -> Unit)? = null,
    onRequestAtendimento: () -> Unit = {}
) {
    var specsExpanded by remember { mutableStateOf(true) }
    var locationExpanded by remember { mutableStateOf(true) }
    var obsExpanded by remember { mutableStateOf(true) }
    var expandedEtiquetaPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Ficha do Equipamento",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.SupportAgent,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Solicitar atendimento",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                },
                                onClick = {
                                    showMenu = false
                                    onRequestAtendimento()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // HIGHLIGHT CARD: Modern white card with Brand & BTUs side-by-side, TAG below, and Status on the right
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(22.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${equipamento.marca} ${equipamento.capacidadeBtu}",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "TAG: ${equipamento.tag}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = ambiente?.nome ?: "Ambiente não cadastrado",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Status Badge on the right side
                        val statusColors = when (equipamento.status.lowercase()) {
                            "ativo" -> Color(0xFF10B981) to Color(0xFFECFDF5)
                            "inativo" -> Color(0xFF64748B) to Color(0xFFF8FAFC)
                            "manutenção", "manutencao" -> Color(0xFFF59E0B) to Color(0xFFFFF3E0)
                            else -> Color(0xFF10B981) to Color(0xFFECFDF5)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColors.second)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(statusColors.first)
                                )
                                Text(
                                    text = equipamento.status.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColors.first
                                )
                            }
                        }
                    }
                }
            }

            // Section: Especificações Técnicas
            item {
                EquipamentoDetalhesSectionCard(
                    title = "ESPECIFICAÇÕES TÉCNICAS",
                    icon = Icons.Default.Description,
                    expanded = specsExpanded,
                    onToggle = { specsExpanded = !specsExpanded }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ModernSpecGridItem(
                                    label = "Modelo",
                                    value = equipamento.modelo.ifEmpty { "Não Informado" },
                                    icon = Icons.Default.Description,
                                    iconTint = Color(0xFF0189FB),
                                    iconBgColor = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                ModernSpecGridItem(
                                    label = "Tipo",
                                    value = equipamento.tipo,
                                    icon = Icons.Default.Dashboard,
                                    iconTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF0F172A),
                                    iconBgColor = if (isDark) Color(0xFF1E293B) else Color(0xFFEBF5FF)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ModernSpecGridItem(
                                    label = "Gás Refrigerante",
                                    value = equipamento.fluidoRefrigerante,
                                    icon = Icons.Default.Opacity,
                                    iconTint = Color(0xFF10B981),
                                    iconBgColor = if (isDark) Color(0xFF064E3B).copy(alpha = 0.4f) else Color(0xFFECFDF5)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                ModernSpecGridItem(
                                    label = "Ciclo",
                                    value = equipamento.ciclo,
                                    icon = Icons.Default.Sync,
                                    iconTint = Color(0xFFF59E0B),
                                    iconBgColor = if (isDark) Color(0xFF78350F).copy(alpha = 0.4f) else Color(0xFFFEF3C7)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ModernSpecGridItem(
                                    label = "Sistema",
                                    value = equipamento.sistema,
                                    icon = Icons.Default.Settings,
                                    iconTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    iconBgColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                val formattedTensao = if (equipamento.tensao.endsWith("V", ignoreCase = true)) equipamento.tensao else "${equipamento.tensao}V"
                                ModernSpecGridItem(
                                    label = "Tensão / Potência",
                                    value = "$formattedTensao / ${if (equipamento.potenciaW.isEmpty()) "N/I" else "${equipamento.potenciaW}W"}",
                                    icon = Icons.Default.Bolt,
                                    iconTint = Color(0xFF8B5CF6),
                                    iconBgColor = if (isDark) Color(0xFF581C87).copy(alpha = 0.4f) else Color(0xFFF3E8FF)
                                )
                            }
                        }
                    }
                }
            }

            // Section: Instalação & Localização
            item {
                EquipamentoDetalhesSectionCard(
                    title = "INSTALAÇÃO & LOCALIZAÇÃO",
                    icon = Icons.Default.LocationOn,
                    expanded = locationExpanded,
                    onToggle = { locationExpanded = !locationExpanded }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Item 1: Cliente
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Business,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cliente",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = cliente.nome.ifEmpty { "Não Informado" },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(
                            color = if (isDark) Color(0xFF243249) else Color(0xFFF1F5F9),
                            thickness = 1.dp
                        )

                        // Item 2: Ambiente
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ambiente",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ambiente?.nome ?: "Não Informado",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(
                            color = if (isDark) Color(0xFF243249) else Color(0xFFF1F5F9),
                            thickness = 1.dp
                        )

                        // Item 3: Data de Instalação
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Data de Instalação",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = equipamento.dataInstalacao.ifEmpty { "Não Registrada" },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            val fotosEquipamento = equipamento.getFotos()
            if (fotosEquipamento.isNotEmpty()) {
                item {
                    EquipamentoDetalhesFotosCard(
                        fotos = fotosEquipamento,
                        onViewPhoto = { label, uri ->
                            expandedEtiquetaPhoto = label to uri
                        },
                        onAddFotosClick = null
                    )
                }
            }

            // Section: Observações
            if (equipamento.observacoes.isNotEmpty()) {
                item {
                    EquipamentoDetalhesSectionCard(
                        title = "OBSERVAÇÕES",
                        icon = Icons.Default.Comment,
                        expanded = obsExpanded,
                        onToggle = { obsExpanded = !obsExpanded }
                    ) {
                        Text(
                            text = equipamento.observacoes,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Bottom Section: Histórico de Ordens de Serviço
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Histórico de Ordens de Serviço",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${ordens.size}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (ordens.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(16.dp)
                            ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Nenhuma Ordem de Serviço registrada para esta máquina.",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(ordens) { os ->
                    val statusColor = when (os.status) {
                        "Aberta" -> Color(0xFF0189FB)
                        "Programada" -> Color(0xFF8B5CF6)
                        "Em Andamento", "Em andamento", "Pendente" -> Color(0xFFF59E0B)
                        "Concluída", "Concluído", "Concluido" -> Color(0xFF10B981)
                        else -> Color(0xFF64748B)
                    }

                    val statusLabel = when (os.status) {
                        "Aberta" -> "Aberta"
                        "Programada" -> "Programada"
                        "Em Andamento", "Em andamento", "Pendente" -> "Pendente"
                        "Concluída", "Concluído", "Concluido" -> "Concluída"
                        else -> os.status
                    }

                    val tecnico = tecnicos.find { it.id == os.tecnicoId }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                if (onOrdemClick != null) onOrdemClick(os) else onExportOrdemPdf(os)
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            // Left colored stripe/border matching status
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .fillMaxHeight()
                                    .background(statusColor)
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val displayTipo = if (os.tipoServico.uppercase() == "PROGRAMADA") "Programada" else os.tipoServico
                                        val tipoColor = if (displayTipo == "Programada") Color(0xFF8B5CF6) else MaterialTheme.colorScheme.onSurface
                                        Text(
                                            text = displayTipo,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tipoColor
                                        )
                                        Text(
                                            text = "| ${os.dataAgendada}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = Color.Gray
                                        )
                                    }

                                    Text(
                                        text = "${equipamento.marca} ${equipamento.capacidadeBtu} BTU/h",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Téc:",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = tecnico?.nome ?: "Não Atribuído",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(statusColor)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    expandedEtiquetaPhoto?.let { (label, path) ->
        EtiquetaFullscreenViewerDialog(
            title = label,
            imageModel = path,
            onDismiss = { expandedEtiquetaPhoto = null }
        )
    }
}

/**
 * TELA DEDICADA (TELA TOTAL): SOLICITAR ATENDIMENTO
 * Mesmo design da tela de Nova Ordem de Serviço do técnico (OrdemFormScreen)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientSolicitarAtendimentoScreen(
    client: Cliente,
    equipamentos: List<Equipamento>,
    ambientes: List<Ambiente>,
    initialEquipamento: Equipamento?,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSubmitChamado: (
        equipamento: Equipamento?,
        tipoServico: String,
        descricao: String,
        obs: String,
        fotos: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val bgColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    val cardColor = if (isDark) Color(0xFF161E2E) else Color.White
    val borderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)

    val modernTextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = borderColor,
        focusedContainerColor = if (isDark) Color(0xFF0B0F19).copy(alpha = 0.5f) else Color(0xFFF8FAFC),
        unfocusedContainerColor = if (isDark) Color(0xFF0B0F19).copy(alpha = 0.5f) else Color(0xFFF8FAFC)
    )

    var selectedEquip by remember { mutableStateOf(initialEquipamento) }
    var equipExpanded by remember { mutableStateOf(false) }

    var tipoServico by remember { mutableStateOf("Corretiva") }
    var descricao by remember { mutableStateOf("") }
    var obs by remember { mutableStateOf("") }

    var fotosList by remember { mutableStateOf<List<String>>(emptyList()) }
    var activePhotoSlotIndex by remember { mutableStateOf<Int?>(null) }
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val savedPaths = uris.map { uri: Uri ->
                SupabaseSyncClient.copyUriToLocalCache(context, uri.toString())
            }
            val combined = (fotosList + savedPaths).distinct().take(10)
            fotosList = combined
        }
        activePhotoSlotIndex = null
    }

    val replacePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val slot = activePhotoSlotIndex
        if (uri != null && slot != null && slot in fotosList.indices) {
            val savedPath = SupabaseSyncClient.copyUriToLocalCache(context, uri.toString())
            val mutable = fotosList.toMutableList()
            mutable[slot] = savedPath
            fotosList = mutable
        }
        activePhotoSlotIndex = null
    }

    val requiresEquipment = tipoServico != "Instalação"

    val saveAction = {
        when {
            requiresEquipment && selectedEquip == null -> {
                Toast.makeText(context, "Selecione o equipamento para o atendimento.", Toast.LENGTH_SHORT).show()
            }
            descricao.isBlank() -> {
                Toast.makeText(context, "Descreva o serviço ou problema.", Toast.LENGTH_SHORT).show()
            }
            else -> {
                onSubmitChamado(
                    if (requiresEquipment) selectedEquip else null,
                    tipoServico,
                    descricao,
                    obs,
                    fotosList
                )
            }
        }
    }

    val formScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Solicitar Atendimento",
                applyStatusBarPadding = true,
                onBackClick = onDismiss,
                actions = {
                    HeaderSaveSquareButton(
                        onClick = { saveAction() },
                        containerColor = Color.White.copy(alpha = 0.16f),
                        borderColor = Color.White.copy(alpha = 0.28f),
                        sizeDp = 36.dp,
                        cornerRadiusDp = 10.dp
                    )
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { saveAction() },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("submit_solicitar_atendimento_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(paddingValues)
                .verticalScroll(formScrollState)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // CARD 1: IDENTIFICAÇÃO DO EQUIPAMENTO
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "IDENTIFICAÇÃO DO EQUIPAMENTO",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    // 1. Tipo de Serviço no início (Corretiva, Preventiva, Instalação)
                    Text(
                        text = "Tipo de Serviço *",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tipos = listOf("Corretiva", "Preventiva", "Instalação")
                        tipos.forEach { tipo ->
                            val isSelected = tipoServico == tipo
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                        } else {
                                            if (isDark) Color(0xFF0B0F19).copy(alpha = 0.5f) else Color(0xFFF8FAFC)
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else borderColor,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        tipoServico = tipo
                                        if (tipo == "Instalação") {
                                            selectedEquip = null
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = tipo,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 2. Seleção da Máquina / Equipamento (Exibido somente se for Corretiva ou Preventiva)
                    if (requiresEquipment) {
                        Text(
                            text = "Máquina / Equipamento *",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )

                        if (selectedEquip == null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        if (equipamentos.isEmpty()) {
                                            Toast.makeText(
                                                context,
                                                "Este cliente não possui equipamentos cadastrados.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            equipExpanded = true
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("select_equipamento_dropdown_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, borderColor),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Kitchen,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (equipamentos.isEmpty()) "Nenhuma máquina cadastrada" else "Selecionar máquina do cliente",
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = equipExpanded,
                                    onDismissRequest = { equipExpanded = false },
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    equipamentos.forEach { eq ->
                                        val eqAmbiente = ambientes.find { it.id == eq.ambienteId }
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${eq.tag} • ${eq.marca}${if (eqAmbiente != null) " (${eqAmbiente.nome})" else ""}",
                                                    fontWeight = FontWeight.Medium
                                                )
                                            },
                                            onClick = {
                                                selectedEquip = eq
                                                equipExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            val eqAmbiente = ambientes.find { it.id == selectedEquip!!.ambienteId }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${selectedEquip!!.tag} • ${selectedEquip!!.marca} (${selectedEquip!!.capacidadeBtu} BTUs)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (eqAmbiente != null) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Place,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Ambiente: ${eqAmbiente.nome}",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { selectedEquip = null },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remover máquina",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CARD 2: DETALHES DO SERVIÇO (DESCRIÇÃO DO SERVIÇO OU PROBLEMA, FOTOS, OBS)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "DETALHES DO SERVIÇO",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    // 1. Descrição do Serviço ou Problema
                    OutlinedTextField(
                        value = descricao,
                        onValueChange = { descricao = it },
                        label = { Text("Descrição do Serviço ou Problema *") },
                        placeholder = { Text("Descreva o serviço solicitado ou o problema apresentado pelo aparelho...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        delay(220)
                                        formScrollState.animateScrollTo((formScrollState.maxValue * 0.55f).toInt())
                                    }
                                }
                            },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernTextFieldColors
                    )

                    // 2. Fotos (Igual ao seletor de fotos da OrdemFormScreen)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fotos (${fotosList.size}/10)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                            if (fotosList.size < 10) {
                                Text(
                                    text = "+ Adicionar Fotos",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable {
                                        multiPhotoLauncher.launch("image/*")
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            fotosList.forEachIndexed { index, uriStr ->
                                DiagnosticPhotoFormCard(
                                    label = "Foto ${index + 1}",
                                    uri = uriStr,
                                    onAdd = {
                                        activePhotoSlotIndex = index
                                        replacePhotoLauncher.launch("image/*")
                                    },
                                    onClick = { previewPhotoUri = uriStr },
                                    onRemove = {
                                        val mutable = fotosList.toMutableList()
                                        mutable.removeAt(index)
                                        fotosList = mutable
                                    }
                                )
                            }

                            if (fotosList.size < 10) {
                                DiagnosticPhotoFormCard(
                                    label = "+ Foto",
                                    uri = "",
                                    onAdd = {
                                        multiPhotoLauncher.launch("image/*")
                                    },
                                    onClick = {},
                                    onRemove = {}
                                )
                            }
                        }
                    }

                    // 3. Obs (Observações)
                    OutlinedTextField(
                        value = obs,
                        onValueChange = { obs = it },
                        label = { Text("Obs") },
                        placeholder = { Text("Observações adicionais, melhor horário, informações de acesso...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        delay(220)
                                        formScrollState.animateScrollTo(formScrollState.maxValue)
                                    }
                                }
                            },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernTextFieldColors
                    )
                }
            }

            Spacer(modifier = Modifier.height(140.dp))
        }
    }

    // Preview da foto em tela cheia
    if (!previewPhotoUri.isNullOrBlank()) {
        Dialog(onDismissRequest = { previewPhotoUri = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = Uri.parse(previewPhotoUri),
                        contentDescription = "Visualizar Foto",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp, max = 480.dp),
                        contentScale = ContentScale.Fit
                    )
                    IconButton(
                        onClick = { previewPhotoUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ClientEquipStatusBadge(status: String) {
    val (bgColor, textColor) = when {
        status.equals("Ativo", ignoreCase = true) -> Pair(Color(0xFF10B981).copy(alpha = 0.15f), Color(0xFF047857))
        status.contains("Manuten", ignoreCase = true) -> Pair(Color(0xFFF59E0B).copy(alpha = 0.15f), Color(0xFFB45309))
        else -> Pair(Color(0xFF64748B).copy(alpha = 0.15f), Color(0xFF475569))
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = status.uppercase(),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ClientOsStatusBadge(status: String) {
    val (bgColor, textColor) = when (status.lowercase()) {
        "concluída", "concluido", "concluído" -> Pair(Color(0xFF10B981).copy(alpha = 0.15f), Color(0xFF047857))
        "aberta", "programada" -> Pair(Color(0xFF0189FB).copy(alpha = 0.15f), Color(0xFF0189FB))
        "pendente", "em andamento" -> Pair(Color(0xFFF59E0B).copy(alpha = 0.15f), Color(0xFFB45309))
        else -> Pair(Color(0xFF64748B).copy(alpha = 0.15f), Color(0xFF475569))
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = status.uppercase(),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ClientTechSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * TELA DE DETALHES COMPLETOS DA ORDEM DE SERVIÇO NA ÁREA DO CLIENTE
 * Exibe todas as informações da ordem (idêntica às informações do técnico),
 * mas sem as opções de alteração (somente leitura).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientOrdemServicoDetalhesScreen(
    ordem: OrdemServico,
    cliente: Cliente,
    equipamento: Equipamento?,
    ambiente: Ambiente?,
    tecnico: Tecnico?,
    isDark: Boolean,
    onBack: () -> Unit,
    onExportPdf: () -> Unit
) {
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }
    val pecasList = remember(ordem.pecasTrocadas) { deserializeSelectedPecas(ordem.pecasTrocadas) }
    val totalPecas = remember(pecasList) { pecasList.sumOf { it.preco * it.quantidade } }
    val fotos = remember(ordem) { ordem.getFotos() }

    val signatureBitmap = remember(ordem.assinaturaDigital) {
        val base64 = ordem.assinaturaDigital
        if (base64.isNullOrBlank()) null
        else {
            try {
                val cleaned = if (base64.contains(",")) base64.substringAfter(",") else base64
                val decodedBytes = android.util.Base64.decode(cleaned, android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }

    if (previewPhotoUri != null) {
        Dialog(onDismissRequest = { previewPhotoUri = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.95f))
                    .padding(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Foto do Atendimento",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { previewPhotoUri = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                        }
                    }
                    AsyncImage(
                        model = previewPhotoUri,
                        contentDescription = "Foto ampliada",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Ordem de Serviço",
                subtitle = "OS #${ordem.numeroOrdem.ifBlank { ordem.id.take(5).uppercase() }}",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = onExportPdf,
                        modifier = Modifier.testTag("btn_export_os_pdf")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Compartilhar PDF",
                            tint = Color.White
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. HEADER SUMMARY CARD: TIPO DE SERVIÇO & STATUS
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "TIPO DE SERVIÇO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val displayTipo = if (ordem.tipoServico.uppercase() == "PROGRAMADA") "Programada" else ordem.tipoServico
                            Text(
                                text = displayTipo,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (ordem.prioridade.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val prioColor = when (ordem.prioridade.lowercase()) {
                                    "alta" -> Color(0xFFEF4444)
                                    "média", "media" -> Color(0xFFF59E0B)
                                    else -> Color(0xFF10B981)
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = prioColor.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "Prioridade: ${ordem.prioridade}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = prioColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        StatusBadge(status = ordem.status)
                    }
                }
            }

            // 3. MÁQUINA / EQUIPAMENTO & AMBIENTE
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Kitchen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "EQUIPAMENTO & AMBIENTE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val btuText = when (val cap = equipamento?.capacidadeBtu) {
                            null, 0 -> ""
                            else -> " • ${String.format(Locale.getDefault(), "%,d BTU/h", cap).replace(",", ".")}"
                        }
                        Text(
                            text = "${equipamento?.marca ?: "Equipamento"}$btuText",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ambiente: ${ambiente?.nome ?: "Geral"}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(8.dp))

                        ClientTechSpecRow(label = "TAG / Identificador", value = equipamento?.tag?.ifBlank { "Sem Identificador" } ?: "Geral")
                        Spacer(modifier = Modifier.height(4.dp))
                        ClientTechSpecRow(label = "Modelo", value = equipamento?.modelo?.ifBlank { "Não informado" } ?: "Não informado")
                        Spacer(modifier = Modifier.height(4.dp))
                        ClientTechSpecRow(label = "Nº de Série", value = equipamento?.numeroSerie?.ifBlank { "Não informado" } ?: "Não informado")
                    }
                }
            }

            // 4. DETALHES DO ATENDIMENTO & DATAS
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DETALHES DO ATENDIMENTO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        if (ordem.atividadeEspecifica.isNotBlank()) {
                            Text(
                                text = "Atividade Específica",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = ordem.atividadeEspecifica,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Data do Chamado", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(ordem.dataChamado.ifBlank { "Não informada" }, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val isCompleted = ordem.status.equals("Concluída", true) || ordem.status.equals("Concluído", true)
                                Text(if (isCompleted) "Data de Conclusão" else "Data do Agendamento", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(ordem.dataAgendada.ifBlank { "A definir" }, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        if (tecnico != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Técnico Responsável", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(tecnico.nome, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Ocorrência / Sintoma Relatado", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = ordem.descricao.ifBlank { "Nenhum sintoma ou descrição detalhada registrada." },
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 19.sp
                        )

                        if (ordem.diagnosticoTecnico.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Diagnóstico Técnico", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = ordem.diagnosticoTecnico,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            // 5. MEDIÇÕES TÉCNICAS (se houver alguma medição registrada)
            val hasMeasurements = ordem.correnteEletrica.isNotBlank() || ordem.temperatura.isNotBlank() ||
                    ordem.pressaoGasAlta.isNotBlank() || ordem.pressaoGasBaixa.isNotBlank()
            if (hasMeasurements) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "MEDIÇÕES TÉCNICAS REALIZADAS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClientMeasurementBox(label = "Corrente", value = ordem.correnteEletrica, unit = "A", modifier = Modifier.weight(1f), isDark = isDark)
                                ClientMeasurementBox(label = "Temperatura", value = ordem.temperatura, unit = "ºC", modifier = Modifier.weight(1f), isDark = isDark)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClientMeasurementBox(label = "P. Alta", value = ordem.pressaoGasAlta, unit = "PSI", modifier = Modifier.weight(1f), isDark = isDark)
                                ClientMeasurementBox(label = "P. Baixa", value = ordem.pressaoGasBaixa, unit = "PSI", modifier = Modifier.weight(1f), isDark = isDark)
                            }
                        }
                    }
                }
            }

            // 6. PEÇAS UTILIZADAS E DETALHAMENTO FINANCEIRO
            if (pecasList.isNotEmpty() || ordem.valorServico > 0) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "PEÇAS & DETALHAMENTO FINANCEIRO",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            if (pecasList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                pecasList.forEach { peca ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(peca.nome, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                            val qtdStr = if (peca.quantidade % 1.0 == 0.0) peca.quantidade.toInt().toString() else peca.quantidade.toString()
                                            Text("$qtdStr ${peca.unidade} • ${peca.marca}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            String.format(Locale.getDefault(), "R$ %.2f", peca.preco * peca.quantidade),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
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
                                        Text("Valor do Atendimento:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(String.format(Locale.getDefault(), "R$ %.2f", ordem.valorServico), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (totalPecas > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Valor das Peças:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(String.format(Locale.getDefault(), "R$ %.2f", totalPecas), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("VALOR TOTAL:", fontSize = 13.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            String.format(Locale.getDefault(), "R$ %.2f", ordem.valorServico + totalPecas),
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
            }

            // 7. FOTOS DO ATENDIMENTO (se houver)
            if (fotos.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "FOTOS DO ATENDIMENTO (${fotos.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                fotos.forEachIndexed { index, uri ->
                                    Box(
                                        modifier = Modifier
                                            .width(72.dp)
                                            .height(94.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                            .clickable { previewPhotoUri = uri }
                                    ) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = "Foto ${index + 1}",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. ASSINATURA DIGITAL (se houver)
            if (signatureBitmap != null || ordem.assinaturaClienteNome.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF161E2E) else Color.White),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Draw,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ASSINATURA DIGITAL",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (signatureBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.foundation.Image(
                                        bitmap = signatureBitmap,
                                        contentDescription = "Assinatura Digital",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = "Assinado por: ${ordem.assinaturaClienteNome.ifBlank { cliente.nome }}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 9. BOTÃO DE EXPORTAR PDF
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Compartilhar Relatório / Baixar PDF",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun ClientMeasurementBox(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    isDark: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
            Text(
                text = if (value.isNotBlank()) "$value $unit" else "-",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (value.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

