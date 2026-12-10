package com.priorizedev.brizza.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.lazy.rememberLazyListState
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.generateNextEquipmentTag
import com.priorizedev.brizza.ui.components.EquipamentoDetalhesDialog
import com.priorizedev.brizza.ui.components.BoldCheckIcon
import com.priorizedev.brizza.ui.components.HeaderSaveSquareButton
import com.priorizedev.brizza.ui.components.HeaderCameraSquareButton
import com.priorizedev.brizza.ui.components.LabelReadModeDialog
import com.priorizedev.brizza.ui.components.EtiquetasEquipamentoFormCard
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import android.net.Uri
import android.graphics.ImageDecoder
import android.provider.MediaStore
import android.os.Build
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import java.io.File
import android.util.Log
import com.priorizedev.brizza.data.api.GeminiClient
import com.priorizedev.brizza.data.api.ExtractedEquipment
import com.priorizedev.brizza.data.api.LabelReadMode
import com.priorizedev.brizza.util.BrandMenuResolver

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AmbienteDetalhesScreen(
    ambienteId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onNavigateToEquipamentoDetails: (String) -> Unit,
    onNavigateToOrdemForm: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = false
    val ambienteState = viewModel.getAmbienteFlow(ambienteId).collectAsStateWithLifecycle(initialValue = null)
    val equipamentos by viewModel.getEquipamentosPorAmbienteFlow(ambienteId).collectAsStateWithLifecycle(initialValue = emptyList())
    val todosEquipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val clienteEquipamentos = remember(ambienteState.value?.clienteId, todosEquipamentos, equipamentos) {
        val clienteIdAtual = ambienteState.value?.clienteId
        val doCliente = if (clienteIdAtual.isNullOrBlank()) emptyList() else todosEquipamentos.filter { it.clienteId == clienteIdAtual }
        (doCliente + equipamentos).distinctBy { it.id }
    }
    val databaseMarcas by viewModel.marcasEquipamentosState.collectAsStateWithLifecycle()
    val marcasList = remember(databaseMarcas) {
        BrandMenuResolver.buildMarcasList(databaseMarcas.map { it.nome })
    }
    val premiumAtivo by viewModel.premiumAtivo.collectAsStateWithLifecycle()

    var showAddEquipamentoDialog by remember { mutableStateOf(false) }
    var selectedEquipamentoForMenu by remember { mutableStateOf<Equipamento?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showEditAmbienteDialog by remember { mutableStateOf(false) }
    var elegantNotificationMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(elegantNotificationMessage) {
        if (elegantNotificationMessage != null) {
            kotlinx.coroutines.delay(3500)
            elegantNotificationMessage = null
        }
    }

    // Elevated Equipment Form variables
    var eqTag by remember { mutableStateOf("") }
    var eqTipo by remember { mutableStateOf("Split") }
    var eqMarca by remember { mutableStateOf("") }
    var eqModelo by remember { mutableStateOf("") }
    var eqCapacidade by remember { mutableStateOf("12000") }
    var eqDataInstalacao by remember { mutableStateOf("") }
    var eqSerial by remember { mutableStateOf("") }
    var eqObservacoes by remember { mutableStateOf("") }
    var eqStatus by remember { mutableStateOf("Ativo") }
    var eqPotenciaW by remember { mutableStateOf("") }
    var eqTensao by remember { mutableStateOf("220V") }
    var eqSistema by remember { mutableStateOf("Inverter") }
    var eqFluido by remember { mutableStateOf("R-410A") }
    var eqCiclo by remember { mutableStateOf("Frio") }
    var eqFotoEtiquetaInterna by remember { mutableStateOf("") }
    var eqFotoEtiquetaExterna by remember { mutableStateOf("") }

    fun resetEquipmentForm(
        extracted: ExtractedEquipment? = null,
        obsTag: String = ""
    ) {
        val nextTag = generateNextEquipmentTag(clienteEquipamentos)
        if (extracted != null) {
            eqTag = nextTag
            eqTipo = extracted.tipo ?: "Split"
            eqMarca = BrandMenuResolver.resolveFromMenu(extracted.marca, marcasList)
            eqModelo = extracted.modelo ?: ""
            eqCapacidade = extracted.capacidade ?: "12000"
            eqDataInstalacao = ""
            eqSerial = extracted.serial ?: ""
            eqObservacoes = obsTag
            eqStatus = "Ativo"
            eqPotenciaW = extracted.potenciaW ?: ""
            eqTensao = extracted.tensao ?: "220V"
            eqSistema = extracted.sistema ?: "Inverter"
            eqFluido = extracted.fluido ?: "R-410A"
            eqCiclo = extracted.ciclo ?: "Frio"
            eqFotoEtiquetaInterna = ""
            eqFotoEtiquetaExterna = ""
        } else {
            eqTag = nextTag
            eqTipo = "Split"
            eqMarca = ""
            eqModelo = ""
            eqCapacidade = "12000"
            eqDataInstalacao = ""
            eqSerial = ""
            eqObservacoes = ""
            eqStatus = "Ativo"
            eqPotenciaW = ""
            eqTensao = "220V"
            eqSistema = "Inverter"
            eqFluido = "R-410A"
            eqCiclo = "Frio"
            eqFotoEtiquetaInterna = ""
            eqFotoEtiquetaExterna = ""
        }
    }

    val coroutineScope = rememberCoroutineScope()
    var lastExtractedEquipment by remember { mutableStateOf<ExtractedEquipment?>(null) }

    var isScanningWithGemini by remember { mutableStateOf(false) }
    var activeLabelScanJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var cameraPhotoUri by remember { mutableStateOf<Uri?>(null) }

    var showLabelSourceDialog by remember { mutableStateOf(false) }
    var showLabelModeDialog by remember { mutableStateOf(false) }
    var selectedLabelReadMode by remember { mutableStateOf(LabelReadMode.AI_BRIZZA) }

    fun processImageUriForLabel(uri: Uri) {
        activeLabelScanJob?.cancel()
        isScanningWithGemini = true
        val activeMode = selectedLabelReadMode
        activeLabelScanJob = coroutineScope.launch {
            try {
                val completed = kotlinx.coroutines.withTimeoutOrNull(14_000L) {
                    val bitmap = GeminiClient.decodeSafeBitmapFromUri(context, uri, maxDimension = 960)
                    if (bitmap != null) {
                        val outcome = GeminiClient.extractEquipmentByMode(
                            context = context,
                            bitmap = bitmap,
                            mode = activeMode,
                            accountEmail = viewModel.userEmail.value
                        )
                        val extracted = outcome.equipment
                        if (extracted != null && (extracted.marca != null || extracted.capacidade != null || extracted.modelo != null || extracted.serial != null || extracted.tensao != null || extracted.fluido != null || extracted.potenciaW != null)) {
                            lastExtractedEquipment = extracted
                            resetEquipmentForm(extracted, "")
                            showAddEquipamentoDialog = true
                            val toastMsg = outcome.userNotice?.takeIf { it.isNotBlank() }
                                ?: "Dados lidos (${outcome.engineUsed}) e preenchidos com sucesso!"
                            val duration = if (!outcome.userNotice.isNullOrBlank()) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
                            Toast.makeText(context, toastMsg, duration).show()
                        } else {
                            resetEquipmentForm(null)
                            showAddEquipamentoDialog = true
                            val errMsg = outcome.errorMessage?.takeIf { it.isNotBlank() }
                                ?: "Não foi possível ler os dados da etiqueta. Preencha manualmente."
                            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            lastExtractedEquipment = null
                        }
                    } else {
                        Toast.makeText(context, "Erro ao carregar a imagem.", Toast.LENGTH_SHORT).show()
                    }
                    true
                }
                if (completed == null) {
                    resetEquipmentForm(null)
                    showAddEquipamentoDialog = true
                    Toast.makeText(context, "A leitura demorou muito. Preencha manualmente ou tente novamente.", Toast.LENGTH_LONG).show()
                    lastExtractedEquipment = null
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                // Cancelado pelo usuário
            } catch (t: Throwable) {
                Log.e("AmbienteDetalhesScreen", "Erro ao processar imagem da etiqueta", t)
                resetEquipmentForm(null)
                showAddEquipamentoDialog = true
                Toast.makeText(context, "Não foi possível ler a etiqueta. Preencha manualmente.", Toast.LENGTH_LONG).show()
                lastExtractedEquipment = null
            } finally {
                isScanningWithGemini = false
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraPhotoUri?.let { uri ->
                processImageUriForLabel(uri)
            }
        }
    }

    val pickGalleryImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            processImageUriForLabel(uri)
        }
    }

    val requestCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val file = File(context.cacheDir, "camera_label_temp.jpg")
                if (file.exists()) file.delete()
                file.createNewFile()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                cameraPhotoUri = uri
                takePictureLauncher.launch(uri)
            } catch (t: Throwable) {
                Toast.makeText(context, "Erro ao abrir câmera: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "A permissão de câmera é necessária para cadastrar por etiqueta.", Toast.LENGTH_LONG).show()
        }
    }

    fun launchCameraIntent() {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCameraPermission) {
            Toast.makeText(context, "Tire uma foto da etiqueta do equipamento.", Toast.LENGTH_LONG).show()
            try {
                val file = File(context.cacheDir, "camera_label_temp.jpg")
                if (file.exists()) file.delete()
                file.createNewFile()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                cameraPhotoUri = uri
                takePictureLauncher.launch(uri)
            } catch (t: Throwable) {
                Toast.makeText(context, "Erro ao abrir câmera: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            requestCameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    fun startCameraCapture(mode: LabelReadMode = LabelReadMode.AI_BRIZZA) {
        if (!viewModel.premiumAtivo.value) {
            viewModel.triggerLimitation("Limite do Plano FREE! A leitura de etiquetas com inteligência artificial usando a câmera é exclusiva para membros premium PRO.")
            return
        }
        selectedLabelReadMode = mode
        showLabelSourceDialog = true
    }

    if (showLabelModeDialog) {
        LabelReadModeDialog(
            onDismiss = { showLabelModeDialog = false },
            onSelectMode = { mode ->
                showLabelModeDialog = false
                selectedLabelReadMode = mode
                showLabelSourceDialog = true
            }
        )
    }

    if (showLabelSourceDialog) {
        Dialog(onDismissRequest = { showLabelSourceDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(Color(0xFF0189FB).copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Label,
                            contentDescription = null,
                            tint = Color(0xFF0189FB),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Leitura de Etiqueta",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (selectedLabelReadMode != LabelReadMode.OCR) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = Color(0xFF059669).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Modo: ${selectedLabelReadMode.displayName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "Selecione como deseja capturar a imagem da etiqueta:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Opção 1: Câmera (estilo moderno Brizza)
                        Surface(
                            onClick = {
                                showLabelSourceDialog = false
                                launchCameraIntent()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0189FB).copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.22f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(Color(0xFF0189FB).copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Câmera",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tirar foto",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Opção 2: Galeria (estilo moderno Brizza, sem nenhum tom rosa)
                        Surface(
                            onClick = {
                                showLabelSourceDialog = false
                                pickGalleryImageLauncher.launch("image/*")
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0189FB).copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.22f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(Color(0xFF0189FB).copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Galeria",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Escolher foto",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = { showLabelSourceDialog = false },
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text(
                            text = "Cancelar",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }

    if (isScanningWithGemini) {
        Dialog(onDismissRequest = {}) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 4.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = selectedLabelReadMode.loadingText,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Aguarde enquanto a IA lê e preenche os dados técnicos do equipamento.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            activeLabelScanJob?.cancel()
                            isScanningWithGemini = false
                        },
                        modifier = Modifier.testTag("cancel_label_scan_button")
                    ) {
                        Text(
                            text = "Cancelar",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    val ambiente = ambienteState.value ?: return

    if (showEditAmbienteDialog) {
        var nomeAmb by remember { mutableStateOf(ambiente.nome) }
        var areaAmb by remember { mutableStateOf(ambiente.areaM2.toString()) }
        var cargaAmb by remember { mutableStateOf(ambiente.cargaTermicaBtu.toString()) }
        
        var fixos by remember { mutableIntStateOf(ambiente.fixos) }
        var flutuantes by remember { mutableIntStateOf(ambiente.flutuantes) }
        var janelas by remember { mutableIntStateOf(ambiente.janelas) }
        var portas by remember { mutableIntStateOf(ambiente.portas) }
        var fontesCalor by remember { mutableIntStateOf(ambiente.fontesCalor) }
        var incidenciaSolar by remember { mutableStateOf(ambiente.incidenciaSolar) }

        var diferenteEndereco by remember { mutableStateOf(ambiente.endereco.isNotBlank()) }
        var endInput by remember { mutableStateOf(ambiente.endereco) }

        var showNameError by remember { mutableStateOf(false) }

        val listState = rememberLazyListState()
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current

        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        }

        val sugerirBtu = remember(areaAmb, fixos, flutuantes, janelas, portas, fontesCalor, incidenciaSolar) {
            val areaVal = areaAmb.toDoubleOrNull() ?: 0.0
            val baseFactor = when (incidenciaSolar) {
                "Alta" -> 800
                "Média" -> 700
                else -> 600
            }
            val pessoas = fixos + flutuantes
            val carga = (areaVal * baseFactor) + (pessoas * 600) + (janelas + portas + fontesCalor) * 600
            if (carga > 0) {
                val suggested = (carga / 1000.0).toInt() * 1000
                if (suggested < 7000) 7000 else suggested
            } else {
                0
            }
        }

        BackHandler { showEditAmbienteDialog = false }

        val inputBorderWidth = 1.dp
        val inputBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        val modernTextFieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        )

        fun salvar() {
            if (nomeAmb.isBlank()) {
                showNameError = true
                Toast.makeText(context, "Nome do ambiente não pode ser vazio!", Toast.LENGTH_SHORT).show()
            } else {
                val updated = ambiente.copy(
                    nome = nomeAmb.trim(),
                    areaM2 = areaAmb.replace(',', '.').toDoubleOrNull() ?: ambiente.areaM2,
                    cargaTermicaBtu = cargaAmb.toIntOrNull() ?: ambiente.cargaTermicaBtu,
                    fixos = fixos,
                    flutuantes = flutuantes,
                    janelas = janelas,
                    portas = portas,
                    fontesCalor = fontesCalor,
                    incidenciaSolar = incidenciaSolar,
                    endereco = if (diferenteEndereco) endInput.trim() else ""
                )
                viewModel.salvarAmbiente(updated)
                showEditAmbienteDialog = false
                elegantNotificationMessage = "Ambiente atualizado com sucesso!"
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Editar Ambiente",
                    subtitle = ambiente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = { showEditAmbienteDialog = false },
                    actions = {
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
                // Card 1: Identificação do Ambiente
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
                                text = "IDENTIFICAÇÃO DO AMBIENTE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Nome do Ambiente
                            Column {
                                Text(
                                    text = "Nome do Ambiente *",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = nomeAmb,
                                    onValueChange = {
                                        nomeAmb = it
                                        if (it.isNotBlank()) showNameError = false
                                    },
                                    placeholder = { Text("Ex: Sala de Reunião, CPD, Living") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    singleLine = true,
                                    isError = showNameError,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.MeetingRoom,
                                            contentDescription = null,
                                            tint = if (showNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                )
                                if (showNameError) {
                                    Text(
                                        text = "Nome do ambiente é obrigatório.",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                    )
                                }
                            }

                            // Área e Carga Térmica
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Área (m²)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = areaAmb,
                                        onValueChange = { areaAmb = it.replace(',', '.') },
                                        placeholder = { Text("Ex: 25.5") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        singleLine = true
                                    )
                                }

                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(
                                        text = "Carga Térmica (BTU)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = cargaAmb,
                                        onValueChange = { cargaAmb = it },
                                        placeholder = { Text("Ex: 12000") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        singleLine = true
                                    )
                                }
                            }

                            if (sugerirBtu > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Sugestão térmica: $sugerirBtu BTUs",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        TextButton(
                                            onClick = { cargaAmb = sugerirBtu.toString() },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Usar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 2: Ocupantes do Ambiente
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "OCUPANTES DO AMBIENTE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            CounterField(
                                label = "Ocupantes Fixos",
                                value = fixos,
                                onValueChange = { fixos = it }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            CounterField(
                                label = "Ocupantes Flutuantes",
                                value = flutuantes,
                                onValueChange = { flutuantes = it }
                            )
                        }
                    }
                }

                // Card 3: Características Físicas & Incidência Solar
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "CARACTERÍSTICAS FÍSICAS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            CounterField(
                                label = "Janelas",
                                value = janelas,
                                onValueChange = { janelas = it }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            CounterField(
                                label = "Portas",
                                value = portas,
                                onValueChange = { portas = it }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            CounterField(
                                label = "Fontes de Calor",
                                value = fontesCalor,
                                onValueChange = { fontesCalor = it }
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Incidência Solar",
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
                                listOf("Baixa", "Média", "Alta").forEach { level ->
                                    val selected = incidenciaSolar == level
                                    val baseColor = when (level) {
                                        "Baixa" -> Color(0xFF047857)
                                        "Média" -> Color(0xFF92400E)
                                        else -> Color(0xFF991B1B)
                                    }
                                    val containerColor = if (selected) baseColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                                    val contentColor = if (selected) baseColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    val borderColor = if (selected) baseColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = borderColor,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .background(containerColor)
                                            .clickable { incidenciaSolar = level }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = baseColor
                                                )
                                            }
                                            Text(
                                                text = level,
                                                fontWeight = FontWeight.Bold,
                                                color = contentColor,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 4: Localização do Ambiente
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
                                text = "LOCALIZAÇÃO & ENDEREÇO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Endereço Diferente",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Este ambiente fica em endereço diferente do cliente",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = diferenteEndereco,
                                    onCheckedChange = { 
                                        diferenteEndereco = it
                                        if (!it) endInput = "" 
                                    }
                                )
                            }

                            if (diferenteEndereco) {
                                Column {
                                    Text(
                                        text = "Endereço Completo do Ambiente",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = endInput,
                                        onValueChange = { endInput = it },
                                        placeholder = { Text("Ex: Rua das Flores, 123, Sala 10") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Directions,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true,
                                        colors = modernTextFieldColors
                                    )
                                }
                            }
                        }
                    }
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
                        Text("Salvar Alterações", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    } else if (showAddEquipamentoDialog) {
        BackHandler { showAddEquipamentoDialog = false }

        val suggestedTag = generateNextEquipmentTag(clienteEquipamentos)
        var tag by remember(eqTag, showAddEquipamentoDialog) { mutableStateOf(eqTag.ifEmpty { suggestedTag }) }
        var tipo by remember(eqTipo) { mutableStateOf(eqTipo) }
        var marca by remember(eqMarca, showAddEquipamentoDialog) { mutableStateOf(eqMarca) }
        var modelo by remember(eqModelo) { mutableStateOf(eqModelo) }
        var capacidade by remember(eqCapacidade) { mutableStateOf(eqCapacidade) }
        var dataInstalacao by remember(eqDataInstalacao) { mutableStateOf(eqDataInstalacao) }
        var serial by remember(eqSerial) { mutableStateOf(eqSerial) }
        var observacoes by remember(eqObservacoes) { mutableStateOf(eqObservacoes) }
        var status by remember(eqStatus) { mutableStateOf(eqStatus) }

        // Tecnicas
        var potenciaW by remember(eqPotenciaW) { mutableStateOf(eqPotenciaW) }
        var tensao by remember(eqTensao) { mutableStateOf(eqTensao) }
        var sistema by remember(eqSistema) { mutableStateOf(eqSistema) }
        var fluido by remember(eqFluido) { mutableStateOf(eqFluido) }
        var ciclo by remember(eqCiclo) { mutableStateOf(eqCiclo) }
        var fotosEquipamento by remember(eqFotoEtiquetaInterna, eqFotoEtiquetaExterna, showAddEquipamentoDialog) {
            mutableStateOf(listOf(eqFotoEtiquetaInterna, eqFotoEtiquetaExterna).filter { it.isNotBlank() })
        }

        // Dropdowns states
        var tipoDropdownExpanded by remember { mutableStateOf(false) }
        var marcaDropdownExpanded by remember { mutableStateOf(false) }
        var capacidadeDropdownExpanded by remember { mutableStateOf(false) }

        var tagError by remember { mutableStateOf(false) }

        // Brand dynamic lists variables
        val filteredMarcasList = remember(marca, marcasList) {
            if (marca.isBlank() || marcasList.any { it.equals(marca.trim(), ignoreCase = true) }) {
                marcasList
            } else {
                marcasList.filter { it.contains(marca, ignoreCase = true) }
            }
        }
        var showNewBrandInput by remember { mutableStateOf(false) }
        var novaMarcaInput by remember { mutableStateOf("") }

        val borderColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            errorBorderColor = MaterialTheme.colorScheme.error,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = Color.Gray,
            disabledLabelColor = Color.Gray,
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val fieldTextStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)

        val listState = rememberLazyListState()
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current

        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        }

        val datePickerDialog = android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dataInstalacao = String.format("%02d/%02d/%d", dayOfMonth, month + 1, year)
            },
            java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
            java.util.Calendar.getInstance().get(java.util.Calendar.MONTH),
            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
        )

        if (showNewBrandInput) {
            AlertDialog(
                onDismissRequest = { showNewBrandInput = false },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Icon",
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

        val salvarEquipamentoAction = {
            tagError = tag.isBlank()
            if (tag.isBlank()) {
                Toast.makeText(context, "⚠️ TAG do equipamento está em branco!", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.salvarEquipamento(
                    Equipamento(
                        clienteId = ambiente.clienteId,
                        ambienteId = ambiente.id,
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
                )
                showAddEquipamentoDialog = false
                elegantNotificationMessage = "Equipamento '${tag.trim().uppercase()}' cadastrado com sucesso!"
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = if (isDark) Color(0xFF0F172A) else MaterialTheme.colorScheme.background,
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Novo Equipamento",
                    subtitle = ambiente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = { showAddEquipamentoDialog = false },
                    actions = {
                        HeaderCameraSquareButton(
                            onClick = { startCameraCapture() },
                            onFiveSecondHold = { showLabelModeDialog = true },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
                        HeaderSaveSquareButton(
                            onClick = { salvarEquipamentoAction() },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .background(MaterialTheme.colorScheme.background)
                    .clickable(
                        indication = null,
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    ) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 20.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(10.dp)) }

                        // SEÇÃO 1: INFORMAÇÕES BÁSICAS
                        item {
                            HighlightedSectionHeader(
                                title = "Informações Básicas",
                                icon = Icons.Default.Info,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Identificador TAG
                        item {
                            OutlinedTextField(
                                value = tag,
                                onValueChange = {
                                    tag = it
                                    tagError = it.isBlank()
                                },
                                isError = tagError,
                                label = { Text("Identificação / TAG do Equipamento*", fontSize = 11.sp) },
                                placeholder = { Text("Ex: Split-02, AC-CPD", fontSize = 12.sp) },
                                textStyle = fieldTextStyle,
                                colors = borderColors,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                singleLine = true
                            )
                        }

                        // Tipo
                        item {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = tipo,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Tipo de Equipamento*", fontSize = 11.sp) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    shape = RoundedCornerShape(14.dp)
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

                        // Marca dynamic dropdown and button below
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = marca,
                                        onValueChange = {
                                            marca = it
                                            marcaDropdownExpanded = true
                                        },
                                        label = { Text("Marca*", fontSize = 11.sp) },
                                        placeholder = { Text("Selecione ou digite para buscar") },
                                        trailingIcon = {
                                            IconButton(onClick = { marcaDropdownExpanded = !marcaDropdownExpanded }) {
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        textStyle = fieldTextStyle,
                                        colors = borderColors,
                                        shape = RoundedCornerShape(14.dp)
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
                        }

                        // Modelo
                        item {
                            OutlinedTextField(
                                value = modelo,
                                onValueChange = { modelo = it },
                                label = { Text("Modelo", fontSize = 11.sp) },
                                placeholder = { Text("Ex: ASNW09GDSH0") },
                                textStyle = fieldTextStyle,
                                colors = borderColors,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                singleLine = true
                            )
                        }

                        // Capacidade
                        item {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = "$capacidade BTU/h",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Capacidade Térmica (BTU/h)*", fontSize = 11.sp) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    shape = RoundedCornerShape(14.dp)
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

                        // SEÇÃO 2: LOCALIZAÇÃO
                        item {
                            HighlightedSectionHeader(
                                title = "Localização",
                                icon = Icons.Default.LocationOn,
                                color = Color(0xFF8B5CF6)
                            )
                        }

                        // Ambiente vinculado
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF8B5CF6).copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFF8B5CF6).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.MeetingRoom,
                                            contentDescription = null,
                                            tint = Color(0xFF8B5CF6),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Ambiente Vinculado",
                                            fontSize = 11.sp,
                                            color = Color(0xFF8B5CF6),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = ambiente.nome,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // SEÇÃO 3: DETALHES TÉCNICOS
                        item {
                            HighlightedSectionHeader(
                                title = "Detalhes Técnicos",
                                icon = Icons.Default.Build,
                                color = Color(0xFFE65100)
                            )
                        }

                        // Serial
                        item {
                            OutlinedTextField(
                                value = serial,
                                onValueChange = { serial = it },
                                label = { Text("Número de Série / Chassi", fontSize = 11.sp) },
                                placeholder = { Text("Ex: S/N 847293-A") },
                                textStyle = fieldTextStyle,
                                colors = borderColors,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                singleLine = true
                            )
                        }

                        // Potência e Tensão
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = potenciaW,
                                    onValueChange = { potenciaW = it },
                                    label = { Text("Potência (Watts)", fontSize = 11.sp) },
                                    placeholder = { Text("Ex: 1080W") },
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = tensao,
                                    onValueChange = { tensao = it },
                                    label = { Text("Tensão*", fontSize = 11.sp) },
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )
                            }
                        }

                        // Gás (Fluido)
                        item {
                            SelectableBadgeRow(
                                title = "Gás Refrigerante*",
                                options = listOf("R-410A", "R-32", "R-22"),
                                selectedValue = fluido,
                                onSelected = { fluido = it },
                                activeColor = MaterialTheme.colorScheme.secondary,
                                textColor = MaterialTheme.colorScheme.onSecondary
                            )
                        }

                        // Ciclo
                        item {
                            SelectableBadgeRow(
                                title = "Ciclo de Funcionamento*",
                                options = listOf("Frio", "Quente", "Quente/Frio"),
                                selectedValue = ciclo,
                                onSelected = { ciclo = it },
                                activeColor = MaterialTheme.colorScheme.primary,
                                textColor = MaterialTheme.colorScheme.onPrimary
                            )
                        }

                        // Tecnologia
                        item {
                            SelectableBadgeRow(
                                title = "Tecnologia (Compressor)*",
                                options = listOf("Convencional", "Inverter"),
                                selectedValue = sistema,
                                onSelected = { sistema = it },
                                activeColor = MaterialTheme.colorScheme.tertiary,
                                textColor = MaterialTheme.colorScheme.onTertiary
                            )
                        }

                        // Data de instalação
                        item {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = dataInstalacao,
                                    onValueChange = { dataInstalacao = it },
                                    readOnly = true,
                                    label = { Text("Data de Instalação", fontSize = 11.sp) },
                                    trailingIcon = {
                                        IconButton(onClick = { datePickerDialog.show() }) {
                                            Icon(
                                                Icons.Default.CalendarToday,
                                                contentDescription = "Selecionar data",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { datePickerDialog.show() }
                                )
                            }
                        }

                        // Observações
                        item {
                            OutlinedTextField(
                                value = observacoes,
                                onValueChange = { observacoes = it },
                                label = { Text("Observações Gerais", fontSize = 11.sp) },
                                placeholder = { Text("Insira o histórico rápido, acesso ou restrição") },
                                textStyle = fieldTextStyle,
                                colors = borderColors,
                                modifier = Modifier.fillMaxWidth().height(100.dp),
                                shape = RoundedCornerShape(14.dp),
                                maxLines = 4
                            )
                        }

                        // Status Geral
                        item {
                            SelectableBadgeRow(
                                title = "Status do Equipamento*",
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

                        // SEÇÃO 4: FOTOS DO EQUIPAMENTO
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

                        item { Spacer(modifier = Modifier.height(4.dp)) }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Footer Actions Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAddEquipamentoDialog = false },
                            modifier = Modifier.weight(1.0f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { salvarEquipamentoAction() },
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salvar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    } else {
        val totalInstaladaBtu = remember(equipamentos) { equipamentos.sumOf { it.capacidadeBtu } }
        val cargaRequeridaBtu = ambiente.cargaTermicaBtu

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = if (isDark) Color(0xFF0F172A) else MaterialTheme.colorScheme.background,
                topBar = {
                    HeaderModel8ElegantBlueGradient(
                        title = "Ambiente",
                        subtitle = ambiente.nome,
                        applyStatusBarPadding = true,
                        onBackClick = onBack,
                        actions = {
                            HeaderCameraSquareButton(
                                onClick = { startCameraCapture() },
                                onFiveSecondHold = { showLabelModeDialog = true },
                                containerColor = Color.White.copy(alpha = 0.16f),
                                borderColor = Color.White.copy(alpha = 0.28f),
                                sizeDp = 36.dp,
                                cornerRadiusDp = 10.dp
                            )

                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Menu",
                                        tint = Color.White
                                    )
                                }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier
                                    .background(if (isDark) Color(0xFF1E293B) else MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, if (isDark) Color(0xFF334155) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Adicionar Equipamento", color = if (isDark) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onSurface) },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        menuExpanded = false
                                        resetEquipmentForm(null)
                                        showAddEquipamentoDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Editar Ambiente", color = if (isDark) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onSurface) },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant) },
                                    onClick = {
                                        menuExpanded = false
                                        showEditAmbienteDialog = true
                                    }
                                )
                                HorizontalDivider(color = if (isDark) Color(0xFF334155) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                DropdownMenuItem(
                                    text = { Text("Excluir Ambiente", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteConfirmDialog = true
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
                    .background(if (isDark) Color(0xFF0F172A) else MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Card with modern aesthetic, quick stats & thermal balance
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF1E293B) else MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(18.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Top Row: Ambient icon and Title + Quick Edit
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .background(if (isDark) Color(0xFF0284C7).copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MeetingRoom,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ambiente.nome,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${equipamentos.size} equipamento(s) cadastrado(s)",
                                            fontSize = 12.sp,
                                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // 3 Key Metrics Cards: Área, Requerida, Instalada
                            val metricBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                            val metricAreaBg = if (isDark) Color(0xFF161E2E) else Color(0xFFF8FAFC)
                            val metricRequeridaBg = if (isDark) Color(0xFF0C243B) else Color(0xFFF0F9FF)
                            val metricRequeridaBorder = if (isDark) Color(0xFF0284C7).copy(alpha = 0.5f) else Color(0xFFBAE6FD)
                            val metricRequeridaColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 1. Card Área
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(72.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = metricAreaBg
                                    ),
                                    border = BorderStroke(1.dp, metricBorderColor),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "ÁREA",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "${ambiente.areaM2}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                                color = if (isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "m²",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(bottom = 1.dp)
                                            )
                                        }
                                    }
                                }

                                // 2. Card Carga Requerida
                                Card(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(72.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = metricRequeridaBg
                                    ),
                                    border = BorderStroke(1.dp, metricRequeridaBorder),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "REQUERIDA",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                            color = metricRequeridaColor,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$cargaRequeridaBtu",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.5.sp,
                                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1),
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "BTU/h",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp,
                                                color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1).copy(alpha = 0.85f),
                                                modifier = Modifier.padding(bottom = 1.dp)
                                            )
                                        }
                                    }
                                }

                                // 3. Card Capacidade Instalada
                                val isInstaladaOk = totalInstaladaBtu >= cargaRequeridaBtu && totalInstaladaBtu > 0
                                val isInstaladaZero = totalInstaladaBtu == 0
                                val instaladaBgColor = when {
                                    isInstaladaZero -> if (isDark) Color(0xFF161E2E) else Color(0xFFF8FAFC)
                                    isInstaladaOk -> if (isDark) Color(0xFF063529) else Color(0xFFECFDF5)
                                    else -> if (isDark) Color(0xFF3B1D04) else Color(0xFFFFFBEB)
                                }
                                val instaladaBorderColor = when {
                                    isInstaladaZero -> metricBorderColor
                                    isInstaladaOk -> if (isDark) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFFA7F3D0)
                                    else -> if (isDark) Color(0xFFF59E0B).copy(alpha = 0.5f) else Color(0xFFFDE68A)
                                }
                                val instaladaLabelColor = when {
                                    isInstaladaZero -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    isInstaladaOk -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                                    else -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
                                }
                                val instaladaValueColor = when {
                                    isInstaladaZero -> if (isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
                                    isInstaladaOk -> if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
                                    else -> if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                                }

                                Card(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(72.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = instaladaBgColor),
                                    border = BorderStroke(1.dp, instaladaBorderColor),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "INSTALADA",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                            color = instaladaLabelColor,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$totalInstaladaBtu",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.5.sp,
                                                color = instaladaValueColor,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "BTU/h",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp,
                                                color = instaladaValueColor.copy(alpha = 0.85f),
                                                modifier = Modifier.padding(bottom = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (ambiente.endereco.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "Endereço",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = ambiente.endereco,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Grid of Attributes (Características Térmicas)
                item {
                    Text(
                        text = "CARACTERÍSTICAS TÉRMICAS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1E293B) else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // row 1: Ocupantes (Fixos e Flutuantes)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                AttributeCell(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Groups,
                                    label = "Fixos",
                                    value = "${ambiente.fixos}"
                                )
                                AttributeCell(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Person,
                                    label = "Flutuantes",
                                    value = "${ambiente.flutuantes}"
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                            // row 2: Janelas e Portas
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                AttributeCell(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Apps,
                                    label = "Janelas",
                                    value = "${ambiente.janelas}"
                                )
                                AttributeCell(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.MeetingRoom,
                                    label = "Portas",
                                    value = "${ambiente.portas}"
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                            // row 3: Fontes de calor & Incidencia Solar
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                AttributeCell(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Whatshot,
                                    label = "Fontes de Calor",
                                    value = "${ambiente.fontesCalor}"
                                )
                                AttributeCell(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.WbSunny,
                                    label = "Incidência Solar",
                                    value = ambiente.incidenciaSolar
                                )
                            }
                        }
                    }
                }

                // AC Equipment Section Header with Action Buttons
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "MÁQUINAS NO AMBIENTE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "${equipamentos.size}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                resetEquipmentForm(null)
                                showAddEquipamentoDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Adicionar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Equipments List
                if (equipamentos.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1E293B) else MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .background(if (isDark) Color(0xFF0284C7).copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Nenhum equipamento cadastrado neste ambiente",
                                    fontSize = 13.5.sp,
                                    color = if (isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Text(
                                    text = "Cadastre o primeiro equipamento para calcular o balanceamento térmico",
                                    fontSize = 11.5.sp,
                                    color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        resetEquipmentForm(null)
                                        showAddEquipamentoDialog = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cadastrar Primeiro Equipamento", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(equipamentos) { equipamento ->
                        Box {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onNavigateToEquipamentoDetails(equipamento.id) },
                                        onLongClick = { selectedEquipamentoForMenu = equipamento }
                                    ),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1E293B) else MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Row 1: Brand & Capacity + TAG + Status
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
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = equipamento.tag,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            Text(
                                                text = "${equipamento.marca} • ${equipamento.capacidadeBtu} BTU/h",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }

                                        // Status Chip with interactive toggle
                                        val badgeColor = when (equipamento.status.lowercase()) {
                                            "ativo" -> Color(0xFFECFDF5) to Color(0xFF047857)
                                            "inativo" -> Color(0xFFFEF2F2) to Color(0xFFB91C1C)
                                            "manutenção", "manutencao" -> Color(0xFFFEF7E0) to Color(0xFF92400E)
                                            else -> Color(0xFFECFDF5) to Color(0xFF047857)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(badgeColor.first)
                                                .clickable {
                                                    val nextStatus = when (equipamento.status.lowercase()) {
                                                        "ativo" -> "Inativo"
                                                        "inativo" -> "Manutenção"
                                                        else -> "Ativo"
                                                    }
                                                    viewModel.salvarEquipamento(equipamento.copy(status = nextStatus))
                                                    Toast.makeText(context, "Status alterado para $nextStatus", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(badgeColor.second))
                                                Text(
                                                    text = equipamento.status.uppercase(),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = badgeColor.second
                                                )
                                            }
                                        }
                                    }

                                    // Row 2: Equipment details (Tipo, Gás, Serial)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Tipo: ${equipamento.tipo}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (equipamento.fluidoRefrigerante.isNotBlank()) {
                                            Text("•", fontSize = 12.sp, color = Color.Gray)
                                            Text(
                                                text = "Gás: ${equipamento.fluidoRefrigerante}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (equipamento.numeroSerie.isNotBlank()) {
                                            Text("•", fontSize = 12.sp, color = Color.Gray)
                                            Text(
                                                text = "S/N: ${equipamento.numeroSerie}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                    // Row 3: Quick Action buttons on card
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { onNavigateToOrdemForm(equipamento.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AddCircleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Agendar O.S.",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = { onNavigateToEquipamentoDetails(equipamento.id) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "Ver Detalhes",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Icon(
                                                    imageVector = Icons.Default.ChevronRight,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            IconButton(
                                                onClick = { selectedEquipamentoForMenu = equipamento },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreVert,
                                                    contentDescription = "Opções",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = (selectedEquipamentoForMenu == equipamento),
                                onDismissRequest = { selectedEquipamentoForMenu = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Duplicar Equipamento") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        val duplicated = equipamento.copy(
                                            id = com.priorizedev.brizza.data.model.generateRandomId(),
                                            tag = "${equipamento.tag} - Cópia",
                                            status = "Ativo"
                                        )
                                        viewModel.salvarEquipamento(duplicated)
                                        selectedEquipamentoForMenu = null
                                        Toast.makeText(context, "Equipamento duplicado com sucesso!", Toast.LENGTH_LONG).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Agendar Ordem de Serviço") },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        selectedEquipamentoForMenu = null
                                        onNavigateToOrdemForm(equipamento.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Editar Equipamento") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        selectedEquipamentoForMenu = null
                                        onNavigateToEquipamentoDetails(equipamento.id)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Excluir Equipamento", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        selectedEquipamentoForMenu = null
                                        viewModel.excluirEquipamento(equipamento)
                                        Toast.makeText(context, "Equipamento excluído com sucesso!", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
                visible = elegantNotificationMessage != null,
                enter = androidx.compose.animation.slideInVertically(initialOffsetY = { -it }) + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { -it }) + androidx.compose.animation.fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .zIndex(100f)
            ) {
                val isDarkBanner = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkBanner) Color(0xFF161E2E) else Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkBanner) Color(0xFF10B981).copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color(0xFF10B981), Color(0xFF059669))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        Color(0xFF10B981).copy(alpha = if (isDarkBanner) 0.2f else 0.12f),
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDarkBanner) Color(0xFF34D399) else Color(0xFF059669),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Sucesso",
                                    color = if (isDarkBanner) Color(0xFF34D399) else Color(0xFF059669),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.4.sp
                                )
                                Text(
                                    text = elegantNotificationMessage ?: "",
                                    color = if (isDarkBanner) Color.White else Color(0xFF0F172A),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp
                                )
                            }
                            IconButton(
                                onClick = { elegantNotificationMessage = null },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fechar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Excluir Ambiente") },
            text = { Text("Tem certeza que deseja excluir o ambiente \"${ambiente.nome}\"? Esta ação é definitiva e removerá este ambiente do sistema.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.excluirAmbiente(ambiente)
                        showDeleteConfirmDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

}

@Composable
private fun HighlightedSectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp)
            .background(color.copy(alpha = 0.08f), shape = RoundedCornerShape(8.dp))
            .border(1.dp, color.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(color.copy(alpha = 0.18f), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = color
        )
    }
}

@Composable
fun AttributeCell(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Column {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
