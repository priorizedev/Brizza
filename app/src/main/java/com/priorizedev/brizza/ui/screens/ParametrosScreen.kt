package com.priorizedev.brizza.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.priorizedev.brizza.data.api.SupabaseSyncClient
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE
import com.priorizedev.brizza.data.model.MarcaEquipamento
import com.priorizedev.brizza.data.model.ORCAMENTO_DOCUMENT_TITLE_OPTIONS
import com.priorizedev.brizza.data.model.Peca
import com.priorizedev.brizza.data.model.ServicoRealizado
import com.priorizedev.brizza.ui.components.LogoEditorDialog
import com.priorizedev.brizza.ui.components.ModernColorPicker
import com.priorizedev.brizza.ui.components.decodeLogoBitmapFromFile
import com.priorizedev.brizza.ui.components.decodeLogoBitmapFromUri
import com.priorizedev.brizza.util.CnpjVisualTransformation
import com.priorizedev.brizza.util.PhoneVisualTransformation
import com.priorizedev.brizza.util.formatCnpjString
import com.priorizedev.brizza.util.formatPhoneString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun parseHexToComposeColor(hex: String, fallback: Color = Color(0xFF0189FB)): Color {
    val clean = hex.trim()
    val formatted = if (clean.startsWith("#")) clean else "#$clean"
    return try {
        Color(android.graphics.Color.parseColor(formatted))
    } catch (e: Exception) {
        fallback
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParametrosScreen(
    viewModel: ClimaGestViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(initialTab) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val tabTitles = listOf("Marcas", "Peças", "Empresa", "Serviços")
    val servicosState = rememberServicosCatalogoState(initialFormOpen = false)

    // State for MARCAS
    val marcas by viewModel.marcasEquipamentosState.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    var novaMarcaNome by remember { mutableStateOf("") }

    // State for PEÇAS
    val pecas by viewModel.pecasState.collectAsStateWithLifecycle()
    var pecasSearchQuery by remember { mutableStateOf("") }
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

    // State for EMPRESA
    val compName by viewModel.companyName.collectAsStateWithLifecycle()
    val compCnpj by viewModel.companyCnpj.collectAsStateWithLifecycle()
    val compPhone by viewModel.companyPhone.collectAsStateWithLifecycle()
    val compEmail by viewModel.companyEmail.collectAsStateWithLifecycle()
    val compSlogan by viewModel.companySlogan.collectAsStateWithLifecycle()
    val compCidade by viewModel.companyCidade.collectAsStateWithLifecycle()
    val compUf by viewModel.companyUf.collectAsStateWithLifecycle()
    val compColor by viewModel.companyColor.collectAsStateWithLifecycle()
    val compLogoUrl by viewModel.companyLogoUrl.collectAsStateWithLifecycle()
    val compLogoLocalPath by viewModel.companyLogoLocalPath.collectAsStateWithLifecycle()
    val compBudgetTitle by viewModel.companyBudgetTitle.collectAsStateWithLifecycle()
    val isUploadingLogo by viewModel.isUploadingLogo.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    var logoEditorBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingLogoForEditor by remember { mutableStateOf(false) }
    var showRemoveLogoConfirm by remember { mutableStateOf(false) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isLoadingLogoForEditor = true
            coroutineScope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    decodeLogoBitmapFromUri(context, uri, maxSidePx = 1200)
                }
                isLoadingLogoForEditor = false
                if (bmp != null) {
                    logoEditorBitmap = bmp
                } else {
                    Toast.makeText(context, "Não foi possível carregar a imagem selecionada.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun openExistingLogoInEditor() {
        if (isLoadingLogoForEditor || isUploadingLogo) return
        isLoadingLogoForEditor = true
        coroutineScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                val localFile = compLogoLocalPath.takeIf { it.isNotBlank() }?.let { File(it) }
                val fromLocal = if (localFile != null && localFile.exists()) {
                    decodeLogoBitmapFromFile(localFile, maxSidePx = 1200)
                } else null
                if (fromLocal != null) {
                    fromLocal
                } else if (compLogoUrl.isNotBlank()) {
                    val tempFile = File(context.cacheDir, "temp_edit_company_logo.png")
                    val ok = SupabaseSyncClient.downloadCompanyLogoToLocalFile(compLogoUrl, tempFile)
                    if (ok) decodeLogoBitmapFromFile(tempFile, maxSidePx = 1200) else null
                } else {
                    null
                }
            }
            isLoadingLogoForEditor = false
            if (bmp != null) {
                logoEditorBitmap = bmp
            } else {
                Toast.makeText(context, "Selecione uma nova imagem para editar a logomarca.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var isEditingEmpresa by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editCnpj by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var editEmail by remember { mutableStateOf("") }
    var editSlogan by remember { mutableStateOf("") }
    var editCidade by remember { mutableStateOf("") }
    var editUf by remember { mutableStateOf("") }
    var editColor by remember { mutableStateOf(compColor) }
    var editBudgetTitle by remember { mutableStateOf(compBudgetTitle) }
    var showBudgetTitleDropdown by remember { mutableStateOf(false) }

    LaunchedEffect(compName, compCnpj, compPhone, compEmail, compSlogan, compCidade, compUf, compColor, compBudgetTitle) {
        editName = compName
        editCnpj = compCnpj.filter { it.isDigit() }.take(14)
        editPhone = compPhone.filter { it.isDigit() }.take(11)
        editEmail = compEmail
        editSlogan = compSlogan
        editCidade = compCidade
        editUf = compUf
        editColor = compColor
        editBudgetTitle = compBudgetTitle.ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
    }

    // Filter parts (Peças)
    val filteredPecas = remember(pecas, pecasSearchQuery) {
        if (pecasSearchQuery.isBlank()) {
            pecas
        } else {
            pecas.filter {
                it.nome.contains(pecasSearchQuery, ignoreCase = true) ||
                it.marca.contains(pecasSearchQuery, ignoreCase = true) ||
                it.detalhes.contains(pecasSearchQuery, ignoreCase = true)
            }
        }
    }

    if (selectedTab == 3 && servicosState.isFormOpen) {
        ServicoCadastroScreen(
            state = servicosState,
            viewModel = viewModel
        )
        return
    }

    val orcamentoPageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF8FAFC)

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = orcamentoPageBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                HeaderModel8ElegantBlueGradient(
                    title = "Parâmetros do Sistema",
                    applyStatusBarPadding = true,
                    onBackClick = onBack
                )

                // Centralized Tab Menu
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        modifier = Modifier.widthIn(max = 600.dp),
                        containerColor = Color.Transparent,
                        divider = {}
                    ) {
                        tabTitles.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = when (index) {
                                            0 -> Icons.Default.Star
                                            1 -> Icons.Default.Build
                                            2 -> Icons.Default.Business
                                            else -> Icons.Default.PlaylistAddCheck
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (selectedTab == index) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                        }
                                    )
                                },
                                text = {
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (selectedTab == index) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = {
                        selectedPecaForEdit = null
                        pecaNomeInput = ""
                        pecaMarcaInput = ""
                        pecaPrecoInput = ""
                        pecaUnidadeInput = "UN"
                        pecaDetalhesInput = ""
                        showPecaValidationError = false
                        showPecaDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = "Novo") },
                    text = {
                        Text(
                            text = "Adicionar Peça",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            } else if (selectedTab == 3) {
                ExtendedFloatingActionButton(
                    onClick = { servicosState.openCreateForm() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = "Novo Serviço") },
                    text = {
                        Text(
                            text = "Adicionar Serviço",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(orcamentoPageBg)
        ) {
            when (selectedTab) {
                0 -> {
                    // TAB 0: MARCAS DE EQUIPAMENTO
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Nova Marca de Equipamento",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = novaMarcaNome,
                                        onValueChange = { novaMarcaNome = it },
                                        placeholder = { Text("Nova marca", fontSize = 13.sp) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp)
                                    )

                                    Button(
                                        onClick = {
                                            val cleanName = novaMarcaNome.trim()
                                            if (cleanName.isNotBlank()) {
                                                val equalExists = marcas.any { it.nome.equals(cleanName, ignoreCase = true) }
                                                if (equalExists) {
                                                    Toast.makeText(context, "Esta marca já existe!", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    viewModel.salvarMarcaEquipamento(cleanName)
                                                    novaMarcaNome = ""
                                                    Toast.makeText(context, "Marca adicionada com sucesso!", Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                Toast.makeText(context, "Digite um nome válido!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Adicionar", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Adicionar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Marcas Cadastradas (${marcas.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (marcas.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Nenhuma marca cadastrada.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(marcas, key = { it.id }) { marca ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        border = BorderStroke(0.5.dp, if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.3f) else Color(0xFFE2E8F0)),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = marca.nome,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )

                                            if (marca.usuarioEmail == userEmail && userEmail.isNotBlank()) {
                                                IconButton(
                                                    onClick = {
                                                        viewModel.excluirMarcaEquipamento(marca)
                                                        Toast.makeText(context, "Marca excluída!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Excluir Marca",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.size(36.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // TAB 1: PEÇAS
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Search Field - Minimalist with fine border
                        OutlinedTextField(
                            value = pecasSearchQuery,
                            onValueChange = { pecasSearchQuery = it },
                            placeholder = { Text("Buscar por peças..", fontSize = 14.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            shape = RoundedCornerShape(24.dp),
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "Buscar", tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingIcon = {
                                if (pecasSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { pecasSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Limpar", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mostrando ${filteredPecas.size} item(ns)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (filteredPecas.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        modifier = Modifier.size(80.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = if (pecasSearchQuery.isEmpty()) "Nenhuma peça cadastrada" else "Nenhum resultado encontrado",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (pecasSearchQuery.isEmpty()) "Adicione novos itens clicando no botão para controle de estoque." else "Tente buscar por termos diferentes.",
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
                                            .clickable { selectedPecaForDetails = peca },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF161E2E) else Color(0xFFE2E8F0))
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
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
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = String.format("R$ %.2f", peca.preco),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                2 -> {
                    // TAB 2: CONFIGURAÇÃO DA EMPRESA (Padrão visual de Orçamentos)
                    val cardBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                    val fieldContainerColor = if (isDark) Color(0xFF0F172A) else Color.White
                    val fieldBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                    val labelColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
                    val mutedTextColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                    val empresaFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = fieldBorderColor,
                        focusedContainerColor = fieldContainerColor,
                        unfocusedContainerColor = fieldContainerColor,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = mutedTextColor,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedPlaceholderColor = Color(0xFF94A3B8),
                        unfocusedPlaceholderColor = Color(0xFF94A3B8)
                    )

                    if (isEditingEmpresa) {
                        BackHandler {
                            editName = compName
                            editSlogan = compSlogan
                            editCnpj = compCnpj.filter { it.isDigit() }.take(14)
                            editPhone = compPhone.filter { it.isDigit() }.take(11)
                            editEmail = compEmail
                            editCidade = compCidade
                            editUf = compUf
                            editColor = compColor
                            editBudgetTitle = compBudgetTitle.ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
                            isEditingEmpresa = false
                        }

                        // TELA DE EDIÇÃO DOS DADOS DA EMPRESA
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .imePadding()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Cabeçalho compacto no estilo de Orçamentos
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        editName = compName
                                        editSlogan = compSlogan
                                        editCnpj = compCnpj.filter { it.isDigit() }.take(14)
                                        editPhone = compPhone.filter { it.isDigit() }.take(11)
                                        editEmail = compEmail
                                        editCidade = compCidade
                                        editUf = compUf
                                        editColor = compColor
                                        editBudgetTitle = compBudgetTitle.ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
                                        isEditingEmpresa = false
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Voltar",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Editar Dados da Empresa",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Atualize as informações cadastrais e identidade visual",
                                        fontSize = 12.sp,
                                        color = mutedTextColor
                                    )
                                }
                            }

                            // 1. DADOS DA EMPRESA (Formulário)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, cardBorderColor),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Business,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Dados da Empresa",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    HorizontalDivider(color = dividerColor)

                                    // Campo: Nome da Empresa
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Nome da Empresa / Fantasia *",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = labelColor
                                        )
                                        OutlinedTextField(
                                            value = editName,
                                            onValueChange = { editName = it },
                                            placeholder = { Text("Ex: ClimaTech Refrigeração") },
                                            leadingIcon = { Icon(Icons.Default.Business, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true,
                                            colors = empresaFieldColors
                                        )
                                    }

                                    // Campo: Slogan
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Slogan / Lema da Empresa",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = labelColor
                                        )
                                        OutlinedTextField(
                                            value = editSlogan,
                                            onValueChange = { editSlogan = it },
                                            placeholder = { Text("Ex: Excelência em Climatização") },
                                            leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true,
                                            colors = empresaFieldColors
                                        )
                                    }

                                    // Campo: CNPJ
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "CNPJ / Identificação",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = labelColor
                                        )
                                        OutlinedTextField(
                                            value = editCnpj,
                                            onValueChange = { input ->
                                                editCnpj = input.filter { it.isDigit() }.take(14)
                                            },
                                            placeholder = { Text("00.000.000/0000-00") },
                                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            visualTransformation = CnpjVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true,
                                            colors = empresaFieldColors
                                        )
                                    }

                                    // Campo: Telefone
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Telefone Comercial *",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = labelColor
                                        )
                                        OutlinedTextField(
                                            value = editPhone,
                                            onValueChange = { input ->
                                                editPhone = input.filter { it.isDigit() }.take(11)
                                            },
                                            placeholder = { Text("(00) 00000-0000") },
                                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            visualTransformation = PhoneVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true,
                                            colors = empresaFieldColors
                                        )
                                    }

                                    // Campo: E-mail
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "E-mail Comercial *",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = labelColor
                                        )
                                        OutlinedTextField(
                                            value = editEmail,
                                            onValueChange = { editEmail = it },
                                            placeholder = { Text("contato@suaempresa.com.br") },
                                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true,
                                            colors = empresaFieldColors
                                        )
                                    }

                                    // Campos: Cidade e UF (Opcionais)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1.8f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Cidade",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = labelColor
                                            )
                                            OutlinedTextField(
                                                value = editCidade,
                                                onValueChange = { editCidade = it },
                                                placeholder = { Text("Ex: São Paulo") },
                                                leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                singleLine = true,
                                                colors = empresaFieldColors
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "UF",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = labelColor
                                            )
                                            OutlinedTextField(
                                                value = editUf,
                                                onValueChange = { input ->
                                                    editUf = input.filter { it.isLetter() }.take(2).uppercase()
                                                },
                                                placeholder = { Text("SP") },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                singleLine = true,
                                                colors = empresaFieldColors
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = dividerColor)

                                    // Campo: Título padrão nos PDFs de orçamento
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Título Padrão nos PDFs de Orçamento",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = labelColor
                                        )
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { showBudgetTitleDropdown = true }
                                                    .testTag("empresa_budget_title_selector"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = fieldContainerColor,
                                                border = BorderStroke(1.dp, fieldBorderColor)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Description,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = editBudgetTitle.ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE },
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = "Selecionar título padrão",
                                                        tint = mutedTextColor,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = showBudgetTitleDropdown,
                                                onDismissRequest = { showBudgetTitleDropdown = false },
                                                containerColor = MaterialTheme.colorScheme.surface
                                            ) {
                                                ORCAMENTO_DOCUMENT_TITLE_OPTIONS.forEach { option ->
                                                    val isSelected = editBudgetTitle.equals(option, ignoreCase = true)
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = option,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                            )
                                                        },
                                                        trailingIcon = if (isSelected) {
                                                            {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        } else null,
                                                        onClick = {
                                                            editBudgetTitle = option
                                                            showBudgetTitleDropdown = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = dividerColor)

                                    // Campo: Cor Padrão da Empresa
                                    val currentEditColor = parseHexToComposeColor(editColor)
                                    val presetColors = remember {
                                        listOf(
                                            Pair("Vermelho Bordô", "#991B1B"),
                                            Pair("Vermelho Vivo", "#DC2626"),
                                            Pair("Vermelho Coral", "#EF4444"),
                                            Pair("Laranja", "#EA580C"),
                                            Pair("Amarelo Forte", "#EAB308"),
                                            Pair("Roxo", "#7C3AED"),
                                            Pair("Preto", "#0F172A"),
                                            Pair("Azul Marinho", "#1E3A8A"),
                                            Pair("Azul Royal", "#2563EB"),
                                            Pair("Azul Celeste", "#0284C7"),
                                            Pair("Verde Floresta", "#166534"),
                                            Pair("Verde Esmeralda", "#059669"),
                                            Pair("Verde Menta", "#22C55E"),
                                            Pair("Cinza Grafite", "#475569")
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(currentEditColor)
                                                    .border(1.dp, cardBorderColor, CircleShape)
                                            )
                                            Text(
                                                text = "Cor Padrão da Empresa (PDFs e QR Codes)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        val chunked = presetColors.chunked(7)
                                        chunked.forEach { rowColors ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                rowColors.forEach { (_, hex) ->
                                                    val chipColor = parseHexToComposeColor(hex)
                                                    val isSelected = editColor.equals(hex, ignoreCase = true)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(chipColor)
                                                            .border(
                                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.4f),
                                                                shape = CircleShape
                                                            )
                                                            .clickable { editColor = hex },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. LOGOMARCA DA EMPRESA (abaixo dos dados da empresa)
                            EmpresaLogoSectionCard(
                                logoLocalPath = compLogoLocalPath,
                                logoUrl = compLogoUrl,
                                companyColor = parseHexToComposeColor(editColor),
                                isBusy = isUploadingLogo || isLoadingLogoForEditor,
                                isDark = isDark,
                                onPickLogo = {
                                    logoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onEditLogo = { openExistingLogoInEditor() },
                                onRemoveLogo = { showRemoveLogoConfirm = true }
                            )

                            // Botões de Ação na tela de edição (Cancelar e Salvar)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        editName = compName
                                        editSlogan = compSlogan
                                        editCnpj = compCnpj.filter { it.isDigit() }.take(14)
                                        editPhone = compPhone.filter { it.isDigit() }.take(11)
                                        editEmail = compEmail
                                        editCidade = compCidade
                                        editUf = compUf
                                        editColor = compColor
                                        editBudgetTitle = compBudgetTitle.ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
                                        isEditingEmpresa = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("empresa_cancel_edit_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, cardBorderColor)
                                ) {
                                    Text("Cancelar", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }

                                Button(
                                    onClick = {
                                        if (editName.isBlank() || editPhone.isBlank() || editEmail.isBlank()) {
                                            Toast.makeText(context, "Preencha todos os campos obrigatórios (Nome, Telefone e E-mail)", Toast.LENGTH_SHORT).show()
                                        } else {
                                            val finalColor = if (editColor.isNotBlank() && editColor.startsWith("#")) editColor else if (editColor.isNotBlank()) "#$editColor" else "#0284C7"
                                            val formattedCnpj = if (editCnpj.isNotBlank()) formatCnpjString(editCnpj) else ""
                                            val formattedPhone = if (editPhone.isNotBlank()) formatPhoneString(editPhone) else ""
                                            viewModel.updateCompanySettings(
                                                name = editName.trim(),
                                                cnpj = formattedCnpj,
                                                phone = formattedPhone,
                                                email = editEmail.trim(),
                                                slogan = editSlogan.trim(),
                                                corPadrao = finalColor.trim(),
                                                cidade = editCidade.trim(),
                                                uf = editUf.trim().uppercase(),
                                                tituloOrcamento = editBudgetTitle.trim().ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
                                            )
                                            Toast.makeText(context, "Configurações da empresa salvas com sucesso!", Toast.LENGTH_SHORT).show()
                                            isEditingEmpresa = false
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(48.dp)
                                        .testTag("empresa_save_edit_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Salvar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    } else {
                        // TELA DE VISUALIZAÇÃO DOS DADOS DA EMPRESA (Padrão visual de Orçamentos)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .imePadding()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. CARD DADOS DA EMPRESA
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, cardBorderColor),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Business,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Dados da Empresa",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        val isConfigured = compName.isNotBlank() && compPhone.isNotBlank()
                                        Surface(
                                            color = if (isConfigured) {
                                                if (isDark) Color(0xFF064E3B).copy(alpha = 0.65f) else Color(0xFFECFDF5)
                                            } else {
                                                if (isDark) Color(0xFF0F2942) else Color(0xFFEFF6FF)
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isConfigured) "Configurada" else "Incompleta",
                                                color = if (isConfigured) {
                                                    if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                                                } else {
                                                    if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = dividerColor)

                                    Text(
                                        text = compName.ifBlank { "Nome da empresa não informado" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    if (compSlogan.isNotBlank()) {
                                        Text(
                                            text = compSlogan,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = labelColor
                                        )
                                    }

                                    val cnpjDisplay = formatCnpjString(compCnpj).ifBlank { compCnpj }
                                    val phoneDisplay = formatPhoneString(compPhone).ifBlank { compPhone }
                                    val localidadeDisplay = when {
                                        compCidade.isNotBlank() && compUf.isNotBlank() -> "$compCidade - ${compUf.uppercase()}"
                                        compCidade.isNotBlank() -> compCidade
                                        compUf.isNotBlank() -> compUf.uppercase()
                                        else -> "Não informado"
                                    }

                                    EmpresaDetailLine(label = "CNPJ/CPF", value = cnpjDisplay.ifBlank { "Não informado" }, labelColor = mutedTextColor)
                                    EmpresaDetailLine(label = "Telefone", value = phoneDisplay.ifBlank { "Não informado" }, labelColor = mutedTextColor)
                                    EmpresaDetailLine(label = "E-mail", value = compEmail.ifBlank { "Não informado" }, labelColor = mutedTextColor)
                                    EmpresaDetailLine(label = "Cidade/UF", value = localidadeDisplay, labelColor = mutedTextColor)
                                    EmpresaDetailLine(
                                        label = "Título no PDF",
                                        value = compBudgetTitle.ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE },
                                        labelColor = mutedTextColor
                                    )

                                    val activeCompColor = parseHexToComposeColor(compColor)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(activeCompColor)
                                                .border(1.dp, cardBorderColor, CircleShape)
                                        )
                                        Text(
                                            text = "Cor padrão aplicada em PDFs e QR Codes",
                                            fontSize = 12.sp,
                                            color = mutedTextColor
                                        )
                                    }
                                }
                            }

                            // 2. CARD LOGOMARCA DA EMPRESA (abaixo dos dados da empresa)
                            EmpresaLogoSectionCard(
                                logoLocalPath = compLogoLocalPath,
                                logoUrl = compLogoUrl,
                                companyColor = parseHexToComposeColor(compColor),
                                isBusy = isUploadingLogo || isLoadingLogoForEditor,
                                isDark = isDark,
                                onPickLogo = {
                                    logoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onEditLogo = { openExistingLogoInEditor() },
                                onRemoveLogo = { showRemoveLogoConfirm = true }
                            )

                            // Botão para abrir a tela de edição
                            Button(
                                onClick = {
                                    editName = compName
                                    editSlogan = compSlogan
                                    editCnpj = compCnpj.filter { it.isDigit() }.take(14)
                                    editPhone = compPhone.filter { it.isDigit() }.take(11)
                                    editEmail = compEmail
                                    editCidade = compCidade
                                    editUf = compUf
                                    editColor = compColor
                                    isEditingEmpresa = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("empresa_edit_data_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Editar Dados da Empresa", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            }

                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    }
                }
                3 -> {
                    // TAB 3: SERVIÇOS SALVOS
                    ServicosCatalogoContent(
                        viewModel = viewModel,
                        state = servicosState
                    )
                }
            }
        }
    }

    // Full Screen Form for Create/Edit PEÇA
    if (showPecaDialog) {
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
            val nome = pecaNomeInput.trim()
            val precoVal = pecaPrecoInput.replace(",", ".").toDoubleOrNull()

            if (nome.isNotEmpty() && precoVal != null && precoVal >= 0) {
                val targetPeca = Peca(
                    id = selectedPecaForEdit?.id ?: java.util.UUID.randomUUID().toString(),
                    nome = nome,
                    marca = pecaMarcaInput.trim(),
                    preco = precoVal,
                    detalhes = pecaDetalhesInput.trim(),
                    usuarioEmail = userEmail,
                    unidade = pecaUnidadeInput.trim().ifBlank { "UN" }.uppercase()
                )
                viewModel.salvarPeca(targetPeca)
                Toast.makeText(context, "Peça salva com sucesso!", Toast.LENGTH_SHORT).show()
                showPecaDialog = false
            } else {
                showPecaValidationError = true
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
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                Icon(Icons.Default.MoreVert, contentDescription = "Opções", tint = MaterialTheme.colorScheme.primary)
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
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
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
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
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
                            Text(text = "NOME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = peca.nome, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }

                        Column {
                            Text(text = "MARCA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = peca.marca.ifEmpty { "Genérica / Não informada" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "PREÇO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = String.format("R$ %.2f", peca.preco), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "UNIDADE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = peca.unidade.ifBlank { "UN" }.uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Column {
                            Text(text = "DETALHES TÉCNICOS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = peca.detalhes.ifEmpty { "Nenhuma especificação técnica adicional fornecida." }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    logoEditorBitmap?.let { srcBmp ->
        LogoEditorDialog(
            sourceBitmap = srcBmp,
            companyColor = parseHexToComposeColor(if (isEditingEmpresa) editColor else compColor),
            onDismiss = { logoEditorBitmap = null },
            onConfirm = { editedBmp ->
                logoEditorBitmap = null
                viewModel.salvarLogoEmpresa(editedBmp) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showRemoveLogoConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveLogoConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text("Remover logomarca?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("A logomarca atual será removida da sua empresa e deixará de aparecer nos novos PDFs de orçamento.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveLogoConfirm = false
                        viewModel.removerLogoEmpresa { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remover", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRemoveLogoConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
    } // Close root Box
}

@Composable
private fun EmpresaDetailLine(
    label: String,
    value: String,
    labelColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EmpresaLogoSectionCard(
    logoLocalPath: String,
    logoUrl: String,
    companyColor: Color,
    isBusy: Boolean,
    isDark: Boolean,
    onPickLogo: () -> Unit,
    onEditLogo: () -> Unit,
    onRemoveLogo: () -> Unit
) {
    val context = LocalContext.current
    val localFile = remember(logoLocalPath) {
        logoLocalPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }
    val hasLogo = localFile != null || logoUrl.isNotBlank()
    val imageModel: Any? = remember(localFile?.absolutePath, localFile?.lastModified(), logoUrl) {
        when {
            localFile != null -> ImageRequest.Builder(context)
                .data(localFile)
                .memoryCacheKey("company_logo_${localFile.absolutePath}_${localFile.lastModified()}")
                .build()
            logoUrl.isNotBlank() -> logoUrl
            else -> null
        }
    }
    val cardBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
    val previewBgColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Logomarca da Empresa",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = if (hasLogo) {
                        if (isDark) Color(0xFF064E3B).copy(alpha = 0.65f) else Color(0xFFECFDF5)
                    } else {
                        if (isDark) Color(0xFF0F2942) else Color(0xFFEFF6FF)
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (hasLogo) "Ativa" else "Opcional",
                        color = if (hasLogo) {
                            if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                        } else {
                            if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))

            Text(
                text = "Aceita logos quadradas ou retangulares nos PDFs de orçamento",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(previewBgColor)
                    .border(1.dp, cardBorderColor, RoundedCornerShape(12.dp))
                    .clickable(enabled = !isBusy) {
                        if (hasLogo) onEditLogo() else onPickLogo()
                    }
                    .testTag("empresa_logo_preview_box"),
                contentAlignment = Alignment.Center
            ) {
                if (hasLogo && imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = "Logomarca da empresa",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "Toque para adicionar sua logomarca",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Editor integrado de recorte e formato",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isBusy) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.4.dp,
                                color = Color.White
                            )
                            Text(
                                text = "Processando logo...",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (hasLogo) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickLogo,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empresa_change_logo_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cardBorderColor),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Alterar", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = onEditLogo,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empresa_edit_logo_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Editar", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onRemoveLogo,
                        enabled = !isBusy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("empresa_remove_logo_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remover logo", modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                Button(
                    onClick = onPickLogo,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("empresa_add_logo_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Adicionar Logo da Empresa", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }
        }
    }
}


