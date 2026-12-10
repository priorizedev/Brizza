package com.priorizedev.brizza.ui.components

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.api.ExtractedEquipment
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.ui.screens.HeaderModel8ElegantBlueGradient
import com.priorizedev.brizza.ui.screens.SelectableBadgeRow
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.BrandMenuResolver
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovoEquipamentoForm(
    clienteId: String,
    preselectedAmbiente: Ambiente?,
    ambientes: List<Ambiente> = emptyList(),
    initialExtracted: ExtractedEquipment? = null,
    totalEquipamentosCount: Int = 0,
    equipamentoToEdit: Equipamento? = null,
    viewModel: ClimaGestViewModel,
    onDismiss: () -> Unit,
    onSuccess: (Equipamento) -> Unit,
    onCameraScanRequested: (() -> Unit)? = null,
    onCameraLongHold5s: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    BackHandler { onDismiss() }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    val nextIndex = totalEquipamentosCount + 1
    var tag by remember {
        mutableStateOf(equipamentoToEdit?.tag ?: "AC-${nextIndex.toString().padStart(2, '0')}")
    }
    val databaseMarcas by viewModel.marcasEquipamentosState.collectAsStateWithLifecycle()
    val marcasList = remember(databaseMarcas) {
        BrandMenuResolver.buildMarcasList(databaseMarcas.map { it.nome })
    }
    var tipo by remember { mutableStateOf(equipamentoToEdit?.tipo ?: initialExtracted?.tipo ?: "Split") }
    var marca by remember(equipamentoToEdit?.id, initialExtracted) {
        mutableStateOf(
            equipamentoToEdit?.marca ?: BrandMenuResolver.resolveFromMenu(initialExtracted?.marca, marcasList)
        )
    }
    var modelo by remember { mutableStateOf(equipamentoToEdit?.modelo ?: initialExtracted?.modelo ?: "") }
    var capacidade by remember { mutableStateOf(equipamentoToEdit?.capacidadeBtu?.toString() ?: initialExtracted?.capacidade ?: "12000") }
    var dataInstalacao by remember { mutableStateOf(equipamentoToEdit?.dataInstalacao ?: "") }
    var serial by remember { mutableStateOf(equipamentoToEdit?.numeroSerie ?: initialExtracted?.serial ?: "") }
    var observacoes by remember {
        mutableStateOf(equipamentoToEdit?.observacoes ?: "")
    }
    var status by remember { mutableStateOf(equipamentoToEdit?.status ?: "Ativo") }

    // Tecnicas
    var potenciaW by remember { mutableStateOf(equipamentoToEdit?.potenciaW ?: initialExtracted?.potenciaW ?: "") }
    var tensao by remember { mutableStateOf(equipamentoToEdit?.tensao ?: initialExtracted?.tensao ?: "220") }
    var sistema by remember { mutableStateOf(equipamentoToEdit?.sistema ?: initialExtracted?.sistema ?: "Inverter") }
    var fluido by remember { mutableStateOf(equipamentoToEdit?.fluidoRefrigerante ?: initialExtracted?.fluido ?: "R-410A") }
    var ciclo by remember { mutableStateOf(equipamentoToEdit?.ciclo ?: initialExtracted?.ciclo ?: "Frio") }
    var fotosEquipamento by remember { mutableStateOf(equipamentoToEdit?.getFotos() ?: emptyList()) }

    var selectedAmbiente by remember {
        mutableStateOf(
            if (equipamentoToEdit != null) {
                ambientes.find { it.id == equipamentoToEdit.ambienteId } ?: preselectedAmbiente
            } else {
                preselectedAmbiente ?: ambientes.firstOrNull()
            }
        )
    }

    // Dropdowns
    var tipoDropdownExpanded by remember { mutableStateOf(false) }
    var marcaDropdownExpanded by remember { mutableStateOf(false) }
    var capacidadeDropdownExpanded by remember { mutableStateOf(false) }
    var selectAmbDropdownExpanded by remember { mutableStateOf(false) }

    var tagError by remember { mutableStateOf(false) }
    var ambError by remember { mutableStateOf(false) }

    val premiumAtivo by viewModel.premiumAtivo.collectAsStateWithLifecycle()
    val filteredMarcasList = remember(marca, marcasList) {
        if (marca.isBlank() || marcasList.any { it.equals(marca.trim(), ignoreCase = true) }) {
            marcasList
        } else {
            marcasList.filter { it.contains(marca, ignoreCase = true) }
        }
    }
    var showNewBrandInput by remember { mutableStateOf(false) }
    var novaMarcaInput by remember { mutableStateOf("") }

    var showQuickAmbienteDialog by remember { mutableStateOf(false) }
    var quickAmbienteNome by remember { mutableStateOf("") }
    var showConfirmNoAmbienteDialog by remember { mutableStateOf(false) }
    var confirmSelectedAmbiente by remember { mutableStateOf<Ambiente?>(null) }
    var confirmAmbDropdownOpen by remember { mutableStateOf(false) }

    val fieldTextStyle = LocalTextStyle.current.copy(fontSize = 13.sp)

    val datePickerDialog = android.app.DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            dataInstalacao = String.format("%02d/%02d/%d", dayOfMonth, month + 1, year)
        },
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    )

    if (showNewBrandInput) {
        AlertDialog(
            onDismissRequest = { showNewBrandInput = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Adicionar Nova Marca",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cadastre uma nova marca de equipamento. Ela ficará salva na sua conta de usuário.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = novaMarcaInput,
                        onValueChange = { novaMarcaInput = it },
                        label = { Text("Nome da Marca*") },
                        placeholder = { Text("Ex: Daitsu, Electrolux") },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (novaMarcaInput.isNotBlank()) {
                            val trimmed = novaMarcaInput.trim()
                            viewModel.salvarMarcaEquipamento(trimmed)
                            marca = trimmed
                            showNewBrandInput = false
                            novaMarcaInput = ""
                        } else {
                            Toast.makeText(context, "Nome da marca não pode ser vazio", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cadastrar Marca", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showNewBrandInput = false
                    novaMarcaInput = ""
                }) {
                    Text("Cancelar")
                }
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        )
    }

    if (showQuickAmbienteDialog) {
        AlertDialog(
            onDismissRequest = { showQuickAmbienteDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.MeetingRoom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Criar Ambiente na Hora",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Informe o nome do novo ambiente para vincular a este equipamento.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = quickAmbienteNome,
                        onValueChange = { quickAmbienteNome = it },
                        label = { Text("Nome do Ambiente*") },
                        placeholder = { Text("Ex: Sala de Reunião, Recepção") },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (quickAmbienteNome.isNotBlank()) {
                            val trimmed = quickAmbienteNome.trim()
                            val novoAmb = Ambiente(
                                clienteId = clienteId,
                                nome = trimmed,
                                areaM2 = 0.0,
                                cargaTermicaBtu = 0
                            )
                            viewModel.salvarAmbiente(novoAmb)
                            selectedAmbiente = novoAmb
                            ambError = false
                            showQuickAmbienteDialog = false
                            quickAmbienteNome = ""
                            Toast.makeText(context, "Ambiente '$trimmed' criado com sucesso!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Digite um nome para o ambiente", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Criar e Vincular", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showQuickAmbienteDialog = false
                    quickAmbienteNome = ""
                }) {
                    Text("Cancelar")
                }
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        )
    }

    if (showConfirmNoAmbienteDialog) {
        AlertDialog(
            onDismissRequest = {
                showConfirmNoAmbienteDialog = false
                confirmSelectedAmbiente = null
            },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Salvar sem ambiente?",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    IconButton(
                        onClick = {
                            showConfirmNoAmbienteDialog = false
                            confirmSelectedAmbiente = null
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "O equipamento '${tag.trim().uppercase()}' será salvo sem ambiente vinculado.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (ambientes.isNotEmpty()) {
                        Text(
                            text = "Ou selecione um ambiente para vincular:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = confirmSelectedAmbiente?.nome ?: "Selecionar ambiente cadastrado...",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Ambiente", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary) },
                                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { confirmAmbDropdownOpen = true },
                                enabled = false,
                                textStyle = fieldTextStyle.copy(color = if (confirmSelectedAmbiente != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant),
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = if (confirmSelectedAmbiente != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    disabledBorderColor = if (confirmSelectedAmbiente != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    disabledLabelColor = MaterialTheme.colorScheme.primary,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            DropdownMenu(
                                expanded = confirmAmbDropdownOpen,
                                onDismissRequest = { confirmAmbDropdownOpen = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)), RoundedCornerShape(14.dp)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp)) },
                                    text = { Text("Sem ambiente", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    onClick = {
                                        confirmSelectedAmbiente = null
                                        confirmAmbDropdownOpen = false
                                    }
                                )
                                HorizontalDivider()
                                ambientes.forEach { amb ->
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                        text = { Text(amb.nome, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            confirmSelectedAmbiente = amb
                                            confirmAmbDropdownOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosenAmb = confirmSelectedAmbiente
                        showConfirmNoAmbienteDialog = false
                        confirmSelectedAmbiente = null
                        val novoEq = if (equipamentoToEdit != null) {
                            equipamentoToEdit.copy(
                                ambienteId = chosenAmb?.id ?: "",
                                tag = tag.trim().uppercase(),
                                tipo = tipo,
                                marca = marca.trim(),
                                modelo = modelo.trim().uppercase(),
                                capacidadeBtu = capacidade.toIntOrNull() ?: 12000,
                                numeroSerie = serial.trim().uppercase(),
                                status = status,
                                dataInstalacao = dataInstalacao,
                                observacoes = observacoes.trim(),
                                potenciaW = potenciaW.trim(),
                                tensao = tensao,
                                sistema = sistema,
                                ciclo = ciclo,
                                fluidoRefrigerante = fluido.trim()
                            ).withFotos(fotosEquipamento)
                        } else {
                            Equipamento(
                                clienteId = clienteId,
                                ambienteId = chosenAmb?.id ?: "",
                                tag = tag.trim().uppercase(),
                                tipo = tipo,
                                marca = marca.trim(),
                                modelo = modelo.trim().uppercase(),
                                capacidadeBtu = capacidade.toIntOrNull() ?: 12000,
                                numeroSerie = serial.trim().uppercase(),
                                status = status,
                                dataInstalacao = dataInstalacao,
                                observacoes = observacoes.trim(),
                                potenciaW = potenciaW.trim(),
                                tensao = tensao,
                                sistema = sistema,
                                ciclo = ciclo,
                                fluidoRefrigerante = fluido.trim()
                            ).withFotos(fotosEquipamento)
                        }
                        viewModel.salvarEquipamento(novoEq)
                        val msg = if (chosenAmb != null) "Equipamento '${tag.trim().uppercase()}' vinculado a '${chosenAmb.nome}' e salvo!" else "Equipamento '${tag.trim().uppercase()}' salvo sem ambiente!"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        onSuccess(novoEq)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (confirmSelectedAmbiente != null) "Vincular e Salvar" else "Salvar Sem Ambiente",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmNoAmbienteDialog = false
                        confirmSelectedAmbiente = null
                        showQuickAmbienteDialog = true
                    }
                ) {
                    Text("Cadastrar Novo Ambiente", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    val isDark = false
    val inputBorderWidth = 1.dp
    val inputBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val inputContainerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface
    val modernTextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        focusedContainerColor = inputContainerColor,
        unfocusedContainerColor = inputContainerColor,
        errorBorderColor = MaterialTheme.colorScheme.error,
        errorLabelColor = MaterialTheme.colorScheme.error,
        errorContainerColor = inputContainerColor
    )

    fun salvar() {
        tagError = tag.isBlank()

        if (tag.isBlank()) {
            Toast.makeText(context, "Identificação / TAG é obrigatória", Toast.LENGTH_SHORT).show()
        } else if (selectedAmbiente == null) {
            showConfirmNoAmbienteDialog = true
        } else {
            val eqToSave = if (equipamentoToEdit != null) {
                equipamentoToEdit.copy(
                    ambienteId = selectedAmbiente!!.id,
                    tag = tag.trim().uppercase(),
                    tipo = tipo,
                    marca = marca.trim(),
                    modelo = modelo.trim().uppercase(),
                    capacidadeBtu = capacidade.toIntOrNull() ?: 12000,
                    numeroSerie = serial.trim().uppercase(),
                    status = status,
                    dataInstalacao = dataInstalacao,
                    observacoes = observacoes.trim(),
                    potenciaW = potenciaW.trim(),
                    tensao = tensao,
                    sistema = sistema,
                    ciclo = ciclo,
                    fluidoRefrigerante = fluido.trim()
                ).withFotos(fotosEquipamento)
            } else {
                Equipamento(
                    clienteId = clienteId,
                    ambienteId = selectedAmbiente!!.id,
                    tag = tag.trim().uppercase(),
                    tipo = tipo,
                    marca = marca.trim(),
                    modelo = modelo.trim().uppercase(),
                    capacidadeBtu = capacidade.toIntOrNull() ?: 12000,
                    numeroSerie = serial.trim().uppercase(),
                    status = status,
                    dataInstalacao = dataInstalacao,
                    observacoes = observacoes.trim(),
                    potenciaW = potenciaW.trim(),
                    tensao = tensao,
                    sistema = sistema,
                    ciclo = ciclo,
                    fluidoRefrigerante = fluido.trim()
                ).withFotos(fotosEquipamento)
            }
            viewModel.salvarEquipamento(eqToSave)
            val msg = if (equipamentoToEdit != null) {
                "Equipamento '${eqToSave.tag}' atualizado com sucesso!"
            } else {
                "Equipamento '${eqToSave.tag}' cadastrado com sucesso!"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            onSuccess(eqToSave)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = if (equipamentoToEdit != null) "Editar Equipamento" else "Cadastrar Equipamento",
                subtitle = if (equipamentoToEdit != null) equipamentoToEdit.tag else (selectedAmbiente?.nome ?: ""),
                applyStatusBarPadding = true,
                onBackClick = onDismiss,
                actions = {
                    if (equipamentoToEdit == null && onCameraScanRequested != null) {
                        HeaderCameraSquareButton(
                            onClick = onCameraScanRequested,
                            onFiveSecondHold = onCameraLongHold5s,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
                    }
                    HeaderSaveSquareButton(
                        onClick = { salvar() },
                        containerColor = Color.White.copy(alpha = 0.16f),
                        borderColor = Color.White.copy(alpha = 0.28f),
                        sizeDp = 36.dp,
                        cornerRadiusDp = 10.dp
                    )
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(
                    indication = null,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                ) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Identificação do Equipamento
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "IDENTIFICAÇÃO DO EQUIPAMENTO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Identificador TAG
                        Column {
                            Text(
                                text = "Identificação / TAG *",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (tagError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = tag,
                                onValueChange = {
                                    tag = it
                                    tagError = it.isBlank()
                                },
                                isError = tagError,
                                placeholder = { Text("Ex: Split-02, AC-CPD", fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Tag,
                                        contentDescription = null,
                                        tint = if (tagError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                colors = modernTextFieldColors
                            )
                            if (tagError) {
                                Text(
                                    text = "Identificação / TAG é obrigatória.",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                )
                            }
                        }

                        // Tipo de Equipamento
                        Column {
                            Text(
                                text = "Tipo de Equipamento *",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = tipo,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    textStyle = LocalTextStyle.current.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp
                                    ),
                                    colors = modernTextFieldColors,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { tipoDropdownExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = tipoDropdownExpanded,
                                    onDismissRequest = { tipoDropdownExpanded = false },
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    listOf(
                                        "Split" to Icons.Default.AcUnit,
                                        "Janela" to Icons.Default.GridOn,
                                        "Central" to Icons.Default.Settings,
                                        "Fan Coil" to Icons.Default.Air,
                                        "Cassete" to Icons.Default.TripOrigin,
                                        "Piso Teto" to Icons.Default.Layers,
                                        "Chiller" to Icons.Default.Kitchen
                                    ).forEach { (t, icon) ->
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            text = { Text(t, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface) },
                                            onClick = {
                                                tipo = t
                                                tipoDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Marca
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Marca *",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = marca,
                                    onValueChange = {
                                        marca = it
                                        marcaDropdownExpanded = true
                                    },
                                    placeholder = { Text("Selecione ou digite para buscar", fontSize = 12.sp) },
                                    trailingIcon = {
                                        IconButton(onClick = { marcaDropdownExpanded = !marcaDropdownExpanded }) {
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    colors = modernTextFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )
                                DropdownMenu(
                                    expanded = marcaDropdownExpanded,
                                    onDismissRequest = { marcaDropdownExpanded = false },
                                    properties = androidx.compose.ui.window.PopupProperties(focusable = false),
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp))
                                        .heightIn(max = 280.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    if (filteredMarcasList.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Nenhuma marca encontrada") },
                                            onClick = {}
                                        )
                                    } else {
                                        filteredMarcasList.forEach { m ->
                                            val isSelected = m.equals(marca.trim(), ignoreCase = true)
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Label,
                                                        contentDescription = null,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                text = {
                                                    Text(
                                                        text = m,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                onClick = {
                                                    marca = m
                                                    marcaDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { showNewBrandInput = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Cadastrar Nova Marca",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Modelo
                        Column {
                            Text(
                                text = "Modelo",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = modelo,
                                onValueChange = { modelo = it },
                                placeholder = { Text("Ex: ASNW09GDSH0", fontSize = 12.sp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                singleLine = true
                            )
                        }

                        // Capacidade Térmica (BTU/h)
                        Column {
                            Text(
                                text = "Capacidade Térmica (BTU/h) *",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = "$capacidade BTU/h",
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    textStyle = LocalTextStyle.current.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp
                                    ),
                                    colors = modernTextFieldColors,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { capacidadeDropdownExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = capacidadeDropdownExpanded,
                                    onDismissRequest = { capacidadeDropdownExpanded = false },
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    listOf("9000", "12000", "18000", "24000", "30000", "36000", "48000", "60000").forEach { cap ->
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Thermostat, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            text = { Text("$cap BTU/h", fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                capacidade = cap
                                                capacidadeDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Card 2: Ambiente / Localização
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "AMBIENTE / LOCALIZAÇÃO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column {
                            Text(
                                text = "Ambiente Instalado",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = selectedAmbiente?.nome ?: "Sem ambiente",
                                    onValueChange = {},
                                    readOnly = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.MeetingRoom,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    textStyle = LocalTextStyle.current.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp
                                    ),
                                    colors = modernTextFieldColors,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { selectAmbDropdownExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = selectAmbDropdownExpanded,
                                    onDismissRequest = { selectAmbDropdownExpanded = false },
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp)) },
                                        text = { Text("Sem ambiente", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                        onClick = {
                                            selectedAmbiente = null
                                            selectAmbDropdownExpanded = false
                                        }
                                    )
                                    if (ambientes.isNotEmpty()) {
                                        HorizontalDivider()
                                        ambientes.forEach { amb ->
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                                text = { Text(amb.nome, fontWeight = FontWeight.Medium) },
                                                onClick = {
                                                    selectedAmbiente = amb
                                                    ambError = false
                                                    selectAmbDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { showQuickAmbienteDialog = true },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Cadastrar novo ambiente",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Especificações Técnicas
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "ESPECIFICAÇÕES TÉCNICAS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Número de Série
                        Column {
                            Text(
                                text = "Número de Série / Chassi",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = serial,
                                onValueChange = { serial = it },
                                placeholder = { Text("Ex: S/N 847293-A", fontSize = 12.sp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                singleLine = true
                            )
                        }

                        // Potência & Tensão
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Potência (Watts)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = potenciaW,
                                    onValueChange = { potenciaW = it },
                                    placeholder = { Text("Ex: 1080W", fontSize = 12.sp) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tensão *",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = tensao,
                                    onValueChange = { tensao = it },
                                    placeholder = { Text("Ex: 220V", fontSize = 12.sp) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }
                        }

                        // Gás
                        SelectableBadgeRow(
                            title = "Gás Refrigerante *",
                            options = listOf("R-410A", "R-32", "R-22"),
                            selectedValue = fluido,
                            onSelected = { fluido = it },
                            activeColor = MaterialTheme.colorScheme.primary,
                            textColor = MaterialTheme.colorScheme.onPrimary
                        )

                        // Ciclo
                        SelectableBadgeRow(
                            title = "Ciclo de Funcionamento *",
                            options = listOf("Frio", "Quente", "Quente/Frio"),
                            selectedValue = ciclo,
                            onSelected = { ciclo = it },
                            activeColor = MaterialTheme.colorScheme.primary,
                            textColor = MaterialTheme.colorScheme.onPrimary
                        )

                        // Tecnologia
                        SelectableBadgeRow(
                            title = "Tecnologia (Compressor) *",
                            options = listOf("Inverter", "Convencional"),
                            selectedValue = sistema,
                            onSelected = { sistema = it },
                            activeColor = MaterialTheme.colorScheme.primary,
                            textColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Card 4: Detalhes Adicionais & Status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "DETALHES ADICIONAIS & STATUS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Data de Instalação
                        Column {
                            Text(
                                text = "Data de Instalação",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = dataInstalacao,
                                    onValueChange = { dataInstalacao = it },
                                    readOnly = true,
                                    placeholder = { Text("Selecione a data de instalação", fontSize = 12.sp) },
                                    trailingIcon = {
                                        IconButton(onClick = { datePickerDialog.show() }) {
                                            Icon(
                                                Icons.Default.CalendarToday,
                                                contentDescription = "Selecionar data",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    textStyle = LocalTextStyle.current.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp
                                    ),
                                    colors = modernTextFieldColors,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { datePickerDialog.show() }
                                )
                            }
                        }

                        // Observações Gerais
                        Column {
                            Text(
                                text = "Observações Gerais",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = observacoes,
                                onValueChange = { observacoes = it },
                                placeholder = { Text("Insira o histórico rápido, acesso ou restrição", fontSize = 12.sp) },
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                shape = RoundedCornerShape(12.dp),
                                maxLines = 4
                            )
                        }

                        // Status Geral
                        SelectableBadgeRow(
                            title = "Status do Equipamento *",
                            options = listOf("Ativo", "Inativo", "Manutenção"),
                            selectedValue = status,
                            onSelected = { status = it },
                            activeColor = when (status) {
                                "Ativo" -> Color(0xFF047857)
                                "Inativo" -> Color(0xFF991B1B)
                                else -> Color(0xFFF59E0B)
                            },
                            textColor = Color.White
                        )
                    }
                }
            }

            // Card 5: Fotos do Equipamento
            item {
                EtiquetasEquipamentoFormCard(
                    fotos = fotosEquipamento,
                    onFotosChanged = { fotosEquipamento = it },
                    isPremium = premiumAtivo,
                    onPremiumRequired = {
                        viewModel.triggerLimitation("Limite do Plano FREE! O anexo de fotos nos Equipamentos é exclusivo do plano PREMIUM.")
                    }
                )
            }

            // Salvar Button
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { salvar() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (equipamentoToEdit != null) "Salvar Alterações" else "Salvar Equipamento",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
