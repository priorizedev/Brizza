package com.priorizedev.brizza.ui.screens

import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibrationEffect
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.QrCodeUtils
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteQrCodesScreen(
    cliente: Cliente,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDark = false

    val equipamentosAll by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val ambientes by viewModel.ambientesState.collectAsStateWithLifecycle()
    val empresaNome by viewModel.companyName.collectAsStateWithLifecycle()

    val clienteEquipamentos = remember(equipamentosAll, cliente.id) {
        equipamentosAll.filter { it.clienteId == cliente.id }
    }

    var searchQuery by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var isMassQrMode by remember { mutableStateOf(false) }

    val filteredEquipamentos = remember(clienteEquipamentos, searchQuery, ambientes) {
        if (searchQuery.isBlank()) {
            clienteEquipamentos
        } else {
            val q = searchQuery.trim()
            clienteEquipamentos.filter { eq ->
                val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: ""
                eq.tag.contains(q, ignoreCase = true) ||
                eq.modelo.contains(q, ignoreCase = true) ||
                eq.marca.contains(q, ignoreCase = true) ||
                eq.tipo.contains(q, ignoreCase = true) ||
                eq.numeroSerie.contains(q, ignoreCase = true) ||
                ambNome.contains(q, ignoreCase = true)
            }
        }
    }

    // Persistência local dos IDs que já tiveram QR Codes gerados
    val sharedPrefs = remember { context.getSharedPreferences("qr_codes_prefs", Context.MODE_PRIVATE) }
    var generatedIds by remember {
        mutableStateOf(sharedPrefs.getStringSet("generated_qr_ids", emptySet()) ?: emptySet())
    }

    fun markEquipmentAsGenerated(equipId: String) {
        val newSet = generatedIds.toMutableSet().apply { add(equipId) }
        generatedIds = newSet
        sharedPrefs.edit().putStringSet("generated_qr_ids", newSet).apply()
        viewModel.setEquipamentoQrCodeGerado(equipId, true)
    }

    fun markMultipleAsGenerated(equipIds: List<String>) {
        val newSet = generatedIds.toMutableSet().apply { addAll(equipIds) }
        generatedIds = newSet
        sharedPrefs.edit().putStringSet("generated_qr_ids", newSet).apply()
        viewModel.setAllEquipamentosQrCodeGerado(equipIds, true)
    }

    var selectedEquipmentForModal by remember { mutableStateOf<Equipamento?>(null) }

    if (isMassQrMode) {
        BackHandler {
            isMassQrMode = false
        }
        MassQrCodeScreen(
            isDark = isDark,
            cliente = cliente,
            equipamentos = clienteEquipamentos,
            ambientes = ambientes,
            empresaNome = empresaNome,
            onConfirmGeneration = { selectedIds ->
                markMultipleAsGenerated(selectedIds)
            },
            onBack = { isMassQrMode = false }
        )
    } else {
        BackHandler {
            onBack()
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "QR Codes",
                    subtitle = cliente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = onBack,
                    actions = {
                        // Menu de 3 pontinhos
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Mais Opções",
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
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color(0xFF0189FB),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Gerar QR codes em massa",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp
                                            )
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        if (!viewModel.premiumAtivo.value) {
                                            viewModel.triggerLimitation("Limite do Plano FREE! A geração de QR Codes em massa é exclusiva para membros do plano PREMIUM.")
                                        } else {
                                            isMassQrMode = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                )
            },
            containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // BARRA DE PESQUISA / FILTRO DE EQUIPAMENTOS
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Buscar por marca, ambiente ou tag...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = Color(0xFF0189FB),
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpar busca",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = if (isDark) Color(0xFF161E2E) else Color.White,
                            unfocusedContainerColor = if (isDark) Color(0xFF161E2E) else Color.White,
                            focusedBorderColor = Color(0xFF0189FB),
                            unfocusedBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0),
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Cabeçalho da Lista de Equipamentos e estatística pequena
                item {
                    val totalCount = clienteEquipamentos.size
                    val geradosCount = clienteEquipamentos.count { it.qrCodeGerado || generatedIds.contains(it.id) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (searchQuery.isNotBlank()) "Resultados da Busca (${filteredEquipamentos.size})" else "Equipamentos do Cliente",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Total: $totalCount • Gerados: $geradosCount",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                            )
                        }

                        if (searchQuery.isNotBlank()) {
                            Surface(
                                color = Color(0xFF0189FB).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Filtro ativo",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0189FB),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                if (clienteEquipamentos.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF161E2E) else Color.White,
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Nenhum equipamento cadastrado para este cliente.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                } else if (filteredEquipamentos.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF161E2E) else Color.White,
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.SearchOff, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Nenhum equipamento encontrado para \"$searchQuery\".",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { searchQuery = "" },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Limpar busca", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredEquipamentos) { eq ->
                        val isGenerated = eq.qrCodeGerado || generatedIds.contains(eq.id)
                        val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Geral"

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    markEquipmentAsGenerated(eq.id)
                                    selectedEquipmentForModal = eq
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color(0xFF0189FB).copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "TAG: ${eq.tag.ifBlank { "S/ TAG" }}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color(0xFF0189FB),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    if (isGenerated) {
                                        Surface(
                                            color = if (isDark) Color(0xFF047857) else Color(0xFFDCFCE7),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = if (isDark) Color(0xFFA7F3D0) else Color(0xFF047857),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "QR Code Gerado",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) Color(0xFFA7F3D0) else Color(0xFF047857)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "${eq.marca} ${eq.modelo}".ifBlank { "Ar Condicionado" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "${eq.tipo} • ${eq.capacidadeBtu} BTU/h • Fluido: ${eq.fluidoRefrigerante.ifBlank { "R-410A" }}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (eq.numeroSerie.isNotBlank()) {
                                    Text(
                                        text = "N° Série: ${eq.numeroSerie}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    text = "Ambiente: $ambNome",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF64748B)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Botão Ver / Gerar QR Code
                                Button(
                                    onClick = {
                                        if (!viewModel.premiumAtivo.value) {
                                            viewModel.triggerLimitation("Limite do Plano FREE! A geração de QR Codes é exclusiva para membros do plano PREMIUM.")
                                        } else {
                                            markEquipmentAsGenerated(eq.id)
                                            selectedEquipmentForModal = eq
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isGenerated) Color(0xFF0189FB).copy(alpha = 0.12f) else Color(0xFF0189FB),
                                        contentColor = if (isGenerated) Color(0xFF0189FB) else Color.White
                                    ),
                                    border = if (isGenerated) BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.4f)) else null,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isGenerated) Icons.Default.Visibility else Icons.Default.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (isGenerated) Color(0xFF0189FB) else Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isGenerated) "Ver QR Code" else "Gerar QR Code",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isGenerated) Color(0xFF0189FB) else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Modal do QR Code Individual
        selectedEquipmentForModal?.let { eq ->
            val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Geral"
            QrCodeEquipmentDialog(
                isDark = isDark,
                equipamento = eq,
                clienteNome = cliente.nome,
                ambienteNome = ambNome,
                empresaNome = empresaNome,
                onDismiss = { selectedEquipmentForModal = null }
            )
        }
    }
}

