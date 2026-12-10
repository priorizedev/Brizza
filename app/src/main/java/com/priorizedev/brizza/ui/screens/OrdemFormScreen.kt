package com.priorizedev.brizza.ui.screens

import androidx.compose.animation.animateContentSize
import android.app.DatePickerDialog
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Peca
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.ui.components.HeaderSaveSquareButton
import com.priorizedev.brizza.ui.components.NovoEquipamentoForm
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdemFormScreen(
    ordemId: String?,
    preselectedEquipamentoId: String?,
    preselectedDate: String? = null,
    chamadoClienteId: String? = null,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val todosEquipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val ambientes by viewModel.ambientesState.collectAsStateWithLifecycle()
    val chamados by viewModel.chamadosClientesState.collectAsStateWithLifecycle()

    // Loaded existing O.S. if present
    val existingOsState = remember(ordemId) {
        if (ordemId != null && ordemId.isNotBlank()) {
            viewModel.getOrdemServicoFlow(ordemId)
        } else {
            kotlinx.coroutines.flow.flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    var hasLoadedExisting by remember { mutableStateOf(false) }

    // Screen Form States
    var selectedCliente by remember { mutableStateOf<Cliente?>(null) }
    var selectedEquipamentos by remember { mutableStateOf<List<Equipamento>>(emptyList()) }
    var selectedTecnico by remember { mutableStateOf<Tecnico?>(null) }
    var tipoServico by remember { mutableStateOf("Corretiva") }
    var atividadeEspecifica by remember { mutableStateOf("") }
    var statusState by remember { mutableStateOf("Aberta") }
    var prioridadeState by remember { mutableStateOf("Média") }
    
    var dataChamado by remember { mutableStateOf(preselectedDate?.takeIf { it.isNotBlank() } ?: "") }
    var dataAgendada by remember { mutableStateOf(preselectedDate?.takeIf { it.isNotBlank() } ?: "") }
    var descricaoResumida by remember { mutableStateOf("") }
    var valorServico by remember { mutableStateOf("") }
    var descricaoCompleta by remember { mutableStateOf("") }

    // Medições Realizadas fields
    var measurementsExpanded by remember { mutableStateOf(false) }
    var pecasExpanded by remember { mutableStateOf(false) }
    var fotosExpanded by remember { mutableStateOf(false) }
    var descricoesExpanded by remember { mutableStateOf(false) }
    var valorServicosExpanded by remember { mutableStateOf(false) }
    var correnteEletrica by remember { mutableStateOf("") }
    var temperatura by remember { mutableStateOf("") }
    var pressaoGasAlta by remember { mutableStateOf("") }
    var pressaoGasBaixa by remember { mutableStateOf("") }

    // Photos state list (Up to 10 photos)
    var fotosList by remember { mutableStateOf<List<String>>(emptyList()) }

    var selectedPecas by remember { mutableStateOf<List<Peca>>(emptyList()) }

    // Dropdown open states
    var dropdownCliExpanded by remember { mutableStateOf(false) }
    var dropdownEqExpanded by remember { mutableStateOf(false) }
    var dropdownTecExpanded by remember { mutableStateOf(false) }
    var dropdownAtividadeExpanded by remember { mutableStateOf(false) }
    var showCadastroTecnico by remember { mutableStateOf(false) }
    var pendingAutoSelectTecnico by remember { mutableStateOf(false) }
    var showCadastroEquipamento by remember { mutableStateOf(false) }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val inputBorderColor = if (isDarkTheme) Color(0xFF2B3B54).copy(alpha = 0.78f) else Color(0xFFE2E8F0).copy(alpha = 0.85f)
    val inputBorderWidth = 0.6.dp
    val fieldCornerShape = RoundedCornerShape(8.dp)
    val chipCornerShape = RoundedCornerShape(6.dp)
    val inputContainerColor = if (isDarkTheme) Color(0xFF0F172A) else MaterialTheme.colorScheme.surface
    val lightGrayBorder = inputBorderColor
    val modernTextFieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = inputBorderColor,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = if (isDarkTheme) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedContainerColor = inputContainerColor,
        focusedContainerColor = inputContainerColor,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedPlaceholderColor = Color(0xFF64748B),
        focusedPlaceholderColor = Color(0xFF64748B),
        errorBorderColor = MaterialTheme.colorScheme.error,
        errorLabelColor = MaterialTheme.colorScheme.error,
        errorContainerColor = inputContainerColor
    )

    // Validation focus markers
    var showClienteError by remember { mutableStateOf(false) }
    var showEquipamentoError by remember { mutableStateOf(false) }
    var showTecnicoError by remember { mutableStateOf(false) }
    var showDataChamadoError by remember { mutableStateOf(false) }

    LaunchedEffect(tecnicos, showCadastroTecnico) {
        if (!showCadastroTecnico && pendingAutoSelectTecnico && selectedTecnico == null && tecnicos.isNotEmpty()) {
            selectedTecnico = tecnicos.lastOrNull()
            showTecnicoError = false
            pendingAutoSelectTecnico = false
        }
    }

    // Track active photo view expansions
    var expandedPhotoUri by remember { mutableStateOf<String?>(null) }
    var expandedPhotoLabel by remember { mutableStateOf("") }

    // Handle initial loading & pre-selection flow
    LaunchedEffect(existingOsState.value, clientes, todosEquipamentos, tecnicos, chamados) {
        val o = existingOsState.value
        if (o != null && !hasLoadedExisting) {
            selectedCliente = clientes.find { it.id == o.clienteId }
            selectedEquipamentos = listOfNotNull(todosEquipamentos.find { it.id == o.equipamentoId })
            selectedTecnico = tecnicos.find { it.id == o.tecnicoId }
            tipoServico = o.tipoServico
            atividadeEspecifica = o.atividadeEspecifica
            statusState = o.status
            prioridadeState = o.prioridade
            dataChamado = o.dataChamado
            dataAgendada = o.dataAgendada
            descricaoResumida = o.descricaoResumida
            valorServico = if (o.valorServico > 0.0) o.valorServico.toString() else ""
            descricaoCompleta = o.descricao
            correnteEletrica = o.correnteEletrica
            temperatura = o.temperatura
            pressaoGasAlta = o.pressaoGasAlta
            pressaoGasBaixa = o.pressaoGasBaixa
            fotosList = o.getFotos()
            selectedPecas = deserializeSelectedPecas(o.pecasTrocadas)
            hasLoadedExisting = true
        } else if (o == null && !hasLoadedExisting) {
            // Se veio de um Chamado de Cliente, pré-preenche tudo com os dados da solicitação
            val preChamado = if (!chamadoClienteId.isNullOrBlank() && chamadoClienteId != "0") {
                chamados.find { it.id == chamadoClienteId }
            } else null

            if (preChamado != null) {
                selectedCliente = clientes.find { it.id == preChamado.clienteId }
                selectedEquipamentos = if (preChamado.equipamentoId.isNotBlank()) {
                    listOfNotNull(todosEquipamentos.find { it.id == preChamado.equipamentoId })
                } else {
                    emptyList()
                }
                tipoServico = preChamado.tipo
                descricaoCompleta = preChamado.descricao
                fotosList = preChamado.getFotos()
                if (preChamado.dataSolicitacao.isNotBlank()) {
                    dataChamado = preChamado.dataSolicitacao
                }
                hasLoadedExisting = true
            } else {
                // New order creation preselected equipment configuration
                if (preselectedEquipamentoId != null && preselectedEquipamentoId.isNotBlank() && preselectedEquipamentoId != "0") {
                    val preEq = todosEquipamentos.find { it.id == preselectedEquipamentoId }
                    if (preEq != null) {
                        selectedEquipamentos = listOf(preEq)
                        selectedCliente = clientes.find { it.id == preEq.clienteId }
                    }
                }
                if (!preselectedDate.isNullOrBlank()) {
                    if (dataAgendada.isEmpty()) dataAgendada = preselectedDate
                    if (dataChamado.isEmpty()) dataChamado = preselectedDate
                }
                // Pre-populate call date with today if still empty
                if (dataChamado.isEmpty()) {
                    val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                    dataChamado = today
                }
            }
        }
    }


    // Filtered equipment list for selected client
    val clientEquips = remember(selectedCliente, todosEquipamentos) {
        if (selectedCliente == null) emptyList()
        else todosEquipamentos.filter { it.clienteId == selectedCliente!!.id }
    }
    val clientAmbientes = remember(selectedCliente, ambientes) {
        if (selectedCliente == null) emptyList()
        else ambientes.filter { it.clienteId == selectedCliente!!.id }
    }

    // Date picker helper closure
    val triggerDatePicker = { onSelected: (String) -> Unit ->
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val dateStr = String.format(Locale.getDefault(), "%02d/%02d/%04d", day, month + 1, year)
                onSelected(dateStr)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Image selector launchers (Avisa apenas se tentar selecionar mais que 10)
    val launcherMultiFotos = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            val updated = fotosList.toMutableList()
            var exceeded = false
            for (uri in uris) {
                if (updated.size < 10) {
                    val local = com.priorizedev.brizza.data.api.SupabaseSyncClient.copyUriToLocalCache(context, uri.toString())
                    updated.add(local)
                } else {
                    exceeded = true
                }
            }
            if (exceeded || uris.size > 10 || (fotosList.size + uris.size > 10)) {
                android.widget.Toast.makeText(context, "O limite máximo é de 10 fotos por atendimento.", android.widget.Toast.LENGTH_SHORT).show()
            }
            fotosList = updated
        }
    }
    val launcherSingleFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            if (fotosList.size < 10) {
                val local = com.priorizedev.brizza.data.api.SupabaseSyncClient.copyUriToLocalCache(context, it.toString())
                fotosList = fotosList + local
            } else {
                android.widget.Toast.makeText(context, "O limite máximo é de 10 fotos por atendimento.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    var replacePhotoIndex by remember { mutableStateOf<Int?>(null) }
    val launcherReplaceFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val idx = replacePhotoIndex
            if (idx != null && idx in fotosList.indices) {
                val local = com.priorizedev.brizza.data.api.SupabaseSyncClient.copyUriToLocalCache(context, it.toString())
                fotosList = fotosList.toMutableList().also { list -> list[idx] = local }
            }
        }
        replacePhotoIndex = null
    }

    // Keyboard dismissal on scroll state trigger
    val scrollState = rememberScrollState()
    val isScrollInProgress = scrollState.isScrollInProgress
    LaunchedEffect(isScrollInProgress) {
        if (isScrollInProgress) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    BackHandler {
        onBack()
    }

    val onSalvarOrdemAction: () -> Unit = {
        // Validation checks
        showClienteError = selectedCliente == null
        showEquipamentoError = selectedEquipamentos.isEmpty()
        showTecnicoError = selectedTecnico == null
        showDataChamadoError = dataChamado.isEmpty()

        if (selectedCliente != null && selectedEquipamentos.isNotEmpty() && selectedTecnico != null && dataChamado.isNotEmpty()) {
            val valDbl = valorServico.toDoubleOrNull() ?: 0.0
            val firstId = ordemId ?: com.priorizedev.brizza.data.model.generateOrdemServicoId()
            val numeroOrdemBase = existingOsState.value?.numeroOrdem ?: com.priorizedev.brizza.data.model.generateRandomNumeroOrdem()

            selectedEquipamentos.forEachIndexed { idx, eq ->
                val saveOrdem = OrdemServico(
                    id = if (idx == 0) firstId else com.priorizedev.brizza.data.model.generateOrdemServicoId(),
                    numeroOrdem = numeroOrdemBase,
                    clienteId = selectedCliente!!.id,
                    tecnicoId = selectedTecnico!!.id,
                    equipamentoId = eq.id,
                    tipoServico = tipoServico,
                    atividadeEspecifica = atividadeEspecifica,
                    status = statusState,
                    prioridade = prioridadeState,
                    dataChamado = dataChamado,
                    dataAgendada = dataAgendada,
                    descricaoResumida = descricaoResumida,
                    descricao = descricaoCompleta,
                    valorServico = valDbl,
                    correnteEletrica = correnteEletrica,
                    temperatura = temperatura,
                    pressaoGasAlta = pressaoGasAlta,
                    pressaoGasBaixa = pressaoGasBaixa,
                    diagnosticoTecnico = existingOsState.value?.diagnosticoTecnico ?: "",
                    pecasTrocadas = serializeSelectedPecas(selectedPecas),
                    assinaturaDigital = existingOsState.value?.assinaturaDigital ?: "",
                    assinaturaClienteNome = existingOsState.value?.assinaturaClienteNome ?: ""
                ).withFotos(fotosList)
                viewModel.salvarOrdemServico(saveOrdem)
                if (!chamadoClienteId.isNullOrBlank() && chamadoClienteId != "0") {
                    viewModel.atualizarStatusChamado(chamadoClienteId, "ACEITA")
                }
            }
            Toast.makeText(
                context,
                if (ordemId == null || ordemId.isBlank()) "Ordem de Serviço criada com sucesso!" else "Ordem de Serviço atualizada com sucesso!",
                Toast.LENGTH_SHORT
            ).show()
            onBack()
        } else if (selectedCliente != null && selectedEquipamentos.isEmpty() && selectedTecnico != null && dataChamado.isNotEmpty()) {
            Toast.makeText(context, "Selecione ou cadastre um equipamento obrigatório!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Por favor, corrija os erros no formulário", Toast.LENGTH_SHORT).show()
        }
    }

    if (showCadastroTecnico) {
        BackHandler {
            showCadastroTecnico = false
        }
        CadastroTecnicoScreen(
            viewModel = viewModel,
            onBack = {
                showCadastroTecnico = false
            }
        )
    } else if (showCadastroEquipamento && selectedCliente != null) {
        BackHandler {
            showCadastroEquipamento = false
        }
        NovoEquipamentoForm(
            clienteId = selectedCliente!!.id,
            preselectedAmbiente = clientAmbientes.firstOrNull(),
            ambientes = clientAmbientes,
            totalEquipamentosCount = clientEquips.size,
            viewModel = viewModel,
            onDismiss = {
                showCadastroEquipamento = false
            },
            onSuccess = { novoEq ->
                selectedEquipamentos = listOf(novoEq)
                showEquipamentoError = false
                showCadastroEquipamento = false
            }
        )
    } else {
        Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            val isEditing = !ordemId.isNullOrBlank()
            val existingNumOrdem = existingOsState.value?.numeroOrdem ?: ordemId ?: ""
            val rawDigits = existingNumOrdem.filter { it.isDigit() }
            val formattedOsNumber = if (rawDigits.isNotEmpty()) {
                val numVal = rawDigits.toLongOrNull() ?: 1L
                String.format(Locale.getDefault(), "%05d", numVal % 100000)
            } else {
                "00001"
            }
            val titleText = if (isEditing) "Editar OS #$formattedOsNumber" else "Nova Ordem de Serviço"

            HeaderModel8ElegantBlueGradient(
                title = titleText,
                subtitle = if (!isEditing) "Preencha os campos obrigatórios (*)" else "Atualize os dados e clique em Salvar",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    HeaderSaveSquareButton(
                        onClick = onSalvarOrdemAction,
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
                modifier = Modifier.fillMaxWidth(),
                color = if (isDarkTheme) Color(0xFF0F172A) else MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                border = BorderStroke(width = 0.5.dp, color = if (isDarkTheme) Color(0xFF1E293B) else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(inputBorderWidth, if (isDarkTheme) Color(0xFF334155) else inputBorderColor),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onSalvarOrdemAction,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1.5f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salvar", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
        ) {
            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Identificação de Atendimento (Cliente e Equipamento)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "IDENTIFICAÇÃO DE ATENDIMENTO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // 1. SELECT CLIENT (Required)
                        Column {
                            Text(
                                text = "Selecione o Cliente *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (showClienteError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { 
                                        dropdownCliExpanded = true 
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = fieldCornerShape,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = inputContainerColor,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(
                                        width = if (showClienteError) 1.dp else inputBorderWidth,
                                        color = if (showClienteError) MaterialTheme.colorScheme.error else inputBorderColor
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = selectedCliente?.nome ?: "Selecionar cliente da lista",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(
                                    expanded = dropdownCliExpanded,
                                    onDismissRequest = { dropdownCliExpanded = false },
                                    modifier = Modifier
                                        .background(if (isDarkTheme) Color(0xFF161E2E) else MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(inputBorderWidth, inputBorderColor), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    val dropdownClientes = remember(clientes) {
                                        clientes.filter { !it.id.startsWith("AVULSO_") && !it.documento.startsWith("AVULSO_") && !it.nome.startsWith("Cliente Avulso") }
                                            .distinctBy { if (it.nome.isNotBlank()) it.nome.trim().lowercase() else it.id }
                                    }
                                    if (dropdownClientes.isEmpty()) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                            text = { Text("Nenhum cliente cadastrado") },
                                            onClick = { dropdownCliExpanded = false }
                                        )
                                    } else {
                                        dropdownClientes.forEach { cli ->
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                                text = { Text(cli.nome, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
                                                onClick = {
                                                    selectedCliente = cli
                                                    selectedEquipamentos = emptyList() // Reset selected equipment when client shifts
                                                    showClienteError = false
                                                    dropdownCliExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (showClienteError) {
                                Text(
                                    text = "O cliente é obrigatório!",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }
                        }

                        // 2. SELECT SINGLE EQUIPMENT (Required, with environment info)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Equipamento / Máquina *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (showEquipamentoError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (selectedEquipamentos.isEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { 
                                            dropdownEqExpanded = true 
                                            focusManager.clearFocus()
                                        },
                                        modifier = Modifier.fillMaxWidth().height(50.dp),
                                        shape = fieldCornerShape,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = inputContainerColor,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = BorderStroke(
                                            width = if (showEquipamentoError) 1.dp else inputBorderWidth,
                                            color = if (showEquipamentoError) MaterialTheme.colorScheme.error else inputBorderColor
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Kitchen,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = if (showEquipamentoError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Selecionar máquina do cliente",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = dropdownEqExpanded,
                                        onDismissRequest = { dropdownEqExpanded = false },
                                        modifier = Modifier
                                            .background(if (isDarkTheme) Color(0xFF161E2E) else MaterialTheme.colorScheme.surface)
                                            .border(BorderStroke(inputBorderWidth, inputBorderColor), RoundedCornerShape(16.dp)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        if (selectedCliente == null) {
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                                text = { Text("Selecione um cliente primeiro") },
                                                onClick = { dropdownEqExpanded = false }
                                            )
                                        } else if (clientEquips.isEmpty()) {
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                                text = { Text("Nenhum equipamento cadastrado para este cliente", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                onClick = { dropdownEqExpanded = false }
                                            )
                                            HorizontalDivider(color = inputBorderColor.copy(alpha = 0.6f))
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color(0xFF0189FB)) },
                                                text = {
                                                    Text(
                                                        text = "Cadastrar equipamento",
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0189FB)
                                                    )
                                                },
                                                onClick = {
                                                    dropdownEqExpanded = false
                                                    showCadastroEquipamento = true
                                                }
                                            )
                                        } else {
                                            clientEquips.forEach { eq ->
                                                val eqAmbiente = ambientes.find { it.id == eq.ambienteId }
                                                val ambText = if (eqAmbiente != null) " (${eqAmbiente.nome})" else ""
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Default.Kitchen, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                                    text = { Text("${eq.tag} - ${eq.marca}$ambText", fontWeight = FontWeight.Medium) },
                                                    onClick = {
                                                        selectedEquipamentos = listOf(eq)
                                                        showEquipamentoError = false
                                                        dropdownEqExpanded = false
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = inputBorderColor.copy(alpha = 0.6f))
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color(0xFF0189FB)) },
                                                text = {
                                                    Text(
                                                        text = "Cadastrar novo equipamento",
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0189FB)
                                                    )
                                                },
                                                onClick = {
                                                    dropdownEqExpanded = false
                                                    showCadastroEquipamento = true
                                                }
                                            )
                                        }
                                    }
                                }
                                if ((selectedCliente != null && clientEquips.isEmpty()) || (selectedCliente == null && todosEquipamentos.isEmpty())) {
                                    OutlinedButton(
                                        onClick = {
                                            if (selectedCliente != null) {
                                                showCadastroEquipamento = true
                                            } else {
                                                showClienteError = true
                                                Toast.makeText(
                                                    context,
                                                    "Selecione um cliente primeiro para cadastrar o equipamento.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = fieldCornerShape,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.14f else 0.08f),
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        border = BorderStroke(inputBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddCircleOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Criar equipamento",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (showEquipamentoError) {
                                    Text(
                                        text = "O equipamento é obrigatório!",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }
                            } else {
                                selectedEquipamentos.forEach { eq ->
                                    val eqAmbiente = ambientes.find { it.id == eq.ambienteId }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                                        shape = fieldCornerShape,
                                        border = BorderStroke(inputBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${eq.tag} - ${eq.marca} (${eq.capacidadeBtu} BTUs)",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (eqAmbiente != null) {
                                                    Row(
                                                        modifier = Modifier.padding(top = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Place,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = MaterialTheme.colorScheme.secondary
                                                        )
                                                        Text(
                                                            text = "Ambiente: ${eqAmbiente.nome}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    selectedEquipamentos = emptyList()
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remover",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Informações de Atendimento (Tecnico, Datas, Tipo, Status)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "DETALHES DO ATENDIMENTO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // 1. SELECT RESPONSABLE TECHNICIAN (Required)
                        Column {
                            Text(
                                text = "Técnico Responsável *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (showTecnicoError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { 
                                        dropdownTecExpanded = true 
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = fieldCornerShape,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = inputContainerColor,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(
                                        width = if (showTecnicoError) 1.dp else inputBorderWidth,
                                        color = if (showTecnicoError) MaterialTheme.colorScheme.error else inputBorderColor
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Engineering,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = selectedTecnico?.nome ?: "Atribuir técnico responsável",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(
                                    expanded = dropdownTecExpanded,
                                    onDismissRequest = { dropdownTecExpanded = false },
                                    modifier = Modifier
                                        .background(if (isDarkTheme) Color(0xFF161E2E) else MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(inputBorderWidth, inputBorderColor), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    if (tecnicos.isEmpty()) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                            text = { Text("Nenhum técnico cadastrado", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                            onClick = { dropdownTecExpanded = false }
                                        )
                                        HorizontalDivider(color = inputBorderColor.copy(alpha = 0.6f))
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color(0xFF0189FB)) },
                                            text = {
                                                Text(
                                                    text = "Cadastrar técnico",
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0189FB)
                                                )
                                            },
                                            onClick = {
                                                dropdownTecExpanded = false
                                                pendingAutoSelectTecnico = true
                                                showCadastroTecnico = true
                                            }
                                        )
                                    } else {
                                        tecnicos.forEach { tec ->
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                                text = { Text(tec.nome, fontWeight = FontWeight.Medium) },
                                                onClick = {
                                                    selectedTecnico = tec
                                                    showTecnicoError = false
                                                    dropdownTecExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (tecnicos.isEmpty()) {
                                TextButton(
                                    onClick = {
                                        pendingAutoSelectTecnico = true
                                        showCadastroTecnico = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonAdd,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Nenhum técnico encontrado. Cadastrar técnico",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0189FB)
                                    )
                                }
                            }
                            if (showTecnicoError) {
                                Text(
                                    text = "O técnico responsável é obrigatório!",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }
                        }

                        // 2. TIPO DE ATENDIMENTO (Required Selectors with Horizontal Radio Row)
                        Column {
                            Text(
                                text = "Tipo de Serviço *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Corretiva", "Preventiva", "Instalação", "Orçamento").forEach { t ->
                                    val isSelected = tipoServico == t
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                inputBorderWidth,
                                                if (isSelected) MaterialTheme.colorScheme.primary else inputBorderColor,
                                                chipCornerShape
                                            )
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.18f else 0.12f)
                                                else if (isDarkTheme) Color(0xFF0F172A) else Color.Transparent,
                                                chipCornerShape
                                            )
                                            .clickable { 
                                                if (tipoServico != t) {
                                                    tipoServico = t
                                                    val novasOpcoes = com.priorizedev.brizza.data.model.getAtividadesEspecificas(t)
                                                    if (!novasOpcoes.contains(atividadeEspecifica)) {
                                                        atividadeEspecifica = ""
                                                    }
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = t,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Campo de Atividade Específica (Dropdown)
                        Column {
                            Text(
                                text = "Atividade Específica",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { 
                                        dropdownAtividadeExpanded = true 
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = fieldCornerShape,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = inputContainerColor,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    border = BorderStroke(inputBorderWidth, inputBorderColor)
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
                                                imageVector = Icons.Default.Checklist,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = if (atividadeEspecifica.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (atividadeEspecifica.isNotBlank()) atividadeEspecifica else "Selecionar atividade específica",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = if (atividadeEspecifica.isNotBlank()) 12.5.sp else 14.sp,
                                                    fontWeight = if (atividadeEspecifica.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                                                    lineHeight = 16.sp
                                                ),
                                                color = if (atividadeEspecifica.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
                                    expanded = dropdownAtividadeExpanded,
                                    onDismissRequest = { dropdownAtividadeExpanded = false },
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .heightIn(max = 280.dp)
                                        .background(if (isDarkTheme) Color(0xFF161E2E) else MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(inputBorderWidth, inputBorderColor), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    val opcoesAtividades = com.priorizedev.brizza.data.model.getAtividadesEspecificas(tipoServico)
                                    if (opcoesAtividades.isEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Selecione um tipo de serviço primeiro",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        // Header moderno com contador
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Checklist,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Atividade específica",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = "${opcoesAtividades.size} opções",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        HorizontalDivider(
                                            modifier = Modifier.padding(bottom = 2.dp),
                                            thickness = 0.8.dp,
                                            color = inputBorderColor.copy(alpha = 0.5f)
                                        )

                                        // Itens com espaçamento reduzido e sem ícones de bolinha
                                        opcoesAtividades.forEach { ativ ->
                                            val isSelected = atividadeEspecifica == ativ
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                                                onClick = {
                                                    atividadeEspecifica = ativ
                                                    dropdownAtividadeExpanded = false
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = ativ,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 12.5.sp,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                            lineHeight = 16.sp
                                                        ),
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. DATAS: CHAMADO (Required) & CONCLUSAO (Optional) (Task 2: deixa data do chamado em uma linha e agendamento na linha de baixo, deixar apenas data conclusão)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Data do Chamado *",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showDataChamadoError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = dataChamado,
                                    onValueChange = { 
                                        dataChamado = it 
                                        if (it.isNotEmpty()) showDataChamadoError = false
                                    },
                                    placeholder = { Text("dd/mm/aaaa") },
                                    shape = fieldCornerShape,
                                    singleLine = true,
                                    isError = showDataChamadoError,
                                    colors = modernTextFieldColors,
                                    trailingIcon = {
                                        IconButton(onClick = { triggerDatePicker { dataChamado = it; showDataChamadoError = false } }) {
                                            Icon(Icons.Default.CalendarToday, contentDescription = "Selecionar data", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                )
                                if (showDataChamadoError) {
                                    Text(
                                        text = "Obrigatório",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // 4. STATUS DA O.S. (Required - designed in horizontal Row/scroll to prevent "Pendente" wrapping!) (Task 3: status Em andamento alterado para Pendente, sem negrito, so o selecionado)
                        Column {
                            Text(
                                text = "Status do Atendimento *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Aberta", "Pendente", "Concluída", "Cancelada").forEach { s ->
                                    val isSelected = statusState.lowercase() == s.lowercase()
                                    val itemColor = when (s) {
                                        "Aberta" -> Color(0xFF0189FB)
                                        "Pendente" -> Color(0xFFF59E0B)
                                        "Concluída" -> Color(0xFF10B981)
                                        else -> Color(0xFF64748B)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                inputBorderWidth,
                                                if (isSelected) itemColor else inputBorderColor,
                                                chipCornerShape
                                            )
                                            .background(
                                                if (isSelected) itemColor.copy(alpha = if (isDarkTheme) 0.18f else 0.12f)
                                                else if (isDarkTheme) Color(0xFF0F172A) else Color.Transparent,
                                                chipCornerShape
                                            )
                                            .clickable { statusState = s }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = s,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) itemColor else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Dynamic Date field based on Status state (Aberta/Pendente -> Data do Agendamento, Concluída -> Data de Conclusão, Cancelada -> hide)
                        if (!statusState.equals("Cancelada", ignoreCase = true)) {
                            val dateLabel = if (statusState.equals("Concluída", ignoreCase = true)) "Data de Conclusão" else "Data do Agendamento"
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = dataAgendada,
                                    onValueChange = { dataAgendada = it },
                                    placeholder = { Text("dd/mm/aaaa") },
                                    shape = fieldCornerShape,
                                    singleLine = true,
                                    colors = modernTextFieldColors,
                                    trailingIcon = {
                                        IconButton(onClick = { triggerDatePicker { dataAgendada = it } }) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarToday,
                                                contentDescription = "Selecionar data",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                )
                            }
                        }

                        // PRIORIDADE
                        Column {
                            Text(
                                text = "Prioridade",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Baixa", "Média", "Alta").forEach { p ->
                                    val isSelected = prioridadeState == p
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                inputBorderWidth,
                                                if (isSelected) MaterialTheme.colorScheme.primary else inputBorderColor,
                                                chipCornerShape
                                            )
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.18f else 0.12f)
                                                else if (isDarkTheme) Color(0xFF0F172A) else Color.Transparent,
                                                chipCornerShape
                                            )
                                            .clickable { prioridadeState = p }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = p,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // COLLAPSIBLE SECTION 1: Descrições
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { descricoesExpanded = !descricoesExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "DESCRIÇÕES",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = if (descricoesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (descricoesExpanded) {
                            HorizontalDivider(color = if (isDarkTheme) inputBorderColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Descrição do Sintoma / Chamado (Opcional)
                                OutlinedTextField(
                                    value = descricaoCompleta,
                                    onValueChange = { descricaoCompleta = it },
                                    label = { Text("Ocorrência / Descrição Completa") },
                                    shape = fieldCornerShape,
                                    minLines = 3,
                                    colors = modernTextFieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Descrição Resumida (Opcional)
                                OutlinedTextField(
                                    value = descricaoResumida,
                                    onValueChange = { descricaoResumida = it },
                                    label = { Text("Breve resumo do serviço executado") },
                                    shape = fieldCornerShape,
                                    singleLine = true,
                                    colors = modernTextFieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // COLLAPSIBLE SECTION 2: Medições Técnicas
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { measurementsExpanded = !measurementsExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Assessment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "MEDIÇÕES TÉCNICAS",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = if (measurementsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (measurementsExpanded) {
                            HorizontalDivider(color = if (isDarkTheme) inputBorderColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // 1. Corrente Elétrica
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    OutlinedTextField(
                                        value = correnteEletrica,
                                        onValueChange = { correnteEletrica = it },
                                        label = { Text("Corrente Elétrica (A)") },
                                        shape = fieldCornerShape,
                                        singleLine = true,
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // 2. Temperatura de Saída
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Thermostat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    OutlinedTextField(
                                        value = temperatura,
                                        onValueChange = { temperatura = it },
                                        label = { Text("Temperatura de Saída (°C)") },
                                        shape = fieldCornerShape,
                                        singleLine = true,
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // 3. Pressão de Gás Alta
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    OutlinedTextField(
                                        value = pressaoGasAlta,
                                        onValueChange = { pressaoGasAlta = it },
                                        label = { Text("Pressão de Gás Alta (Psi)") },
                                        shape = fieldCornerShape,
                                        singleLine = true,
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // 4. Pressão de Gás Baixa
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    OutlinedTextField(
                                        value = pressaoGasBaixa,
                                        onValueChange = { pressaoGasBaixa = it },
                                        label = { Text("Pressão de Gás Baixa (Psi)") },
                                        shape = fieldCornerShape,
                                        singleLine = true,
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // COLLAPSIBLE SECTION 3: Peças e Acessórios
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pecasExpanded = !pecasExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "PEÇAS E ACESSÓRIOS",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = if (pecasExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (pecasExpanded) {
                            HorizontalDivider(color = if (isDarkTheme) inputBorderColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val allRegisteredPecas by viewModel.pecasState.collectAsStateWithLifecycle()

                                Text(
                                    text = "Peças Utilizadas de Reposição *",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Adicionar Peça trigger
                                var pecasDropdownExpanded by remember { mutableStateOf(false) }
                                var pecaSearchFilter by remember { mutableStateOf("") }

                                Button(
                                    onClick = {
                                        pecaSearchFilter = ""
                                        pecasDropdownExpanded = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Adicionar Peça da Lista", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }

                                // Submenu / Modal para escolha de peças
                                if (pecasDropdownExpanded) {
                                    Dialog(onDismissRequest = { pecasDropdownExpanded = false }) {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 520.dp)
                                                .padding(vertical = 12.dp),
                                            shape = RoundedCornerShape(20.dp),
                                            colors = CardDefaults.cardColors(containerColor = if (isDarkTheme) Color(0xFF161E2E) else Color.White),
                                            border = BorderStroke(inputBorderWidth, inputBorderColor),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                        Text("Selecionar Peça", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    }
                                                    IconButton(onClick = { pecasDropdownExpanded = false }, modifier = Modifier.size(28.dp)) {
                                                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))

                                                OutlinedTextField(
                                                    value = pecaSearchFilter,
                                                    onValueChange = { pecaSearchFilter = it },
                                                    placeholder = { Text("Buscar peça ou fabricante...", fontSize = 13.sp) },
                                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    singleLine = true,
                                                    shape = fieldCornerShape,
                                                    colors = modernTextFieldColors,
                                                    modifier = Modifier.fillMaxWidth()
                                                )

                                                Spacer(modifier = Modifier.height(12.dp))

                                                val filteredList = remember(allRegisteredPecas, pecaSearchFilter) {
                                                    if (pecaSearchFilter.isBlank()) allRegisteredPecas
                                                    else allRegisteredPecas.filter {
                                                        it.nome.contains(pecaSearchFilter, ignoreCase = true) ||
                                                        it.marca.contains(pecaSearchFilter, ignoreCase = true)
                                                    }
                                                }

                                                if (filteredList.isEmpty()) {
                                                    Box(
                                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = if (allRegisteredPecas.isEmpty()) "Nenhuma peça cadastrada. Cadastre em Parâmetros -> Peças." else "Nenhuma peça encontrada",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontSize = 12.sp,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                } else {
                                                    LazyColumn(
                                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.fillMaxWidth().weight(1f)
                                                    ) {
                                                        items(filteredList) { pecaItem ->
                                                            Card(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable {
                                                                        val existingIdx = selectedPecas.indexOfFirst { it.id == pecaItem.id }
                                                                        if (existingIdx >= 0) {
                                                                            selectedPecas = selectedPecas.mapIndexed { idx, p ->
                                                                                if (idx == existingIdx) p.copy(quantidade = p.quantidade + 1.0) else p
                                                                            }
                                                                        } else {
                                                                            selectedPecas = selectedPecas + pecaItem.copy(quantidade = 1.0)
                                                                        }
                                                                        pecasDropdownExpanded = false
                                                                    },
                                                                shape = RoundedCornerShape(10.dp),
                                                                colors = CardDefaults.cardColors(
                                                                    containerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                                                ),
                                                                border = BorderStroke(inputBorderWidth, inputBorderColor)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Column(modifier = Modifier.weight(1f)) {
                                                                        Text(pecaItem.nome, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                                                        if (pecaItem.marca.isNotEmpty()) {
                                                                            Text(pecaItem.marca, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                                        }
                                                                    }

                                                                    Surface(
                                                                        color = if (isDarkTheme) Color(0xFF0F2942) else MaterialTheme.colorScheme.primaryContainer,
                                                                        shape = RoundedCornerShape(6.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "R$ ${String.format(Locale.getDefault(), "%.2f", pecaItem.preco)} / ${pecaItem.unidade.ifBlank { "UN" }}",
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 11.sp,
                                                                            color = if (isDarkTheme) Color(0xFF38BDF8) else MaterialTheme.colorScheme.onPrimaryContainer,
                                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

                                Spacer(modifier = Modifier.height(6.dp))

                                // Lista de peças inseridas
                                if (selectedPecas.isEmpty()) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Nenhuma peça adicionada a esta ordem",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        selectedPecas.forEachIndexed { index, peca ->
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                                ),
                                                border = BorderStroke(inputBorderWidth, inputBorderColor),
                                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                            ) {
                                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text(
                                                                text = peca.nome,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 14.sp,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            if (peca.unidade.isNotBlank()) {
                                                                Surface(
                                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                                                    shape = RoundedCornerShape(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = peca.unidade.uppercase(),
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        // Apenas o X sem circulo em negrito
                                                        IconButton(
                                                            onClick = {
                                                                selectedPecas = selectedPecas.filterIndexed { idx, _ -> idx != index }
                                                            },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = "Remover",
                                                                tint = MaterialTheme.colorScheme.error,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(6.dp))

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${peca.marca.ifEmpty { "Genérica" }} (R$ ${String.format(Locale.getDefault(), "%.2f", peca.preco)}/${peca.unidade.ifBlank { "UN" }})",
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontWeight = FontWeight.Medium,
                                                            modifier = Modifier.weight(1f)
                                                        )

                                                        // Digitar quantidade com vírgula ou usar botões
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                            modifier = Modifier
                                                                .background(if (isDarkTheme) Color(0xFF1E293B) else Color.White, chipCornerShape)
                                                                .border(inputBorderWidth, inputBorderColor, chipCornerShape)
                                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            IconButton(
                                                                onClick = {
                                                                    if (peca.quantidade > 1.0) {
                                                                        selectedPecas = selectedPecas.mapIndexed { idx, p ->
                                                                            if (idx == index) p.copy(quantidade = p.quantidade - 1.0) else p
                                                                        }
                                                                    } else {
                                                                        selectedPecas = selectedPecas.filterIndexed { idx, _ -> idx != index }
                                                                    }
                                                                },
                                                                modifier = Modifier.size(24.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Remove,
                                                                    contentDescription = "Diminuir",
                                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            }

                                                            var qtdTextState by remember(peca.quantidade) {
                                                                mutableStateOf(
                                                                    if (peca.quantidade % 1.0 == 0.0) peca.quantidade.toInt().toString()
                                                                    else String.format(Locale.getDefault(), "%.3f", peca.quantidade).trimEnd('0').trimEnd('.', ',')
                                                                )
                                                            }

                                                            BasicTextField(
                                                                value = qtdTextState,
                                                                onValueChange = { newVal ->
                                                                    qtdTextState = newVal
                                                                    val parsed = newVal.replace(",", ".").toDoubleOrNull()
                                                                    if (parsed != null && parsed > 0) {
                                                                        selectedPecas = selectedPecas.mapIndexed { idx, p ->
                                                                            if (idx == index) p.copy(quantidade = parsed) else p
                                                                        }
                                                                    }
                                                                },
                                                                textStyle = TextStyle(
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 13.sp,
                                                                    color = if (isDarkTheme) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary,
                                                                    textAlign = TextAlign.Center
                                                                ),
                                                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                                singleLine = true,
                                                                modifier = Modifier
                                                                    .widthIn(min = 36.dp, max = 64.dp)
                                                                    .padding(horizontal = 2.dp)
                                                            )

                                                            IconButton(
                                                                onClick = {
                                                                    selectedPecas = selectedPecas.mapIndexed { idx, p ->
                                                                        if (idx == index) p.copy(quantidade = p.quantidade + 1.0) else p
                                                                    }
                                                                },
                                                                modifier = Modifier.size(24.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Add,
                                                                    contentDescription = "Aumentar",
                                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    Text(
                                                        text = String.format("Subtotal: R$ %.2f", peca.preco * peca.quantidade),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.align(Alignment.End)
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

                // COLLAPSIBLE SECTION 4: Fotos do Atendimento
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { fotosExpanded = !fotosExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "FOTOS DO ATENDIMENTO",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = if (fotosExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (fotosExpanded) {
                            HorizontalDivider(color = if (isDarkTheme) inputBorderColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (fotosList.isNotEmpty()) {
                                    Text(
                                        text = "${fotosList.size} foto(s) anexada(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    fotosList.forEachIndexed { index, uri ->
                                        DiagnosticPhotoFormCard(
                                            label = "${index + 1}",
                                            uri = uri,
                                            modifier = Modifier.width(72.dp).height(94.dp),
                                            onAdd = { launcherSingleFoto.launch("image/*") },
                                            onClick = {
                                                expandedPhotoUri = uri
                                                expandedPhotoLabel = "Foto ${index + 1}"
                                            },
                                            onRemove = {
                                                fotosList = fotosList.filterIndexed { i, _ -> i != index }
                                            }
                                        )
                                    }

                                    DiagnosticPhotoFormCard(
                                        label = "+ Foto",
                                        uri = "",
                                        modifier = Modifier.width(72.dp).height(94.dp),
                                        onAdd = {
                                            if (!viewModel.premiumAtivo.value) {
                                                viewModel.triggerLimitation("Limite do Plano FREE! O anexo de fotos nas Ordens de Serviço é exclusivo do plano PREMIUM.")
                                            } else {
                                                launcherMultiFotos.launch("image/*")
                                            }
                                        },
                                        onClick = {
                                            if (!viewModel.premiumAtivo.value) {
                                                viewModel.triggerLimitation("Limite do Plano FREE! O anexo de fotos nas Ordens de Serviço é exclusivo do plano PREMIUM.")
                                            } else {
                                                launcherMultiFotos.launch("image/*")
                                            }
                                        },
                                        onRemove = {}
                                    )
                                }
                            }
                        }
                    }
                }

                // COLLAPSIBLE SECTION 5: Valor dos Serviços
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { valorServicosExpanded = !valorServicosExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AttachMoney,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "VALOR DOS SERVIÇOS",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = if (valorServicosExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (valorServicosExpanded) {
                            HorizontalDivider(color = if (isDarkTheme) inputBorderColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Digite o valor total da mão de obra",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = valorServico,
                                    onValueChange = { valorServico = it },
                                    label = { Text("Valor do serviço (R$)") },
                                    shape = fieldCornerShape,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = modernTextFieldColors,
                                    leadingIcon = { Text("R$ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                val servicoValDbl = valorServico.toDoubleOrNull() ?: 0.0
                                val pecasValDbl = selectedPecas.sumOf { it.preco * it.quantidade }
                                val totalValDbl = servicoValDbl + pecasValDbl

                                Surface(
                                    shape = fieldCornerShape,
                                    color = if (isDarkTheme) Color(0xFF0F2942).copy(alpha = 0.55f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                    border = BorderStroke(inputBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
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
                                            Text("Mão de Obra / Atendimento:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(String.format(Locale.getDefault(), "R$ %.2f", servicoValDbl), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Peças e Acessórios:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(String.format(Locale.getDefault(), "R$ %.2f", pecasValDbl), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("VALOR TOTAL:", fontSize = 13.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                            Text(String.format(Locale.getDefault(), "R$ %.2f", totalValDbl), fontSize = 15.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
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

    // Photo Dialog expansion view (Full screen with close button only)
    expandedPhotoUri?.let { uri ->
        Dialog(
            onDismissRequest = { expandedPhotoUri = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = uri,
                    contentDescription = expandedPhotoLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                // Top bar overlay with label and close button only
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = expandedPhotoLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { expandedPhotoUri = null },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
fun DiagnosticPhotoFormCard(
    label: String,
    uri: String,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit = {},
    onClick: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .width(72.dp)
            .height(94.dp)
            .border(
                width = 1.dp,
                color = if (uri.isNotEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp)
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                if (uri.isNotEmpty()) onClick() else onAdd()
            },
        colors = CardDefaults.cardColors(
            containerColor = if (uri.isNotEmpty()) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (uri.isNotEmpty()) {
                AsyncImage(
                    model = uri,
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Botão de excluir sutil e compacto no canto superior
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f))
                        .clickable { onRemove() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Excluir",
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = "Adicionar foto",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "+ Foto",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// Helpers for robust String Serialization of Parts in Ordem de Serviço (Task 4)
fun serializeSelectedPecas(list: List<Peca>): String {
    return list.joinToString("||") { "${it.id}|${it.nome.replace("|", "")}|${it.preco}|${it.marca.replace("|", "")}|${it.quantidade}|${it.unidade.replace("|", "")}" }
}

fun deserializeSelectedPecas(serialized: String): List<Peca> {
    if (serialized.isBlank()) return emptyList()
    return try {
        serialized.split("||").mapNotNull { block ->
            val parts = block.split("|")
            if (parts.size >= 6) {
                Peca(
                    id = parts[0],
                    nome = parts[1],
                    preco = parts[2].toDoubleOrNull() ?: 0.0,
                    marca = parts[3],
                    quantidade = parts[4].replace(",", ".").toDoubleOrNull() ?: 1.0,
                    unidade = parts[5].ifBlank { "UN" }
                )
            } else if (parts.size >= 5) {
                Peca(
                    id = parts[0],
                    nome = parts[1],
                    preco = parts[2].toDoubleOrNull() ?: 0.0,
                    marca = parts[3],
                    quantidade = parts[4].replace(",", ".").toDoubleOrNull() ?: 1.0,
                    unidade = "UN"
                )
            } else if (parts.size >= 4) {
                Peca(
                    id = parts[0],
                    nome = parts[1],
                    preco = parts[2].toDoubleOrNull() ?: 0.0,
                    marca = parts[3],
                    quantidade = 1.0,
                    unidade = "UN"
                )
            } else if (parts.size >= 3) {
                Peca(
                    id = parts[0],
                    nome = parts[1],
                    preco = parts[2].toDoubleOrNull() ?: 0.0,
                    marca = "",
                    quantidade = 1.0,
                    unidade = "UN"
                )
            } else null
        }
    } catch (e: Exception) {
        emptyList()
    }
}
