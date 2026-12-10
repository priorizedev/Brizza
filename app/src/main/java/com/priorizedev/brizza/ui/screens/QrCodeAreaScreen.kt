package com.priorizedev.brizza.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Vibrator
import android.os.VibrationEffect
import android.provider.MediaStore
import android.util.Size
import android.view.MotionEvent
import android.widget.Toast
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.QrCodeUtils
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrCodeWorkspaceSubScreen(
    isDark: Boolean,
    viewModel: ClimaGestViewModel?,
    onBackToTestArea: () -> Unit,
    onNavigateToNewOrder: ((Equipamento) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Gerar QR Code, 1: Ler QR Code

    // Estados para Geração
    val clientes by viewModel?.clientesState?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) }
    val equipamentos by viewModel?.equipamentosState?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) }
    val ambientes by viewModel?.ambientesState?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) }

    var selectedCliente by remember { mutableStateOf<Cliente?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var equipmentForQrModal by remember { mutableStateOf<Equipamento?>(null) }

    // Estados para Leitura
    var scannedEquipment by remember { mutableStateOf<Equipamento?>(null) }
    var scannedRawId by remember { mutableStateOf<String?>(null) }
    var isReadingActive by remember { mutableStateOf(true) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Central de QR Code",
                subtitle = "Etiquetas inteligentes vinculadas ao banco Supabase",
                applyStatusBarPadding = true,
                onBackClick = onBackToTestArea,
                actions = {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "EQUIPAMENTOS",
                            color = Color.White,
                            fontSize = 9.5.sp,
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
        ) {
            // Abas Superiores: Gerar QR Code vs Ler QR Code
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = if (isDark) Color(0xFF161E2E) else Color.White,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = { HorizontalDivider(color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)) }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gerar QR Code", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        isReadingActive = true
                    },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ler QR Code", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                )
            }

            // Conteúdo da Aba Selecionada
            when (selectedTab) {
                0 -> {
                    // TAB: GERAR QR CODE
                    GerarQrCodeTabContent(
                        isDark = isDark,
                        clientes = clientes,
                        equipamentos = equipamentos,
                        ambientes = ambientes,
                        selectedCliente = selectedCliente,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onSelectCliente = { selectedCliente = it },
                        onClearCliente = { selectedCliente = null },
                        onGenerateEquipmentQr = { equipmentForQrModal = it }
                    )
                }
                1 -> {
                    // TAB: LER QR CODE
                    LerQrCodeTabContent(
                        isDark = isDark,
                        equipamentos = equipamentos,
                        clientes = clientes,
                        ambientes = ambientes,
                        scannedEquipment = scannedEquipment,
                        scannedRawId = scannedRawId,
                        isReadingActive = isReadingActive,
                        onScanned = { rawCode ->
                            val cleanId = QrCodeUtils.extractEquipmentIdFromQr(rawCode)
                            scannedRawId = cleanId
                            val found = equipamentos.firstOrNull { 
                                it.id == cleanId || it.id == rawCode || it.numeroSerie.equals(cleanId, ignoreCase = true) || it.tag.equals(cleanId, ignoreCase = true)
                            }
                            scannedEquipment = found
                            isReadingActive = false
                        },
                        onResetScan = {
                            scannedEquipment = null
                            scannedRawId = null
                            isReadingActive = true
                        },
                        onOpenNewOrder = { eq ->
                            viewModel?.requestNewOrderFlow(eq)
                            onNavigateToNewOrder?.invoke(eq)
                            Toast.makeText(context, "Equipamento ${eq.tag} selecionado para nova O.S.", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    // Modal com QR Code ampliado, dados do equipamento e botão de impressão
    equipmentForQrModal?.let { eq ->
        val cliNome = clientes.firstOrNull { it.id == eq.clienteId }?.nome ?: "Cliente"
        val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Geral"

        QrCodeEquipmentDialog(
            isDark = isDark,
            equipamento = eq,
            clienteNome = cliNome,
            ambienteNome = ambNome,
            onDismiss = { equipmentForQrModal = null }
        )
    }
}

/**
 * ABA 1: GERAR QR CODE
 */
@Composable
fun GerarQrCodeTabContent(
    isDark: Boolean,
    clientes: List<Cliente>,
    equipamentos: List<Equipamento>,
    ambientes: List<Ambiente>,
    selectedCliente: Cliente?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectCliente: (Cliente) -> Unit,
    onClearCliente: () -> Unit,
    onGenerateEquipmentQr: (Equipamento) -> Unit
) {
    val filteredClientes = remember(clientes, searchQuery) {
        if (searchQuery.isBlank()) clientes
        else clientes.filter {
            it.nome.contains(searchQuery, ignoreCase = true) ||
            it.documento.contains(searchQuery, ignoreCase = true)
        }
    }

    val clienteEquipamentos = remember(selectedCliente, equipamentos) {
        if (selectedCliente == null) emptyList()
        else equipamentos.filter { it.clienteId == selectedCliente.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner explicativo
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF161E2E) else Color(0xFFEBF5FF)
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFBAE6FD))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFF0189FB),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Selecione um cliente para carregar seus equipamentos do Supabase. O QR Code gerado conterá o ID único do equipamento para fácil etiquetagem e leitura.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Se nenhum cliente foi selecionado, exibe busca e lista de clientes
        if (selectedCliente == null) {
            item {
                Text(
                    text = "1. Selecione o Cliente:",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar cliente por nome ou CPF/CNPJ...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF64748B)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpar")
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )
            }

            if (filteredClientes.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.PersonOff, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (clientes.isEmpty()) "Nenhum cliente cadastrado no Supabase." else "Nenhum cliente encontrado para a busca.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredClientes) { cli ->
                    val totalEquip = equipamentos.count { it.clienteId == cli.id }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCliente(cli) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0189FB).copy(alpha = 0.15f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Business, contentDescription = null, tint = Color(0xFF0189FB), modifier = Modifier.size(22.dp))
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cli.nome,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (cli.documento.isNotBlank()) cli.documento else "Sem documento informado",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$totalEquip equipamento(s) cadastrado(s)",
                                    fontSize = 11.sp,
                                    color = Color(0xFF0189FB),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF64748B))
                        }
                    }
                }
            }
        } else {
            // Cliente Selecionado: Mostra banner do cliente e todos os seus equipamentos
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color(0xFFEBF5FF)
                    ),
                    border = BorderStroke(1.5.dp, Color(0xFF0189FB))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cliente Selecionado",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0189FB)
                                )
                            }

                            TextButton(onClick = onClearCliente) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Trocar Cliente", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = selectedCliente.nome,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selectedCliente.documento.isNotBlank()) {
                            Text(
                                text = "Doc: ${selectedCliente.documento}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedCliente.endereco.isNotBlank()) {
                            Text(
                                text = "Endereço: ${selectedCliente.endereco}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2. Equipamentos do Cliente (${clienteEquipamentos.size}):",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (clienteEquipamentos.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = if (isDark) Color(0xFF1E293B) else Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFBBF24))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nenhum equipamento cadastrado para este cliente.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isDark) Color.White else Color(0xFF92400E)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Cadastre equipamentos no menu Clientes ou utilize o gerador de testes do Supabase.",
                                fontSize = 11.5.sp,
                                color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF92400E)
                            )
                        }
                    }
                }
            } else {
                items(clienteEquipamentos) { eq ->
                    val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Ambiente Padrão"
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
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

                                Surface(
                                    color = if (eq.status.equals("Ativo", true)) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = eq.status,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (eq.status.equals("Ativo", true)) Color(0xFF047857) else Color(0xFF991B1B),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "${eq.marca} ${eq.modelo}".ifBlank { "Ar Condicionado" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = "${eq.tipo} • ${eq.capacidadeBtu} BTU • Fluido: ${eq.fluidoRefrigerante.ifBlank { "R-410A" }}",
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

                            // ID do Supabase
                            Text(
                                text = "ID Supabase: ${eq.id}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF0189FB)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // BOTÃO DE GERAR QR CODE
                            Button(
                                onClick = { onGenerateEquipmentQr(eq) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gerar QR Code deste Equipamento", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * ABA 2: LER QR CODE (Câmera + Scanner + Simulação para Emulador)
 */
@Composable
fun LerQrCodeTabContent(
    isDark: Boolean,
    equipamentos: List<Equipamento>,
    clientes: List<Cliente>,
    ambientes: List<Ambiente>,
    scannedEquipment: Equipamento?,
    scannedRawId: String?,
    isReadingActive: Boolean,
    onScanned: (String) -> Unit,
    onResetScan: () -> Unit,
    onOpenNewOrder: (Equipamento) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Permissão da câmera necessária para escanear QR Code", Toast.LENGTH_SHORT).show()
        }
    }

    // Seletor de imagem da galeria (fallback para fotos de etiquetas)
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it)) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                }

                val decoded = QrCodeUtils.decodeQrFromBitmap(bitmap)
                if (decoded != null) {
                    onScanned(decoded)
                    Toast.makeText(context, "QR Code lido com sucesso!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Nenhum QR Code legível identificado na foto selecionada", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Erro ao processar imagem: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Se já foi escaneado com sucesso, mostra o Resultado Detalhado do Equipamento
        if (scannedRawId != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(2.dp, if (scannedEquipment != null) Color(0xFF10B981) else Color(0xFFEF4444))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = if (scannedEquipment != null) Color(0xFF10B981) else Color(0xFFEF4444),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (scannedEquipment != null) Icons.Default.Check else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (scannedEquipment != null) "Equipamento Identificado!" else "Equipamento Não Encontrado",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = if (scannedEquipment != null) Color(0xFF10B981) else Color(0xFFEF4444)
                                )
                                if (scannedEquipment != null) {
                                    Text(
                                        text = "TAG: ${scannedEquipment.tag.ifBlank { "S/ TAG" }}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(14.dp))

                        if (scannedEquipment != null) {
                            val eq = scannedEquipment
                            val cli = clientes.firstOrNull { it.id == eq.clienteId }
                            val amb = ambientes.firstOrNull { it.id == eq.ambienteId }

                            // Ficha Completa do Equipamento
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color(0xFF0189FB).copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "TAG: ${eq.tag.ifBlank { "S/ TAG" }}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF0189FB),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    color = if (eq.status.equals("Ativo", true)) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = eq.status,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (eq.status.equals("Ativo", true)) Color(0xFF047857) else Color(0xFF991B1B),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "${eq.marca} ${eq.modelo}".ifBlank { "Ar Condicionado" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Tipo / Ciclo:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${eq.tipo} • ${eq.ciclo}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Capacidade:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${eq.capacidadeBtu} BTU/h", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Fluido:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(eq.fluidoRefrigerante.ifBlank { "R-410A" }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("N° Série:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(eq.numeroSerie.ifBlank { "S/ Série" }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Cliente:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(cli?.nome ?: "Não vinculado", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0189FB))
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Ambiente:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(amb?.nome ?: "Geral", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // AÇÃO: CADASTRAR ORDEM DE SERVIÇO
                            Button(
                                onClick = { onOpenNewOrder(eq) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cadastrar Ordem de Serviço", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // BOTÃO ESCANEAR OUTRO CÓDIGO
                            OutlinedButton(
                                onClick = onResetScan,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Escanear Novamente", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        } else {
                            Text(
                                text = "Esse QR code não corresponde a nenhum equipamento cadastrado da sua conta.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onResetScan,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Fechar", fontWeight = FontWeight.Medium)
                                }

                                Button(
                                    onClick = onResetScan,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tentar Novamente", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // MODO DE LEITURA ATIVA (CÂMERA)
            item {
                if (!hasCameraPermission) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0189FB).copy(alpha = 0.15f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF0189FB), modifier = Modifier.size(28.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Acesso à Câmera Necessário",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Para ler o QR Code das etiquetas de ar condicionado em tempo real, permita o uso da câmera.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                            ) {
                                Text("Ativar Câmera", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // PREVIEW DA CÂMERA COM SCANNER OVERLAY
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            CameraXQrScannerView(
                                isReadingActive = isReadingActive,
                                onQrCodeScanned = onScanned
                            )

                            // Miras e Laser de Escaneamento Animado
                            ScannerOverlayBox()
                        }
                    }
                }
            }

            // BOTÃO: ESCOLHER FOTO DA GALERIA
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Foto da Galeria", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // SIMULAÇÃO IMEDIATA (Perfeito para Testar no Navegador/Emulador)
            if (equipamentos.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF161E2E) else Color(0xFFF1F5F9)
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFCBD5E1))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFFEAB308), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Simular Leitura de Teste Rápida (Sandbox):",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Clique em um equipamento abaixo para simular que a câmera acabou de ler seu QR Code:",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                equipamentos.take(4).forEach { eq ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onScanned(eq.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                        ),
                                        border = BorderStroke(0.5.dp, Color(0xFF0189FB).copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color(0xFF0189FB), modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(text = "TAG: ${eq.tag} (${eq.marca})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    Text(text = "ID: ${eq.id}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF64748B))
                                                }
                                            }
                                            Icon(Icons.Default.ArrowForwardIos, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(12.dp))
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
 * COMPOSABLE DO CAMERAX PREVIEW COM IMAGE ANALYSIS PARA LEITURA DE QR
 */
@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun CameraXQrScannerView(
    isReadingActive: Boolean,
    onQrCodeScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsReadingActive by rememberUpdatedState(isReadingActive)
    val currentOnQrCodeScanned by rememberUpdatedState(onQrCodeScanned)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_ALL_FORMATS
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                barcodeScanner.close()
            } catch (_: Exception) {}
            try {
                cameraExecutor.shutdown()
            } catch (_: Exception) {}
        }
    }

    // Função de vibração tátil instantânea
    fun triggerScannerHaptic(ctx: Context) {
        try {
            val vibrator = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(80)
            }
        } catch (_: Exception) {}
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    if (!currentIsReadingActive) {
                        imageProxy.close()
                        return@setAnalyzer
                    }

                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        barcodeScanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                if (!currentIsReadingActive) return@addOnSuccessListener
                                val matchedBarcode = barcodes.firstOrNull { 
                                    !it.rawValue.isNullOrBlank() || !it.displayValue.isNullOrBlank() 
                                }
                                if (matchedBarcode != null) {
                                    val scannedValue = matchedBarcode.rawValue ?: matchedBarcode.displayValue ?: ""
                                    if (scannedValue.isNotBlank()) {
                                        triggerScannerHaptic(ctx)
                                        mainHandler.post {
                                            currentOnQrCodeScanned(scannedValue)
                                        }
                                    }
                                }
                            }
                            .addOnFailureListener {
                                // Fallback para ZXing caso ML Kit encontre erro de formato no frame
                                val fallbackText = QrCodeUtils.decodeQrFromImageProxy(imageProxy)
                                if (!fallbackText.isNullOrBlank() && currentIsReadingActive) {
                                    triggerScannerHaptic(ctx)
                                    mainHandler.post {
                                        currentOnQrCodeScanned(fallbackText)
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        // Fallback quando mediaImage não é exposto diretamente
                        val fallbackText = QrCodeUtils.decodeQrFromImageProxy(imageProxy)
                        if (!fallbackText.isNullOrBlank() && currentIsReadingActive) {
                            triggerScannerHaptic(ctx)
                            mainHandler.post {
                                currentOnQrCodeScanned(fallbackText)
                            }
                        }
                        imageProxy.close()
                    }
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis)

                    // Suporte a foco manual ao tocar na tela
                    previewView.setOnTouchListener { v, event ->
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            try {
                                val factory = previewView.meteringPointFactory
                                val point = factory.createPoint(event.x, event.y)
                                val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF).build()
                                camera.cameraControl.startFocusAndMetering(action)
                            } catch (_: Exception) {}
                            v.performClick()
                        }
                        true
                    }
                } catch (exc: Exception) {
                    exc.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * OVERLAY VISUAL DE MIRA COM LASER ANIMADO
 */
@Composable
fun ScannerOverlayBox() {
    val infiniteTransition = rememberInfiniteTransition(label = "laser")
    val laserOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Área Central de Mira
        Box(
            modifier = Modifier
                .size(220.dp)
                .border(2.dp, Color(0xFF38BDF8), RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
        ) {
            // Linha Vermelha/Azul de Laser Animada
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (220 * laserOffset).dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0xFF38BDF8), Color.White, Color(0xFF38BDF8), Color.Transparent)
                        )
                    )
            )
        }

        // Dica no rodapé do frame
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Posicione o QR Code do equipamento no centro",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * MODAL COM O QR CODE DO EQUIPAMENTO, DETALHES E BOTÕES DE IMPRIMIR / COMPARTILHAR
 */
@Composable
fun QrCodeEquipmentDialog(
    isDark: Boolean,
    equipamento: Equipamento,
    clienteNome: String,
    ambienteNome: String,
    empresaNome: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resolvedEmpresaNome = remember(empresaNome) {
        if (empresaNome.isNotBlank()) empresaNome
        else context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
            .getString("company_name", "Ar-Control Climatização") ?: "Ar-Control Climatização"
    }

    val resolvedEmpresaCor = remember(context) {
        context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
            .getString("company_color", "#0284C7") ?: "#0284C7"
    }

    // Modo de exibição: "INTEIRO" (Etiqueta Completa) ou "SOMENTE_QR" (QR Code Puro)
    var selectedType by remember { mutableStateOf("INTEIRO") } // "INTEIRO" | "SOMENTE_QR"
    var showConfigOptions by remember { mutableStateOf(false) }

    val qrBitmap = remember(equipamento.id) {
        QrCodeUtils.generateQrBitmap(equipamento.id, size = 512)
    }

    val printableLabelBitmap = remember(equipamento, clienteNome, ambienteNome, resolvedEmpresaNome, resolvedEmpresaCor) {
        QrCodeUtils.generatePrintableEquipmentLabel(equipamento, clienteNome, ambienteNome, resolvedEmpresaNome, resolvedEmpresaCor)
    }

    val pureQrBitmap = remember(equipamento.id) {
        QrCodeUtils.generatePureQrWithMargin(equipamento.id, size = 512)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDark) Color(0xFF161E2E) else Color.White
            ),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header com Título, Botão de Engrenagem para Configurar e Fechar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color(0xFF0189FB), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Etiqueta QR Code",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // BOTÃO DE ENGRENAGEM PARA CONFIGURAR
                        IconButton(
                            onClick = { showConfigOptions = !showConfigOptions },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Configurar Etiqueta",
                                tint = if (showConfigOptions) Color(0xFF0189FB) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // OPÇÃO DE ESCOLHER: INTEIRO (COM DADOS) OU SOMENTE QR CODE
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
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
                            color = if (selectedType == "INTEIRO") Color(0xFF0189FB) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedType = "INTEIRO" }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = if (selectedType == "INTEIRO") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Inteiro (Dados)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedType == "INTEIRO") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (selectedType == "SOMENTE_QR") Color(0xFF0189FB) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedType = "SOMENTE_QR" }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = if (selectedType == "SOMENTE_QR") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Somente QR",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedType == "SOMENTE_QR") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // PAINEL DE CONFIGURAÇÃO (EXPANSÍVEL AO CLICAR NA ENGRENAGEM)
                AnimatedVisibility(visible = showConfigOptions) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else Color(0xFFEBF5FF),
                            border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Configuração da Etiqueta",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0189FB)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Empresa Emissora: $resolvedEmpresaNome",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Modo de Saída: ${if (selectedType == "INTEIRO") "Etiqueta técnica completa" else "Apenas imagem do QR Code"}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // PRÉ-VISUALIZAÇÃO DINÂMICA DA ETIQUETA OU QR CODE
                val previewBitmap = if (selectedType == "INTEIRO") printableLabelBitmap else pureQrBitmap

                if (previewBitmap != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(2.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (selectedType == "INTEIRO") 180.dp else 190.dp)
                            .padding(2.dp)
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Pré-visualização da Etiqueta ${equipamento.tag}",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // DADOS TÉCNICOS RESUMIDOS
                Text(
                    text = "TAG: ${equipamento.tag.ifBlank { "S/ TAG" }}",
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = Color(0xFF0189FB)
                )

                Text(
                    text = "${equipamento.marca} ${equipamento.modelo}".ifBlank { "Ar Condicionado" },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "$clienteNome • $ambienteNome",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // BOTÃO 1: COMPARTILHAR IMAGEM (AZUL)
                Button(
                    onClick = {
                        val safeTag = equipamento.tag.ifBlank { "Equipamento_${equipamento.id.take(6)}" }
                        val bitmapToShare = if (selectedType == "INTEIRO") printableLabelBitmap else pureQrBitmap
                        val titleDesc = if (selectedType == "INTEIRO") "Etiqueta QR Code" else "QR Code Puro"
                        QrCodeUtils.shareBitmapToWhatsApp(
                            context = context,
                            bitmap = bitmapToShare,
                            fileName = "QRCode_${safeTag}_${selectedType.lowercase()}",
                            messageText = "$titleDesc do equipamento ${equipamento.tag} ($clienteNome - $ambienteNome)"
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartilhar imagem", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // BOTÃO 2: COMPARTILHAR PDF (AZUL ESCURO)
                Button(
                    onClick = {
                        val pdfFile = if (selectedType == "INTEIRO") {
                            QrCodeUtils.generateSingleEquipmentLabelPdf(
                                context = context,
                                clienteNome = clienteNome,
                                ambienteNome = ambienteNome,
                                equipamento = equipamento,
                                empresaNome = resolvedEmpresaNome
                            )
                        } else {
                            QrCodeUtils.generateSinglePureQrPdf(
                                context = context,
                                equipamento = equipamento
                            )
                        }
                        if (pdfFile != null) {
                            val titleDesc = if (selectedType == "INTEIRO") "Etiqueta QR Code em PDF" else "QR Code em PDF"
                            QrCodeUtils.shareFileToWhatsApp(
                                context = context,
                                file = pdfFile,
                                mimeType = "application/pdf",
                                messageText = "$titleDesc do equipamento ${equipamento.tag} ($clienteNome - $ambienteNome)"
                            )
                        } else {
                            Toast.makeText(context, "Erro ao gerar PDF da etiqueta", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0369A1))
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartilhar PDF", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
                }
            }
        }
    }
}