/**
 * Helper para feedback tátil responsivo em interações do usuário
 */
private fun triggerHapticSelection(context: Context, haptic: androidx.compose.ui.hapticfeedback.HapticFeedback? = null) {
    try {
        haptic?.performHapticFeedback(HapticFeedbackType.LongPress)
    } catch (_: Exception) {}
    try {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(35)
        }
    } catch (_: Exception) {}
}

/**
 * TELA CHEIA COMPLETA DE GERAÇÃO EM MASSA (IGUAL A OUTRAS TELAS DO APP, INTEGRAÇÃO 100% NATIVA)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassQrCodeScreen(
    isDark: Boolean,
    cliente: Cliente,
    equipamentos: List<Equipamento>,
    ambientes: List<Ambiente>,
    empresaNome: String,
    onConfirmGeneration: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Por padrão todos vêm MARCADOS
    var selectedIds by remember(equipamentos) {
        mutableStateOf(equipamentos.map { it.id }.toSet())
    }

    // Formato escolhido: "INTEIRO" (Etiqueta com dados) ou "SOMENTE_QR"
    var selectedFormat by remember { mutableStateOf("INTEIRO") }

    var showConfirmationModal by remember { mutableStateOf(false) }
    var isGeneratingLoading by remember { mutableStateOf(false) }
    var isGeneratedDone by remember { mutableStateOf(false) }
    var generatedPdfFile by remember { mutableStateOf<File?>(null) }

    val allSelected = selectedIds.size == equipamentos.size

    // Efeito de carregamento de 3 segundos
    LaunchedEffect(isGeneratingLoading) {
        if (isGeneratingLoading) {
            val selectedList = equipamentos.filter { selectedIds.contains(it.id) }
            onConfirmGeneration(selectedList.map { it.id })

            val pdfFile = QrCodeUtils.generateSelectedEquipmentsPdf(
                context = context,
                cliente = cliente,
                equipamentos = selectedList,
                ambientes = ambientes,
                empresaNome = empresaNome,
                formatType = selectedFormat
            )

            delay(3000L) // Exatamente 3 segundos de carregamento
            generatedPdfFile = pdfFile
            isGeneratingLoading = false
            isGeneratedDone = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Geração em Massa",
                subtitle = cliente.nome,
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        },
        bottomBar = {
            // FIXAÇÃO DO BOTÃO "CONTINUAR E GERAR" NO RODAPÉ FIXO PARA GARANTIR VISIBILIDADE 100%
            if (!isGeneratingLoading && !isGeneratedDone) {
                Surface(
                    color = if (isDark) Color(0xFF161E2E) else Color.White,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = { showConfirmationModal = true },
                            enabled = selectedIds.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0189FB),
                                disabledContainerColor = Color(0xFF0189FB).copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Continuar e Gerar (${selectedIds.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isGeneratingLoading) {
                // TELA DE CARREGANDO POR 3 SEGUNDOS
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(56.dp),
                        color = Color(0xFF0189FB),
                        strokeWidth = 4.dp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Gerando QR codes...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Aguarde um instante enquanto preparamos ${selectedIds.size} etiqueta(s) em alta definição.",
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (!isGeneratedDone) {
                // LISTA SELECIONÁVEL DE EQUIPAMENTOS
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Seleção do Formato
                    item {
                        Column {
                            Text(
                                text = "Formato da Etiqueta",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0189FB)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) Color(0xFF161E2E) else Color.White,
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selectedFormat == "INTEIRO") Color(0xFF0189FB) else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                triggerHapticSelection(context, haptic)
                                                selectedFormat = "INTEIRO"
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ReceiptLong,
                                                contentDescription = null,
                                                tint = if (selectedFormat == "INTEIRO") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Inteiro (Dados)",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selectedFormat == "INTEIRO") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selectedFormat == "SOMENTE_QR") Color(0xFF0189FB) else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                triggerHapticSelection(context, haptic)
                                                selectedFormat = "SOMENTE_QR"
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.QrCode2,
                                                contentDescription = null,
                                                tint = if (selectedFormat == "SOMENTE_QR") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Somente QR",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selectedFormat == "SOMENTE_QR") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    // Cabeçalho dos Equipamentos e Botão de Marcar/Desmarcar
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Equipamentos (${selectedIds.size}/${equipamentos.size})",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0189FB)
                            )

                            TextButton(
                                onClick = {
                                    triggerHapticSelection(context, haptic)
                                    selectedIds = if (allSelected) emptySet() else equipamentos.map { it.id }.toSet()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (allSelected) "Desmarcar todos" else "Marcar todos",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0189FB)
                                )
                            }
                        }
                    }

                    // Cards Elegantes de Equipamento com Bordas Finas
                    items(equipamentos) { eq ->
                        val isChecked = selectedIds.contains(eq.id)
                        val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Geral"

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChecked) {
                                    if (isDark) Color(0xFF0189FB).copy(alpha = 0.10f) else Color(0xFFEBF5FF)
                                } else {
                                    if (isDark) Color(0xFF161E2E) else Color.White
                                }
                            ),
                            border = BorderStroke(
                                width = 1.dp, // BORDA FINA E ELEGANTE
                                color = if (isChecked) {
                                    Color(0xFF0189FB)
                                } else {
                                    if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    triggerHapticSelection(context, haptic)
                                    selectedIds = if (isChecked) selectedIds - eq.id else selectedIds + eq.id
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Informações Principais
                                Column(modifier = Modifier.weight(1f)) {
                                    // TAG no topo
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = if (isChecked) Color(0xFF0189FB).copy(alpha = 0.15f) else Color(0xFF0189FB).copy(alpha = 0.10f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "TAG: ${eq.tag.ifBlank { "S/ TAG" }}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = if (isChecked) Color(0xFF0189FB) else Color(0xFF0189FB),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Marca e BTUs (sem o modelo)
                                    Text(
                                        text = "${eq.marca.ifBlank { "Equipamento" }} • ${eq.capacidadeBtu} BTU/h",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Spacer(modifier = Modifier.height(2.dp))

                                    // Nome do Ambiente diretamente (sem a palavra "Ambiente:") + Tipo
                                    Text(
                                        text = "$ambNome • ${eq.tipo}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // Marcador do lado direito
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        triggerHapticSelection(context, haptic)
                                        selectedIds = if (checked == true) selectedIds + eq.id else selectedIds - eq.id
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Color(0xFF0189FB),
                                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                )
                            }
                        }
                    }
                }
            } else {
                // STEP 3: QR Codes Gerados com Sucesso + Opções de Ação
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF166534).copy(alpha = 0.15f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF166534),
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Foram Gerados ${selectedIds.size} QR Codes!",
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "As etiquetas foram geradas no formato ${if (selectedFormat == "INTEIRO") "Etiqueta Completa" else "Somente QR Code"}.",
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Opção 1: Salvar em PDF
                    Button(
                        onClick = {
                            generatedPdfFile?.let { pdf ->
                                QrCodeUtils.shareLabelsPdf(context, pdf)
                            } ?: run {
                                Toast.makeText(context, "Erro ao carregar PDF", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvar em PDF", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Opção 2: Enviar pelo WhatsApp
                    Button(
                        onClick = {
                            generatedPdfFile?.let { pdf ->
                                val desc = if (selectedFormat == "INTEIRO") "Etiquetas QR Code em lote" else "QR Codes em lote"
                                QrCodeUtils.shareFileToWhatsApp(
                                    context = context,
                                    file = pdf,
                                    mimeType = "application/pdf",
                                    messageText = "$desc do cliente ${cliente.nome}"
                                )
                            } ?: run {
                                Toast.makeText(context, "Erro ao carregar arquivo", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mandar por WhatsApp", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Opção 3: Imprimir
                    OutlinedButton(
                        onClick = {
                            generatedPdfFile?.let { pdf ->
                                QrCodeUtils.printPdfFile(context, pdf)
                            } ?: run {
                                Toast.makeText(context, "Erro ao carregar PDF para impressão", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF0189FB))
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color(0xFF0189FB))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Imprimir", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color(0xFF0189FB))
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TextButton(onClick = onBack) {
                        Text("Concluir", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // CONFIRMAÇÃO DA GERAÇÃO EM MASSA
    if (showConfirmationModal) {
        AlertDialog(
            onDismissRequest = { showConfirmationModal = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFF0189FB),
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Confirmar Geração em Massa",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.5.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Serão gerados QR codes em massa para ${selectedIds.size} equipamento(s) no formato ${if (selectedFormat == "INTEIRO") "Etiqueta Completa" else "Somente QR Code"}.\n\nDeseja confirmar e prosseguir?",
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmationModal = false
                        isGeneratingLoading = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                ) {
                    Text("Confirmar e Gerar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmationModal = false },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancelar", fontSize = 13.5.sp)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
        )
    }
}
