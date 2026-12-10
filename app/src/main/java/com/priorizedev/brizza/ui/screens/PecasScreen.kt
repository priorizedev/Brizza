package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.Peca
import com.priorizedev.brizza.data.model.ServicoRealizado
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PecasScreen(
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val pecas by viewModel.pecasState.collectAsStateWithLifecycle()
    val servicosRealizados by viewModel.servicosRealizadosState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(0) } // 0 = Peças, 1 = Serviços
    var searchQuery by remember { mutableStateOf("") }

    // Dialog & Edit States for PEÇAS
    var showPecaDialog by remember { mutableStateOf(false) }
    var selectedPecaForEdit by remember { mutableStateOf<Peca?>(null) }
    var selectedPecaForDetails by remember { mutableStateOf<Peca?>(null) }
    var showPecaMenuDetails by remember { mutableStateOf(false) }

    var pecaNomeInput by remember { mutableStateOf("") }
    var pecaMarcaInput by remember { mutableStateOf("") }
    var pecaPrecoInput by remember { mutableStateOf("") }
    var pecaUnidadeInput by remember { mutableStateOf("UN") }
    var pecaDetalhesInput by remember { mutableStateOf("") }
    var showPecaValidationError by remember { mutableStateOf(false) }

    // Dialog & Edit States for SERVIÇOS
    var showServicoDialog by remember { mutableStateOf(false) }
    var selectedServicoForEdit by remember { mutableStateOf<ServicoRealizado?>(null) }
    var selectedServicoForDetails by remember { mutableStateOf<ServicoRealizado?>(null) }
    var showServicoMenuDetails by remember { mutableStateOf(false) }

    var servicoDescInput by remember { mutableStateOf("") }
    var servicoValorInput by remember { mutableStateOf("") }
    var servicoTempoInput by remember { mutableStateOf("") }
    var showServicoValidationError by remember { mutableStateOf(false) }

    // Filter parts
    val filteredPecas = remember(pecas, searchQuery) {
        if (searchQuery.isBlank()) {
            pecas
        } else {
            pecas.filter {
                it.nome.contains(searchQuery, ignoreCase = true) ||
                it.marca.contains(searchQuery, ignoreCase = true) ||
                it.detalhes.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // Filter services
    val filteredServicos = remember(servicosRealizados, searchQuery) {
        if (searchQuery.isBlank()) {
            servicosRealizados
        } else {
            servicosRealizados.filter {
                it.descricao.contains(searchQuery, ignoreCase = true) ||
                it.tempoEstimado.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                // Ultra compact custom top bar (diminuir espaço acima do titulo da página)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Peças & Serviços",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 19.sp
                    )
                }

                // Dual Tabs for elegant view navigation
                TabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    containerColor = Color.Transparent,
                    divider = {}
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Peças", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Serviços", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        selectedPecaForEdit = null
                        pecaNomeInput = ""
                        pecaMarcaInput = ""
                        pecaPrecoInput = ""
                        pecaUnidadeInput = "UN"
                        pecaDetalhesInput = ""
                        showPecaValidationError = false
                        showPecaDialog = true
                    } else {
                        selectedServicoForEdit = null
                        servicoDescInput = ""
                        servicoValorInput = ""
                        servicoTempoInput = ""
                        showServicoValidationError = false
                        showServicoDialog = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = "Novo") },
                text = {
                    Text(
                        text = if (selectedTab == 0) "Adicionar Peça" else "Adicionar Serviço",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Modern Search Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (selectedTab == 0) "Buscar peça por nome, marca..." else "Buscar serviço por descrição..."
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar")
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }

            // Summary Info Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val totalCount = if (selectedTab == 0) filteredPecas.size else filteredServicos.size
                Text(
                    text = "Mostrando $totalCount item(ns)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // TAB 0: PEÇAS LIST
            if (selectedTab == 0) {
                if (filteredPecas.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(80.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (searchQuery.isEmpty()) "Nenhuma peça cadastrada" else "Nenhum resultado encontrado",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isEmpty()) "Adicione novos itens clicando no botão para controle de estoque." else "Tente buscar por termos diferentes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredPecas, key = { it.id }) { peca ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPecaForDetails = peca
                                    },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Build,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = peca.nome,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = peca.marca.ifEmpty { "Genérica" },
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = String.format("R$ %.2f", peca.preco),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // TAB 1: SERVIÇOS LIST
                if (filteredServicos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(80.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (searchQuery.isEmpty()) "Nenhum serviço cadastrado" else "Nenhum resultado encontrado",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isEmpty()) "Adicione novos serviços clicando no botão abaixo para utilizar em ordens e orçamentos." else "Tente buscar por termos diferentes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredServicos, key = { it.id }) { servico ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedServicoForDetails = servico
                                    },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Build,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = servico.descricao,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (servico.tempoEstimado.isNotBlank()) "Tempo: ${servico.tempoEstimado}" else "Tempo: sob demanda",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = String.format("R$ %.2f", servico.valor),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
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

    // Full Screen Form for Create/Edit Part
    if (showPecaDialog) {
        val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
        val marcas by viewModel.marcasEquipamentosState.collectAsStateWithLifecycle()
        val unidadesPrincipais = listOf(
            "UN" to "Unidade",
            "M" to "Metro",
            "KG" to "Quilograma",
            "KIT" to "Kit / Conjunto",
            "CX" to "Caixa",
            "PAR" to "Par",
            "RL" to "Rolo",
            "L" to "Litro",
            "M²" to "Metro Quadrado",
            "PCT" to "Pacote",
            "JG" to "Jogo"
        )
        val inputBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
        val inputBorderWidth = if (isDark) 0.75.dp else 1.dp
        val inputContainerColor = if (isDark) Color(0xFF0F172A) else Color.White
        val modernTextFieldColors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = inputBorderColor,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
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

        val salvarPecaAction = {
            val precoDouble = pecaPrecoInput.replace(",", ".").toDoubleOrNull()
            if (pecaNomeInput.isBlank() || precoDouble == null || precoDouble < 0) {
                showPecaValidationError = true
            } else {
                val uClean = pecaUnidadeInput.trim().ifBlank { "UN" }.uppercase()
                val targetPeca = selectedPecaForEdit?.copy(
                    nome = pecaNomeInput.trim(),
                    marca = pecaMarcaInput.trim(),
                    preco = precoDouble,
                    detalhes = pecaDetalhesInput.trim(),
                    unidade = uClean
                ) ?: Peca(
                    nome = pecaNomeInput.trim(),
                    marca = pecaMarcaInput.trim(),
                    preco = precoDouble,
                    detalhes = pecaDetalhesInput.trim(),
                    unidade = uClean
                )

                viewModel.salvarPeca(targetPeca)
                Toast.makeText(context, "Peça salva com sucesso!", Toast.LENGTH_SHORT).show()
                showPecaDialog = false
            }
        }

        BackHandler { showPecaDialog = false }
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = if (selectedPecaForEdit == null) "Cadastrar Nova Peça" else "Editar Peça",
                    subtitle = if (selectedPecaForEdit == null) "Preencha os campos obrigatórios (*)" else "Atualize os dados e clique em Salvar",
                    applyStatusBarPadding = true,
                    onBackClick = { showPecaDialog = false }
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isDark) Color(0xFF0F172A) else MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    border = BorderStroke(width = 0.5.dp, color = if (isDark) Color(0xFF1E293B) else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPecaDialog = false },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isDark) Color(0xFF1E293B) else Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(inputBorderWidth, if (isDark) Color(0xFF334155) else inputBorderColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { salvarPecaAction() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedPecaForEdit == null) "Salvar Peça" else "Atualizar Peça",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Identificação da Peça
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
                            text = "IDENTIFICAÇÃO DA PEÇA / COMPONENTE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Nome da Peça
                        Column {
                            val isNomeErr = showPecaValidationError && pecaNomeInput.isBlank()
                            Text(
                                text = "Nome da Peça / Material *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isNomeErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = pecaNomeInput,
                                onValueChange = {
                                    pecaNomeInput = it
                                    if (it.isNotBlank() && pecaPrecoInput.replace(",", ".").toDoubleOrNull() != null) {
                                        showPecaValidationError = false
                                    }
                                },
                                placeholder = { Text("Ex: Capacitor 35uF, Filtro de Ar Split...") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                isError = isNomeErr,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = null,
                                        tint = if (isNomeErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            )
                            if (isNomeErr) {
                                Text(
                                    text = "O nome da peça é obrigatório.",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                )
                            }
                        }

                        // Marca / Fabricante
                        Column {
                            Text(
                                text = "Marca / Fabricante (Opcional)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = pecaMarcaInput,
                                onValueChange = { pecaMarcaInput = it },
                                placeholder = { Text("Ex: Elgin, Daikin, Midea, Genérica...") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            )

                            val sugestoesMarcas = remember(marcas) {
                                (listOf("Genérica", "Original") + marcas.map { it.nome }).distinct().take(10)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(sugestoesMarcas) { mSug ->
                                    val isSelectedMarca = pecaMarcaInput.equals(mSug, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier.clickable {
                                            pecaMarcaInput = if (isSelectedMarca) "" else mSug
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelectedMarca) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else (if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                        border = BorderStroke(
                                            if (isSelectedMarca) 1.5.dp else 1.dp,
                                            if (isSelectedMarca) MaterialTheme.colorScheme.primary else inputBorderColor
                                        )
                                    ) {
                                        Text(
                                            text = mSug,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelectedMarca) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelectedMarca) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 2: Precificação e Unidade de Medida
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
                            text = "PRECIFICAÇÃO & UNIDADE DE MEDIDA",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isPrecoErr = showPecaValidationError && (pecaPrecoInput.isBlank() || pecaPrecoInput.replace(",", ".").toDoubleOrNull() == null)
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text(
                                    text = "Preço Unitário (R$) *",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPrecoErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = pecaPrecoInput,
                                    onValueChange = {
                                        pecaPrecoInput = it
                                        if (pecaNomeInput.isNotBlank() && it.replace(",", ".").toDoubleOrNull() != null) {
                                            showPecaValidationError = false
                                        }
                                    },
                                    placeholder = { Text("0,00") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    singleLine = true,
                                    isError = isPrecoErr,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.AttachMoney,
                                            contentDescription = null,
                                            tint = if (isPrecoErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                )
                            }

                            var unidadeDropdownExpanded by remember { mutableStateOf(false) }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Unidade *",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { unidadeDropdownExpanded = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = inputContainerColor,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = BorderStroke(inputBorderWidth, inputBorderColor),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = pecaUnidadeInput.ifBlank { "UN" }.uppercase(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Icon(
                                                imageVector = if (unidadeDropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                contentDescription = "Selecionar Unidade",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = unidadeDropdownExpanded,
                                        onDismissRequest = { unidadeDropdownExpanded = false },
                                        modifier = Modifier
                                            .heightIn(max = 260.dp)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)), RoundedCornerShape(12.dp)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        unidadesPrincipais.forEach { (sigla, desc) ->
                                            val isSelected = pecaUnidadeInput.equals(sigla, ignoreCase = true)
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column {
                                                            Text(sigla, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                        if (isSelected) {
                                                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    pecaUnidadeInput = sigla
                                                    unidadeDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showPecaValidationError && (pecaPrecoInput.isBlank() || pecaPrecoInput.replace(",", ".").toDoubleOrNull() == null)) {
                            Text(
                                text = "Informe um valor unitário válido.",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }

                        // Quick Unit Pills
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(unidadesPrincipais.take(7)) { (sigla, desc) ->
                                val selected = pecaUnidadeInput.ifBlank { "UN" }.equals(sigla, ignoreCase = true)
                                Surface(
                                    modifier = Modifier.clickable { pecaUnidadeInput = sigla },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else (if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else inputBorderColor
                                    )
                                ) {
                                    Text(
                                        text = "$sigla ($desc)",
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 3: Especificações & Detalhes Técnicos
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
                            text = "ESPECIFICAÇÕES & DETALHES TÉCNICOS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column {
                            Text(
                                text = "Detalhes Adicionais / Aplicação (Opcional)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = pecaDetalhesInput,
                                onValueChange = { pecaDetalhesInput = it },
                                placeholder = { Text("Especifique compatibilidade, código de referência ou aplicação (ex: Split 9.000 a 12.000 BTUs)...") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                maxLines = 5
                            )
                        }
                    }
                }
            }
        }
        return
    } else if (showServicoDialog) {
        BackHandler { showServicoDialog = false }
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = if (selectedServicoForEdit == null) "Cadastrar Serviço" else "Editar Serviço",
                    applyStatusBarPadding = true,
                    onBackClick = { showServicoDialog = false }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "DADOS DO SERVIÇO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = servicoDescInput,
                            onValueChange = { servicoDescInput = it },
                            label = { Text("Descrição do Serviço *", fontSize = 12.sp) },
                            placeholder = { Text("Ex: Carga de Gás R410a", fontSize = 12.sp) },
                            textStyle = TextStyle(fontSize = 13.sp),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            isError = showServicoValidationError && servicoDescInput.isBlank()
                        )

                        OutlinedTextField(
                            value = servicoValorInput,
                            onValueChange = { servicoValorInput = it },
                            label = { Text("Valor Estimado (R$) *", fontSize = 12.sp) },
                            placeholder = { Text("0.00", fontSize = 12.sp) },
                            textStyle = TextStyle(fontSize = 13.sp),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            leadingIcon = {
                                Icon(Icons.Default.AttachMoney, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            isError = showServicoValidationError && (servicoValorInput.isBlank() || servicoValorInput.replace(",", ".").toDoubleOrNull() == null)
                        )

                        OutlinedTextField(
                            value = servicoTempoInput,
                            onValueChange = { servicoTempoInput = it },
                            label = { Text("Tempo Estimado (Opcional)", fontSize = 12.sp) },
                            placeholder = { Text("Ex: 1 hora", fontSize = 12.sp) },
                            textStyle = TextStyle(fontSize = 13.sp),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        )

                        if (showServicoValidationError) {
                            Text(
                                text = "Por favor, insira a descrição e o valor válido.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                val valorDouble = servicoValorInput.replace(",", ".").toDoubleOrNull()
                                if (servicoDescInput.isBlank() || valorDouble == null) {
                                    showServicoValidationError = true
                                } else {
                                    val targetServico = selectedServicoForEdit?.copy(
                                        descricao = servicoDescInput.trim(),
                                        valor = valorDouble,
                                        tempoEstimado = servicoTempoInput.trim()
                                    ) ?: ServicoRealizado(
                                        descricao = servicoDescInput.trim(),
                                        valor = valorDouble,
                                        tempoEstimado = servicoTempoInput.trim()
                                    )

                                    viewModel.salvarServicoRealizado(targetServico)
                                    Toast.makeText(context, "Serviço salvo com sucesso!", Toast.LENGTH_SHORT).show()
                                    showServicoDialog = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Salvar Serviço", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog for Product Page DETAILS (Página do Produto for PEÇAS)
    if (selectedPecaForDetails != null) {
        val peca = selectedPecaForDetails!!
        Dialog(onDismissRequest = { selectedPecaForDetails = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Página do Produto",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )

                        Box {
                            IconButton(onClick = { showPecaMenuDetails = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Opções",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }

                            DropdownMenu(
                                expanded = showPecaMenuDetails,
                                onDismissRequest = { showPecaMenuDetails = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Editar Peça") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showPecaMenuDetails = false
                                        selectedPecaForEdit = peca
                                        pecaNomeInput = peca.nome
                                        pecaMarcaInput = peca.marca
                                        pecaPrecoInput = peca.preco.toString()
                                        pecaUnidadeInput = peca.unidade.ifBlank { "UN" }
                                        pecaDetalhesInput = peca.detalhes
                                        showPecaValidationError = false
                                        selectedPecaForDetails = null
                                        showPecaDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Excluir Peça", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showPecaMenuDetails = false
                                        viewModel.excluirPeca(peca)
                                        Toast.makeText(context, "${peca.nome} excluída com sucesso", Toast.LENGTH_SHORT).show()
                                        selectedPecaForDetails = null
                                    }
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "NOME",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = peca.nome,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MARCA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = peca.marca.ifEmpty { "Genérica" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PREÇO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = String.format("R$ %.2f", peca.preco),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(modifier = Modifier.weight(0.8f)) {
                                Text(
                                    text = "UNIDADE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = peca.unidade.ifBlank { "UN" }.uppercase(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "DETALHES / REFERÊNCIA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = peca.detalhes.ifEmpty { "Nenhum detalhe adicional inserido." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { selectedPecaForDetails = null },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Fechar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog for Service Page DETAILS (Página do Serviço for SERVIÇOS)
    if (selectedServicoForDetails != null) {
        val servico = selectedServicoForDetails!!
        Dialog(onDismissRequest = { selectedServicoForDetails = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Página do Serviço",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )

                        Box {
                            IconButton(onClick = { showServicoMenuDetails = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Opções",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }

                            DropdownMenu(
                                expanded = showServicoMenuDetails,
                                onDismissRequest = { showServicoMenuDetails = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Editar Serviço") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showServicoMenuDetails = false
                                        selectedServicoForEdit = servico
                                        servicoDescInput = servico.descricao
                                        servicoValorInput = servico.valor.toString()
                                        servicoTempoInput = servico.tempoEstimado
                                        showServicoValidationError = false
                                        selectedServicoForDetails = null
                                        showServicoDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Excluir Serviço", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showServicoMenuDetails = false
                                        viewModel.excluirServicoRealizado(servico)
                                        Toast.makeText(context, "${servico.descricao} excluído com sucesso", Toast.LENGTH_SHORT).show()
                                        selectedServicoForDetails = null
                                    }
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "DESCRIÇÃO DO SERVIÇO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = servico.descricao,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1.3f)) {
                                Text(
                                    text = "TEMPO ESTIMADO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = servico.tempoEstimado.ifEmpty { "Não definido" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(modifier = Modifier.weight(0.7f)) {
                                Text(
                                    text = "VALOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = String.format("R$ %.2f", servico.valor),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { selectedServicoForDetails = null },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Fechar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
