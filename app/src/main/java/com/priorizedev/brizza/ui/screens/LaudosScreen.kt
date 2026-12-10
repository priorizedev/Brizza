package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import android.app.Activity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Laudo
import com.priorizedev.brizza.data.model.Orcamento
import com.priorizedev.brizza.data.model.ServicoRealizado
import com.priorizedev.brizza.data.model.Peca
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.generateRandomId
import com.priorizedev.brizza.ui.components.SignaturePad
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.AvulsoOrcamentoData
import com.priorizedev.brizza.util.BrandMenuResolver
import com.priorizedev.brizza.util.LaudoSnapshotHelper
import com.priorizedev.brizza.util.OrcamentoAvulsoHelper
import com.priorizedev.brizza.util.ProdutoLaudoItem
import com.priorizedev.brizza.util.ReportUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private data class LaudoScreenPalette(
    val isDark: Boolean,
    val nestedSurface: Color,
    val track: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textBody: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val iconButtonBg: Color,
    val iceBlueBg: Color,
    val iceBlueBorder: Color,
    val iceBlueText: Color,
    val iceBlueDeepText: Color,
    val infoCyanBg: Color,
    val successBg: Color,
    val successText: Color,
    val dangerBg: Color,
    val dangerText: Color,
    val warningBg: Color,
    val warningText: Color,
    val warningIcon: Color,
    val orangeBg: Color,
    val orangeBorder: Color,
    val orangeText: Color,
    val orangeAccent: Color
)

@Composable
private fun rememberLaudoScreenPalette(): LaudoScreenPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            LaudoScreenPalette(
                isDark = true,
                nestedSurface = Color(0xFF1E293B),
                track = Color(0xFF1E293B),
                border = Color(0xFF243249),
                borderStrong = Color(0xFF334155),
                textPrimary = Color(0xFFF8FAFC),
                textBody = Color(0xFFE2E8F0),
                textSecondary = Color(0xFFCBD5E1),
                textMuted = Color(0xFF94A3B8),
                textSubtle = Color(0xFF64748B),
                iconButtonBg = Color(0xFF1E293B),
                iceBlueBg = Color(0xFF0F2942),
                iceBlueBorder = Color(0xFF1E3A5F),
                iceBlueText = Color(0xFF7DD3FC),
                iceBlueDeepText = Color(0xFF93C5FD),
                infoCyanBg = Color(0xFF0C3649),
                successBg = Color(0xFF064E3B).copy(alpha = 0.65f),
                successText = Color(0xFF34D399),
                dangerBg = Color(0xFF450A0A).copy(alpha = 0.75f),
                dangerText = Color(0xFFF87171),
                warningBg = Color(0xFF451A03).copy(alpha = 0.75f),
                warningText = Color(0xFFFBBF24),
                warningIcon = Color(0xFFFBBF24),
                orangeBg = Color(0xFF431407).copy(alpha = 0.75f),
                orangeBorder = Color(0xFF9A3412),
                orangeText = Color(0xFFFDBA74),
                orangeAccent = Color(0xFFFB923C)
            )
        } else {
            LaudoScreenPalette(
                isDark = false,
                nestedSurface = Color(0xFFF8FAFC),
                track = Color(0xFFF1F5F9),
                border = Color(0xFFE2E8F0),
                borderStrong = Color(0xFFCBD5E1),
                textPrimary = Color(0xFF0F172A),
                textBody = Color(0xFF334155),
                textSecondary = Color(0xFF475569),
                textMuted = Color(0xFF64748B),
                textSubtle = Color(0xFF94A3B8),
                iconButtonBg = Color.White,
                iceBlueBg = Color(0xFFEFF6FF),
                iceBlueBorder = Color(0xFFBFDBFE),
                iceBlueText = Color(0xFF0369A1),
                iceBlueDeepText = Color(0xFF1E3A8A),
                infoCyanBg = Color(0xFFE0F2FE),
                successBg = Color(0xFFECFDF5),
                successText = Color(0xFF047857),
                dangerBg = Color(0xFFFEF2F2),
                dangerText = Color(0xFFDC2626),
                warningBg = Color(0xFFFFFBEB),
                warningText = Color(0xFFB45309),
                warningIcon = Color(0xFFD97706),
                orangeBg = Color(0xFFFFF7ED),
                orangeBorder = Color(0xFFFED7AA),
                orangeText = Color(0xFF9A3412),
                orangeAccent = Color(0xFFEA580C)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LaudosScreen(
    viewModel: ClimaGestViewModel,
    initialSection: String? = null,
    onNavigateToPmoc: () -> Unit = {},
    onHideBottomBarChange: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val palette = rememberLaudoScreenPalette()
    
    // Core states from ViewModel
    val laudos by viewModel.laudosState.collectAsStateWithLifecycle()
    val orcamentos by viewModel.orcamentosState.collectAsStateWithLifecycle()
    val servicosRealizados by viewModel.servicosRealizadosState.collectAsStateWithLifecycle()
    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val ordens by viewModel.ordensServicoState.collectAsStateWithLifecycle()
    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val marcasEquipamentos by viewModel.marcasEquipamentosState.collectAsStateWithLifecycle()
    val pecas by viewModel.pecasState.collectAsStateWithLifecycle()
    val ambientes by viewModel.ambientesState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val companyName by viewModel.companyName.collectAsStateWithLifecycle()
    val companyCnpj by viewModel.companyCnpj.collectAsStateWithLifecycle()
    val companyPhone by viewModel.companyPhone.collectAsStateWithLifecycle()
    val companyEmail by viewModel.companyEmail.collectAsStateWithLifecycle()
    val companySlogan by viewModel.companySlogan.collectAsStateWithLifecycle()
    val companyLogoUrl by viewModel.companyLogoUrl.collectAsStateWithLifecycle()
    val companyLogoLocalPath by viewModel.companyLogoLocalPath.collectAsStateWithLifecycle()
    val companyBudgetTitle by viewModel.companyBudgetTitle.collectAsStateWithLifecycle()

    // Navigation
    var activeDocumentSection by remember(initialSection) { mutableStateOf<String?>(initialSection) } // null: Central (Hub), "orcamentos": Orçamentos, "laudos": Laudos
    var showLaudoSpeedDial by remember { mutableStateOf(false) }
    var selectedOrcamentoForDetails by remember { mutableStateOf<Orcamento?>(null) }
    var isCreatingOrdemFromOrcamento by remember { mutableStateOf(false) }
    var showOrcamentoActionsMenu by remember { mutableStateOf(false) }
    
    // Global layout design configuration (persisted in shared prefs)
    val sharedPrefs = remember { context.getSharedPreferences("climagest_prefs", android.content.Context.MODE_PRIVATE) }
    val initialDesign = remember {
        val currentStyle = sharedPrefs.getString("global_design_style", "") ?: ""
        if (currentStyle.isBlank() || currentStyle != "Personalizado") {
            sharedPrefs.edit()
                .putString("global_design_style", "Personalizado")
                .putString("custom_pdf_primary", "#0284C7")
                .putString("custom_pdf_accent", "#E0F2FE")
                .putString("custom_pdf_secondary", "#0369A1")
                .putString("custom_palette_name", "Azul Glacial")
                .apply()
            "Personalizado"
        } else {
            sharedPrefs.edit()
                .putString("global_design_style", "Personalizado")
                .apply()
            "Personalizado"
        }
    }
    var globalDesign by remember { mutableStateOf(initialDesign) }
    var pdfPrimary by remember { mutableStateOf(sharedPrefs.getString("custom_pdf_primary", "#0284C7") ?: "#0284C7") }
    var pdfAccent by remember { mutableStateOf(sharedPrefs.getString("custom_pdf_accent", "#E0F2FE") ?: "#E0F2FE") }
    var pdfSecondary by remember { mutableStateOf(sharedPrefs.getString("custom_pdf_secondary", "#0369A1") ?: "#0369A1") }
    var pdfPaletteName by remember { mutableStateOf(sharedPrefs.getString("custom_palette_name", "Azul Glacial") ?: "Azul Glacial") }
    var step2TabSelected by remember { mutableStateOf(0) } // 0: Serviços, 1: Peças

    // Search queries
    var orcamentoSearchQuery by remember { mutableStateOf("") }
    var laudoSearchQuery by remember { mutableStateOf("") }

    // Addition / Editing forms states
    var isAddingNewLaudo by remember { mutableStateOf(false) }
    var laudoToEdit by remember { mutableStateOf<Laudo?>(null) }
    var selectedLaudoForDetails by remember { mutableStateOf<Laudo?>(null) }
    var showLaudoDetailsActionsMenu by remember { mutableStateOf(false) }
    var laudoToDeleteConfirm by remember { mutableStateOf<Laudo?>(null) }
    
    var isAddingNewOrcamento by remember { mutableStateOf(false) }
    var orcamentoToEdit by remember { mutableStateOf<Orcamento?>(null) }
    var orcamentoForPdfSelector by remember { mutableStateOf<Orcamento?>(null) }

    val shouldHideAppBottomBar = isAddingNewOrcamento || orcamentoToEdit != null || orcamentoForPdfSelector != null
    LaunchedEffect(shouldHideAppBottomBar) {
        onHideBottomBarChange(shouldHideAppBottomBar)
    }
    DisposableEffect(Unit) {
        onDispose { onHideBottomBarChange(false) }
    }

    var isAddingNewServico by remember { mutableStateOf(false) }
    var servicoToEdit by remember { mutableStateOf<ServicoRealizado?>(null) }

    // --- FORM STATES: ORÇAMENTOS ---
    var orcNumero by remember { mutableStateOf("") }
    var showEditOrcNumeroDialog by remember { mutableStateOf(false) }
    var tempOrcNumero by remember { mutableStateOf("") }
    var orcClienteOption by remember { mutableStateOf("existing") } // "existing" or "new"
    var orcSelectedCliente by remember { mutableStateOf<Cliente?>(null) }
    // New client details
    var orcNewCliNome by remember { mutableStateOf("") }
    var orcNewCliDoc by remember { mutableStateOf("") }
    var orcNewCliPhone by remember { mutableStateOf("") }
    var orcNewCliEmail by remember { mutableStateOf("") }
    var orcNewCliAddress by remember { mutableStateOf("") }

    var orcEquipOption by remember { mutableStateOf("none") } // "none", "existing", "new"
    var orcSelectedEquipamento by remember { mutableStateOf<Equipamento?>(null) }
    // New equip details
    var orcNewEqTag by remember { mutableStateOf("") }
    var orcNewEqMarca by remember { mutableStateOf("") }
    var isCustomMarca by remember { mutableStateOf(false) }
    var orcNewEqModelo by remember { mutableStateOf("") }
    var orcNewEqBtu by remember { mutableStateOf("") }
    var isCustomBtu by remember { mutableStateOf(false) }
    var orcNewEqFluido by remember { mutableStateOf("") }
    var orcNewEqSerie by remember { mutableStateOf("") }
    var orcNewEqTensao by remember { mutableStateOf("") }
    var orcNewEqPotencia by remember { mutableStateOf("") }

    // Selected services items list: List of Triple<Description, Qty, UnitPrice>
    var orcItemsList = remember { mutableStateListOf<Triple<String, Int, Double>>() }
    var orcTempDesc by remember { mutableStateOf("") }
    var orcTempQty by remember { mutableStateOf("1") }
    var orcTempPrice by remember { mutableStateOf("") }

    var orcValidadeDias by remember { mutableStateOf("10") }
    var orcStatus by remember { mutableStateOf("Pendente") }
    var orcDesconto by remember { mutableStateOf("") }
    var orcObservacoes by remember { mutableStateOf("") }

    // Dropdown expanded states
    var showOrcClienteDropdown by remember { mutableStateOf(false) }
    var showOrcEquipDropdown by remember { mutableStateOf(false) }
    var showOrcStatusDropdown by remember { mutableStateOf(false) }

    // Guided budget wizard steps
    var budgetStep by remember { mutableStateOf(1) }
    var orcNewAmbienteNome by remember { mutableStateOf("") }
    var orcSelectedAmbiente by remember { mutableStateOf<Ambiente?>(null) }
    var showOrcAmbienteDropdown by remember { mutableStateOf(false) }
    var showMarcaDropdown by remember { mutableStateOf(false) }
    var showBtuDropdown by remember { mutableStateOf(false) }

    // Custom temp fields for Step 2
    var orcTempServiceDesc by remember { mutableStateOf("") }
    var orcTempServicePrice by remember { mutableStateOf("") }
    var orcTempServiceQtd by remember { mutableStateOf("1") }
    var selectedRegisteredService by remember { mutableStateOf<ServicoRealizado?>(null) }
    var orcTempPecaDesc by remember { mutableStateOf("") }
    var orcTempPecaPrice by remember { mutableStateOf("") }
    var orcTempPecaQtd by remember { mutableStateOf("1") }
    var selectedRegisteredPeca by remember { mutableStateOf<Peca?>(null) }
    var orcDesign by remember { mutableStateOf("Personalizado") }

    // --- FORM STATES: LAUDOS (HIGIENIZAÇÃO - 5 ETAPAS) ---
    var laudoStep by remember { mutableStateOf(1) }
    var laudoNumero by remember { mutableStateOf("") }
    var showEditLaudoNumeroDialog by remember { mutableStateOf(false) }
    var tempLaudoNumero by remember { mutableStateOf("") }

    var laudoSelectedCliente by remember { mutableStateOf<Cliente?>(null) }
    var laudoSelectedTecnico by remember { mutableStateOf<Tecnico?>(null) }
    var laudoPeriodoInicio by remember { mutableStateOf("") }
    var laudoPeriodoFim by remember { mutableStateOf("") }
    var laudoDataEmissao by remember { mutableStateOf("") }

    val laudoSelectedOrdensIds = remember { mutableStateListOf<String>() }
    val laudoProdutosList = remember { mutableStateListOf<ProdutoLaudoItem>() }
    var prodNomeComercial by remember { mutableStateOf("") }
    var prodFabricante by remember { mutableStateOf("") }
    var prodFinalidade by remember { mutableStateOf("") }
    var prodObservacoes by remember { mutableStateOf("") }
    var editingProdutoId by remember { mutableStateOf<String?>(null) }

    var laudoMetodos by remember { mutableStateOf("") }
    var laudoObservacoes by remember { mutableStateOf("") }
    var laudoRecomendacoes by remember { mutableStateOf("") }
    var laudoAssinaturaTecnico by remember { mutableStateOf("") }
    var laudoAssinaturaCliente by remember { mutableStateOf("") }
    var showLaudoTecSigPad by remember { mutableStateOf(true) }
    var showLaudoCliSigPad by remember { mutableStateOf(true) }

    var showLaudoClienteDropdown by remember { mutableStateOf(false) }
    var laudoClientePickerQuery by remember { mutableStateOf("") }
    var showLaudoTecnicoDropdown by remember { mutableStateOf(false) }
    var showLaudoProdutoDialog by remember { mutableStateOf(false) }
    var laudoSyncErrorDialogMessage by remember { mutableStateOf<String?>(null) }

    // --- FORM STATES: SERVIÇOS ---
    var servDescricao by remember { mutableStateOf("") }
    var servValor by remember { mutableStateOf("") }

    // Helpers to clear / fill forms
    fun resetOrcamentoForm() {
        budgetStep = 1
        orcDesign = "Personalizado"
        val nextNum = orcamentos.size + 1
        orcNumero = String.format("%05d", nextNum)
        orcClienteOption = "existing"
        orcSelectedCliente = null
        orcNewCliNome = ""
        orcNewCliDoc = ""
        orcNewCliPhone = ""
        orcNewCliEmail = ""
        orcNewCliAddress = ""
        orcEquipOption = "none"
        orcSelectedEquipamento = null
        orcNewEqTag = "AC-01"
        orcNewEqMarca = ""
        isCustomMarca = false
        orcNewEqModelo = "Split"
        orcNewEqBtu = ""
        isCustomBtu = false
        orcNewEqFluido = "R410A"
        orcNewEqSerie = ""
        orcNewEqTensao = "220"
        orcNewEqPotencia = ""
        orcItemsList.clear()
        orcTempDesc = ""
        orcTempQty = "1"
        orcTempPrice = ""
        orcValidadeDias = "10"
        orcStatus = "Pendente"
        orcDesconto = ""
        orcObservacoes = ""
        orcNewAmbienteNome = ""
        orcSelectedAmbiente = null
        orcTempServiceDesc = ""
        orcTempServicePrice = ""
        orcTempServiceQtd = "1"
        orcTempPecaDesc = ""
        orcTempPecaPrice = ""
        orcTempPecaQtd = "1"
    }

    fun fillOrcamentoForEdit(orc: Orcamento) {
        budgetStep = 1
        orcDesign = if (orc.design.isBlank()) "Personalizado" else orc.design
        orcNumero = orc.numeroOrcamento
        if (OrcamentoAvulsoHelper.isAvulso(orc)) {
            val avulso = OrcamentoAvulsoHelper.parseAvulsoData(orc)
            orcClienteOption = "new"
            orcSelectedCliente = null
            orcNewCliNome = avulso?.nome.orEmpty()
            orcNewCliPhone = avulso?.telefone.orEmpty()
            orcNewCliEmail = avulso?.email.orEmpty()
            orcNewCliAddress = avulso?.endereco.orEmpty()
            orcNewEqMarca = avulso?.marca.orEmpty()
            orcNewEqBtu = avulso?.capacidadeBtu?.takeIf { it > 0 }?.toString().orEmpty()
            orcNewAmbienteNome = avulso?.ambiente.orEmpty()
            orcNewEqTag = avulso?.tag.orEmpty()
            orcEquipOption = "none"
            orcSelectedEquipamento = null
            orcSelectedAmbiente = null
        } else {
            orcClienteOption = "existing"
            orcSelectedCliente = clientes.find { it.id == orc.clienteId }
            orcEquipOption = if (orc.equipamentoId.isNotBlank()) "existing" else "none"
            orcSelectedEquipamento = equipamentos.find { it.id == orc.equipamentoId }
            orcSelectedAmbiente = orcSelectedEquipamento?.let { eq -> ambientes.find { it.id == eq.ambienteId } }
            orcNewCliNome = ""
            orcNewCliPhone = ""
            orcNewCliEmail = ""
            orcNewCliAddress = ""
            orcNewEqMarca = ""
            orcNewEqBtu = ""
            orcNewAmbienteNome = ""
        }
        orcItemsList.clear()
        if (orc.itensSerialized.isNotBlank()) {
            orc.itensSerialized.split("|").forEach {
                val parts = it.split(";")
                if (parts.size == 3) {
                    orcItemsList.add(Triple(parts[0], parts[1].toIntOrNull() ?: 1, parts[2].toDoubleOrNull() ?: 0.0))
                }
            }
        }
        orcValidadeDias = orc.validadeDias.toString()
        orcStatus = orc.status
        orcDesconto = if (orc.desconto > 0.0) String.format(Locale("pt", "BR"), "%.2f", orc.desconto) else ""
        orcObservacoes = OrcamentoAvulsoHelper.getVisibleObservacoes(orc)
        orcTempServiceDesc = ""
        orcTempServicePrice = ""
        orcTempPecaDesc = ""
        orcTempPecaPrice = ""
    }

    fun resetLaudoForm() {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val cal = Calendar.getInstance()
        val hojeStr = sdf.format(cal.time)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val inicioMesStr = sdf.format(cal.time)

        laudoStep = 1
        val nextNum = (laudos.mapNotNull { it.numeroLaudo.toIntOrNull() }.maxOrNull() ?: laudos.size) + 1
        laudoNumero = String.format("%05d", nextNum)
        laudoSelectedCliente = null
        laudoSelectedTecnico = tecnicos.firstOrNull { it.status.equals("Ativo", ignoreCase = true) } ?: tecnicos.firstOrNull()
        laudoPeriodoInicio = inicioMesStr
        laudoPeriodoFim = hojeStr
        laudoDataEmissao = hojeStr
        laudoSelectedOrdensIds.clear()
        laudoProdutosList.clear()
        prodNomeComercial = ""
        prodFabricante = ""
        prodFinalidade = ""
        prodObservacoes = ""
        editingProdutoId = null
        laudoMetodos = ""
        laudoObservacoes = ""
        laudoRecomendacoes = ""
        laudoAssinaturaTecnico = ""
        laudoAssinaturaCliente = ""
        showLaudoTecSigPad = true
        showLaudoCliSigPad = true
    }

    fun fillLaudoForEdit(l: Laudo) {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        laudoStep = 1
        laudoNumero = l.numeroLaudo.ifBlank { String.format("%05d", laudos.size + 1) }
        laudoSelectedCliente = clientes.find { it.id == l.clienteId }
        laudoSelectedTecnico = tecnicos.find { it.id == l.tecnicoId }
        laudoPeriodoInicio = l.periodoInicio
        laudoPeriodoFim = l.periodoFim
        laudoDataEmissao = l.dataEmissao.ifBlank { sdf.format(Date(l.dataCriacao)) }
        laudoSelectedOrdensIds.clear()
        laudoSelectedOrdensIds.addAll(LaudoSnapshotHelper.decodeOrdens(l.ordensJson).map { it.id }.filter { it.isNotBlank() })
        laudoProdutosList.clear()
        laudoProdutosList.addAll(LaudoSnapshotHelper.decodeProdutos(l.produtosJson))
        prodNomeComercial = ""
        prodFabricante = ""
        prodFinalidade = ""
        prodObservacoes = ""
        editingProdutoId = null
        laudoMetodos = l.metodos
        laudoObservacoes = l.observacoes
        laudoRecomendacoes = l.recomendacoes
        laudoAssinaturaTecnico = l.assinaturaDigitalTecnico
        laudoAssinaturaCliente = l.assinaturaDigitalCliente
        showLaudoTecSigPad = l.assinaturaDigitalTecnico.isBlank()
        showLaudoCliSigPad = l.assinaturaDigitalCliente.isBlank()
    }

    val canReturnToDocumentHub = initialSection == null && activeDocumentSection != null
    val hasActiveSubState = showLaudoSpeedDial ||
        isCreatingOrdemFromOrcamento ||
        selectedOrcamentoForDetails != null ||
        selectedLaudoForDetails != null ||
        isAddingNewLaudo || laudoToEdit != null ||
        isAddingNewOrcamento || orcamentoToEdit != null ||
        isAddingNewServico || servicoToEdit != null ||
        canReturnToDocumentHub

    if (hasActiveSubState) {
        BackHandler {
            if (showLaudoSpeedDial) {
                showLaudoSpeedDial = false
            } else if (isCreatingOrdemFromOrcamento) {
                isCreatingOrdemFromOrcamento = false
            } else if (selectedOrcamentoForDetails != null) {
                selectedOrcamentoForDetails = null
            } else if (selectedLaudoForDetails != null) {
                selectedLaudoForDetails = null
            } else if (isAddingNewLaudo || laudoToEdit != null) {
                if (laudoStep > 1) {
                    laudoStep--
                } else {
                    isAddingNewLaudo = false
                    laudoToEdit = null
                }
            } else if (isAddingNewOrcamento || orcamentoToEdit != null) {
                isAddingNewOrcamento = false
                orcamentoToEdit = null
            } else if (isAddingNewServico || servicoToEdit != null) {
                isAddingNewServico = false
                servicoToEdit = null
            } else if (canReturnToDocumentHub) {
                activeDocumentSection = null
            }
        }
    }

    fun advanceBudgetStep() {
        if (budgetStep == 1) {
            if (orcClienteOption == "existing") {
                if (orcSelectedCliente == null) {
                    Toast.makeText(context, "Selecione um cliente para prosseguir!", Toast.LENGTH_SHORT).show()
                    return
                }
            } else {
                if (orcNewCliNome.isBlank()) {
                    Toast.makeText(context, "Nome do cliente avulso é obrigatório!", Toast.LENGTH_SHORT).show()
                    return
                }
            }
        }
        if (budgetStep == 2) {
            if (orcItemsList.isEmpty()) {
                Toast.makeText(context, "Adicione pelo menos um item para prosseguir!", Toast.LENGTH_SHORT).show()
                return
            }
        }
        if (budgetStep < 4) {
            focusManager.clearFocus()
            budgetStep++
        }
    }

    fun advanceLaudoStep() {
        if (laudoStep == 1) {
            if (laudoSelectedCliente == null) {
                Toast.makeText(context, "Selecione o cliente do laudo para prosseguir!", Toast.LENGTH_SHORT).show()
                return
            }
            if (laudoSelectedTecnico == null && laudoToEdit == null) {
                Toast.makeText(context, "Selecione o técnico responsável!", Toast.LENGTH_SHORT).show()
                return
            }
            if (laudoDataEmissao.isBlank()) {
                Toast.makeText(context, "Informe a data de emissão!", Toast.LENGTH_SHORT).show()
                return
            }
            val startMs = LaudoSnapshotHelper.parseDateStartOfDayMillis(laudoPeriodoInicio)
            val endMs = LaudoSnapshotHelper.parseDateStartOfDayMillis(laudoPeriodoFim)
            if (startMs != null && endMs != null && startMs > endMs) {
                Toast.makeText(context, "A data inicial do período não pode ser maior que a data final.", Toast.LENGTH_SHORT).show()
                return
            }
        }
        if (laudoStep == 2 && laudoSelectedOrdensIds.isEmpty()) {
            Toast.makeText(context, "Selecione pelo menos uma ordem concluída para o laudo!", Toast.LENGTH_SHORT).show()
            return
        }
        if (laudoStep == 3 && laudoProdutosList.isEmpty()) {
            Toast.makeText(context, "Adicione pelo menos um produto utilizado!", Toast.LENGTH_SHORT).show()
            return
        }
        if (laudoStep == 4 && laudoMetodos.isBlank()) {
            Toast.makeText(context, "Descreva os métodos/procedimentos aplicados!", Toast.LENGTH_SHORT).show()
            return
        }
        if (laudoStep < 5) {
            focusManager.clearFocus()
            laudoStep++
        }
    }

    var pendingLaudoPdfAction by remember { mutableStateOf<((LaudoPdfExportOptions) -> Unit)?>(null) }

    fun generateAndShareLaudoPdfWithTemplate(
        laudo: Laudo,
        clienteFallback: Cliente?,
        tecnicoFallback: com.priorizedev.brizza.data.model.Tecnico?,
        options: LaudoPdfExportOptions
    ) {
        val file = ReportUtils.generateLaudoHigienizacaoPdf(
            context = context,
            laudo = laudo,
            clienteFallback = clienteFallback,
            tecnicoFallback = tecnicoFallback,
            companyNameOverride = companyName,
            companyCnpjOverride = companyCnpj,
            companyPhoneOverride = companyPhone,
            companyEmailOverride = companyEmail,
            companySloganOverride = companySlogan,
            useOfficialTemplate = options.useOfficialTemplate,
            showOrdensExecutadas = options.showOrdensExecutadas,
            showRegistroProfissional = options.showRegistroProfissional,
            showCamposAssinatura = options.showCamposAssinatura
        )
        if (file != null) {
            ReportUtils.sharePdf(context, file)
        } else {
            Toast.makeText(context, "Falha ao gerar PDF do laudo", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildAndSaveLaudo(
        statusToSave: String,
        generateAndSharePdf: Boolean,
        exportOptions: LaudoPdfExportOptions = LaudoPdfExportOptions(useOfficialTemplate = true)
    ) {
        val cli = laudoSelectedCliente
        if (cli == null) {
            Toast.makeText(context, "Selecione o cliente do laudo!", Toast.LENGTH_SHORT).show()
            return
        }
        val tec = laudoSelectedTecnico
        val existing = laudoToEdit

        val liveOrdensSelected = ordens.filter {
            it.id in laudoSelectedOrdensIds &&
                it.clienteId == cli.id &&
                LaudoSnapshotHelper.isOrdemConcluida(it)
        }
        val liveOrdensSnapshots = LaudoSnapshotHelper.buildOrdensSnapshot(
            selectedOrdens = liveOrdensSelected,
            equipamentos = equipamentos,
            ambientes = ambientes
        )
        val liveOrdemIds = liveOrdensSelected.map { it.id }.toSet()
        val preservedArchivedOrdens = if (existing != null && existing.clienteId == cli.id) {
            LaudoSnapshotHelper.decodeOrdens(existing.ordensJson)
                .filter { it.id in laudoSelectedOrdensIds && it.id !in liveOrdemIds }
        } else {
            emptyList()
        }
        val finalOrdensSnap = liveOrdensSnapshots + preservedArchivedOrdens

        val liveEquipsSnapshots = LaudoSnapshotHelper.buildEquipamentosSnapshot(
            selectedOrdens = liveOrdensSelected,
            equipamentos = equipamentos,
            ambientes = ambientes
        )
        val liveEquipIds = liveEquipsSnapshots.map { it.id }.toSet()
        val preservedEquipIds = preservedArchivedOrdens.map { it.equipamentoId }.filter { it.isNotBlank() }.toSet()
        val preservedArchivedEquips = if (existing != null && existing.clienteId == cli.id) {
            LaudoSnapshotHelper.decodeEquipamentos(existing.equipamentosJson)
                .filter { it.id in preservedEquipIds && it.id !in liveEquipIds }
        } else {
            emptyList()
        }
        val finalEquipsSnap = liveEquipsSnapshots + preservedArchivedEquips

        val clienteSnapJson = if (tec == null && existing != null && existing.clienteId == cli.id && existing.clienteSnapshotJson != "{}") {
            LaudoSnapshotHelper.encodeCliente(cli)
        } else {
            LaudoSnapshotHelper.encodeCliente(cli)
        }
        val tecnicoSnapJson = when {
            tec != null -> LaudoSnapshotHelper.encodeTecnico(tec)
            existing != null -> existing.tecnicoSnapshotJson.ifBlank { "{}" }
            else -> "{}"
        }
        val resolvedTecName = tec?.nome ?: existing?.tecnicoNome.orEmpty()
        val resolvedTecId = tec?.id ?: existing?.tecnicoId.orEmpty()

        val savedLaudo = Laudo(
            id = existing?.id ?: generateRandomId(),
            tipo = existing?.tipo?.ifBlank { "Higienização" } ?: "Higienização",
            numeroLaudo = laudoNumero.trim().ifBlank { String.format("%05d", laudos.size + 1) },
            clienteId = cli.id,
            tecnicoId = resolvedTecId,
            clienteNome = cli.nome,
            tecnicoNome = resolvedTecName,
            periodoInicio = laudoPeriodoInicio.trim(),
            periodoFim = laudoPeriodoFim.trim(),
            dataEmissao = laudoDataEmissao.trim().ifBlank { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()) },
            dataCriacao = existing?.dataCriacao ?: System.currentTimeMillis(),
            status = statusToSave,
            quantidadeEquipamentos = finalEquipsSnap.size,
            clienteSnapshotJson = clienteSnapJson,
            tecnicoSnapshotJson = tecnicoSnapJson,
            ordensJson = LaudoSnapshotHelper.encodeOrdens(finalOrdensSnap),
            equipamentosJson = LaudoSnapshotHelper.encodeEquipamentos(finalEquipsSnap),
            produtosJson = LaudoSnapshotHelper.encodeProdutos(laudoProdutosList.toList()),
            metodos = laudoMetodos.trim(),
            observacoes = laudoObservacoes.trim(),
            recomendacoes = laudoRecomendacoes.trim(),
            design = if (exportOptions.useOfficialTemplate) "Oficial Laudos" else globalDesign,
            usuarioEmail = existing?.usuarioEmail.orEmpty(),
            assinaturaDigitalTecnico = laudoAssinaturaTecnico,
            assinaturaDigitalCliente = laudoAssinaturaCliente
        )

        viewModel.salvarLaudo(savedLaudo) { synced, errMsg ->
            if (!synced && !errMsg.isNullOrBlank()) {
                laudoSyncErrorDialogMessage = errMsg
            }
        }
        Toast.makeText(
            context,
            if (statusToSave == "Rascunho") "Rascunho do laudo salvo!" else "Laudo emitido com sucesso!",
            Toast.LENGTH_SHORT
        ).show()

        if (generateAndSharePdf) {
            generateAndShareLaudoPdfWithTemplate(
                laudo = savedLaudo,
                clienteFallback = cli,
                tecnicoFallback = tec,
                options = exportOptions
            )
        }

        isAddingNewLaudo = false
        laudoToEdit = null
        selectedLaudoForDetails = savedLaudo
    }

    pendingLaudoPdfAction?.let { onConfirmChoice ->
        LaudoPdfTemplateChoiceDialog(
            onConfirm = { options ->
                pendingLaudoPdfAction = null
                onConfirmChoice(options.copy(useOfficialTemplate = true))
            },
            onDismiss = { pendingLaudoPdfAction = null }
        )
    }

    // Full-screen PDF design selector overlay is rendered inside the root Box below

    if (laudoSyncErrorDialogMessage != null) {
        AlertDialog(
            onDismissRequest = { laudoSyncErrorDialogMessage = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = palette.warningText
                )
            },
            title = {
                Text(
                    text = "Laudo salvo localmente (pendente na nuvem)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = laudoSyncErrorDialogMessage.orEmpty(),
                    fontSize = 13.sp,
                    color = palette.textBody
                )
            },
            confirmButton = {
                Button(onClick = { laudoSyncErrorDialogMessage = null }) {
                    Text("Entendi", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val isFormOpen = isAddingNewLaudo || laudoToEdit != null || isAddingNewOrcamento || orcamentoToEdit != null || isAddingNewServico || servicoToEdit != null
    val showLaudosSpeedDialFab = activeDocumentSection == "laudos" &&
        selectedOrcamentoForDetails == null &&
        selectedLaudoForDetails == null &&
        !isFormOpen

    Box(modifier = Modifier.fillMaxSize()) {
    val activePdfSelectorOrcamento = orcamentoForPdfSelector
    if (activePdfSelectorOrcamento != null) {
        val cli = OrcamentoAvulsoHelper.resolveCliente(activePdfSelectorOrcamento, clientes)
            ?: Cliente(nome = "Cliente Geral", documento = "", telefone = "", email = "", endereco = "")
        val eq = OrcamentoAvulsoHelper.resolveEquipamento(activePdfSelectorOrcamento, equipamentos)
        val amb = OrcamentoAvulsoHelper.resolveAmbiente(activePdfSelectorOrcamento, eq, ambientes)
        OrcamentoPdfDesignScreen(
            orcamento = activePdfSelectorOrcamento,
            cliente = cli,
            equipamento = eq,
            ambiente = amb,
            companyName = companyName,
            companyCnpj = companyCnpj,
            companyPhone = companyPhone,
            companyEmail = companyEmail,
            companySlogan = companySlogan,
            companyLogoUrl = companyLogoUrl,
            companyLogoLocalPath = companyLogoLocalPath,
            companyBudgetTitle = companyBudgetTitle,
            onBudgetTitleChange = { viewModel.updateCompanyBudgetTitle(it) },
            onDismiss = { orcamentoForPdfSelector = null }
        )
    } else {
    Scaffold(
        topBar = {
            val titleText = if (isCreatingOrdemFromOrcamento) "Gerar Ordem de Serviço"
                else if (selectedOrcamentoForDetails != null) "Detalhes do Orçamento"
                else if (selectedLaudoForDetails != null) "Detalhes do Laudo"
                else if (laudoToEdit != null) "Editar Laudo"
                else if (isAddingNewLaudo) "Novo Laudo"
                else if (orcamentoToEdit != null) "Editar Orçamento"
                else if (isAddingNewOrcamento) "Novo Orçamento"
                else if (isAddingNewServico || servicoToEdit != null) "Cadastro de Serviço"
                else if (activeDocumentSection == "orcamentos") "Orçamentos"
                else if (activeDocumentSection == "laudos") "Laudos"
                else "Central de Documentos"

            val subtitleText = if (isCreatingOrdemFromOrcamento ||
                selectedOrcamentoForDetails != null ||
                selectedLaudoForDetails != null ||
                isAddingNewOrcamento ||
                orcamentoToEdit != null ||
                isAddingNewServico ||
                servicoToEdit != null
            ) {
                ""
            } else if (isAddingNewLaudo || laudoToEdit != null) {
                "Higienização"
            } else if (activeDocumentSection == "orcamentos") {
                "${orcamentos.size} orçamentos cadastrados"
            } else if (activeDocumentSection == "laudos") {
                "${laudos.size} laudos técnicos emitidos"
            } else {
                "Gestão unificada de documentos"
            }

            HeaderModel8ElegantBlueGradient(
                title = titleText,
                subtitle = subtitleText,
                applyStatusBarPadding = true,
                onBackClick = {
                    if (showLaudoSpeedDial) {
                        showLaudoSpeedDial = false
                    } else if (isCreatingOrdemFromOrcamento) {
                        isCreatingOrdemFromOrcamento = false
                    } else if (selectedOrcamentoForDetails != null) {
                        selectedOrcamentoForDetails = null
                    } else if (selectedLaudoForDetails != null) {
                        selectedLaudoForDetails = null
                    } else if (isAddingNewLaudo || laudoToEdit != null) {
                        isAddingNewLaudo = false
                        laudoToEdit = null
                    } else if (isAddingNewOrcamento || orcamentoToEdit != null) {
                        isAddingNewOrcamento = false
                        orcamentoToEdit = null
                    } else if (isAddingNewServico || servicoToEdit != null) {
                        isAddingNewServico = false
                        servicoToEdit = null
                    } else if (canReturnToDocumentHub) {
                        activeDocumentSection = null
                    } else {
                        onBack()
                    }
                },
                actions = {
                    if (selectedOrcamentoForDetails != null && !isCreatingOrdemFromOrcamento) {
                        val orcId = selectedOrcamentoForDetails!!.id
                        val orc = orcamentos.find { it.id == orcId } ?: selectedOrcamentoForDetails!!
                        Box {
                            IconButton(
                                onClick = { showOrcamentoActionsMenu = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Opções",
                                    tint = Color.White
                                )
                            }
                                DropdownMenu(
                                    expanded = showOrcamentoActionsMenu,
                                    onDismissRequest = { showOrcamentoActionsMenu = false },
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Editar Orçamento", fontWeight = FontWeight.Medium) },
                                        leadingIcon = { Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            showOrcamentoActionsMenu = false
                                            fillOrcamentoForEdit(orc)
                                            orcamentoToEdit = orc
                                            isAddingNewOrcamento = true
                                            selectedOrcamentoForDetails = null
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Gerar PDF", fontWeight = FontWeight.Medium) },
                                        leadingIcon = { Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            showOrcamentoActionsMenu = false
                                            orcamentoForPdfSelector = orc
                                        }
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Excluir Orçamento", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = { Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            showOrcamentoActionsMenu = false
                                            viewModel.excluirOrcamento(orc)
                                            Toast.makeText(context, "Orçamento excluído", Toast.LENGTH_SHORT).show()
                                            selectedOrcamentoForDetails = null
                                        }
                                    )
                                }
                            }
                        } else if (selectedLaudoForDetails != null) {
                            val ldId = selectedLaudoForDetails!!.id
                            val ld = laudos.find { it.id == ldId } ?: selectedLaudoForDetails!!
                            Box {
                                IconButton(
                                    onClick = { showLaudoDetailsActionsMenu = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Opções do laudo",
                                        tint = Color.White
                                    )
                                }
                                DropdownMenu(
                                    expanded = showLaudoDetailsActionsMenu,
                                    onDismissRequest = { showLaudoDetailsActionsMenu = false },
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Gerar PDF", fontWeight = FontWeight.Medium) },
                                        leadingIcon = { Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            showLaudoDetailsActionsMenu = false
                                            val cliFallback = clientes.find { it.id == ld.clienteId }
                                            val tecFallback = tecnicos.find { it.id == ld.tecnicoId }
                                            pendingLaudoPdfAction = { options ->
                                                generateAndShareLaudoPdfWithTemplate(
                                                    laudo = ld,
                                                    clienteFallback = cliFallback,
                                                    tecnicoFallback = tecFallback,
                                                    options = options
                                                )
                                            }
                                        }
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Excluir Laudo", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = { Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            showLaudoDetailsActionsMenu = false
                                            laudoToDeleteConfirm = ld
                                        }
                                    )
                                }
                            }
                        } else if (isAddingNewLaudo || laudoToEdit != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (laudoStep > 1) {
                                    IconButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            laudoStep--
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("laudo_header_prev_step")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Etapa anterior",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                if (laudoStep < 5) {
                                    IconButton(
                                        onClick = { advanceLaudoStep() },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("laudo_header_next_step")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Próxima etapa",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        } else if ((isAddingNewOrcamento || orcamentoToEdit != null) && !isCreatingOrdemFromOrcamento) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (budgetStep > 1) {
                                    IconButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            budgetStep--
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("orcamento_header_prev_step")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Etapa anterior",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                if (budgetStep < 4) {
                                    IconButton(
                                        onClick = { advanceBudgetStep() },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("orcamento_header_next_step")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Próxima etapa",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
        },
        floatingActionButton = {
            if (activeDocumentSection == "orcamentos" &&
                selectedOrcamentoForDetails == null &&
                selectedLaudoForDetails == null &&
                !isFormOpen
            ) {
                FloatingActionButton(
                    onClick = {
                        if (!viewModel.premiumAtivo.value && orcamentos.size >= 10) {
                            viewModel.triggerLimitation("Limite do Plano FREE! Você atingiu o limite máximo de 10 orçamentos permitidos no plano gratuito. Faça upgrade para o plano PREMIUM para criar orçamentos ilimitados.")
                        } else {
                            resetOrcamentoForm()
                            isAddingNewOrcamento = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("novo_orcamento_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Novo Orçamento")
                }
            }
        }
    ) { paddingValues ->
        val innerPadding = Modifier.padding(paddingValues)

        // Render form or details if open, else show main Document Center
        if (selectedOrcamentoForDetails != null) {
            val orcId = selectedOrcamentoForDetails!!.id
            val orc = orcamentos.find { it.id == orcId } ?: selectedOrcamentoForDetails!!
            val cli = OrcamentoAvulsoHelper.resolveCliente(orc, clientes)
            val eq = OrcamentoAvulsoHelper.resolveEquipamento(orc, equipamentos)
            val amb = OrcamentoAvulsoHelper.resolveAmbiente(orc, eq, ambientes)
            val visibleObs = OrcamentoAvulsoHelper.getVisibleObservacoes(orc)
            val osAlreadyGenerated = ordens.any { it.descricaoResumida == "Gerada do Orçamento #${orc.numeroOrcamento}" }
            var showOrcamentoActionsMenu by remember { mutableStateOf(false) }

            if (isCreatingOrdemFromOrcamento) {
                OrdemFromOrcamentoForm(
                    orc = orc,
                    cli = cli,
                    eq = eq,
                    tecnicos = tecnicos,
                    viewModel = viewModel,
                    paddingValues = paddingValues,
                    onDismiss = { isCreatingOrdemFromOrcamento = false },
                    onSuccess = {
                        isCreatingOrdemFromOrcamento = false
                        selectedOrcamentoForDetails = null
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Orçamento #${orc.numeroOrcamento}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Criado em: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(orc.dataCriacao))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Status badge with color
                            val badgeColor = when (orc.status) {
                                "Aprovado" -> palette.successText
                                "Rejeitado" -> palette.dangerText
                                else -> palette.warningText // Pendente
                            }
                            val badgeBg = when (orc.status) {
                                "Aprovado" -> palette.successBg
                                "Rejeitado" -> palette.dangerBg
                                else -> palette.warningBg
                            }
                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = orc.status.uppercase(),
                                    color = badgeColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Interactive Status Updater Card (Mark as Approved or Rejected)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Alterar Status", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val statuses = listOf(
                                    Triple("Pendente", Color(0xFFF59E0B), Color(0xFFFFF3E0)),
                                    Triple("Aprovado", Color(0xFF047857), Color(0xFFECFDF5)),
                                    Triple("Rejeitado", Color(0xFF991B1B), Color(0xFFFFEBEE))
                                )
                                statuses.forEach { (stat, color, bg) ->
                                    val isSelected = orc.status == stat
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) color else Color.Transparent)
                                            .clickable {
                                                val updated = orc.copy(status = stat)
                                                viewModel.salvarOrcamento(updated)
                                                selectedOrcamentoForDetails = updated
                                                Toast.makeText(context, "Orçamento marcado como " + stat + "!", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = when(stat) {
                                                        "Aprovado" -> Icons.Default.CheckCircle
                                                        "Rejeitado" -> Icons.Default.Cancel
                                                        else -> Icons.Default.HourglassEmpty
                                                    },
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = stat,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Cliente Info Card
                 item {
                     Card(
                         modifier = Modifier.fillMaxWidth(),
                         colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                         border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                     ) {
                         Column(modifier = Modifier.padding(14.dp)) {
                             Row(verticalAlignment = Alignment.CenterVertically) {
                                 Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                 Spacer(modifier = Modifier.width(8.dp))
                                 Text("Dados do Cliente", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                             }
                             Spacer(modifier = Modifier.height(10.dp))
                             if (cli != null) {
                                 Text("Nome: ${cli.nome}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                 if (cli.documento.isNotBlank()) {
                                     Text("CPF/CNPJ: ${cli.documento}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                                 if (cli.telefone.isNotBlank()) {
                                     Text("Telefone: ${cli.telefone}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                                 if (cli.email.isNotBlank()) {
                                     Text("E-mail: ${cli.email}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                                 if (cli.endereco.isNotBlank()) {
                                     Text("Endereço: ${cli.endereco}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                             } else {
                                 Text("Cliente Geral / Informação de contato indisponível", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                             }
                         }
                     }
                 }

                 // Equipamento Info Card
                 if (eq != null || amb != null) {
                     item {
                         Card(
                             modifier = Modifier.fillMaxWidth(),
                             colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                             border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                         ) {
                             Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                 Row(verticalAlignment = Alignment.CenterVertically) {
                                     Icon(imageVector = Icons.Default.AcUnit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                     Spacer(modifier = Modifier.width(8.dp))
                                     Text("Máquina Climatizada", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                 }
                                 Spacer(modifier = Modifier.height(6.dp))
                                 if (eq?.tag?.isNotBlank() == true) {
                                     Text("Tag identificadora: ${eq.tag}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                 }
                                 val marcaModelo = listOfNotNull(
                                     eq?.marca?.takeIf { it.isNotBlank() },
                                     eq?.modelo?.takeIf { it.isNotBlank() }
                                 ).joinToString(" • ")
                                 if (marcaModelo.isNotBlank()) {
                                     Text("Marca/Modelo: $marcaModelo", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                                 val capFluido = listOfNotNull(
                                     eq?.capacidadeBtu?.takeIf { it > 0 }?.let { "$it BTUs" },
                                     eq?.fluidoRefrigerante?.takeIf { it.isNotBlank() }?.let { "Fluido: $it" }
                                 ).joinToString(" • ")
                                 if (capFluido.isNotBlank()) {
                                     Text(capFluido, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                                 if (amb?.nome?.isNotBlank() == true) {
                                     Text("Ambiente: ${amb.nome}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                                 if (eq?.numeroSerie?.isNotBlank() == true) {
                                     Text("Número de Série: ${eq.numeroSerie}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 }
                             }
                         }
                     }
                 }

                 // Items and Pricing details table
                 item {
                     Card(
                         modifier = Modifier.fillMaxWidth(),
                         colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                         border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                     ) {
                         Column(modifier = Modifier.padding(14.dp)) {
                             Row(verticalAlignment = Alignment.CenterVertically) {
                                 Icon(imageVector = Icons.Default.ListAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                 Spacer(modifier = Modifier.width(8.dp))
                                 Text("Itens do Orçamento", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                             }
                             Spacer(modifier = Modifier.height(12.dp))

                             // Table header
                             Row(modifier = Modifier.fillMaxWidth()) {
                                 Text("Descrição", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 Text("Unit.", modifier = Modifier.width(110.dp), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                                 Text("Total", modifier = Modifier.width(90.dp), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                             }

                             HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))

                             // Table lines
                             val itemsList = mutableListOf<Triple<String, Int, Double>>()
                             if (orc.itensSerialized.isNotBlank()) {
                                 orc.itensSerialized.split("|").forEach { line ->
                                     val parts = line.split(";")
                                     if (parts.size == 3) {
                                         itemsList.add(Triple(parts[0], parts[1].toIntOrNull() ?: 1, parts[2].toDoubleOrNull() ?: 0.0))
                                     }
                                 }
                             }

                             if (itemsList.isEmpty()) {
                                 Text("Nenhum item adicionado a este orçamento.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                             } else {
                                 itemsList.forEach { item ->
                                     val itemTotal = item.second * item.third
                                     Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                         val isService = item.first.startsWith("[Srv]")
                                         val isPart = item.first.startsWith("[Pç]")
                                         val cleanName = when {
                                             isService -> item.first.substringAfter("[Srv] ").trim()
                                             isPart -> item.first.substringAfter("[Pç] ").trim()
                                             else -> item.first
                                         }
                                         Text(
                                             text = cleanName,
                                             fontSize = 12.sp,
                                             maxLines = 2,
                                             overflow = TextOverflow.Ellipsis,
                                             modifier = Modifier.weight(1f)
                                         )
                                         Text(
                                             text = "${item.second} x R$ " + String.format("%.2f", item.third).replace('.', ','),
                                             modifier = Modifier.width(110.dp),
                                             fontSize = 12.sp,
                                             textAlign = TextAlign.End
                                         )
                                         Text(
                                             text = String.format("R$ %.2f", itemTotal).replace('.', ','),
                                             modifier = Modifier.width(90.dp),
                                             fontSize = 12.sp,
                                             fontWeight = FontWeight.Bold,
                                             textAlign = TextAlign.End
                                         )
                                     }
                                     HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f), modifier = Modifier.padding(vertical = 4.dp))
                                 }
                             }

                             Spacer(modifier = Modifier.height(8.dp))

                             // Financial Summary
                             val subtotal = itemsList.sumOf { it.second * it.third }
                             Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                 Text("Subtotal:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 Text(String.format("R$ %.2f", subtotal), fontSize = 12.sp)
                             }
                             if (orc.desconto > 0) {
                                 Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                     Text("Desconto aplicado:", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                     Text(String.format("- R$ %.2f", orc.desconto), fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                 }
                             }
                             Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                 Text("Validade em dias:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 Text("${orc.validadeDias} dias", fontSize = 12.sp)
                             }

                             HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))

                             Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                 Text("VALOR TOTAL LÍQUIDO:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                 Text(String.format("R$ %.2f", orc.valorTotal), fontWeight = FontWeight.Black, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                             }
                         }
                     }
                 }

                 // Observacoes
                 if (visibleObs.isNotBlank()) {
                     item {
                         Card(
                             modifier = Modifier.fillMaxWidth(),
                             colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                             border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                         ) {
                             Column(modifier = Modifier.padding(14.dp)) {
                                 Text("Observações adicionais", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                 Spacer(modifier = Modifier.height(6.dp))
                                 Text(visibleObs, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                             }
                         }
                     }
                 }

                 if (orc.status == "Aprovado") {
                     item {
                         if (osAlreadyGenerated) {
                             Card(
                                 modifier = Modifier.fillMaxWidth(),
                                 colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.08f)),
                                 shape = RoundedCornerShape(14.dp),
                                 border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                             ) {
                                 Row(
                                     modifier = Modifier
                                         .fillMaxWidth()
                                         .padding(12.dp),
                                     verticalAlignment = Alignment.CenterVertically,
                                     horizontalArrangement = Arrangement.SpaceBetween
                                 ) {
                                     Row(
                                         verticalAlignment = Alignment.CenterVertically,
                                         modifier = Modifier.weight(1f),
                                         horizontalArrangement = Arrangement.spacedBy(8.dp)
                                     ) {
                                         Icon(
                                             imageVector = Icons.Default.CheckCircle,
                                             contentDescription = null,
                                             tint = palette.successText,
                                             modifier = Modifier.size(20.dp)
                                         )
                                         Column {
                                             Text(
                                                 text = "O.S. já vinculada",
                                                 fontWeight = FontWeight.Bold,
                                                 style = MaterialTheme.typography.bodyMedium,
                                                 color = MaterialTheme.colorScheme.onSecondaryContainer
                                             )
                                             Text(
                                                 text = "Uma Ordem de Serviço já foi criada para este orçamento.",
                                                 fontSize = 11.sp,
                                                 color = MaterialTheme.colorScheme.onSurfaceVariant
                                             )
                                         }
                                     }
                                     
                                     // Minimalist button with pencil icon to generate again
                                     IconButton(
                                         onClick = { isCreatingOrdemFromOrcamento = true },
                                         modifier = Modifier.size(32.dp)
                                     ) {
                                         Icon(
                                             imageVector = Icons.Default.Edit,
                                             contentDescription = "Gerar Novamente",
                                             tint = MaterialTheme.colorScheme.primary,
                                             modifier = Modifier.size(16.dp)
                                         )
                                     }
                                 }
                             }
                         } else {
                             Card(
                                 modifier = Modifier.fillMaxWidth(),
                                 colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)),
                                 shape = RoundedCornerShape(16.dp),
                                 border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                             ) {
                                 Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                     Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                         Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = palette.successText, modifier = Modifier.size(22.dp))
                                         Text("Orçamento Aprovado!", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                     }
                                     Text(
                                         text = "Este orçamento está aprovado pelo cliente. Clique no botão abaixo para gerar a Ordem de Serviço com os itens e valores aprovados.",
                                         fontSize = 12.sp,
                                         color = MaterialTheme.colorScheme.onSurfaceVariant
                                     )
                                     Button(
                                         onClick = {
                                             isCreatingOrdemFromOrcamento = true
                                         },
                                         colors = ButtonDefaults.buttonColors(
                                             containerColor = Color(0xFF047857),
                                             contentColor = Color.White
                                         ),
                                         modifier = Modifier.fillMaxWidth().height(48.dp),
                                         shape = RoundedCornerShape(12.dp)
                                     ) {
                                         Icon(imageVector = Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                         Spacer(modifier = Modifier.width(8.dp))
                                         Text("Gerar Ordem de Serviço", fontWeight = FontWeight.Bold)
                                     }
                                 }
                             }
                         }
                     }
                 }

                 

                 // Action Buttons Row
                 item {
                     Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                         Button(
                             onClick = {
                                 orcamentoForPdfSelector = orc
                             },
                             modifier = Modifier.fillMaxWidth().height(48.dp),
                             shape = RoundedCornerShape(12.dp)
                         ) {
                             Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null)
                             Spacer(modifier = Modifier.width(8.dp))
                             Text("Gerar e Compartilhar PDF", fontWeight = FontWeight.Bold)
                         }
                     }
                 }

                 item {
                     Spacer(modifier = Modifier.height(16.dp))
                 }
             }
            }
        } else if (isAddingNewOrcamento || orcamentoToEdit != null) {
            // --- ESTIMATES GUIDED FORM (REDESIGNED 4-STEP FLOW) ---
            val budgetListState = rememberLazyListState()
            val budgetScrollScope = rememberCoroutineScope()
            LaunchedEffect(budgetStep) {
                budgetListState.animateScrollToItem(0)
            }

            val ptBrLocale = remember { Locale("pt", "BR") }
            val subtotalAll = orcItemsList.sumOf { it.second * it.third }
            val discountPreview = orcDesconto.replace(',', '.').toDoubleOrNull() ?: 0.0
            val finalTotalPreview = (subtotalAll - discountPreview).coerceAtLeast(0.0)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding())
                    .imePadding()
                    .background(MaterialTheme.colorScheme.background)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    }
            ) {
                OrcamentoWizardStepperHeader(
                    currentStep = budgetStep,
                    numeroOrcamento = orcNumero
                )

                LazyColumn(
                    state = budgetListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // STEP 1: CLIENT AND EQUIPMENT IDENTIFICATION
                    if (budgetStep == 1) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(palette.iceBlueBg, MaterialTheme.colorScheme.surface)
                                            )
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ReceiptLong,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "NÚMERO DO ORÇAMENTO",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.6.sp,
                                                color = palette.textMuted
                                            )
                                            Text(
                                                text = "#$orcNumero",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val randomNum = String.format("%05d", (10000 + java.util.Random().nextInt(90000)))
                                                orcNumero = randomNum
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(palette.iconButtonBg)
                                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Shuffle,
                                                    contentDescription = "Número Aleatório",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                tempOrcNumero = orcNumero
                                                showEditOrcNumeroDialog = true
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(palette.iconButtonBg)
                                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Personalizar Número",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, palette.border),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OrcamentoCardHeader(
                                        title = "Seleção do Cliente",
                                        icon = Icons.Default.Person
                                    )

                                    OrcamentoSegmentedToggle(
                                        options = listOf(
                                            Triple("existing", "Cliente Cadastrado", null),
                                            Triple("new", "Cliente Avulso", null)
                                        ),
                                        selectedKey = orcClienteOption,
                                        onSelect = { orcClienteOption = it }
                                    )

                                    if (orcClienteOption == "existing") {
                                        var dropdownExpanded by remember { mutableStateOf(false) }
                                        val validClients = remember(clientes) {
                                            clientes.filter {
                                                !it.id.startsWith("AVULSO_") &&
                                                    !it.documento.startsWith("AVULSO_") &&
                                                    !it.nome.startsWith("Cliente Avulso") &&
                                                    it.nome.isNotBlank()
                                            }
                                                .distinctBy { it.id }
                                                .sortedBy { it.nome.lowercase() }
                                        }

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OrcamentoSelectorField(
                                                label = "Cliente *",
                                                value = orcSelectedCliente?.nome ?: "",
                                                placeholder = "Selecionar cliente da lista",
                                                leadingIcon = Icons.Default.Person,
                                                modifier = Modifier.testTag("orcamento_cliente_selector"),
                                                onClick = { dropdownExpanded = true }
                                            )
                                            DropdownMenu(
                                                expanded = dropdownExpanded,
                                                onDismissRequest = { dropdownExpanded = false },
                                                modifier = Modifier
                                                    .widthIn(min = 260.dp, max = 360.dp)
                                                    .heightIn(max = 260.dp)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), RoundedCornerShape(16.dp)),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                if (validClients.isEmpty()) {
                                                    DropdownMenuItem(
                                                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                                        text = { Text("Nenhum cliente cadastrado", fontSize = 13.sp) },
                                                        onClick = { dropdownExpanded = false }
                                                    )
                                                } else {
                                                    validClients.forEach { c ->
                                                        DropdownMenuItem(
                                                            leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                                            text = {
                                                                Column {
                                                                    Text(c.nome, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                                    val subtitle = c.documento.ifBlank {
                                                                        c.telefone.ifBlank { c.email }
                                                                    }
                                                                    if (subtitle.isNotBlank()) {
                                                                        Text(subtitle, fontSize = 11.sp, color = palette.textMuted)
                                                                    }
                                                                }
                                                            },
                                                            onClick = {
                                                                orcSelectedCliente = c
                                                                dropdownExpanded = false
                                                                orcSelectedEquipamento = null
                                                                orcSelectedAmbiente = null
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (orcSelectedCliente != null) {
                                            val cliId = orcSelectedCliente!!.id
                                            val clientAmbientes = ambientes.filter { it.clienteId == cliId }
                                            var showAmbienteMenu by remember { mutableStateOf(false) }
                                            var isCreatingNewAmbiente by remember { mutableStateOf(false) }

                                            HorizontalDivider(color = palette.track)

                                            Text(
                                                text = "Ambiente & Equipamento",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )

                                            if (isCreatingNewAmbiente) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = "Nome do Novo Ambiente",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.textSecondary
                                                    )
                                                    CompactOutlinedTextField(
                                                        value = orcNewAmbienteNome,
                                                        onValueChange = { orcNewAmbienteNome = it },
                                                        placeholder = "Ex: Sala de Reunião, Quarto Principal",
                                                        leadingIcon = Icons.Default.AddHome,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        trailingIcon = {
                                                            IconButton(
                                                                onClick = {
                                                                    if (orcNewAmbienteNome.isNotBlank()) {
                                                                        val newAmb = Ambiente(
                                                                            clienteId = cliId,
                                                                            nome = orcNewAmbienteNome.trim(),
                                                                            areaM2 = 20.0,
                                                                            cargaTermicaBtu = 12000
                                                                        )
                                                                        viewModel.salvarAmbiente(newAmb)
                                                                        orcSelectedAmbiente = newAmb
                                                                        isCreatingNewAmbiente = false
                                                                        orcNewAmbienteNome = ""
                                                                        Toast.makeText(context, "Ambiente criado com sucesso!", Toast.LENGTH_SHORT).show()
                                                                    } else {
                                                                        isCreatingNewAmbiente = false
                                                                    }
                                                                },
                                                                modifier = Modifier.size(36.dp)
                                                            ) {
                                                                Icon(imageVector = Icons.Default.Check, contentDescription = "Salvar", tint = MaterialTheme.colorScheme.primary)
                                                            }
                                                        }
                                                    )
                                                }
                                            } else {
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    OrcamentoSelectorField(
                                                        label = "Ambiente",
                                                        value = orcSelectedAmbiente?.nome ?: "",
                                                        placeholder = "Selecionar o ambiente",
                                                        leadingIcon = Icons.Default.MeetingRoom,
                                                        onClick = { showAmbienteMenu = true }
                                                    )
                                                    DropdownMenu(
                                                        expanded = showAmbienteMenu,
                                                        onDismissRequest = { showAmbienteMenu = false },
                                                        modifier = Modifier
                                                            .widthIn(min = 240.dp, max = 320.dp)
                                                            .background(MaterialTheme.colorScheme.surface)
                                                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), RoundedCornerShape(16.dp)),
                                                        shape = RoundedCornerShape(16.dp)
                                                    ) {
                                                        clientAmbientes.forEach { amb ->
                                                            DropdownMenuItem(
                                                                leadingIcon = { Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                                                text = { Text(amb.nome, fontSize = 13.sp) },
                                                                onClick = {
                                                                    orcSelectedAmbiente = amb
                                                                    showAmbienteMenu = false
                                                                    orcSelectedEquipamento = null
                                                                }
                                                            )
                                                        }
                                                        DropdownMenuItem(
                                                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                                            text = { Text("+ Cadastrar Novo Ambiente", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                                                            onClick = {
                                                                isCreatingNewAmbiente = true
                                                                showAmbienteMenu = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }

                                            if (orcSelectedAmbiente != null) {
                                                val ambId = orcSelectedAmbiente!!.id
                                                val clientEquips = equipamentos.filter { it.clienteId == cliId && it.ambienteId == ambId }
                                                var showEquipMenu by remember { mutableStateOf(false) }

                                                if (orcEquipOption == "new") {
                                                    Surface(
                                                        color = palette.nestedSurface,
                                                        shape = RoundedCornerShape(14.dp),
                                                        border = BorderStroke(1.dp, palette.border),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Text(
                                                                    text = "Tag do Equipamento",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.textSecondary
                                                                )
                                                                CompactOutlinedTextField(
                                                                    value = orcNewEqTag,
                                                                    onValueChange = { orcNewEqTag = it },
                                                                    placeholder = "Ex: AC-01, Evaporadora",
                                                                    leadingIcon = Icons.Default.Tag,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Text(
                                                                    text = "Marca",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.textSecondary
                                                                )
                                                                CompactOutlinedTextField(
                                                                    value = orcNewEqMarca,
                                                                    onValueChange = { orcNewEqMarca = it },
                                                                    placeholder = "Ex: Split LG, Consul",
                                                                    leadingIcon = Icons.Default.Business,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Text(
                                                                    text = "Capacidade BTUs",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.textSecondary
                                                                )
                                                                CompactOutlinedTextField(
                                                                    value = orcNewEqBtu,
                                                                    onValueChange = { orcNewEqBtu = it },
                                                                    placeholder = "Ex: 12000",
                                                                    leadingIcon = Icons.Default.Speed,
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                                                )
                                                            }

                                                            TextButton(onClick = { orcEquipOption = "existing" }) {
                                                                Icon(imageVector = Icons.Default.List, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text("Selecionar Equipamento Existente", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Box(modifier = Modifier.fillMaxWidth()) {
                                                        OrcamentoSelectorField(
                                                            label = "Equipamento",
                                                            value = orcSelectedEquipamento?.let { "${it.tag} - ${it.marca} (${it.capacidadeBtu} BTU)" } ?: "",
                                                            placeholder = "Selecionar o equipamento",
                                                            leadingIcon = Icons.Default.Kitchen,
                                                            onClick = { showEquipMenu = true }
                                                        )
                                                        DropdownMenu(
                                                            expanded = showEquipMenu,
                                                            onDismissRequest = { showEquipMenu = false },
                                                            modifier = Modifier
                                                                .widthIn(min = 240.dp, max = 320.dp)
                                                                .background(MaterialTheme.colorScheme.surface)
                                                                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), RoundedCornerShape(16.dp)),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            clientEquips.forEach { eq ->
                                                                DropdownMenuItem(
                                                                    leadingIcon = { Icon(Icons.Default.Kitchen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                                                    text = { Text("${eq.tag} - ${eq.marca} (${eq.capacidadeBtu} BTU)", fontSize = 13.sp) },
                                                                    onClick = {
                                                                        orcSelectedEquipamento = eq
                                                                        showEquipMenu = false
                                                                    }
                                                                )
                                                            }
                                                            DropdownMenuItem(
                                                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                                                text = { Text("+ Cadastrar Novo Equipamento", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                                                                onClick = {
                                                                    orcEquipOption = "new"
                                                                    showEquipMenu = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        // Cliente Avulso
                                        val availableBrands = remember(marcasEquipamentos) {
                                            BrandMenuResolver.buildMarcasList(marcasEquipamentos.map { it.nome })
                                        }
                                        val standardCapacities = listOf("9000", "12000", "18000", "24000", "30000", "36000", "48000", "60000")
                                        var showCreateBrandDialog by remember { mutableStateOf(false) }
                                        var novaMarcaDialogInput by remember { mutableStateOf("") }

                                        if (showCreateBrandDialog) {
                                            AlertDialog(
                                                onDismissRequest = { showCreateBrandDialog = false },
                                                icon = {
                                                    Icon(
                                                        imageVector = Icons.Default.AddCircleOutline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(34.dp)
                                                    )
                                                },
                                                title = {
                                                    Text(
                                                        text = "Cadastrar Nova Marca",
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.titleMedium
                                                    )
                                                },
                                                text = {
                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Text(
                                                            text = "A nova marca será salva na sua conta e ficará disponível em todo o aplicativo.",
                                                            fontSize = 12.sp,
                                                            color = palette.textMuted
                                                        )
                                                        OutlinedTextField(
                                                            value = novaMarcaDialogInput,
                                                            onValueChange = { novaMarcaDialogInput = it },
                                                            label = { Text("Nome da Marca *") },
                                                            placeholder = { Text("Ex: Daitsu, Trane") },
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                },
                                                confirmButton = {
                                                    Button(
                                                        onClick = {
                                                            val trimmed = novaMarcaDialogInput.trim()
                                                            if (trimmed.isBlank()) {
                                                                Toast.makeText(context, "Informe o nome da marca", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                val alreadyExists = availableBrands.any { it.equals(trimmed, ignoreCase = true) }
                                                                if (!alreadyExists) {
                                                                    viewModel.salvarMarcaEquipamento(trimmed)
                                                                }
                                                                orcNewEqMarca = trimmed
                                                                isCustomMarca = false
                                                                showCreateBrandDialog = false
                                                                novaMarcaDialogInput = ""
                                                                Toast.makeText(context, "Marca \"$trimmed\" selecionada!", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(10.dp)
                                                    ) {
                                                        Text("Salvar Marca", fontWeight = FontWeight.Bold)
                                                    }
                                                },
                                                dismissButton = {
                                                    TextButton(onClick = {
                                                        showCreateBrandDialog = false
                                                        novaMarcaDialogInput = ""
                                                    }) {
                                                        Text("Cancelar")
                                                    }
                                                }
                                            )
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Surface(
                                                color = palette.iceBlueBg,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Info,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Este cliente avulso será usado apenas neste orçamento.",
                                                        fontSize = 12.sp,
                                                        color = palette.iceBlueDeepText
                                                    )
                                                }
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Nome do Cliente Avulso *",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcNewCliNome,
                                                    onValueChange = { orcNewCliNome = it },
                                                    placeholder = "Digite o nome completo",
                                                    leadingIcon = Icons.Default.Person,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Telefone / Contato",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcNewCliPhone,
                                                    onValueChange = { orcNewCliPhone = it },
                                                    placeholder = "Digite o telefone de contato",
                                                    leadingIcon = Icons.Default.Phone,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                                                )
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "E-mail do Cliente",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcNewCliEmail,
                                                    onValueChange = { orcNewCliEmail = it },
                                                    placeholder = "Digite o e-mail do cliente",
                                                    leadingIcon = Icons.Default.Email,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                                                )
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Endereço Completo",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcNewCliAddress,
                                                    onValueChange = { orcNewCliAddress = it },
                                                    placeholder = "Digite o endereço completo",
                                                    leadingIcon = Icons.Default.LocationOn,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }

                                            HorizontalDivider(
                                                color = palette.track,
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AcUnit,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Equipamento & Ambiente (Opcional)",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Marca do Equipamento",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    OrcamentoSelectorField(
                                                        label = null,
                                                        value = orcNewEqMarca,
                                                        placeholder = "Selecionar Marca (Opcional)",
                                                        leadingIcon = Icons.Default.Business,
                                                        modifier = Modifier.testTag("avulso_marca_selector"),
                                                        onClear = if (orcNewEqMarca.isNotBlank()) {
                                                            { orcNewEqMarca = "" }
                                                        } else null,
                                                        onClick = { showMarcaDropdown = true }
                                                    )
                                                    DropdownMenu(
                                                        expanded = showMarcaDropdown,
                                                        onDismissRequest = { showMarcaDropdown = false },
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.85f)
                                                            .heightIn(max = 280.dp)
                                                            .background(MaterialTheme.colorScheme.surface)
                                                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)), RoundedCornerShape(14.dp)),
                                                        shape = RoundedCornerShape(14.dp)
                                                    ) {
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(
                                                                    Icons.Default.AddCircleOutline,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            },
                                                            text = {
                                                                Text(
                                                                    "+ Cadastrar Nova Marca",
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 13.sp
                                                                )
                                                            },
                                                            onClick = {
                                                                showMarcaDropdown = false
                                                                novaMarcaDialogInput = ""
                                                                showCreateBrandDialog = true
                                                            }
                                                        )
                                                        if (orcNewEqMarca.isNotBlank()) {
                                                            DropdownMenuItem(
                                                                leadingIcon = {
                                                                    Icon(
                                                                        Icons.Default.Close,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                },
                                                                text = { Text("Deixar campo vazio", fontSize = 13.sp) },
                                                                onClick = {
                                                                    orcNewEqMarca = ""
                                                                    showMarcaDropdown = false
                                                                }
                                                            )
                                                        }
                                                        HorizontalDivider(color = palette.border)
                                                        availableBrands.forEach { brand ->
                                                            DropdownMenuItem(
                                                                leadingIcon = {
                                                                    Icon(
                                                                        Icons.Default.Business,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                },
                                                                text = { Text(brand, fontSize = 13.sp) },
                                                                onClick = {
                                                                    orcNewEqMarca = brand
                                                                    showMarcaDropdown = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Capacidade (BTUs)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                if (isCustomBtu) {
                                                    CompactOutlinedTextField(
                                                        value = orcNewEqBtu,
                                                        onValueChange = { orcNewEqBtu = it },
                                                        placeholder = "Digite a capacidade (ex: 12000)",
                                                        leadingIcon = Icons.Default.Speed,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        trailingIcon = {
                                                            IconButton(onClick = { isCustomBtu = false; orcNewEqBtu = "" }, modifier = Modifier.size(36.dp)) {
                                                                Icon(imageVector = Icons.Default.List, contentDescription = "Selecionar da Lista", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                            }
                                                        }
                                                    )
                                                } else {
                                                    Box(modifier = Modifier.fillMaxWidth()) {
                                                        OrcamentoSelectorField(
                                                            label = null,
                                                            value = if (orcNewEqBtu.isNotBlank()) "${orcNewEqBtu} BTU" else "",
                                                            placeholder = "Selecionar Capacidade (Opcional)",
                                                            leadingIcon = Icons.Default.Speed,
                                                            onClear = if (orcNewEqBtu.isNotBlank()) {
                                                                { orcNewEqBtu = "" }
                                                            } else null,
                                                            onClick = { showBtuDropdown = true }
                                                        )
                                                        DropdownMenu(
                                                            expanded = showBtuDropdown,
                                                            onDismissRequest = { showBtuDropdown = false },
                                                            modifier = Modifier
                                                                .fillMaxWidth(0.85f)
                                                                .heightIn(max = 260.dp)
                                                                .background(MaterialTheme.colorScheme.surface)
                                                                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)), RoundedCornerShape(14.dp)),
                                                            shape = RoundedCornerShape(14.dp)
                                                        ) {
                                                            if (orcNewEqBtu.isNotBlank()) {
                                                                DropdownMenuItem(
                                                                    leadingIcon = { Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                                                    text = { Text("Deixar campo vazio", fontSize = 13.sp) },
                                                                    onClick = {
                                                                        orcNewEqBtu = ""
                                                                        showBtuDropdown = false
                                                                    }
                                                                )
                                                            }
                                                            standardCapacities.forEach { cap ->
                                                                DropdownMenuItem(
                                                                    leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                                                    text = { Text("${cap} BTU", fontSize = 13.sp) },
                                                                    onClick = {
                                                                        orcNewEqBtu = cap
                                                                        showBtuDropdown = false
                                                                    }
                                                                )
                                                            }
                                                            DropdownMenuItem(
                                                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                                                text = { Text("+ Adicionar Outra", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                                                                onClick = {
                                                                    isCustomBtu = true
                                                                    orcNewEqBtu = ""
                                                                    showBtuDropdown = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Ambiente de Instalação",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcNewAmbienteNome,
                                                    onValueChange = { orcNewAmbienteNome = it },
                                                    placeholder = "Ex: Quarto Casal, Escritório (Opcional)",
                                                    leadingIcon = Icons.Default.MeetingRoom,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // STEP 2: SERVICES AND PARTS
                    if (budgetStep == 2) {
                        item {
                            OrcamentoSegmentedToggle(
                                options = listOf(
                                    Triple("0", "Serviços", Icons.Default.Build),
                                    Triple("1", "Peças / Outros", Icons.Default.Settings)
                                ),
                                selectedKey = step2TabSelected.toString(),
                                onSelect = { step2TabSelected = it.toIntOrNull() ?: 0 }
                            )
                        }

                        if (step2TabSelected == 0) {
                            item {
                                var showCreateServicoDialog by remember { mutableStateOf(false) }
                                var novoServicoDesc by remember { mutableStateOf("") }
                                var novoServicoValor by remember { mutableStateOf("") }

                                if (showCreateServicoDialog) {
                                    OrcamentoCadastrarServicoDialog(
                                        descricao = novoServicoDesc,
                                        onDescricaoChange = { novoServicoDesc = it },
                                        valor = novoServicoValor,
                                        onValorChange = { novoServicoValor = it },
                                        onDismiss = {
                                            showCreateServicoDialog = false
                                            novoServicoDesc = ""
                                            novoServicoValor = ""
                                        },
                                        onConfirm = {
                                            val trimmedDesc = novoServicoDesc.trim()
                                            val valorVal = novoServicoValor.trim()
                                                .replace("R$", "", ignoreCase = true)
                                                .replace(" ", "")
                                                .replace(',', '.')
                                                .toDoubleOrNull()
                                            if (trimmedDesc.isBlank() || valorVal == null || valorVal < 0.0) {
                                                Toast.makeText(context, "Informe o serviço e um valor válido!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                val novoServico = ServicoRealizado(
                                                    id = generateRandomId(),
                                                    descricao = trimmedDesc,
                                                    valor = valorVal,
                                                    tempoEstimado = ""
                                                )
                                                viewModel.salvarServicoRealizado(novoServico)
                                                selectedRegisteredService = novoServico
                                                orcTempServiceDesc = novoServico.descricao
                                                orcTempServicePrice = String.format(Locale.US, "%.2f", novoServico.valor).replace('.', ',')
                                                novoServicoDesc = ""
                                                novoServicoValor = ""
                                                showCreateServicoDialog = false
                                                Toast.makeText(context, "Serviço cadastrado e selecionado!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OrcamentoCardHeader(
                                            title = "Adicionar Serviços",
                                            icon = Icons.Default.Build
                                        )

                                        val filteredServices = remember(servicosRealizados, orcTempServiceDesc) {
                                            if (orcTempServiceDesc.isBlank()) {
                                                servicosRealizados
                                            } else {
                                                servicosRealizados.filter {
                                                    it.descricao.contains(orcTempServiceDesc, ignoreCase = true)
                                                }
                                            }
                                        }
                                        var showServicesDropdown by remember { mutableStateOf(false) }

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            CompactOutlinedTextField(
                                                value = orcTempServiceDesc,
                                                onValueChange = {
                                                    orcTempServiceDesc = it
                                                    if (selectedRegisteredService?.descricao?.equals(it.trim(), ignoreCase = true) != true) {
                                                        selectedRegisteredService = null
                                                    }
                                                    showServicesDropdown = true
                                                },
                                                placeholder = "Buscar por serviço",
                                                leadingIcon = Icons.Default.Build,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("orcamento_servico_desc_input"),
                                                trailingIcon = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (orcTempServiceDesc.isNotEmpty()) {
                                                            IconButton(onClick = {
                                                                orcTempServiceDesc = ""
                                                                orcTempServicePrice = ""
                                                                selectedRegisteredService = null
                                                            }, modifier = Modifier.size(36.dp)) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Close,
                                                                    contentDescription = "Limpar",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                        IconButton(onClick = { showServicesDropdown = !showServicesDropdown }, modifier = Modifier.size(36.dp)) {
                                                            Icon(
                                                                imageVector = if (showServicesDropdown) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            )

                                            DropdownMenu(
                                                expanded = showServicesDropdown,
                                                onDismissRequest = { showServicesDropdown = false },
                                                properties = androidx.compose.ui.window.PopupProperties(focusable = false),
                                                modifier = Modifier
                                                    .fillMaxWidth(0.88f)
                                                    .heightIn(max = 260.dp)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), RoundedCornerShape(14.dp)),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.AddCircleOutline,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            text = "+ Cadastrar novo serviço",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    },
                                                    onClick = {
                                                        showServicesDropdown = false
                                                        novoServicoDesc = orcTempServiceDesc.trim()
                                                        novoServicoValor = orcTempServicePrice.trim()
                                                        showCreateServicoDialog = true
                                                    }
                                                )
                                                HorizontalDivider(color = palette.border)
                                                if (filteredServices.isEmpty()) {
                                                    DropdownMenuItem(
                                                        text = { Text("Nenhum serviço correspondente encontrado", fontSize = 13.sp, color = palette.textMuted) },
                                                        onClick = {},
                                                        enabled = false
                                                    )
                                                } else {
                                                    filteredServices.forEach { s ->
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Default.Build,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            },
                                                            text = {
                                                                Text(s.descricao, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            },
                                                            trailingIcon = {
                                                                Text(
                                                                    text = "R$ " + String.format(ptBrLocale, "%.2f", s.valor),
                                                                    fontWeight = FontWeight.Black,
                                                                    fontSize = 12.sp,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            },
                                                            onClick = {
                                                                selectedRegisteredService = s
                                                                orcTempServiceDesc = s.descricao
                                                                orcTempServicePrice = String.format(Locale.US, "%.2f", s.valor).replace('.', ',')
                                                                showServicesDropdown = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Valor (R$)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcTempServicePrice,
                                                    onValueChange = { orcTempServicePrice = it },
                                                    placeholder = "0,00",
                                                    leadingIcon = Icons.Default.AttachMoney,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("orcamento_servico_valor_input"),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(0.68f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Qtd",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcTempServiceQtd,
                                                    onValueChange = { orcTempServiceQtd = it },
                                                    placeholder = "1",
                                                    leadingIcon = null,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    val cleanDesc = orcTempServiceDesc.trim()
                                                    if (cleanDesc.isBlank()) {
                                                        Toast.makeText(context, "Busque e selecione um serviço cadastrado!", Toast.LENGTH_SHORT).show()
                                                        showServicesDropdown = true
                                                        return@Button
                                                    }
                                                    val matchedService = selectedRegisteredService?.takeIf {
                                                        it.descricao.equals(cleanDesc, ignoreCase = true)
                                                    } ?: servicosRealizados.firstOrNull {
                                                        it.descricao.equals(cleanDesc, ignoreCase = true)
                                                    }
                                                    if (matchedService == null) {
                                                        Toast.makeText(
                                                            context,
                                                            "Serviço não cadastrado! Selecione um serviço da busca ou cadastre antes.",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                        showServicesDropdown = true
                                                        return@Button
                                                    }
                                                    val price = orcTempServicePrice.trim()
                                                        .replace("R$", "", ignoreCase = true)
                                                        .replace(" ", "")
                                                        .replace(',', '.')
                                                        .toDoubleOrNull() ?: matchedService.valor
                                                    val qty = (orcTempServiceQtd.toIntOrNull() ?: 1).coerceAtLeast(1)

                                                    orcItemsList.add(Triple("[Srv] ${matchedService.descricao}", qty, price))
                                                    selectedRegisteredService = null
                                                    orcTempServiceDesc = ""
                                                    orcTempServicePrice = ""
                                                    orcTempServiceQtd = "1"
                                                    Toast.makeText(context, "Serviço adicionado!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("orcamento_servico_add_button"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("ADD", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                var showCreatePecaDialog by remember { mutableStateOf(false) }
                                var novaPecaNome by remember { mutableStateOf("") }
                                var novaPecaMarca by remember { mutableStateOf("") }
                                var novaPecaPreco by remember { mutableStateOf("") }

                                if (showCreatePecaDialog) {
                                    OrcamentoCadastrarPecaDialog(
                                        nome = novaPecaNome,
                                        onNomeChange = { novaPecaNome = it },
                                        marca = novaPecaMarca,
                                        onMarcaChange = { novaPecaMarca = it },
                                        preco = novaPecaPreco,
                                        onPrecoChange = { novaPecaPreco = it },
                                        onDismiss = {
                                            showCreatePecaDialog = false
                                            novaPecaNome = ""
                                            novaPecaMarca = ""
                                            novaPecaPreco = ""
                                        },
                                        onConfirm = {
                                            val trimmedNome = novaPecaNome.trim()
                                            val precoVal = novaPecaPreco.trim()
                                                .replace("R$", "", ignoreCase = true)
                                                .replace(" ", "")
                                                .replace(',', '.')
                                                .toDoubleOrNull()
                                            if (trimmedNome.isBlank() || precoVal == null || precoVal < 0.0) {
                                                Toast.makeText(context, "Informe o nome e um valor válido!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                val novaPeca = Peca(
                                                    nome = trimmedNome,
                                                    marca = novaPecaMarca.trim(),
                                                    preco = precoVal
                                                )
                                                viewModel.salvarPeca(novaPeca)
                                                selectedRegisteredPeca = novaPeca
                                                orcTempPecaDesc = novaPeca.nome
                                                orcTempPecaPrice = String.format(Locale.US, "%.2f", novaPeca.preco).replace('.', ',')
                                                novaPecaNome = ""
                                                novaPecaMarca = ""
                                                novaPecaPreco = ""
                                                showCreatePecaDialog = false
                                                Toast.makeText(context, "Peça cadastrada e selecionada!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OrcamentoCardHeader(
                                            title = "Adicionar Peças / Outros",
                                            icon = Icons.Default.Settings
                                        )

                                        val filteredPecas = remember(pecas, orcTempPecaDesc) {
                                            if (orcTempPecaDesc.isBlank()) {
                                                pecas
                                            } else {
                                                pecas.filter {
                                                    it.nome.contains(orcTempPecaDesc, ignoreCase = true)
                                                }
                                            }
                                        }
                                        var showPecasDropdown by remember { mutableStateOf(false) }

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            CompactOutlinedTextField(
                                                value = orcTempPecaDesc,
                                                onValueChange = {
                                                    orcTempPecaDesc = it
                                                    if (selectedRegisteredPeca?.nome?.equals(it.trim(), ignoreCase = true) != true) {
                                                        selectedRegisteredPeca = null
                                                    }
                                                    showPecasDropdown = true
                                                },
                                                placeholder = "Buscar por peça",
                                                leadingIcon = Icons.Default.Settings,
                                                modifier = Modifier.fillMaxWidth(),
                                                trailingIcon = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (orcTempPecaDesc.isNotEmpty()) {
                                                            IconButton(onClick = {
                                                                orcTempPecaDesc = ""
                                                                orcTempPecaPrice = ""
                                                                selectedRegisteredPeca = null
                                                            }, modifier = Modifier.size(36.dp)) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Close,
                                                                    contentDescription = "Limpar",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                        IconButton(onClick = { showPecasDropdown = !showPecasDropdown }, modifier = Modifier.size(36.dp)) {
                                                            Icon(
                                                                imageVector = if (showPecasDropdown) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            )

                                            DropdownMenu(
                                                expanded = showPecasDropdown,
                                                onDismissRequest = { showPecasDropdown = false },
                                                properties = androidx.compose.ui.window.PopupProperties(focusable = false),
                                                modifier = Modifier
                                                    .fillMaxWidth(0.88f)
                                                    .heightIn(max = 260.dp)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), RoundedCornerShape(14.dp)),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.AddCircleOutline,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            text = "+ Cadastrar nova peça",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    },
                                                    onClick = {
                                                        showPecasDropdown = false
                                                        novaPecaNome = orcTempPecaDesc.trim()
                                                        novaPecaMarca = ""
                                                        novaPecaPreco = orcTempPecaPrice.trim()
                                                        showCreatePecaDialog = true
                                                    }
                                                )
                                                HorizontalDivider(color = palette.border)
                                                if (filteredPecas.isEmpty()) {
                                                    DropdownMenuItem(
                                                        text = { Text("Nenhuma peça correspondente encontrada", fontSize = 13.sp, color = palette.textMuted) },
                                                        onClick = {},
                                                        enabled = false
                                                    )
                                                } else {
                                                    filteredPecas.forEach { p ->
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Default.Settings,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            },
                                                            text = {
                                                                Column {
                                                                    Text(p.nome, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                                    if (!p.marca.isNullOrBlank() || !p.detalhes.isNullOrBlank()) {
                                                                        val labelText = listOfNotNull(p.marca.takeIf { !it.isNullOrBlank() }, p.detalhes.takeIf { !it.isNullOrBlank() }).joinToString(" - ")
                                                                        Text(labelText, fontSize = 11.sp, color = palette.textMuted)
                                                                    }
                                                                }
                                                            },
                                                            trailingIcon = {
                                                                Text(
                                                                    text = "R$ " + String.format(ptBrLocale, "%.2f", p.preco),
                                                                    fontWeight = FontWeight.Black,
                                                                    fontSize = 12.sp,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            },
                                                            onClick = {
                                                                selectedRegisteredPeca = p
                                                                orcTempPecaDesc = p.nome
                                                                orcTempPecaPrice = String.format(Locale.US, "%.2f", p.preco).replace('.', ',')
                                                                showPecasDropdown = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Valor (R$)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcTempPecaPrice,
                                                    onValueChange = { orcTempPecaPrice = it },
                                                    placeholder = "0,00",
                                                    leadingIcon = Icons.Default.AttachMoney,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(0.68f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "Qtd",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textSecondary
                                                )
                                                CompactOutlinedTextField(
                                                    value = orcTempPecaQtd,
                                                    onValueChange = { orcTempPecaQtd = it },
                                                    placeholder = "1",
                                                    leadingIcon = null,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    val cleanDesc = orcTempPecaDesc.trim()
                                                    if (cleanDesc.isBlank()) {
                                                        Toast.makeText(context, "Busque e selecione uma peça cadastrada!", Toast.LENGTH_SHORT).show()
                                                        showPecasDropdown = true
                                                        return@Button
                                                    }
                                                    val matchedPeca = selectedRegisteredPeca?.takeIf {
                                                        it.nome.equals(cleanDesc, ignoreCase = true)
                                                    } ?: pecas.firstOrNull {
                                                        it.nome.equals(cleanDesc, ignoreCase = true)
                                                    }
                                                    if (matchedPeca == null) {
                                                        Toast.makeText(
                                                            context,
                                                            "Peça não cadastrada! Selecione uma peça da busca ou cadastre antes.",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                        showPecasDropdown = true
                                                        return@Button
                                                    }
                                                    val price = orcTempPecaPrice.trim()
                                                        .replace("R$", "", ignoreCase = true)
                                                        .replace(" ", "")
                                                        .replace(',', '.')
                                                        .toDoubleOrNull() ?: matchedPeca.preco
                                                    val qty = (orcTempPecaQtd.toIntOrNull() ?: 1).coerceAtLeast(1)
                                                    orcItemsList.add(Triple("[Pç] ${matchedPeca.nome}", qty, price))
                                                    selectedRegisteredPeca = null
                                                    orcTempPecaDesc = ""
                                                    orcTempPecaPrice = ""
                                                    orcTempPecaQtd = "1"
                                                    Toast.makeText(context, "Peça adicionada!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.height(48.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("ADD", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                            }
                                        }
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
                                Box(modifier = Modifier.weight(1f)) {
                                    HighlightedSectionHeader(
                                        title = "Itens Incluídos",
                                        icon = Icons.Default.FactCheck,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (orcItemsList.isNotEmpty()) {
                                    Surface(
                                        color = palette.iceBlueBg,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.padding(start = 8.dp, top = 6.dp)
                                    ) {
                                        Text(
                                            text = "${orcItemsList.size} ${if (orcItemsList.size == 1) "item" else "itens"}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (orcItemsList.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 30.dp, horizontal = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(palette.iceBlueBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Assignment,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Text(
                                            text = "Nenhum item adicionado ainda",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Use os campos acima para incluir serviços ou peças.",
                                            fontSize = 12.sp,
                                            color = palette.textMuted,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    orcItemsList.toList().forEachIndexed { idx, item ->
                                        val isService = item.first.startsWith("[Srv]")
                                        val isPart = item.first.startsWith("[Pç]")
                                        val cleanName = when {
                                            isService -> item.first.substringAfter("[Srv] ").trim()
                                            isPart -> item.first.substringAfter("[Pç] ").trim()
                                            else -> item.first
                                        }
                                        OrcamentoItemCard(
                                            name = cleanName,
                                            isService = isService,
                                            isPart = isPart,
                                            qty = item.second,
                                            unitPrice = item.third,
                                            onRemove = { orcItemsList.removeAt(idx) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // STEP 3: CONDITIONS AND VALIDITY
                    if (budgetStep == 3) {
                        val subtotalServicos = orcItemsList.filter { it.first.startsWith("[Srv]") }.sumOf { it.second * it.third }
                        val subtotalPecas = orcItemsList.filter { it.first.startsWith("[Pç]") }.sumOf { it.second * it.third }
                        val subtotalTotal = subtotalServicos + subtotalPecas
                        val discount = orcDesconto.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val finalTotal = (subtotalTotal - discount).coerceAtLeast(0.0)

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, palette.border),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OrcamentoCardHeader(
                                        title = "Resumo de Valores",
                                        icon = Icons.Default.ReceiptLong
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Subtotal de Serviços", fontSize = 13.5.sp, color = palette.textMuted)
                                        Text(
                                            text = "R$ " + String.format(ptBrLocale, "%.2f", subtotalServicos),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = palette.textPrimary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Subtotal de Peças", fontSize = 13.5.sp, color = palette.textMuted)
                                        Text(
                                            text = "R$ " + String.format(ptBrLocale, "%.2f", subtotalPecas),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = palette.textPrimary
                                        )
                                    }
                                    if (discount > 0.0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Desconto aplicado", fontSize = 13.5.sp, color = palette.dangerText)
                                            Text(
                                                text = "- R$ " + String.format(ptBrLocale, "%.2f", discount),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = palette.dangerText
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        color = palette.iceBlueBg,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Valor Total",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "R$ " + String.format(ptBrLocale, "%.2f", finalTotal),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 17.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, palette.border),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OrcamentoCardHeader(
                                        title = "Condições Comerciais",
                                        icon = Icons.Default.LocalOffer
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Validade (Dias)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textSecondary
                                            )
                                            CompactOutlinedTextField(
                                                value = orcValidadeDias,
                                                onValueChange = { orcValidadeDias = it },
                                                placeholder = "Ex: 10",
                                                leadingIcon = Icons.Default.Today,
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Desconto (R$)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textSecondary
                                            )
                                            CompactOutlinedTextField(
                                                value = orcDesconto,
                                                onValueChange = { orcDesconto = it },
                                                placeholder = "0,00",
                                                leadingIcon = Icons.Default.AttachMoney,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("orcamento_desconto_input"),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                onFocusChanged = { focused ->
                                                    if (focused) {
                                                        val normalized = orcDesconto.trim()
                                                        if (normalized == "0,00" || normalized == "0.00" || normalized == "0") {
                                                            orcDesconto = ""
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Observações Adicionais",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textSecondary
                                        )
                                        OutlinedTextField(
                                            value = orcObservacoes,
                                            onValueChange = { orcObservacoes = it },
                                            placeholder = {
                                                Text(
                                                    "Ex: Forma de pagamento em até 3x, garantia inclusa...",
                                                    fontSize = 13.sp,
                                                    color = palette.textSubtle
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("orcamento_observacoes_input")
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        budgetScrollScope.launch {
                                                            delay(260)
                                                            budgetListState.animateScrollToItem(
                                                                index = 1,
                                                                scrollOffset = 180
                                                            )
                                                        }
                                                    }
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            singleLine = false,
                                            minLines = 3,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = palette.border
                                            )
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.nestedSurface)
                                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Status do Orçamento",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = palette.textBody
                                        )

                                        val isEditing = orcamentoToEdit != null
                                        if (!isEditing) {
                                            Surface(
                                                color = palette.warningBg,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = null,
                                                        tint = palette.warningIcon,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Pendente",
                                                        color = palette.warningText,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.5.sp
                                                    )
                                                }
                                            }
                                        } else {
                                            var showStatusMenu by remember { mutableStateOf(false) }
                                            Box {
                                                OutlinedButton(
                                                    onClick = { showStatusMenu = true },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                                ) {
                                                    Text(orcStatus, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowDropDown,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = showStatusMenu,
                                                    onDismissRequest = { showStatusMenu = false },
                                                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                                ) {
                                                    listOf("Pendente", "Aprovado", "Rejeitado").forEach { stat ->
                                                        DropdownMenuItem(
                                                            text = { Text(stat, fontWeight = FontWeight.Medium) },
                                                            onClick = {
                                                                orcStatus = stat
                                                                showStatusMenu = false
                                                            }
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

                    // STEP 4: SUMMARY & CONFIRMATION
                    if (budgetStep == 4) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, palette.border),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Proposal Header Band
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(palette.iceBlueBg, MaterialTheme.colorScheme.surface)
                                                )
                                            )
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Orçamento #$orcNumero",
                                                fontWeight = FontWeight.Black,
                                                fontSize = 17.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            val diasValidade = orcValidadeDias.toIntOrNull() ?: 10
                                            Text(
                                                text = "Validade: $diasValidade dias",
                                                fontSize = 12.sp,
                                                color = palette.textMuted,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        val statusBg = when (orcStatus) {
                                            "Aprovado" -> palette.successBg
                                            "Rejeitado" -> palette.dangerBg
                                            else -> palette.warningBg
                                        }
                                        val statusText = when (orcStatus) {
                                            "Aprovado" -> palette.successText
                                            "Rejeitado" -> palette.dangerText
                                            else -> palette.warningText
                                        }
                                        Surface(
                                            color = statusBg,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, statusText.copy(alpha = 0.25f))
                                        ) {
                                            Text(
                                                text = orcStatus,
                                                color = statusText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = palette.border)

                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        // Client Section
                                        val isAvulso = orcClienteOption == "new"
                                        val clientName = if (!isAvulso) orcSelectedCliente?.nome ?: "-" else orcNewCliNome.trim()
                                        val clientContact = if (!isAvulso) {
                                            listOfNotNull(
                                                orcSelectedCliente?.telefone?.takeIf { it.isNotBlank() },
                                                orcSelectedCliente?.email?.takeIf { it.isNotBlank() }
                                            ).joinToString(" • ")
                                        } else {
                                            listOfNotNull(
                                                orcNewCliPhone.trim().takeIf { it.isNotBlank() },
                                                orcNewCliEmail.trim().takeIf { it.isNotBlank() }
                                            ).joinToString(" • ")
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "CLIENTE",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                    letterSpacing = 0.7.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (isAvulso) {
                                                    Surface(
                                                        color = palette.track,
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "AVULSO",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.iceBlueBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Person,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = clientName,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.5.sp,
                                                        color = palette.textPrimary
                                                    )
                                                    if (clientContact.isNotBlank()) {
                                                        Text(
                                                            text = clientContact,
                                                            fontSize = 12.sp,
                                                            color = palette.textMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = palette.track)

                                        // Equipment Section
                                        val eqStr = if (orcClienteOption == "existing") {
                                            orcSelectedEquipamento?.let { eqItem ->
                                                buildList {
                                                    if (eqItem.tag.isNotBlank()) add(eqItem.tag)
                                                    if (eqItem.marca.isNotBlank()) add(eqItem.marca)
                                                    if (eqItem.capacidadeBtu > 0) add("${eqItem.capacidadeBtu} BTU")
                                                }.joinToString(" • ").ifBlank { "Não informado" }
                                            } ?: "Não selecionado"
                                        } else {
                                            buildList {
                                                if (orcNewEqMarca.isNotBlank()) add(orcNewEqMarca.trim())
                                                val capClean = orcNewEqBtu.trim()
                                                if (capClean.isNotBlank()) add("$capClean BTU")
                                            }.joinToString(" • ").ifBlank { "Não informado" }
                                        }
                                        val ambStr = if (orcClienteOption == "existing") {
                                            orcSelectedAmbiente?.nome?.ifBlank { "Não informado" } ?: "Não informado"
                                        } else {
                                            orcNewAmbienteNome.trim().ifBlank { "Não informado" }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "AMBIENTE & EQUIPAMENTO",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp,
                                                letterSpacing = 0.7.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(palette.iceBlueBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AcUnit,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = eqStr,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = "Local: $ambStr",
                                                        fontSize = 12.sp,
                                                        color = palette.textMuted
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = palette.track)

                                        // Items Section
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "ITENS DO ORÇAMENTO (${orcItemsList.size})",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp,
                                                letterSpacing = 0.7.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            orcItemsList.forEach { item ->
                                                val isService = item.first.startsWith("[Srv]")
                                                val isPart = item.first.startsWith("[Pç]")
                                                val cleanName = when {
                                                    isService -> item.first.substringAfter("[Srv] ").trim()
                                                    isPart -> item.first.substringAfter("[Pç] ").trim()
                                                    else -> item.first
                                                }
                                                val stripeColor = when {
                                                    isService -> MaterialTheme.colorScheme.primary
                                                    isPart -> Color(0xFF10B981)
                                                    else -> palette.textSubtle
                                                }
                                                Surface(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = palette.nestedSurface,
                                                    border = BorderStroke(1.dp, palette.border)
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
                                                                .background(stripeColor)
                                                        )
                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = cleanName,
                                                                fontSize = 13.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.textPrimary,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    if (isService || isPart) {
                                                                        Surface(
                                                                            color = if (isService) palette.iceBlueBg else palette.successBg,
                                                                            shape = RoundedCornerShape(6.dp)
                                                                        ) {
                                                                            Text(
                                                                                text = if (isService) "SRV" else "PEÇA",
                                                                                color = if (isService) palette.iceBlueText else palette.successText,
                                                                                fontSize = 9.5.sp,
                                                                                fontWeight = FontWeight.ExtraBold,
                                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                    Text(
                                                                        text = "${item.second}x R$ ${String.format(ptBrLocale, "%.2f", item.third)}",
                                                                        fontSize = 12.sp,
                                                                        fontWeight = FontWeight.Medium,
                                                                        color = palette.textMuted
                                                                    )
                                                                }
                                                                Text(
                                                                    text = "R$ " + String.format(ptBrLocale, "%.2f", item.second * item.third),
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 14.sp,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (orcObservacoes.isNotBlank()) {
                                            HorizontalDivider(color = palette.track)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "OBSERVAÇÕES",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                    letterSpacing = 0.7.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = orcObservacoes.trim(),
                                                    fontSize = 12.5.sp,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = palette.border)

                                        // Financial Section
                                        val subtotal = orcItemsList.sumOf { it.second * it.third }
                                        val discount = orcDesconto.replace(',', '.').toDoubleOrNull() ?: 0.0
                                        val total = (subtotal - discount).coerceAtLeast(0.0)

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Subtotal", fontSize = 13.5.sp, color = palette.textMuted)
                                                Text(
                                                    text = "R$ " + String.format(ptBrLocale, "%.2f", subtotal),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    color = palette.textPrimary
                                                )
                                            }
                                            if (discount > 0.0) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Desconto Aplicado", fontSize = 13.5.sp, color = palette.dangerText)
                                                    Text(
                                                        text = "- R$ " + String.format(ptBrLocale, "%.2f", discount),
                                                        color = palette.dangerText,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp
                                                    )
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "VALOR TOTAL",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.sp,
                                                        letterSpacing = 0.6.sp,
                                                        color = Color.White.copy(alpha = 0.9f)
                                                    )
                                                    Text(
                                                        text = "R$ " + String.format(ptBrLocale, "%.2f", total),
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 18.sp,
                                                        color = Color.White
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

                OrcamentoBottomBar(
                    budgetStep = budgetStep,
                    itemCount = orcItemsList.size,
                    finalTotal = if (budgetStep >= 3) finalTotalPreview else subtotalAll,
                    onBackOrCancel = {
                        if (budgetStep > 1) {
                            budgetStep--
                        } else {
                            isAddingNewOrcamento = false
                            orcamentoToEdit = null
                        }
                    },
                    onNextOrSave = {
                        if (budgetStep < 4) {
                            advanceBudgetStep()
                        } else {
                            // SAVE BUDGET
                            // Para Cliente Avulso: NÃO cadastrar na tabela clientes, ambientes ou equipamentos.
                            // Todos os dados avulso ficam armazenados exclusivamente no próprio orçamento.
                            val serialized = orcItemsList.joinToString("|") { it.first + ";" + it.second + ";" + it.third }
                            val subtotal = orcItemsList.sumOf { it.second * it.third }
                            val desc = orcDesconto.replace(',', '.').toDoubleOrNull() ?: 0.0
                            val finalVal = (subtotal - desc).coerceAtLeast(0.0)

                            var targetClienteId = ""
                            var targetEquipamentoId = ""
                            var finalObservacoes = OrcamentoAvulsoHelper.encodeObservacoes(orcObservacoes, null)

                            if (orcClienteOption == "new") {
                                val cleanBtu = orcNewEqBtu.trim()
                                    .replace(".", "")
                                    .replace(",", "")
                                    .replace(" ", "")
                                    .toIntOrNull() ?: 0
                                val avulsoMeta = AvulsoOrcamentoData(
                                    nome = orcNewCliNome.trim(),
                                    telefone = orcNewCliPhone.trim(),
                                    email = orcNewCliEmail.trim(),
                                    endereco = orcNewCliAddress.trim(),
                                    marca = orcNewEqMarca.trim(),
                                    capacidadeBtu = cleanBtu,
                                    ambiente = orcNewAmbienteNome.trim(),
                                    tag = orcNewEqTag.trim()
                                )
                                targetClienteId = ""
                                targetEquipamentoId = ""
                                finalObservacoes = OrcamentoAvulsoHelper.encodeObservacoes(orcObservacoes, avulsoMeta)
                            } else {
                                val selectedClient = orcSelectedCliente
                                if (selectedClient == null) {
                                    Toast.makeText(context, "Cliente inválido!", Toast.LENGTH_SHORT).show()
                                    return@OrcamentoBottomBar
                                }
                                targetClienteId = selectedClient.id
                                val equipToSave: Equipamento? = if (orcEquipOption == "new") {
                                    val generatedAmbId = orcSelectedAmbiente?.id ?: ""
                                    val newEq = Equipamento(
                                        tag = orcNewEqTag.trim(),
                                        marca = orcNewEqMarca.trim(),
                                        modelo = "Split",
                                        capacidadeBtu = orcNewEqBtu.trim().replace(".", "").replace(",", "").replace(" ", "").toIntOrNull() ?: 0,
                                        fluidoRefrigerante = "R410A",
                                        numeroSerie = "",
                                        clienteId = selectedClient.id,
                                        ambienteId = generatedAmbId,
                                        tipo = "Split"
                                    )
                                    viewModel.salvarEquipamento(newEq)
                                    newEq
                                } else {
                                    orcSelectedEquipamento
                                }
                                targetEquipamentoId = equipToSave?.id ?: ""
                            }

                            val orcObj = Orcamento(
                                id = orcamentoToEdit?.id ?: generateRandomId(),
                                numeroOrcamento = orcNumero,
                                clienteId = targetClienteId,
                                equipamentoId = targetEquipamentoId,
                                validadeDias = orcValidadeDias.toIntOrNull() ?: 10,
                                status = orcStatus,
                                itensSerialized = serialized,
                                desconto = desc,
                                valorTotal = finalVal,
                                observacoes = finalObservacoes,
                                design = orcDesign
                            )

                            viewModel.salvarOrcamento(orcObj)
                            Toast.makeText(context, "Orçamento salvo com sucesso!", Toast.LENGTH_SHORT).show()
                            isAddingNewOrcamento = false
                            orcamentoToEdit = null
                        }
                    }
                )
            }
} else if (selectedLaudoForDetails != null) {
            val ld = laudos.find { it.id == selectedLaudoForDetails!!.id } ?: selectedLaudoForDetails!!
            val clienteFallback = clientes.find { it.id == ld.clienteId }
            val tecnicoFallback = tecnicos.find { it.id == ld.tecnicoId }
            val clienteSnap = remember(ld, clienteFallback) { LaudoSnapshotHelper.decodeCliente(ld, clienteFallback) }
            val tecnicoSnap = remember(ld, tecnicoFallback) { LaudoSnapshotHelper.decodeTecnico(ld, tecnicoFallback) }
            val ordensSnap = remember(ld) { LaudoSnapshotHelper.decodeOrdens(ld.ordensJson) }
            val equipamentosSnap = remember(ld) { LaudoSnapshotHelper.decodeEquipamentos(ld.equipamentosJson) }
            val produtosSnap = remember(ld) { LaudoSnapshotHelper.decodeProdutos(ld.produtosJson) }

            val numeroDoc = ld.numeroLaudo.ifBlank { ld.id.take(6).uppercase() }
            val periodoLabel = LaudoSnapshotHelper.formatPeriodoLabel(ld.periodoInicio, ld.periodoFim)
            val emissaoLabel = ld.dataEmissao.ifBlank {
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ld.dataCriacao))
            }
            val isEmitido = ld.status.equals("Emitido", ignoreCase = true)

            if (laudoToDeleteConfirm != null) {
                AlertDialog(
                    onDismissRequest = { laudoToDeleteConfirm = null },
                    title = { Text("Excluir Laudo", fontWeight = FontWeight.Bold) },
                    text = { Text("Tem certeza que deseja excluir o laudo #$numeroDoc? Esta ação não pode ser desfeita.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                val target = laudoToDeleteConfirm!!
                                viewModel.excluirLaudo(target)
                                laudoToDeleteConfirm = null
                                selectedLaudoForDetails = null
                                Toast.makeText(context, "Laudo excluído", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Excluir")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { laudoToDeleteConfirm = null }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "LAUDO DE ${ld.tipo.ifBlank { "Higienização" }.uppercase()}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.7.sp,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = "#$numeroDoc",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    color = if (isEmitido) palette.successBg else palette.warningBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, (if (isEmitido) palette.successText else palette.warningText).copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = ld.status.ifBlank { "Emitido" }.uppercase(),
                                        color = if (isEmitido) palette.successText else palette.warningText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = palette.track)
                            Text("Data de emissão: $emissaoLabel", fontSize = 13.sp, color = palette.textBody, fontWeight = FontWeight.Medium)
                            Text("Período avaliado: $periodoLabel", fontSize = 13.sp, color = palette.textBody, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Equipamentos vinculados: ${if (equipamentosSnap.isNotEmpty()) equipamentosSnap.size else ld.quantidadeEquipamentos}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Cliente & Técnico Snapshot
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrcamentoCardHeader(title = "Identificação (Dados Preservados)", icon = Icons.Default.Person)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("CLIENTE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                                Text(clienteSnap.nome, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                if (clienteSnap.documento.isNotBlank()) {
                                    Text("CPF/CNPJ: ${clienteSnap.documento}", fontSize = 12.sp, color = palette.textSecondary)
                                }
                                if (clienteSnap.telefone.isNotBlank()) {
                                    Text("Contato: ${clienteSnap.telefone}", fontSize = 12.sp, color = palette.textSecondary)
                                }
                                if (clienteSnap.endereco.isNotBlank()) {
                                    Text("Endereço: ${clienteSnap.endereco}", fontSize = 12.sp, color = palette.textSecondary)
                                }
                            }
                            HorizontalDivider(color = palette.track)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("TÉCNICO RESPONSÁVEL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                                Text(tecnicoSnap.nomeCompleto.ifBlank { tecnicoSnap.nome }, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                if (tecnicoSnap.creaCft.isNotBlank()) {
                                    Text("CREA/CFT: ${tecnicoSnap.creaCft}", fontSize = 12.sp, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                // Ordens Concluídas Snapshot
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrcamentoCardHeader(
                                title = "Ordens Concluídas (${ordensSnap.size})",
                                icon = Icons.Default.Assignment
                            )
                            if (ordensSnap.isEmpty()) {
                                Text("Nenhuma ordem registrada neste laudo.", fontSize = 12.5.sp, color = palette.textMuted)
                            } else {
                                ordensSnap.forEach { ordSnap ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.nestedSurface,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "OS #${ordSnap.numeroOrdem}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = LaudoSnapshotHelper.resolveOrdemSnapshotDateDisplay(ordSnap),
                                                    fontSize = 11.5.sp,
                                                    color = palette.textMuted
                                                )
                                            }
                                            val srvDesc = ordSnap.atividadeEspecifica.ifBlank { ordSnap.tipoServico }
                                            if (srvDesc.isNotBlank()) {
                                                Text(srvDesc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                            }
                                            val eqTagAmb = listOfNotNull(
                                                ordSnap.equipamentoTag.takeIf { it.isNotBlank() }?.let { "TAG: $it" },
                                                ordSnap.ambienteNome.takeIf { it.isNotBlank() }?.let { "Ambiente: $it" }
                                            ).joinToString(" • ")
                                            if (eqTagAmb.isNotBlank()) {
                                                Text(eqTagAmb, fontSize = 11.5.sp, color = palette.textSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Equipamentos Higienizados Snapshot (seção dedicada com cards e ícone de refrigeração)
                item {
                    val brNumberFormat = remember { java.text.NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrcamentoCardHeader(
                                title = "Equipamentos Higienizados (${equipamentosSnap.size})",
                                icon = Icons.Default.AcUnit
                            )
                            if (equipamentosSnap.isEmpty()) {
                                Text("Nenhum equipamento registrado neste laudo.", fontSize = 12.5.sp, color = palette.textMuted)
                            } else {
                                equipamentosSnap.forEach { eqSnap ->
                                    val marcaModelo = listOf(eqSnap.marca, eqSnap.modelo)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")
                                        .ifBlank { eqSnap.tipo.ifBlank { "Equipamento de Climatização" } }
                                    val detalhesExtra = listOfNotNull(
                                        eqSnap.ambienteNome.takeIf { it.isNotBlank() }?.let { "Ambiente: $it" },
                                        eqSnap.numeroSerie.takeIf { it.isNotBlank() }?.let { "Série: $it" },
                                        eqSnap.fluidoRefrigerante.takeIf { it.isNotBlank() }?.let { "Fluido: $it" }
                                    ).joinToString(" • ")

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.nestedSurface,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(palette.iceBlueBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AcUnit,
                                                    contentDescription = "Equipamento de refrigeração",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = eqSnap.tag.ifBlank { "Sem TAG" },
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (eqSnap.capacidadeBtu > 0) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            color = palette.infoCyanBg,
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "${brNumberFormat.format(eqSnap.capacidadeBtu)} BTU/h",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.iceBlueText,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = marcaModelo,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (detalhesExtra.isNotBlank()) {
                                                    Text(
                                                        text = detalhesExtra,
                                                        fontSize = 11.5.sp,
                                                        color = palette.textSecondary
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

                // Produtos Snapshot
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrcamentoCardHeader(title = "Produtos Utilizados (${produtosSnap.size})", icon = Icons.Default.CleaningServices)
                            if (produtosSnap.isEmpty()) {
                                Text("Nenhum produto especificado.", fontSize = 12.5.sp, color = palette.textMuted)
                            } else {
                                produtosSnap.forEachIndexed { idx, prod ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.nestedSurface,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${idx + 1}. ${prod.nomeComercial}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = palette.textPrimary
                                            )
                                            if (prod.fabricante.isNotBlank()) {
                                                Text("Fabricante: ${prod.fabricante}", fontSize = 12.sp, color = palette.textSecondary)
                                            }
                                            if (prod.finalidade.isNotBlank()) {
                                                Text("Finalidade: ${prod.finalidade}", fontSize = 12.sp, color = palette.textSecondary)
                                            }
                                            if (prod.observacoes.isNotBlank()) {
                                                Text("Obs.: ${prod.observacoes}", fontSize = 11.5.sp, color = palette.textMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Procedimentos & Observações
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrcamentoCardHeader(title = "Procedimentos e Recomendações", icon = Icons.Default.Description)
                            if (ld.metodos.isNotBlank()) {
                                Text("MÉTODOS E PROCEDIMENTOS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                                Text(ld.metodos, fontSize = 12.5.sp, color = palette.textBody)
                            }
                            if (ld.observacoes.isNotBlank()) {
                                HorizontalDivider(color = palette.track)
                                Text("OBSERVAÇÕES TÉCNICAS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                                Text(ld.observacoes, fontSize = 12.5.sp, color = palette.textBody)
                            }
                            if (ld.recomendacoes.isNotBlank()) {
                                HorizontalDivider(color = palette.track)
                                Text("RECOMENDAÇÕES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                                Text(ld.recomendacoes, fontSize = 12.5.sp, color = palette.textBody)
                            }
                        }
                    }
                }

                if (ld.assinaturaDigitalTecnico.isNotBlank() || ld.assinaturaDigitalCliente.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, palette.border),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OrcamentoCardHeader(title = "Assinaturas Digitais", icon = Icons.Default.Draw)
                                val tecBmp = remember(ld.assinaturaDigitalTecnico) {
                                    ld.assinaturaDigitalTecnico.takeIf { it.isNotBlank() }?.let { ReportUtils.base64ToBitmap(it) }
                                }
                                if (tecBmp != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("ASSINATURA DO TÉCNICO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(105.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, palette.border)
                                        ) {
                                            Image(
                                                bitmap = tecBmp.asImageBitmap(),
                                                contentDescription = "Assinatura do técnico",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(8.dp)
                                            )
                                        }
                                    }
                                }
                                val cliBmp = remember(ld.assinaturaDigitalCliente) {
                                    ld.assinaturaDigitalCliente.takeIf { it.isNotBlank() }?.let { ReportUtils.base64ToBitmap(it) }
                                }
                                if (cliBmp != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("ASSINATURA DO CLIENTE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(105.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, palette.border)
                                        ) {
                                            Image(
                                                bitmap = cliBmp.asImageBitmap(),
                                                contentDescription = "Assinatura do cliente",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            pendingLaudoPdfAction = { options ->
                                generateAndShareLaudoPdfWithTemplate(
                                    laudo = ld,
                                    clienteFallback = clienteFallback,
                                    tecnicoFallback = tecnicoFallback,
                                    options = options
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("laudo_details_share_pdf_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exportar e Compartilhar PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (isAddingNewLaudo || laudoToEdit != null) {
            // --- LAUDO DE HIGIENIZAÇÃO GUIDED 5-STEP FORM ---
            val laudoListState = rememberLazyListState()
            LaunchedEffect(laudoStep) {
                laudoListState.animateScrollToItem(0)
            }

            val availableCompletedOrdens = remember(ordens, laudoSelectedCliente, laudoPeriodoInicio, laudoPeriodoFim) {
                val cli = laudoSelectedCliente ?: return@remember emptyList()
                ordens.filter { ord ->
                    ord.clienteId == cli.id &&
                        LaudoSnapshotHelper.isOrdemConcluida(ord) &&
                        LaudoSnapshotHelper.isOrdemInPeriodo(ord, laudoPeriodoInicio, laudoPeriodoFim)
                }.sortedByDescending { LaudoSnapshotHelper.resolveOrdemReferenceDateMillis(it) }
            }

            val selectedLiveOrdens = remember(availableCompletedOrdens, laudoSelectedOrdensIds.toList(), ordens, laudoSelectedCliente) {
                val idSet = laudoSelectedOrdensIds.toSet()
                val cliId = laudoSelectedCliente?.id
                ordens.filter {
                    it.id in idSet &&
                        (cliId == null || it.clienteId == cliId) &&
                        LaudoSnapshotHelper.isOrdemConcluida(it)
                }
            }

            val derivedEquipamentosSnap = remember(selectedLiveOrdens, equipamentos, ambientes) {
                LaudoSnapshotHelper.buildEquipamentosSnapshot(selectedLiveOrdens, equipamentos, ambientes)
            }

            if (showEditLaudoNumeroDialog) {
                AlertDialog(
                    onDismissRequest = { showEditLaudoNumeroDialog = false },
                    title = { Text("Personalizar Nº do Laudo", fontWeight = FontWeight.Bold) },
                    text = {
                        OutlinedTextField(
                            value = tempLaudoNumero,
                            onValueChange = { tempLaudoNumero = it },
                            label = { Text("Número do Laudo") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (tempLaudoNumero.isNotBlank()) {
                                laudoNumero = tempLaudoNumero.trim()
                            }
                            showEditLaudoNumeroDialog = false
                        }) {
                            Text("Salvar")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showEditLaudoNumeroDialog = false }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            if (showLaudoProdutoDialog) {
                Dialog(
                    onDismissRequest = {
                        showLaudoProdutoDialog = false
                        editingProdutoId = null
                    },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .heightIn(max = 620.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    OrcamentoCardHeader(
                                        title = if (editingProdutoId != null) "Editar Produto" else "Adicionar Produto",
                                        icon = Icons.Default.CleaningServices
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        showLaudoProdutoDialog = false
                                        editingProdutoId = null
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Fechar",
                                        tint = palette.textMuted
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Nome Comercial *", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary)
                                CompactOutlinedTextField(
                                    value = prodNomeComercial,
                                    onValueChange = { prodNomeComercial = it },
                                    placeholder = "Ex: Bactricida HVAC Pro",
                                    leadingIcon = Icons.Default.Science,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("laudo_produto_nome_input"),
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Fabricante", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary)
                                CompactOutlinedTextField(
                                    value = prodFabricante,
                                    onValueChange = { prodFabricante = it },
                                    placeholder = "Ex: Química Industrial",
                                    leadingIcon = Icons.Default.Business,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("laudo_produto_fabricante_input"),
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Finalidade", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary)
                                CompactOutlinedTextField(
                                    value = prodFinalidade,
                                    onValueChange = { prodFinalidade = it },
                                    placeholder = "Ex: Desinfecção e remoção de biofilme",
                                    leadingIcon = Icons.Default.CheckCircle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("laudo_produto_finalidade_input"),
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Bactericida", "Desincrustante", "Sanitizante").forEach { chip ->
                                        val selectedChip = prodFinalidade.equals(chip, ignoreCase = true)
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { prodFinalidade = chip },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selectedChip) palette.iceBlueBg else palette.nestedSurface,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (selectedChip) MaterialTheme.colorScheme.primary else palette.border
                                            )
                                        ) {
                                            Text(
                                                text = chip,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selectedChip) MaterialTheme.colorScheme.primary else palette.textSecondary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Observações do produto", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary)
                                OutlinedTextField(
                                    value = prodObservacoes,
                                    onValueChange = { prodObservacoes = it },
                                    placeholder = { Text("Diluição, registro ANVISA, forma de aplicação...", fontSize = 12.5.sp, color = palette.textSubtle) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("laudo_produto_obs_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    minLines = 2,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = palette.border
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        showLaudoProdutoDialog = false
                                        editingProdutoId = null
                                        prodNomeComercial = ""
                                        prodFabricante = ""
                                        prodFinalidade = ""
                                        prodObservacoes = ""
                                    },
                                    modifier = Modifier
                                        .weight(0.4f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Text("Cancelar", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                Button(
                                    onClick = {
                                        if (prodNomeComercial.isBlank()) {
                                            Toast.makeText(context, "Informe o nome comercial do produto!", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        val item = ProdutoLaudoItem(
                                            id = editingProdutoId ?: generateRandomId(),
                                            nomeComercial = prodNomeComercial.trim(),
                                            fabricante = prodFabricante.trim(),
                                            finalidade = prodFinalidade.trim(),
                                            observacoes = prodObservacoes.trim()
                                        )
                                        if (editingProdutoId != null) {
                                            val idx = laudoProdutosList.indexOfFirst { it.id == editingProdutoId }
                                            if (idx >= 0) laudoProdutosList[idx] = item else laudoProdutosList.add(item)
                                            editingProdutoId = null
                                        } else {
                                            laudoProdutosList.add(item)
                                        }
                                        prodNomeComercial = ""
                                        prodFabricante = ""
                                        prodFinalidade = ""
                                        prodObservacoes = ""
                                        showLaudoProdutoDialog = false
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier
                                        .weight(0.6f)
                                        .height(48.dp)
                                        .testTag("laudo_salvar_produto_dialog_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (editingProdutoId != null) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (editingProdutoId != null) "Atualizar" else "Adicionar",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            fun openDatePicker(initialDateStr: String, onDatePicked: (String) -> Unit) {
                val cal = Calendar.getInstance()
                val parsedMillis = LaudoSnapshotHelper.parseDateStartOfDayMillis(initialDateStr)
                if (parsedMillis != null) {
                    cal.timeInMillis = parsedMillis
                }
                android.app.DatePickerDialog(
                    context,
                    { _, year, month, dayOfMonth ->
                        onDatePicked(String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year))
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding())
                    .background(MaterialTheme.colorScheme.background)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    }
            ) {
                LaudoWizardStepperHeader(
                    currentStep = laudoStep,
                    numeroLaudo = laudoNumero
                )

                LazyColumn(
                    state = laudoListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (laudoStep) {
                        1 -> {
                            // Banner Número do Laudo
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Brush.horizontalGradient(listOf(palette.iceBlueBg, MaterialTheme.colorScheme.surface)))
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CleaningServices,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "LAUDO DE HIGIENIZAÇÃO",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.6.sp,
                                                    color = palette.textMuted
                                                )
                                                Text(
                                                    text = "#$laudoNumero",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(
                                                onClick = {
                                                    laudoNumero = String.format("%05d", (10000 + java.util.Random().nextInt(90000)))
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(palette.iconButtonBg)
                                                        .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Shuffle, contentDescription = "Gerar Número", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    tempLaudoNumero = laudoNumero
                                                    showEditLaudoNumeroDialog = true
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(palette.iconButtonBg)
                                                        .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Editar Número", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Card Identificação: Cliente, Período, Técnico Responsável, Data de Emissão
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        OrcamentoCardHeader(title = "Identificação", icon = Icons.Default.Person)

                                        // Cliente (estilo tela de Orçamentos com busca por nome no dropdown)
                                        val laudoValidClients = remember(clientes, laudoClientePickerQuery) {
                                            clientes.filter {
                                                !it.id.startsWith("AVULSO_") &&
                                                    !it.documento.startsWith("AVULSO_") &&
                                                    !it.nome.startsWith("Cliente Avulso") &&
                                                    it.nome.isNotBlank()
                                            }
                                                .distinctBy { it.id }
                                                .filter {
                                                    laudoClientePickerQuery.isBlank() ||
                                                        it.nome.contains(laudoClientePickerQuery, ignoreCase = true) ||
                                                        it.documento.contains(laudoClientePickerQuery, ignoreCase = true)
                                                }
                                                .sortedBy { it.nome.lowercase() }
                                        }
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OrcamentoSelectorField(
                                                label = "Cliente *",
                                                value = laudoSelectedCliente?.nome ?: "",
                                                placeholder = "Selecionar cliente da lista",
                                                leadingIcon = Icons.Default.Person,
                                                modifier = Modifier.testTag("laudo_cliente_selector"),
                                                onClick = {
                                                    laudoClientePickerQuery = ""
                                                    showLaudoClienteDropdown = true
                                                }
                                            )
                                            DropdownMenu(
                                                expanded = showLaudoClienteDropdown,
                                                onDismissRequest = { showLaudoClienteDropdown = false },
                                                modifier = Modifier
                                                    .widthIn(min = 270.dp, max = 360.dp)
                                                    .heightIn(max = 320.dp)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), RoundedCornerShape(16.dp)),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    CompactOutlinedTextField(
                                                        value = laudoClientePickerQuery,
                                                        onValueChange = { laudoClientePickerQuery = it },
                                                        placeholder = "Buscar cliente por nome...",
                                                        leadingIcon = Icons.Default.Search,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("laudo_cliente_search_input"),
                                                        trailingIcon = if (laudoClientePickerQuery.isNotEmpty()) {
                                                            {
                                                                IconButton(
                                                                    onClick = { laudoClientePickerQuery = "" },
                                                                    modifier = Modifier.size(32.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Close,
                                                                        contentDescription = "Limpar busca",
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        } else null
                                                    )
                                                }
                                                HorizontalDivider(color = palette.border)
                                                if (laudoValidClients.isEmpty()) {
                                                    DropdownMenuItem(
                                                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                                        text = { Text("Nenhum cliente encontrado", fontSize = 13.sp, color = palette.textMuted) },
                                                        onClick = { showLaudoClienteDropdown = false }
                                                    )
                                                } else {
                                                    laudoValidClients.forEach { c ->
                                                        val isCurrent = laudoSelectedCliente?.id == c.id
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = if (isCurrent) Icons.Default.CheckCircle else Icons.Default.PersonOutline,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                            },
                                                            text = {
                                                                Column {
                                                                    Text(
                                                                        text = c.nome,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 13.sp,
                                                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else palette.textPrimary
                                                                    )
                                                                    val subtitle = c.documento.ifBlank {
                                                                        c.telefone.ifBlank { c.email }
                                                                    }
                                                                    if (subtitle.isNotBlank()) {
                                                                        Text(subtitle, fontSize = 11.sp, color = palette.textMuted)
                                                                    }
                                                                }
                                                            },
                                                            onClick = {
                                                                if (laudoSelectedCliente?.id != c.id) {
                                                                    laudoSelectedCliente = c
                                                                    laudoSelectedOrdensIds.clear()
                                                                }
                                                                showLaudoClienteDropdown = false
                                                                laudoClientePickerQuery = ""
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Técnico Responsável
                                        val activeTecnicos = remember(tecnicos) {
                                            tecnicos.filter { it.nome.isNotBlank() }.sortedBy { it.nome.lowercase() }
                                        }
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OrcamentoSelectorField(
                                                label = "Técnico Responsável *",
                                                value = laudoSelectedTecnico?.let { t ->
                                                    if (t.creaCft.isNotBlank()) "${t.nome} (${t.creaCft})" else t.nome
                                                } ?: "",
                                                placeholder = "Selecionar técnico responsável",
                                                leadingIcon = Icons.Default.Engineering,
                                                modifier = Modifier.testTag("laudo_tecnico_selector"),
                                                onClick = { showLaudoTecnicoDropdown = true }
                                            )
                                            DropdownMenu(
                                                expanded = showLaudoTecnicoDropdown,
                                                onDismissRequest = { showLaudoTecnicoDropdown = false },
                                                modifier = Modifier
                                                    .widthIn(min = 260.dp, max = 360.dp)
                                                    .heightIn(max = 260.dp)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), RoundedCornerShape(16.dp)),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                if (activeTecnicos.isEmpty()) {
                                                    DropdownMenuItem(
                                                        text = { Text("Nenhum técnico cadastrado") },
                                                        onClick = { showLaudoTecnicoDropdown = false }
                                                    )
                                                } else {
                                                    activeTecnicos.forEach { tec ->
                                                        DropdownMenuItem(
                                                            leadingIcon = { Icon(Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                                            text = {
                                                                Column {
                                                                    Text(tec.nome, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                                    if (tec.creaCft.isNotBlank()) {
                                                                        Text("CREA/CFT: ${tec.creaCft}", fontSize = 11.sp, color = palette.textMuted)
                                                                    }
                                                                }
                                                            },
                                                            onClick = {
                                                                laudoSelectedTecnico = tec
                                                                showLaudoTecnicoDropdown = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = palette.track)

                                        Text(
                                            text = "Período das Ordens de Serviço",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            LaudoDateSelectorField(
                                                label = "Início",
                                                value = laudoPeriodoInicio,
                                                placeholder = "Selecionar data inicial (dd/mm/aaaa)",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("laudo_periodo_inicio"),
                                                onClear = if (laudoPeriodoInicio.isNotBlank()) {
                                                    { laudoPeriodoInicio = "" }
                                                } else null,
                                                onClick = {
                                                    openDatePicker(laudoPeriodoInicio) { picked ->
                                                        laudoPeriodoInicio = picked
                                                    }
                                                }
                                            )
                                            LaudoDateSelectorField(
                                                label = "Fim",
                                                value = laudoPeriodoFim,
                                                placeholder = "Selecionar data final (dd/mm/aaaa)",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("laudo_periodo_fim"),
                                                onClear = if (laudoPeriodoFim.isNotBlank()) {
                                                    { laudoPeriodoFim = "" }
                                                } else null,
                                                onClick = {
                                                    openDatePicker(laudoPeriodoFim) { picked ->
                                                        laudoPeriodoFim = picked
                                                    }
                                                }
                                            )
                                        }

                                        OrcamentoSelectorField(
                                            label = "Data de Emissão *",
                                            value = laudoDataEmissao,
                                            placeholder = "Selecionar data de emissão",
                                            leadingIcon = Icons.Default.EventAvailable,
                                            modifier = Modifier.testTag("laudo_data_emissao"),
                                            onClick = {
                                                openDatePicker(laudoDataEmissao) { picked ->
                                                    laudoDataEmissao = picked
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            // Etapa 2: Ordens de Serviço Concluídas (cliente + período automáticos)
                            val preventivasCount = availableCompletedOrdens.count {
                                it.tipoServico.contains("Preventiva", ignoreCase = true)
                            }
                            val corretivasCount = availableCompletedOrdens.count {
                                it.tipoServico.contains("Corretiva", ignoreCase = true)
                            }

                            // Card integrado: Cliente, Período, Ordens Concluídas, Preventivas/Corretivas e Selecionar todas
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(palette.iceBlueBg, MaterialTheme.colorScheme.surface)
                                                )
                                            )
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "CLIENTE SELECIONADO",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.6.sp,
                                                    color = palette.textMuted
                                                )
                                                Text(
                                                    text = laudoSelectedCliente?.nome.orEmpty().ifBlank { "Não informado" },
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Período:",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textMuted
                                            )
                                            Text(
                                                text = LaudoSnapshotHelper.formatPeriodoLabel(laudoPeriodoInicio, laudoPeriodoFim),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        HorizontalDivider(color = palette.border)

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
                                                    imageVector = Icons.Default.AssignmentTurnedIn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = "${availableCompletedOrdens.size} ${if (availableCompletedOrdens.size == 1) "ordem concluída" else "ordens concluídas"}",
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = "${laudoSelectedOrdensIds.size} selecionada(s) • ${derivedEquipamentosSnap.size} equip.",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = palette.textMuted
                                                    )
                                                }
                                            }
                                            if (availableCompletedOrdens.isNotEmpty()) {
                                                val allSelected = laudoSelectedOrdensIds.size >= availableCompletedOrdens.size
                                                TextButton(
                                                    onClick = {
                                                        if (allSelected) {
                                                            laudoSelectedOrdensIds.clear()
                                                        } else {
                                                            laudoSelectedOrdensIds.clear()
                                                            laudoSelectedOrdensIds.addAll(availableCompletedOrdens.map { it.id })
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier.testTag("laudo_selecionar_todas_ordens")
                                                ) {
                                                    Text(
                                                        text = if (allSelected) "Limpar seleção" else "Selecionar todas",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (allSelected) palette.textMuted else MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                color = palette.iceBlueBg,
                                                border = BorderStroke(1.dp, palette.iceBlueBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "Preventivas",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.iceBlueDeepText
                                                    )
                                                    Text(
                                                        text = preventivasCount.toString(),
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                color = palette.orangeBg,
                                                border = BorderStroke(1.dp, palette.orangeBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "Corretivas",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.orangeText
                                                    )
                                                    Text(
                                                        text = corretivasCount.toString(),
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = palette.orangeAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (availableCompletedOrdens.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.EventBusy, contentDescription = null, tint = palette.textSubtle, modifier = Modifier.size(36.dp))
                                            Text(
                                                text = "Nenhuma ordem concluída encontrada para este cliente e período.",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "Volte à Etapa 1 para ajustar o período ou verifique o status das ordens do cliente.",
                                                fontSize = 12.sp,
                                                color = palette.textMuted,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(availableCompletedOrdens, key = { it.id }) { ord ->
                                    val eq = equipamentos.find { it.id == ord.equipamentoId }
                                    val amb = eq?.let { e -> ambientes.find { it.id == e.ambienteId } }
                                    val isSelected = ord.id in laudoSelectedOrdensIds
                                    val isPreventiva = ord.tipoServico.contains("Preventiva", ignoreCase = true)
                                    val isCorretiva = ord.tipoServico.contains("Corretiva", ignoreCase = true)
                                    val tipoTextColor = when {
                                        isPreventiva -> MaterialTheme.colorScheme.primary
                                        isCorretiva -> palette.orangeAccent
                                        else -> palette.textSecondary
                                    }
                                    val atividadeLabel = ord.atividadeEspecifica.ifBlank {
                                        ord.descricaoResumida.ifBlank { ord.tipoServico.ifBlank { "Serviço executado" } }
                                    }
                                    val equipCore = if (eq != null) {
                                        val tagPart = eq.tag.ifBlank { "S/TAG" }
                                        val marcaCap = listOfNotNull(
                                            eq.marca.takeIf { it.isNotBlank() },
                                            eq.capacidadeBtu.takeIf { it > 0 }?.toString()
                                        ).joinToString(" ")
                                        if (marcaCap.isNotBlank()) "$tagPart - $marcaCap" else tagPart
                                    } else {
                                        "Sem equipamento vinculado"
                                    }
                                    val ambienteNome = amb?.nome?.ifBlank { "Sem ambiente" } ?: "Sem ambiente"
                                    val equipAmbienteLine = "$equipCore • $ambienteNome"

                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("laudo_ordem_item_${ord.id}")
                                            .clickable {
                                                if (isSelected) {
                                                    laudoSelectedOrdensIds.remove(ord.id)
                                                } else {
                                                    laudoSelectedOrdensIds.add(ord.id)
                                                }
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) palette.iceBlueBg else MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else palette.border
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else palette.textSubtle,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selecionada",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                // Linha 1: Tipo (somente texto) • OS #0000-0 à esquerda | Data alinhada à direita
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = buildAnnotatedString {
                                                            withStyle(
                                                                SpanStyle(
                                                                    color = tipoTextColor,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            ) {
                                                                append(ord.tipoServico.ifBlank { "Serviço" })
                                                            }
                                                            withStyle(
                                                                SpanStyle(
                                                                    color = palette.textMuted,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            ) {
                                                                append(" • OS #${ord.numeroOrdem}")
                                                            }
                                                        },
                                                        fontSize = 11.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = LaudoSnapshotHelper.resolveOrdemDateDisplay(ord),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.textMuted,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                                // Linha 2: Atividade específica
                                                Text(
                                                    text = atividadeLabel,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 17.sp,
                                                    color = palette.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(1.dp))
                                                // Linha 3: TAG - Marca Capacidade • Ambiente (sem palavra BTU, próximo da atividade)
                                                Text(
                                                    text = equipAmbienteLine,
                                                    fontSize = 12.sp,
                                                    lineHeight = 16.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            // Etapa 3: Lista de Produtos + Botão para abrir Dialog de cadastro
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(modifier = Modifier.weight(1f)) {
                                                OrcamentoCardHeader(
                                                    title = "Produtos Utilizados (${laudoProdutosList.size})",
                                                    icon = Icons.Default.CleaningServices
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Cadastre os produtos químicos e higienizantes aplicados nos equipamentos durante o atendimento.",
                                            fontSize = 12.sp,
                                            color = palette.textMuted
                                        )
                                        Button(
                                            onClick = {
                                                editingProdutoId = null
                                                prodNomeComercial = ""
                                                prodFabricante = ""
                                                prodFinalidade = ""
                                                prodObservacoes = ""
                                                showLaudoProdutoDialog = true
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("laudo_adicionar_produto_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Adicionar Produto",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (laudoProdutosList.isEmpty()) {
                                item {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Science,
                                                contentDescription = null,
                                                tint = palette.textSubtle,
                                                modifier = Modifier.size(30.dp)
                                            )
                                            Text(
                                                text = "Nenhum produto adicionado ainda.",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "Toque em \"Adicionar Produto\" para cadastrar um ou mais produtos utilizados na higienização.",
                                                fontSize = 12.sp,
                                                color = palette.textMuted,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(laudoProdutosList.size, key = { idx -> laudoProdutosList[idx].id }) { idx ->
                                    val prod = laudoProdutosList[idx]
                                    LaudoProdutoItemCard(
                                        produto = prod,
                                        index = idx,
                                        onEdit = {
                                            editingProdutoId = prod.id
                                            prodNomeComercial = prod.nomeComercial
                                            prodFabricante = prod.fabricante
                                            prodFinalidade = prod.finalidade
                                            prodObservacoes = prod.observacoes
                                            showLaudoProdutoDialog = true
                                        },
                                        onRemove = {
                                            if (editingProdutoId == prod.id) editingProdutoId = null
                                            laudoProdutosList.removeAt(idx)
                                        }
                                    )
                                }
                            }
                        }

                        4 -> {
                            // Etapa 4: Procedimentos (métodos, observações, recomendações) com bordas adaptativas
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OrcamentoCardHeader(title = "Procedimentos Técnicos", icon = Icons.Default.Description)

                                        OutlinedTextField(
                                            value = laudoMetodos,
                                            onValueChange = { laudoMetodos = it },
                                            label = { Text("Métodos e Procedimentos Executados *") },
                                            placeholder = { Text("Descreva as etapas mecânicas e químicas aplicadas...", color = palette.textSubtle) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("laudo_metodos_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            minLines = 4,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = palette.border
                                            )
                                        )

                                        Text("Inserir procedimento padrão:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textMuted)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                "Desenergização elétrica, remoção e lavagem dos filtros, turbina e carenagem.",
                                                "Limpeza química da serpentina evaporadora, bandeja e desobstrução da linha de dreno.",
                                                "Aplicação de agente sanitizante bactericida e fungicida, seguida de testes operacionais."
                                            ).forEach { snippet ->
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            laudoMetodos = if (laudoMetodos.isBlank()) snippet else "$laudoMetodos\n$snippet"
                                                        },
                                                    color = palette.nestedSurface,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, palette.border)
                                                ) {
                                                    Text(
                                                        text = "+ $snippet",
                                                        fontSize = 11.5.sp,
                                                        color = palette.textBody,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = palette.track)

                                        OutlinedTextField(
                                            value = laudoObservacoes,
                                            onValueChange = { laudoObservacoes = it },
                                            label = { Text("Observações Técnicas") },
                                            placeholder = { Text("Condições encontradas nos equipamentos, isolamentos, drenos...", color = palette.textSubtle) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("laudo_observacoes_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            minLines = 3,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = palette.border
                                            )
                                        )

                                        OutlinedTextField(
                                            value = laudoRecomendacoes,
                                            onValueChange = { laudoRecomendacoes = it },
                                            label = { Text("Recomendações") },
                                            placeholder = { Text("Periodicidade recomendada, troca de filtros, cuidados operacionais...", color = palette.textSubtle) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("laudo_recomendacoes_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            minLines = 3,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = palette.border
                                            )
                                        )

                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                "Higienização semestral",
                                                "Limpeza mensal de filtros"
                                            ).forEach { rec ->
                                                Surface(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            val full = when (rec) {
                                                                "Higienização semestral" -> "Recomenda-se nova higienização completa a cada 6 meses."
                                                                else -> "Realizar limpeza preventiva dos filtros de ar mensalmente."
                                                            }
                                                            laudoRecomendacoes = if (laudoRecomendacoes.isBlank()) full else "$laudoRecomendacoes\n$full"
                                                        },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = palette.nestedSurface,
                                                    border = BorderStroke(1.dp, palette.border)
                                                ) {
                                                    Text(
                                                        text = "+ $rec",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.textSecondary,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // Etapa 5: Revisão e Emissão em 4 containers separados
                            // 1º Container: Identificação
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OrcamentoCardHeader(title = "Identificação", icon = Icons.Default.Description)
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Laudo Nº #$laudoNumero • Tipo: Higienização", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                            Text("Cliente: ${laudoSelectedCliente?.nome.orEmpty()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                            Text("Técnico: ${laudoSelectedTecnico?.nome ?: "Não informado"}", fontSize = 12.5.sp, color = palette.textBody)
                                            Text("Período: ${LaudoSnapshotHelper.formatPeriodoLabel(laudoPeriodoInicio, laudoPeriodoFim)}", fontSize = 12.5.sp, color = palette.textBody)
                                            Text("Data de emissão: $laudoDataEmissao", fontSize = 12.5.sp, color = palette.textBody)
                                            Text(
                                                text = "Quantidade de equipamentos: ${derivedEquipamentosSnap.size}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            // 2º Container: Ordens Concluídas
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OrcamentoCardHeader(
                                            title = "Ordens Concluídas (${selectedLiveOrdens.size})",
                                            icon = Icons.Default.AssignmentTurnedIn
                                        )
                                        if (selectedLiveOrdens.isEmpty()) {
                                            Text(
                                                text = "Nenhuma ordem selecionada.",
                                                fontSize = 12.5.sp,
                                                color = palette.textMuted
                                            )
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                selectedLiveOrdens.forEach { ord ->
                                                    val eq = equipamentos.find { it.id == ord.equipamentoId }
                                                    val amb = eq?.let { e -> ambientes.find { it.id == e.ambienteId } }
                                                    val isPrev = ord.tipoServico.contains("Preventiva", ignoreCase = true)
                                                    val isCorr = ord.tipoServico.contains("Corretiva", ignoreCase = true)
                                                    val stripeColor = when {
                                                        isPrev -> MaterialTheme.colorScheme.primary
                                                        isCorr -> palette.orangeAccent
                                                        else -> palette.textMuted
                                                    }
                                                    val atividadeDesc = ord.atividadeEspecifica.ifBlank {
                                                        ord.descricaoResumida.ifBlank { ord.tipoServico.ifBlank { "Serviço executado" } }
                                                    }
                                                    val eqCore = if (eq != null) {
                                                        val tagPart = eq.tag.ifBlank { "S/TAG" }
                                                        val marcaCap = listOfNotNull(
                                                            eq.marca.takeIf { it.isNotBlank() },
                                                            eq.capacidadeBtu.takeIf { it > 0 }?.toString()
                                                        ).joinToString(" ")
                                                        if (marcaCap.isNotBlank()) "$tagPart - $marcaCap" else tagPart
                                                    } else {
                                                        "Sem equipamento"
                                                    }
                                                    val ambDesc = amb?.nome?.takeIf { it.isNotBlank() } ?: "Sem ambiente"

                                                    Surface(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = palette.nestedSurface,
                                                        border = BorderStroke(1.dp, palette.border)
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
                                                                    .background(stripeColor)
                                                            )
                                                            Column(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Text(
                                                                        text = buildAnnotatedString {
                                                                            withStyle(SpanStyle(color = stripeColor, fontWeight = FontWeight.Bold)) {
                                                                                append(ord.tipoServico.ifBlank { "Serviço" })
                                                                            }
                                                                            withStyle(SpanStyle(color = palette.textMuted, fontWeight = FontWeight.SemiBold)) {
                                                                                append(" • OS #${ord.numeroOrdem}")
                                                                            }
                                                                        },
                                                                        fontSize = 11.sp,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(8.dp))
                                                                    Text(
                                                                        text = LaudoSnapshotHelper.resolveOrdemDateDisplay(ord),
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = palette.textMuted,
                                                                        maxLines = 1,
                                                                        softWrap = false
                                                                    )
                                                                }
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(
                                                                    text = atividadeDesc,
                                                                    fontSize = 12.5.sp,
                                                                    lineHeight = 16.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.textPrimary,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Spacer(modifier = Modifier.height(1.dp))
                                                                Text(
                                                                    text = "$eqCore • $ambDesc",
                                                                    fontSize = 11.5.sp,
                                                                    lineHeight = 15.sp,
                                                                    color = palette.textSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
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

                            // 3º Container: Produtos
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OrcamentoCardHeader(
                                            title = "Produtos (${laudoProdutosList.size})",
                                            icon = Icons.Default.CleaningServices
                                        )
                                        if (laudoProdutosList.isEmpty()) {
                                            Text(
                                                text = "Nenhum produto adicionado.",
                                                fontSize = 12.5.sp,
                                                color = palette.textMuted
                                            )
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                laudoProdutosList.forEach { prod ->
                                                    Surface(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = palette.nestedSurface,
                                                        border = BorderStroke(1.dp, palette.border)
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
                                                                    .background(Color(0xFF0EA5E9))
                                                            )
                                                            Column(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Text(
                                                                        text = prod.nomeComercial,
                                                                        fontSize = 13.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = palette.textPrimary,
                                                                        modifier = Modifier.weight(1f),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    if (prod.fabricante.isNotBlank()) {
                                                                        Text(
                                                                            text = prod.fabricante,
                                                                            fontSize = 11.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = palette.textMuted
                                                                        )
                                                                    }
                                                                }
                                                                if (prod.finalidade.isNotBlank()) {
                                                                    Text(
                                                                        text = prod.finalidade,
                                                                        fontSize = 12.sp,
                                                                        color = palette.textBody
                                                                    )
                                                                }
                                                                if (prod.observacoes.isNotBlank()) {
                                                                    Text(
                                                                        text = "Obs.: ${prod.observacoes}",
                                                                        fontSize = 11.sp,
                                                                        color = palette.textMuted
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

                            // 4º Container: Procedimentos
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OrcamentoCardHeader(title = "Procedimentos", icon = Icons.Default.ListAlt)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = laudoMetodos.ifBlank { "Não informado" },
                                                fontSize = 12.5.sp,
                                                color = palette.textBody
                                            )
                                            if (laudoObservacoes.isNotBlank()) {
                                                Text(
                                                    text = "Obs.: $laudoObservacoes",
                                                    fontSize = 12.sp,
                                                    color = palette.textSecondary
                                                )
                                            }
                                            if (laudoRecomendacoes.isNotBlank()) {
                                                Text(
                                                    text = "Recomendações: $laudoRecomendacoes",
                                                    fontSize = 12.sp,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 5º Container: Assinaturas do Técnico e do Cliente
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, palette.border),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OrcamentoCardHeader(title = "Assinaturas", icon = Icons.Default.Draw)

                                        val tecSavedSig = laudoSelectedTecnico?.assinaturaDigital.orEmpty()
                                        if (tecSavedSig.isNotBlank() && laudoAssinaturaTecnico != tecSavedSig) {
                                            Surface(
                                                onClick = {
                                                    laudoAssinaturaTecnico = tecSavedSig
                                                    showLaudoTecSigPad = false
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = palette.iceBlueBg,
                                                border = BorderStroke(1.dp, palette.iceBlueBorder),
                                                modifier = Modifier.testTag("laudo_usar_assinatura_tecnico_btn")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AutoFixHigh,
                                                        contentDescription = null,
                                                        tint = palette.iceBlueText,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Usar assinatura cadastrada do técnico",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.iceBlueText
                                                    )
                                                }
                                            }
                                        }

                                        val tecPreviewBmp = remember(laudoAssinaturaTecnico) {
                                            laudoAssinaturaTecnico.takeIf { it.isNotBlank() }?.let { ReportUtils.base64ToBitmap(it) }
                                        }
                                        if (!showLaudoTecSigPad && tecPreviewBmp != null) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Assinatura do Técnico",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            laudoAssinaturaTecnico = ""
                                                            showLaudoTecSigPad = true
                                                        },
                                                        modifier = Modifier.testTag("laudo_redefinir_assinatura_tecnico")
                                                    ) {
                                                        Text("Limpar / Assinar novamente", fontSize = 11.5.sp)
                                                    }
                                                }
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(140.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(1.5.dp, palette.border)
                                                ) {
                                                    Image(
                                                        bitmap = tecPreviewBmp.asImageBitmap(),
                                                        contentDescription = "Assinatura do Técnico",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(8.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            SignaturePad(
                                                heightDp = 150,
                                                labelText = "Assinatura do Técnico",
                                                onClear = { laudoAssinaturaTecnico = "" },
                                                onSignatureCaptured = { laudoAssinaturaTecnico = it },
                                                modifier = Modifier.testTag("laudo_assinatura_tecnico_pad")
                                            )
                                        }

                                        if (laudoAssinaturaTecnico.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.successText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Assinatura do técnico capturada",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.successText
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = palette.track)

                                        val cliPreviewBmp = remember(laudoAssinaturaCliente) {
                                            laudoAssinaturaCliente.takeIf { it.isNotBlank() }?.let { ReportUtils.base64ToBitmap(it) }
                                        }
                                        if (!showLaudoCliSigPad && cliPreviewBmp != null) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Assinatura do Cliente",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            laudoAssinaturaCliente = ""
                                                            showLaudoCliSigPad = true
                                                        },
                                                        modifier = Modifier.testTag("laudo_redefinir_assinatura_cliente")
                                                    ) {
                                                        Text("Limpar / Assinar novamente", fontSize = 11.5.sp)
                                                    }
                                                }
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(140.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(1.5.dp, palette.border)
                                                ) {
                                                    Image(
                                                        bitmap = cliPreviewBmp.asImageBitmap(),
                                                        contentDescription = "Assinatura do Cliente",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(8.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            SignaturePad(
                                                heightDp = 150,
                                                labelText = "Assinatura do Cliente",
                                                onClear = { laudoAssinaturaCliente = "" },
                                                onSignatureCaptured = { laudoAssinaturaCliente = it },
                                                modifier = Modifier.testTag("laudo_assinatura_cliente_pad")
                                            )
                                        }

                                        if (laudoAssinaturaCliente.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.successText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Assinatura do cliente capturada",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.successText
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Botão Salvar como Rascunho
                            item {
                                Surface(
                                    onClick = { buildAndSaveLaudo(statusToSave = "Rascunho", generateAndSharePdf = false) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("laudo_salvar_rascunho_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.track,
                                    border = BorderStroke(1.dp, palette.borderStrong)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(palette.iconButtonBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.BookmarkBorder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Salvar como Rascunho",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LaudoBottomBar(
                    step = laudoStep,
                    ordensCount = selectedLiveOrdens.size,
                    equipamentosCount = derivedEquipamentosSnap.size,
                    produtosCount = laudoProdutosList.size,
                    onBackOrCancel = {
                        if (laudoStep > 1) {
                            laudoStep--
                        } else {
                            isAddingNewLaudo = false
                            laudoToEdit = null
                        }
                    },
                    onNextOrEmit = {
                        if (laudoStep < 5) {
                            advanceLaudoStep()
                        } else {
                            pendingLaudoPdfAction = { options ->
                                buildAndSaveLaudo(
                                    statusToSave = "Emitido",
                                    generateAndSharePdf = true,
                                    exportOptions = options
                                )
                            }
                        }
                    }
                )
            }
        } else if (isAddingNewServico || servicoToEdit != null) {
            // --- SERVICES FORM ---
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    },
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Preencha as informações do serviço realizado para inserção rápida nos orçamentos.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedTextField(
                    value = servDescricao,
                    onValueChange = { servDescricao = it },
                    label = { Text("Serviço realizado") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = servValor,
                    onValueChange = { servValor = it },
                    label = { Text("Valor Sugerido (R$)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Button(
                    onClick = {
                        val valD = servValor.replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (servDescricao.isBlank() || valD <= 0) {
                            Toast.makeText(context, "Insira dados válidos!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val service = ServicoRealizado(
                            id = servicoToEdit?.id ?: generateRandomId(),
                            descricao = servDescricao.trim(),
                            valor = valD,
                            tempoEstimado = ""
                        )
                        viewModel.salvarServicoRealizado(service)
                        Toast.makeText(context, "Serviço cadastrado com sucesso!", Toast.LENGTH_SHORT).show()
                        isAddingNewServico = false
                        servicoToEdit = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Salvar Serviço", fontWeight = FontWeight.Bold)
                }
            }
        } else if (activeDocumentSection == null) {
            // --- CENTRAL DE DOCUMENTOS (HUB 2x2) ---
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
            ) {
                CentralDocumentosHubGrid(
                    orcamentosCount = orcamentos.size,
                    laudosCount = laudos.size,
                    onOpenOrcamentos = {
                        activeDocumentSection = "orcamentos"
                    },
                    onOpenLaudos = {
                        showLaudoSpeedDial = false
                        activeDocumentSection = "laudos"
                    },
                    onOpenPmoc = onNavigateToPmoc
                )
            }
        } else if (activeDocumentSection == "laudos") {
            // --- TELA DE LAUDOS (COM BOTÃO FLUTUANTE SPEED DIAL) ---
            val filteredLaudos = remember(laudos, laudoSearchQuery, clientes) {
                laudos.filter { l ->
                    if (laudoSearchQuery.isBlank()) return@filter true
                    val q = laudoSearchQuery.trim()
                    val cliFallback = clientes.find { it.id == l.clienteId }
                    val resolvedCli = LaudoSnapshotHelper.decodeCliente(l, cliFallback).nome
                    l.numeroLaudo.contains(q, true) ||
                        l.tipo.contains(q, true) ||
                        l.status.contains(q, true) ||
                        l.dataEmissao.contains(q, true) ||
                        resolvedCli.contains(q, true)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(paddingValues),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    TextField(
                        value = laudoSearchQuery,
                        onValueChange = { laudoSearchQuery = it },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        placeholder = {
                            Text(
                                "Buscar por laudo...",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .border(1.dp, palette.border, RoundedCornerShape(25.dp))
                            .testTag("laudo_search_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        shape = RoundedCornerShape(25.dp),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        trailingIcon = {
                            if (laudoSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { laudoSearchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpar",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Histórico de Laudos Gerados",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${filteredLaudos.size} ${if (filteredLaudos.size == 1) "registro" else "registros"}",
                            fontSize = 12.sp,
                            color = palette.textMuted
                        )
                    }
                }

                if (filteredLaudos.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(52.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                )
                                Text(
                                    text = "Nenhum laudo de higienização encontrado.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredLaudos, key = { it.id }) { ld ->
                        val cliFallback = clientes.find { it.id == ld.clienteId }
                        val cliNomeResolved = LaudoSnapshotHelper.decodeCliente(ld, cliFallback).nome
                        val equipsCount = LaudoSnapshotHelper.decodeEquipamentos(ld.equipamentosJson).size
                            .takeIf { it > 0 } ?: ld.quantidadeEquipamentos

                        LaudoHistoricoCard(
                            laudo = ld,
                            clienteNomeResolved = cliNomeResolved,
                            equipamentosCountResolved = equipsCount,
                            onClick = { selectedLaudoForDetails = ld }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        } else {
            // --- TELA DE ORÇAMENTOS ---
            val searchContainerColor = if (palette.isDark) MaterialTheme.colorScheme.surface else Color.White
            val searchBorderColor = if (palette.isDark) palette.border else Color(0xFFD8E0EA)

            Column(
                modifier = innerPadding
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Barra de pesquisa branca com borda fina cinza clara
                TextField(
                    value = orcamentoSearchQuery,
                    onValueChange = { orcamentoSearchQuery = it },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    placeholder = {
                        Text(
                            "Pesquisar orçamentos...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, searchBorderColor, RoundedCornerShape(24.dp))
                        .testTag("orcamentos_search_field"),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = searchContainerColor,
                        unfocusedContainerColor = searchContainerColor,
                        disabledContainerColor = searchContainerColor,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    trailingIcon = {
                        if (orcamentoSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { orcamentoSearchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )

                val filteredOrcamentos = orcamentos.filter { orc ->
                    val cli = OrcamentoAvulsoHelper.resolveCliente(orc, clientes)
                    orc.numeroOrcamento.contains(orcamentoSearchQuery, true) ||
                        (cli?.nome?.contains(orcamentoSearchQuery, true) == true)
                }

                if (filteredOrcamentos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            )
                            Text(
                                "Nenhum orçamento encontrado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(filteredOrcamentos) { orc ->
                            val isAvulsoOrc = OrcamentoAvulsoHelper.isAvulso(orc)
                            val cli = OrcamentoAvulsoHelper.resolveCliente(orc, clientes)
                            val eq = OrcamentoAvulsoHelper.resolveEquipamento(orc, equipamentos)
                            val amb = OrcamentoAvulsoHelper.resolveAmbiente(orc, eq, ambientes)

                            val metaLine = buildList {
                                if (eq != null) {
                                    val eqDesc = buildList {
                                        if (eq.tag.isNotBlank()) add(eq.tag)
                                        if (eq.marca.isNotBlank()) add(eq.marca)
                                        if (eq.capacidadeBtu > 0) add("${eq.capacidadeBtu} BTUs")
                                    }.joinToString(" • ")
                                    if (eqDesc.isNotBlank()) add("Máquina: $eqDesc")
                                }
                                if (amb != null && amb.nome.isNotBlank()) {
                                    add("Ambiente: ${amb.nome}")
                                }
                            }.joinToString(" • ")

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedOrcamentoForDetails = orc }
                                    .testTag("orcamento_item_card_${orc.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, palette.border),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f).padding(end = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Orçamento #${orc.numeroOrcamento}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isAvulsoOrc) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Avulso",
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }

                                        val badgeColor = when (orc.status) {
                                            "Aprovado" -> palette.successText
                                            "Rejeitado" -> palette.dangerText
                                            else -> palette.warningText
                                        }
                                        val badgeBg = when (orc.status) {
                                            "Aprovado" -> palette.successBg
                                            "Rejeitado" -> palette.dangerBg
                                            else -> palette.warningBg
                                        }
                                        Surface(
                                            color = badgeBg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = orc.status,
                                                color = badgeColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Cliente: ${cli?.nome ?: "Cliente Excluído"}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            text = metaLine,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "Total:",
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = String.format("R$ %.2f", orc.valorTotal),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { orcamentoForPdfSelector = orc },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("orcamento_share_pdf_${orc.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Gerar e Compartilhar PDF",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(19.dp)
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

        if (showLaudosSpeedDialFab) {
            LaudoSpeedDialOverlay(
                expanded = showLaudoSpeedDial,
                onExpandedChange = { showLaudoSpeedDial = it },
                onSelectHigienizacao = {
                    if (!viewModel.premiumAtivo.value && laudos.size >= 1) {
                        viewModel.triggerLimitation("Limite do Plano FREE! Você atingiu o limite máximo de 1 laudo técnico permitido no plano gratuito. Faça upgrade para o plano PREMIUM para emitir laudos ilimitados.")
                    } else {
                        resetLaudoForm()
                        isAddingNewLaudo = true
                    }
                }
            )
        }
    }
    }

    if (showEditOrcNumeroDialog) {
        AlertDialog(
            onDismissRequest = { showEditOrcNumeroDialog = false },
            title = {
                Text(
                    text = "Personalizar Número",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Digite o número do orçamento desejado:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = tempOrcNumero,
                        onValueChange = { tempOrcNumero = it },
                        placeholder = { Text("Ex: 12345") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempOrcNumero.isNotBlank()) {
                            orcNumero = tempOrcNumero.trim()
                        }
                        showEditOrcNumeroDialog = false
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditOrcNumeroDialog = false }
                ) {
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
    color: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp)
            .background(color.copy(alpha = 0.08f), shape = RoundedCornerShape(8.dp))
            .border(1.dp, color.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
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

data class PaletteOption(
    val name: String,
    val primary: String,
    val accent: String,
    val secondary: String
)

@Composable
fun CompactOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onFocusChanged: ((Boolean) -> Unit)? = null
) {
    val palette = rememberLaudoScreenPalette()
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = if (isFocused) MaterialTheme.colorScheme.primary else palette.border
    val borderWidth = if (isFocused) 1.5.dp else 1.dp

    Row(
        modifier = modifier
            .height(48.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = palette.textSubtle
                )
            }
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = keyboardOptions,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged {
                        isFocused = it.isFocused
                        onFocusChanged?.invoke(it.isFocused)
                    }
            )
        }
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(4.dp))
            trailingIcon()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdemFromOrcamentoForm(
    orc: com.priorizedev.brizza.data.model.Orcamento,
    cli: com.priorizedev.brizza.data.model.Cliente?,
    eq: com.priorizedev.brizza.data.model.Equipamento?,
    tecnicos: List<com.priorizedev.brizza.data.model.Tecnico>,
    viewModel: com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel,
    paddingValues: PaddingValues,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val context = LocalContext.current

    val isAvulso = OrcamentoAvulsoHelper.isAvulso(orc) ||
        cli?.id.isNullOrBlank() ||
        cli?.id?.startsWith("AVULSO_") == true ||
        cli?.documento?.startsWith("AVULSO_") == true ||
        cli?.documento?.isBlank() == true

    // General OS States
    var osTecnicoSelected by remember { mutableStateOf<com.priorizedev.brizza.data.model.Tecnico?>(tecnicos.firstOrNull()) }
    var showTecnicoDropdown by remember { mutableStateOf(false) }

    var osTipoServico by remember { mutableStateOf("Corretiva") }
    var osPrioridade by remember { mutableStateOf("Média") }
    var osDataAgendada by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }
    var osValor by remember { mutableStateOf(String.format("%.2f", orc.valorTotal).replace('.', ',')) }

    // Prefill description from budget items
    val itemsList = remember {
        val list = mutableListOf<Triple<String, Int, Double>>()
        if (orc.itensSerialized.isNotBlank()) {
            orc.itensSerialized.split("|").forEach { line ->
                val parts = line.split(";")
                if (parts.size == 3) {
                    list.add(Triple(parts[0], parts[1].toIntOrNull() ?: 1, parts[2].toDoubleOrNull() ?: 0.0))
                }
            }
        }
        list
    }
    val itemsSummary = remember(itemsList) {
        itemsList.joinToString("\n") { "• ${it.second}x ${it.first} - R$ " + String.format("%.2f", it.third).replace('.', ',') }
    }
    val visibleObservacoes = remember(orc) { OrcamentoAvulsoHelper.getVisibleObservacoes(orc) }
    var osDescricao by remember {
        mutableStateOf(
            "Ordem de serviço gerada automaticamente do Orçamento #${orc.numeroOrcamento}.\n\nItens aprovados:\n$itemsSummary\n\nObservações: $visibleObservacoes"
        )
    }

    val ambientes by viewModel.ambientesState.collectAsStateWithLifecycle()
    val associatedAmbiente = remember(orc, eq, ambientes) {
        OrcamentoAvulsoHelper.resolveAmbiente(orc, eq, ambientes)
    }

    // Editable fields for AVULSO client to become standard permanent registered client
    var avulsoNome by remember { mutableStateOf(cli?.nome ?: "") }
    var avulsoDocumento by remember { mutableStateOf("") } // User enters CNPJ/CPF
    var avulsoTelefone by remember { mutableStateOf(cli?.telefone ?: "") }
    var avulsoEmail by remember { mutableStateOf(cli?.email ?: "") }
    var avulsoEndereco by remember { mutableStateOf(cli?.endereco ?: "") }

    // Additional fields for the new Ambiente to be created
    var avulsoAmbienteNome by remember(associatedAmbiente) {
        mutableStateOf(associatedAmbiente?.nome?.ifBlank { "Principal" } ?: "Principal")
    }

    // Additional fields for the new Equipamento to be created (prefilled)
    var avulsoEquipTag by remember { mutableStateOf(eq?.tag?.ifBlank { "AC-01" } ?: "AC-01") }
    var avulsoEquipMarca by remember { mutableStateOf(eq?.marca ?: "") }
    var avulsoEquipBtu by remember { mutableStateOf(eq?.capacidadeBtu?.takeIf { it > 0 }?.toString() ?: "12000") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            // 1. WARNING/SUMMARY BANNER CARD (Avisar que serão criados, resumir o que será criado)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isAvulso) {
                        Text(
                            text = "Aviso de criação automática",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Como esse orçamento foi realizado a partir de um cliente avulso, serão criados os itens abaixo:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("•", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = buildAnnotatedString {
                                    append("Cliente ")
                                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append(avulsoNome)
                                    }
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("•", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = buildAnnotatedString {
                                    append("Ambiente ")
                                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append(avulsoAmbienteNome)
                                    }
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("•", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = buildAnnotatedString {
                                    append("Equipamento: ")
                                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append("$avulsoEquipMarca $avulsoEquipBtu BTU/h")
                                    }
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("•", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Ordem de serviço vinculada a esse equipamento.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "Nova ordem de serviço vinculada ao cliente \"${cli?.nome ?: ""}\" e equipamento \"${eq?.tag ?: ""}\" será criada automaticamente ao clicar em Gerar O.S",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. NEW CLIENT/EQUIPMENT PERMANENT FIELDS IF AVULSO
        if (isAvulso) {
            item {
                Text(
                    text = "Dados do Cliente Permanente",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("Nome Completo / Razão Social *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = avulsoNome,
                                onValueChange = { avulsoNome = it },
                                placeholder = "Nome do cliente",
                                leadingIcon = Icons.Default.Person,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("CPF / CNPJ *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = avulsoDocumento,
                                onValueChange = { avulsoDocumento = it },
                                placeholder = "Digite o documento definitivo",
                                leadingIcon = Icons.Default.Badge,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("Telefone", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = avulsoTelefone,
                                onValueChange = { avulsoTelefone = it },
                                placeholder = "Telefone de contato",
                                leadingIcon = Icons.Default.Phone,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("E-mail", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = avulsoEmail,
                                onValueChange = { avulsoEmail = it },
                                placeholder = "E-mail de contato",
                                leadingIcon = Icons.Default.Email,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("Endereço Completo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = avulsoEndereco,
                                onValueChange = { avulsoEndereco = it },
                                placeholder = "Endereço completo",
                                leadingIcon = Icons.Default.Home,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Ambiente & Equipamento Permanente",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("Nome do Ambiente *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = avulsoAmbienteNome,
                                onValueChange = { avulsoAmbienteNome = it },
                                placeholder = "Ex: Escritório, Sala Principal",
                                leadingIcon = Icons.Default.HomeWork,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tag Identificadora *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                CompactOutlinedTextField(
                                    value = avulsoEquipTag,
                                    onValueChange = { avulsoEquipTag = it },
                                    placeholder = "Ex: AC-01",
                                    leadingIcon = Icons.Default.Label,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Marca *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                CompactOutlinedTextField(
                                    value = avulsoEquipMarca,
                                    onValueChange = { avulsoEquipMarca = it },
                                    placeholder = "Ex: Consul, LG",
                                    leadingIcon = Icons.Default.AcUnit,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Column {
                            Text("Capacidade (BTUs) *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = avulsoEquipBtu,
                                onValueChange = { avulsoEquipBtu = it },
                                placeholder = "Ex: 12000",
                                leadingIcon = Icons.Default.OfflineBolt,
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    }
                }
            }
        }

        // 3. DADOS DE ORDEM DE SERVIÇO GENERAL FIELDS
        item {
            Text(
                text = "Dados da Nova Ordem de Serviço",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Técnico Selection Dropdown
                    Column {
                        Text("Técnico Responsável *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .clickable { showTecnicoDropdown = true }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(imageVector = Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = osTecnicoSelected?.nome ?: "Sem Técnico (Não atribuído)",
                                        fontSize = 13.sp,
                                        color = if (osTecnicoSelected != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                }
                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            DropdownMenu(
                                expanded = showTecnicoDropdown,
                                onDismissRequest = { showTecnicoDropdown = false },
                                modifier = Modifier.fillMaxWidth(0.9f)
                            ) {
                                if (tecnicos.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Nenhum técnico cadastrado (Atribuição pendente)", fontSize = 13.sp) },
                                        onClick = {
                                            osTecnicoSelected = null
                                            showTecnicoDropdown = false
                                        }
                                    )
                                } else {
                                    tecnicos.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text(t.nome, fontSize = 13.sp) },
                                            onClick = {
                                                osTecnicoSelected = t
                                                showTecnicoDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tipo de serviço Selection
                    Column {
                        Text("Tipo de Serviço *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val types = listOf("Corretiva", "Preventiva", "Instalação", "Orçamento")
                            types.forEach { t ->
                                val isSelected = osTipoServico == t
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .border(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                        .clickable { osTipoServico = t }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = t,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Prioridade Selection
                    Column {
                        Text("Prioridade *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val priorities = listOf("Baixa", "Média", "Alta")
                            priorities.forEach { p ->
                                val isSelected = osPrioridade == p
                                val color = when (p) {
                                    "Baixa" -> Color(0xFF047857)
                                    "Alta" -> Color(0xFF991B1B)
                                    else -> Color(0xFFF59E0B)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) color else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .border(1.dp, if (isSelected) color else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                        .clickable { osPrioridade = p }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = p,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Data Agendada & Valor do Serviço
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Data de Agendamento *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        val calendar = Calendar.getInstance()
                                        android.app.DatePickerDialog(
                                            context,
                                            { _, year, month, dayOfMonth ->
                                                osDataAgendada = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                                            },
                                            calendar.get(Calendar.YEAR),
                                            calendar.get(Calendar.MONTH),
                                            calendar.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text(osDataAgendada, fontSize = 13.sp)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Valor do Serviço (R$)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactOutlinedTextField(
                                value = osValor,
                                onValueChange = { osValor = it },
                                placeholder = "0,00",
                                leadingIcon = Icons.Default.AttachMoney,
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    }

                    // Descrição / Detalhes da Ordem
                    Column {
                        Text("Descrição dos Serviços Realizados / Planejados", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = osDescricao,
                            onValueChange = { osDescricao = it },
                            placeholder = { Text("Detalhe as observações do serviço...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp)
                        )
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancelar", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        val osValorDouble = osValor.replace(',', '.').toDoubleOrNull() ?: orc.valorTotal

                        // Parse and serialize budget items to pieces for the O.S.
                        val pecasList = mutableListOf<com.priorizedev.brizza.data.model.Peca>()
                        if (orc.itensSerialized.isNotBlank()) {
                            orc.itensSerialized.split("|").forEach { line ->
                                val parts = line.split(";")
                                if (parts.size == 3) {
                                    val name = parts[0].trim()
                                    if (!name.contains("[Srv]")) {
                                        val cleanName = name.replace("[Pç] ", "").trim()
                                        val qty = parts[1].replace(",", ".").toDoubleOrNull() ?: 1.0
                                        val price = parts[2].replace(",", ".").toDoubleOrNull() ?: 0.0
                                        pecasList.add(
                                            com.priorizedev.brizza.data.model.Peca(
                                                id = com.priorizedev.brizza.data.model.generateRandomId(),
                                                nome = cleanName,
                                                marca = "",
                                                preco = price,
                                                detalhes = "Gerado do Orçamento #${orc.numeroOrcamento}",
                                                quantidade = qty
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        val serializedPecas = serializeSelectedPecas(pecasList)

                        if (isAvulso) {
                            if (avulsoNome.isBlank() || avulsoDocumento.isBlank()) {
                                android.widget.Toast.makeText(context, "Nome e CPF/CNPJ do cliente definitivo são obrigatórios!", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (avulsoAmbienteNome.isBlank()) {
                                android.widget.Toast.makeText(context, "Nome do ambiente é obrigatório!", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (avulsoEquipTag.isBlank() || avulsoEquipMarca.isBlank()) {
                                android.widget.Toast.makeText(context, "Tag e Marca do equipamento são obrigatórios!", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            // 1. Save new Client
                            val newClientId = com.priorizedev.brizza.data.model.generateRandomId()
                            val newCliente = com.priorizedev.brizza.data.model.Cliente(
                                id = newClientId,
                                nome = avulsoNome.trim(),
                                documento = avulsoDocumento.trim(),
                                telefone = avulsoTelefone.trim(),
                                email = avulsoEmail.trim(),
                                endereco = avulsoEndereco.trim(),
                                tipoPessoa = if (avulsoDocumento.length > 14) "Jurídica" else "Física"
                            )
                            viewModel.salvarCliente(newCliente)

                            // 2. Save new Ambiente
                            val newAmbienteId = com.priorizedev.brizza.data.model.generateRandomId()
                            val newAmbiente = com.priorizedev.brizza.data.model.Ambiente(
                                id = newAmbienteId,
                                clienteId = newClientId,
                                nome = avulsoAmbienteNome.trim(),
                                areaM2 = 12.0,
                                cargaTermicaBtu = avulsoEquipBtu.toIntOrNull() ?: 12000
                            )
                            viewModel.salvarAmbiente(newAmbiente)

                            // 3. Save new Equipamento
                            val newEquipId = com.priorizedev.brizza.data.model.generateRandomId()
                            val newEquip = com.priorizedev.brizza.data.model.Equipamento(
                                id = newEquipId,
                                clienteId = newClientId,
                                ambienteId = newAmbienteId,
                                tag = avulsoEquipTag.trim(),
                                marca = avulsoEquipMarca.trim(),
                                modelo = eq?.modelo ?: "Split",
                                tipo = eq?.tipo ?: "Split",
                                capacidadeBtu = avulsoEquipBtu.toIntOrNull() ?: 12000,
                                fluidoRefrigerante = eq?.fluidoRefrigerante ?: "R410A",
                                numeroSerie = eq?.numeroSerie ?: ""
                            )
                            viewModel.salvarEquipamento(newEquip)

                            // 4. Update budget to point to new client & equipment (strip avulso marker)
                            val updatedOrc = orc.copy(
                                clienteId = newClientId,
                                equipamentoId = newEquipId,
                                observacoes = OrcamentoAvulsoHelper.encodeObservacoes(
                                    OrcamentoAvulsoHelper.getVisibleObservacoes(orc),
                                    null
                                )
                            )
                            viewModel.salvarOrcamento(updatedOrc)

                            // 5. Create Ordem de Serviço
                            val osId = com.priorizedev.brizza.data.model.generateRandomId()
                            val newOs = com.priorizedev.brizza.data.model.OrdemServico(
                                id = osId,
                                clienteId = newClientId,
                                tecnicoId = osTecnicoSelected?.id ?: "",
                                equipamentoId = newEquipId,
                                tipoServico = osTipoServico,
                                dataAgendada = osDataAgendada,
                                descricao = osDescricao,
                                status = "Aberta",
                                valorServico = osValorDouble,
                                prioridade = osPrioridade,
                                descricaoResumida = "Gerada do Orçamento #${orc.numeroOrcamento}",
                                pecasTrocadas = serializedPecas
                            )
                            viewModel.salvarOrdemServico(newOs)

                            // 6. Delete old temporary client if it had a persisted ID
                            cli?.takeIf { it.id.isNotBlank() }?.let { oldCli ->
                                viewModel.excluirCliente(oldCli)
                            }

                        } else {
                            // Non-avulso: directly create Ordem de Serviço
                            val osId = com.priorizedev.brizza.data.model.generateRandomId()
                            val newOs = com.priorizedev.brizza.data.model.OrdemServico(
                                id = osId,
                                clienteId = orc.clienteId,
                                tecnicoId = osTecnicoSelected?.id ?: "",
                                equipamentoId = orc.equipamentoId,
                                tipoServico = osTipoServico,
                                dataAgendada = osDataAgendada,
                                descricao = osDescricao,
                                status = "Aberta",
                                valorServico = osValorDouble,
                                prioridade = osPrioridade,
                                descricaoResumida = "Gerada do Orçamento #${orc.numeroOrcamento}",
                                pecasTrocadas = serializedPecas
                            )
                            viewModel.salvarOrdemServico(newOs)
                        }

                        android.widget.Toast.makeText(context, "Ordem de Serviço gerada com sucesso!", android.widget.Toast.LENGTH_LONG).show()
                        onSuccess()
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gerar Ordem", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
