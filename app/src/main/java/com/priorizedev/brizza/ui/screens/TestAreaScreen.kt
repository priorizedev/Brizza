package com.priorizedev.brizza.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import com.priorizedev.brizza.ui.components.PrimeirosPassosModal
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.priorizedev.brizza.data.api.ExtractedEquipment
import com.priorizedev.brizza.data.api.GeminiClient
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.util.AcLabelData
import com.priorizedev.brizza.util.AcLabelParser
import com.priorizedev.brizza.util.ReportUtils
import android.widget.Toast
import java.util.Locale
import kotlinx.coroutines.launch

// Estrutura para os Bounding Boxes identificados pelo ML Kit no overlay
enum class HighlightType { MARCA, MODELO, OUTRO }

data class HighlightBox(
    val text: String,
    val type: HighlightType,
    val rect: android.graphics.Rect
)

// Amostras pré-definidas de etiquetas de Ar Condicionado
data class SampleAcLabel(
    val title: String,
    val brand: String,
    val btu: String,
    val rawText: String,
    val bitmap: Bitmap
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestAreaScreen(
    viewModel: com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel? = null,
    onBack: () -> Unit,
    onNavigateToClientes: ((String?) -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = false

    // Controle da Tela Limpa de Testes vs Subtelas ("SCANNER", "SEM_IA", "COM_IA", "SUPABASE", "PLANOS", "PDF", "QR_CODE")
    var activeSubScreen by remember { mutableStateOf<String?>(null) }

    when (activeSubScreen) {
        "SCANNER" -> {
            ScannerHubSubScreen(
                isDark = isDark,
                onBack = { activeSubScreen = null },
                onOpenScannerSemIa = { activeSubScreen = "SEM_IA" },
                onOpenScannerComIa = { activeSubScreen = "COM_IA" }
            )
        }
        "SEM_IA" -> {
            ScannerWorkspaceSubScreen(
                isDark = isDark,
                onBackToTestArea = { activeSubScreen = "SCANNER" }
            )
        }
        "COM_IA" -> {
            AiScannerWorkspaceSubScreen(
                isDark = isDark,
                onBackToTestArea = { activeSubScreen = "SCANNER" }
            )
        }
        "SUPABASE" -> {
            SupabaseTestSubScreen(
                isDark = isDark,
                viewModel = viewModel,
                onBack = { activeSubScreen = null }
            )
        }
        "PLANOS" -> {
            PlanosTestSubScreen(
                isDark = isDark,
                viewModel = viewModel,
                onBack = { activeSubScreen = null }
            )
        }
        "PDF" -> {
            PdfTemplatesSubScreen(
                isDark = isDark,
                viewModel = viewModel,
                onBack = { activeSubScreen = null }
            )
        }
        "QR_CODE" -> {
            QrCodeWorkspaceSubScreen(
                isDark = isDark,
                viewModel = viewModel,
                onBackToTestArea = { activeSubScreen = null }
            )
        }
        "PRIMEIROS_PASSOS" -> {
            PrimeirosPassosTestSubScreen(
                isDark = isDark,
                viewModel = viewModel,
                onBack = { activeSubScreen = null },
                onNavigateToClientes = onNavigateToClientes ?: { _ -> onBack() }
            )
        }
        "CLIENTE" -> {
            if (viewModel != null) {
                ClientPortalSandboxScreen(
                    viewModel = viewModel,
                    onBackToTestArea = { activeSubScreen = null }
                )
            } else {
                activeSubScreen = null
            }
        }
        "REPORTES_ERROS" -> {
            ErrorReportsSandboxSubScreen(
                isDark = isDark,
                viewModel = viewModel,
                onBack = { activeSubScreen = null }
            )
        }
        "CABECALHOS" -> {
            HeaderShowcaseSandboxScreen(
                isDark = isDark,
                onBack = { activeSubScreen = null }
            )
        }
        "AI_USAGE" -> {
            AiUsageSandboxSubScreen(
                isDark = isDark,
                viewModel = viewModel,
                onBack = { activeSubScreen = null }
            )
        }
        else -> {
            CleanTestAreaHomeScreen(
                isDark = isDark,
                onBack = onBack,
                onNavigateToArea = { area -> activeSubScreen = area }
            )
        }
    }
}

/**
 * TELA INICIAL DA ÁREA DE TESTES ORGANIZADA COM BOTÕES DE ACESSO
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanTestAreaHomeScreen(
    isDark: Boolean,
    onBack: () -> Unit,
    onNavigateToArea: (String) -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Área de Testes",
                applyStatusBarPadding = true,
                onBackClick = onBack,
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header explicativo
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Central de Experimentos Brizza",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Selecione uma área de teste abaixo para acessar suas ferramentas, diagnósticos e simulações:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // BOTÃO 1: SCANNER
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Scanner",
                    badge = "OCR & IA",
                    badgeColor = Color(0xFF0189FB),
                    description = "Leitor de etiquetas de ar condicionado via OCR Local e Inteligência Artificial Gemini Vision.",
                    icon = Icons.Default.QrCodeScanner,
                    iconColor = Color(0xFF0189FB),
                    onClick = { onNavigateToArea("SCANNER") }
                )
            }

            // BOTÃO 2: SUPABASE & SINCRONIZAÇÃO
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Supabase & Sincronização",
                    badge = "DATABASE & SYNC",
                    badgeColor = Color(0xFF10B981),
                    description = "Sincronização manual e automática com Supabase, diagnóstico de erros e geração de cadastros de teste.",
                    icon = Icons.Default.CloudSync,
                    iconColor = Color(0xFF10B981),
                    onClick = { onNavigateToArea("SUPABASE") }
                )
            }

            // BOTÃO 3: PLANOS
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Planos",
                    badge = "ASSINATURA",
                    badgeColor = Color(0xFF8B5CF6),
                    description = "Simulação de status de renovação ativa ou cancelada e verificação de limites do plano.",
                    icon = Icons.Default.Autorenew,
                    iconColor = Color(0xFF8B5CF6),
                    onClick = { onNavigateToArea("PLANOS") }
                )
            }

            // BOTÃO 4: MODELOS DE FICHA PDF
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Modelos de ficha PDF",
                    badge = "RELATÓRIOS",
                    badgeColor = Color(0xFF0189FB),
                    description = "Gerar e comparar modelos visuais alternativos de ficha técnica da O.S. (Tipos A, C, D e E).",
                    icon = Icons.Default.PictureAsPdf,
                    iconColor = Color(0xFF0189FB),
                    onClick = { onNavigateToArea("PDF") }
                )
            }

            // BOTÃO 5: QR CODE
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "QR code",
                    badge = "NOVO",
                    badgeColor = Color(0xFF0189FB),
                    description = "Gerar QR Code com ID do Supabase por cliente/equipamento, imprimir etiquetas e ler via câmera.",
                    icon = Icons.Default.QrCode2,
                    iconColor = Color(0xFF0189FB),
                    onClick = { onNavigateToArea("QR_CODE") }
                )
            }

            // BOTÃO 6: PRIMEIROS PASSOS (ONBOARDING)
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Primeiros Passos",
                    badge = "NOVO",
                    badgeColor = Color(0xFF0189FB),
                    description = "Testar o modal explicativo de como cadastrar primeiro cliente e equipamento, e redefinir o status de primeiro login.",
                    icon = Icons.Default.RocketLaunch,
                    iconColor = Color(0xFF0189FB),
                    onClick = { onNavigateToArea("PRIMEIROS_PASSOS") }
                )
            }

            // BOTÃO 7: PORTAL DO CLIENTE (SANDBOX)
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Portal do Cliente",
                    badge = "NOVO / SANDBOX",
                    badgeColor = Color(0xFF0189FB),
                    description = "Simulação do acesso exclusivo do cliente: login por CPF/código, dashboard, ambientes, equipamentos, relatórios PMOC e abertura de chamados.",
                    icon = Icons.Default.Person,
                    iconColor = Color(0xFF0189FB),
                    onClick = { onNavigateToArea("CLIENTE") }
                )
            }

            // BOTÃO 8: REPORTES DE ERROS & LOGS
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Reportes de Erros & Logs",
                    badge = "SUPORTE / LOGS",
                    badgeColor = Color(0xFFEF4444),
                    description = "Visualizar todas as requisições de reporte de erros enviadas pelos usuários, contagem de cadastros (clientes, máquinas, OS) e histórico de logs de uso.",
                    icon = Icons.Default.BugReport,
                    iconColor = Color(0xFFEF4444),
                    onClick = { onNavigateToArea("REPORTES_ERROS") }
                )
            }

            // BOTÃO 9: MODELOS DE CABEÇALHOS
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Modelos de Cabeçalhos",
                    badge = "UI / DESIGN",
                    badgeColor = Color(0xFF6366F1),
                    description = "Galeria interativa com 5 modelos modernos de cabeçalhos para avaliar o visual antes de aplicar no app.",
                    icon = Icons.Default.Palette,
                    iconColor = Color(0xFF6366F1),
                    onClick = { onNavigateToArea("CABECALHOS") }
                )
            }

            // BOTÃO 10: USO DA API DE IA & CUSTOS EM R$
            item {
                TestAreaNavigationCard(
                    isDark = isDark,
                    title = "Uso da API de IA & Custos",
                    badge = "API / R$",
                    badgeColor = Color(0xFF059669),
                    description = "Monitorar chamadas, tokens e valor estimado em Reais (R$) usados pela conta (salvo localmente no celular).",
                    icon = Icons.Default.QueryStats,
                    iconColor = Color(0xFF059669),
                    onClick = { onNavigateToArea("AI_USAGE") }
                )
            }
        }
    }
}

@Composable
fun TestAreaNavigationCard(
    isDark: Boolean,
    title: String,
    badge: String,
    badgeColor: Color,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
        ),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = iconColor.copy(alpha = if (isDark) 0.2f else 0.12f),
                shape = CircleShape,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = badgeColor.copy(alpha = if (isDark) 0.25f else 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = badge,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * SUBTELA 1: SCANNER HUB (Escolha entre Scanner sem IA e Scanner com IA)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerHubSubScreen(
    isDark: Boolean,
    onBack: () -> Unit,
    onOpenScannerSemIa: () -> Unit,
    onOpenScannerComIa: () -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Área do Scanner",
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenScannerSemIa() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFEBF5FF)
                    ),
                    border = BorderStroke(2.dp, Color(0xFF0189FB))
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xFF0189FB),
                            shape = CircleShape,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Scanner sem IA", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(color = Color(0xFF10B981), shape = RoundedCornerShape(4.dp)) {
                                    Text("100% LOCAL", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Leitor de etiquetas via OCR ML Kit local, destaques em caixa semi-transparente (Marca/Modelo) e validação técnica de regras.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF0189FB))
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenScannerComIa() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF1F1A30) else Color(0xFFF3E8FF)
                    ),
                    border = BorderStroke(2.dp, Color(0xFF8B5CF6))
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xFF8B5CF6),
                            shape = CircleShape,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Scanner com IA", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(color = Color(0xFF8B5CF6), shape = RoundedCornerShape(4.dp)) {
                                    Text("GEMINI VISION", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Extração com Inteligência Artificial Multimodal da API Gemini. Identifica automaticamente todas as especificações técnicas.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF8B5CF6))
                    }
                }
            }
        }
    }
}

/**
 * SUBTELA 2: SUPABASE (Geração e Teste de Sincronização)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupabaseTestSubScreen(
    isDark: Boolean,
    viewModel: com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isSeeding by remember { mutableStateOf(false) }
    var seedFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var isSyncingNow by remember { mutableStateOf(false) }

    val currentSyncState = viewModel?.syncState?.collectAsStateWithLifecycle()?.value ?: "Pronto"
    val lastSyncError = viewModel?.lastSyncError?.collectAsStateWithLifecycle()?.value

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Supabase & Sincronização",
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // CARD 1: SINCRONIZAÇÃO DE DADOS EM TEMPO REAL
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Sincronização com Nuvem",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Status: $currentSyncState",
                                        fontSize = 12.sp,
                                        color = when (currentSyncState) {
                                            "Sucesso" -> Color(0xFF10B981)
                                            "Erro" -> MaterialTheme.colorScheme.error
                                            "Sincronizando" -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (currentSyncState == "Sincronizando") {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when (currentSyncState) {
                                                "Sucesso" -> Color(0xFFECFDF5)
                                                "Erro" -> MaterialTheme.colorScheme.errorContainer
                                                else -> MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = currentSyncState.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (currentSyncState) {
                                            "Sucesso" -> Color(0xFF03543F)
                                            "Erro" -> MaterialTheme.colorScheme.onErrorContainer
                                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            text = "O app sincroniza automaticamente em plano de fundo. Você pode forçar o envio e recebimento imediato de dados abaixo.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )

                        Button(
                            onClick = {
                                if (viewModel != null && !isSyncingNow) {
                                    isSyncingNow = true
                                    viewModel.syncWithSupabase { success, msg ->
                                        isSyncingNow = false
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isSyncingNow && viewModel != null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Sincronizar Agora",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSyncingNow) "Sincronizando..." else "Sincronizar Manualmente Agora",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        // DETALHES DE ERRO
                        val syncErrText = lastSyncError
                        if (!syncErrText.isNullOrBlank() || currentSyncState == "Erro") {
                            val activeErrMessage = syncErrText ?: "Falha ao conectar com o Supabase."
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Detalhes do Erro",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )

                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                val clip = android.content.ClipData.newPlainText("Erro Supabase", activeErrMessage)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "Erro copiado!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copiar erro",
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = activeErrMessage,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CARD 2: GERAÇÃO DE DADOS DE TESTE NO SUPABASE
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFECFDF5)
                    ),
                    border = BorderStroke(1.5.dp, Color(0xFF10B981))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color(0xFF10B981),
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gerar Cadastros no Supabase", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Insere Cliente, Ambientes, Equipamentos Midea/Daikin e OS preventiva e sincroniza com a nuvem.",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (seedFeedbackMessage != null) {
                            Surface(
                                color = if (seedFeedbackMessage?.contains("Erro", ignoreCase = true) == true) Color(0xFFFEE2E2) else Color(0xFFDCFCE7),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = seedFeedbackMessage.orEmpty(),
                                    fontSize = 12.sp,
                                    color = if (seedFeedbackMessage?.contains("Erro", ignoreCase = true) == true) Color(0xFF991B1B) else Color(0xFF047857),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Button(
                            onClick = {
                                if (!isSeeding && viewModel != null) {
                                    isSeeding = true
                                    seedFeedbackMessage = "Cadastrando e sincronizando com o Supabase..."
                                    viewModel.seedTestDataWithSync { success, msg ->
                                        isSeeding = false
                                        seedFeedbackMessage = msg
                                    }
                                }
                            },
                            enabled = !isSeeding,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isSeeding) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sincronizando...", color = Color.White, fontSize = 13.sp)
                            } else {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Criar e Sincronizar Agora", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * SUBTELA 3: PLANOS (Simulação de Assinatura e Renovação)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanosTestSubScreen(
    isDark: Boolean,
    viewModel: com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentRenovacao by viewModel?.renovacaoAtiva?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Área de Testes: Planos",
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                    ),
                    border = BorderStroke(1.5.dp, Color(0xFF8B5CF6))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color(0xFF8B5CF6),
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Autorenew, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Simular Renovação do Plano", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Status atual: " + if (currentRenovacao) "SIM (Ativa)" else "NÃO (Cancelada)",
                                    fontSize = 12.sp,
                                    color = if (currentRenovacao) Color(0xFF10B981) else Color(0xFFEF4444),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel?.simularStatusRenovacao(true)
                                    Toast.makeText(context, "Renovação alterada para: SIM", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Definir: SIM", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    viewModel?.simularStatusRenovacao(false)
                                    Toast.makeText(context, "Renovação alterada para: NÃO (Cancelada)", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Definir: NÃO", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * SUBTELA 4: MODELOS DE FICHA PDF DA OS
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfTemplatesSubScreen(
    isDark: Boolean,
    viewModel: com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ordensServico: List<OrdemServico> = viewModel?.ordensServicoState?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val clientes: List<Cliente> = viewModel?.clientesState?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val tecnicos: List<Tecnico> = viewModel?.tecnicosState?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val equipamentos: List<Equipamento> = viewModel?.equipamentosState?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val ambientes: List<Ambiente> = viewModel?.ambientesState?.collectAsStateWithLifecycle()?.value ?: emptyList()

    val gerarPdfTeste: (String) -> Unit = { modelo ->
        try {
            val (os, cli) = if (ordensServico.isNotEmpty()) {
                val osReal = ordensServico.first()
                val cliReal = clientes.firstOrNull { it.id == osReal.clienteId } ?: Cliente(
                    id = osReal.clienteId,
                    nome = "Cliente Comercial Teste Ltda",
                    documento = "12.345.678/0001-90",
                    telefone = "(11) 99999-8888",
                    email = "contato@clienteteste.com.br",
                    endereco = "Av. Paulista, 1000 - Bela Vista"
                )
                Pair(osReal, cliReal)
            } else {
                val osDemo = OrdemServico(
                    id = "OS_DEMO_TESTE",
                    numeroOrdem = "OS-2026/099",
                    clienteId = "CLI_DEMO",
                    equipamentoId = "EQ_DEMO",
                    tecnicoId = "TEC_DEMO",
                    status = "Concluída",
                    prioridade = "Alta",
                    tipoServico = "Corretiva",
                    atividadeEspecifica = "Higienização Completa & Carga de Fluido R-410A",
                    descricao = "Aparelho apresentava baixo rendimento térmico e ruído no ventilador da condensadora.",
                    dataChamado = "10/10/2026 09:30",
                    dataAgendada = "10/10/2026 14:00",
                    dataCriacao = System.currentTimeMillis(),
                    valorServico = 350.0,
                    correnteEletrica = "4.8",
                    temperatura = "11.2",
                    pressaoGasAlta = "320",
                    pressaoGasBaixa = "118",
                    pecasTrocadas = "[{\"nome\":\"Capacitor 35uF 450V\",\"marca\":\"Epcos\",\"preco\":65.0,\"quantidade\":1},{\"nome\":\"Fluido Refrigerante R410A (kg)\",\"marca\":\"DuPont\",\"preco\":95.0,\"quantidade\":1}]"
                )
                val cliDemo = Cliente(
                    id = "CLI_DEMO",
                    nome = "Hospital & Clínica Modelo",
                    documento = "04.567.890/0001-12",
                    telefone = "(11) 3456-7890",
                    email = "engenharia@hospitalmodelo.com.br",
                    endereco = "Rua das Palmeiras, 450 - Centro"
                )
                Pair(osDemo, cliDemo)
            }

            val tec = tecnicos.firstOrNull { it.id == os.tecnicoId } ?: tecnicos.firstOrNull() ?: Tecnico(
                id = "TEC_DEMO",
                nome = "Carlos Eduardo Souza",
                creaCft = "CFT-BR 145892/SP"
            )
            val eq = equipamentos.firstOrNull { it.id == os.equipamentoId } ?: equipamentos.firstOrNull() ?: Equipamento(
                id = "EQ_DEMO",
                clienteId = cli.id,
                ambienteId = "AMB_DEMO",
                tag = "AC-01",
                marca = "Daikin",
                modelo = "FTKM12P",
                numeroSerie = "DKN-998124",
                tipo = "Split Hi-Wall Inverter",
                capacidadeBtu = 12000,
                fluidoRefrigerante = "R-410A"
            )
            val amb = ambientes.firstOrNull { it.id == eq.ambienteId } ?: ambientes.firstOrNull() ?: Ambiente(
                id = "AMB_DEMO",
                clienteId = cli.id,
                nome = "Sala de Procedimentos / Exames 01",
                areaM2 = 25.0,
                cargaTermicaBtu = 12000
            )

            val file = ReportUtils.generateOrdemServicoPdf(context, os, cli, tec, eq, amb, modelo = modelo)
            if (file != null) {
                Toast.makeText(context, "PDF Modelo $modelo gerado com sucesso!", Toast.LENGTH_SHORT).show()
                ReportUtils.sharePdf(context, file)
            } else {
                Toast.makeText(context, "Erro ao gerar PDF Modelo $modelo", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Falha: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Modelos de Ficha PDF da OS",
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val modelosTeste = listOf(
                Triple("A", "Modelo Tipo A", "Clássico com cabeçalho azul e tabela formal"),
                Triple("C", "Modelo Tipo C", "Ultra Clean e editorial em tons de Esmeralda"),
                Triple("D", "Modelo Tipo D", "Estilo Ficha do Cliente com banner e cards"),
                Triple("E", "Modelo Tipo E", "Minimalista, clean, leve e elegante")
            )

            items(modelosTeste.size) { idx ->
                val (letra, nome, desc) = modelosTeste[idx]
                val corDestaque = when (letra) {
                    "A" -> Color(0xFF003D70)
                    "C" -> Color(0xFF0D9488)
                    "D" -> Color(0xFF0189FB)
                    "E" -> Color(0xFF475569)
                    else -> Color(0xFF0189FB)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { gerarPdfTeste(letra) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                    ),
                    border = BorderStroke(1.dp, corDestaque.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(corDestaque, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letra,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = nome, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(text = desc, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        FilledTonalButton(
                            onClick = { gerarPdfTeste(letra) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Gerar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * SUBTELA DO SCANNER COM TABS (Scanner sem IA, Guia Técnico, Playground)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerWorkspaceSubScreen(
    isDark: Boolean,
    onBackToTestArea: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rawOcrText by remember { mutableStateOf("") }
    var extractedData by remember { mutableStateOf<AcLabelData?>(null) }
    var highlightBoxes by remember { mutableStateOf<List<HighlightBox>>(emptyList()) }
    var statusMessage by remember { mutableStateOf("Selecione uma amostra ou tire foto da etiqueta do Ar Condicionado.") }

    val sampleLabels = remember {
        listOf(
            createSampleAcLabel(
                title = "Midea Inverter 12k",
                brand = "MIDEA",
                btu = "12000 BTU",
                rawText = """
                    AR CONDICIONADO SPLIT
                    MODELO INTERIOR 12000INVMD
                    MODELO EXTERIOR 12000INVMD
                    CAPACIDADE DE REFRIGERAÇÃO 12000Btu/h
                    CAPACIDADE DE AQUECIMENTO 12000Btu/h
                    PRESSÃO MÁX. DE TRABALHO 5.5MPa
                    PRESSÃO EXCESSIVA DE OPERAÇÃO DESCARGA 4.3MPa SUCÇÃO 1.7MPa
                    ALIMENTAÇÃO 220-230V~ 60Hz, 1Ph
                    CONDIÇÕES PADRÃO REFRIGERAÇÃO CORRENTE 5.9A ENTRADA 1260W
                    REFRIGERANTE R32/0.45kg
                    CORRENTE 10.0A
                    POTÊNCIA 2000W
                    CLASSE DE RESISTÊNCIA IPX4
                    FABRICADO NA CHINA
                    Midea
                """.trimIndent()
            ),
            createSampleAcLabel(
                title = "Midea Inverter 18k",
                brand = "MIDEA",
                btu = "18000 BTU",
                rawText = """
                    AR CONDICIONADO SPLIT
                    MDIA-18000
                    MODELO INTERIOR MDIA-18000
                    CAPACIDADE DE REFRIGERAÇÃO 18000Btuh
                    MODELO EXTERIOR
                    CAPACIDADE DE AQUECIMENTO| 18000Btu/h
                    6.3MPa
                    PRESSÃO MÁX. DE TRABALHO
                    OPERACAO 1.7MPa
                    220-230V60Hz,1Ph
                    CORRENTE 7.0A
                    1580W
                """.trimIndent()
            ),
            createSampleAcLabel(
                title = "LG Dual Inverter 9k",
                brand = "LG",
                btu = "9000 BTU",
                rawText = """
                    LG DUAL INVERTER
                    MODEL: S4-Q09WA2AA
                    CAPACITY: 9.000 BTU/h (R32)
                    REFRIGERANT: R32
                    VOLTAGE: 220 V~ / 60 Hz
                    AMPERAGE: 3.8 A
                    SERIAL: 204KRHX91023
                """.trimIndent()
            ),
            createSampleAcLabel(
                title = "Daikin Split 18k",
                brand = "DAIKIN",
                btu = "18000 BTU",
                rawText = """
                    DAIKIN INDUSTRIES LTD
                    MOD: FTKP18Q5VL
                    CAPACIDADE TÉRMICA: 18000 BTU
                    FLUIDO: R-410A
                    VOLTAGEM: 220V 60Hz
                    CORRENTE: 7.9 A
                    SÉRIE: DKN883920192
                """.trimIndent()
            ),
            createSampleAcLabel(
                title = "Springer Carrier 24k",
                brand = "SPRINGER CARRIER",
                btu = "24000 BTU",
                rawText = """
                    SPRINGER CARRIER BRASIL
                    MODELO: 42XQB024515LC
                    CAPACIDADE: 24.000 BTU/h
                    REFRIGERANTE: R-22
                    TENSÃO: 220V
                    CORRENTE: 10.5 A
                    Nº SÉRIE: 9940129481
                """.trimIndent()
            )
        )
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val safeBitmap = GeminiClient.ensureSoftwareBitmap(bitmap) ?: bitmap
            currentBitmap = safeBitmap
            processBitmapWithOcrAndBoxes(safeBitmap) { text, boxes ->
                rawOcrText = text
                extractedData = AcLabelParser.parse(text, safeBitmap)
                highlightBoxes = boxes
                statusMessage = "Etiqueta lida! Marca e Modelo destacados no overlay."
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bitmap = GeminiClient.decodeSafeBitmapFromUriSync(context, uri)
                if (bitmap != null) {
                    currentBitmap = bitmap
                    processBitmapWithOcrAndBoxes(bitmap) { text, boxes ->
                        rawOcrText = text
                        extractedData = AcLabelParser.parse(text, bitmap)
                        highlightBoxes = boxes
                        statusMessage = "Etiqueta processada! Blocos de Marca e Modelo localizados."
                    }
                } else {
                    statusMessage = "Erro ao carregar imagem."
                }
            } catch (t: Throwable) {
                statusMessage = "Erro ao carregar imagem: ${t.localizedMessage}"
            }
        }
    }

    // Inicializa com a primeira amostra
    LaunchedEffect(Unit) {
        val sample = sampleLabels[0]
        currentBitmap = sample.bitmap
        processBitmapWithOcrAndBoxes(sample.bitmap) { text, boxes ->
            rawOcrText = text
            extractedData = AcLabelParser.parse(text, sample.bitmap)
            highlightBoxes = boxes
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Scanner sem IA",
                applyStatusBarPadding = true,
                onBackClick = onBackToTestArea,
                actions = {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "OVERLAY ATIVO",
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
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = if (isDark) Color(0xFF161E2E) else Color.White,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Scanner & Overlay", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Guia Técnico", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Playground Regex", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            when (selectedTab) {
                0 -> ScannerOcrTabContent(
                    currentBitmap = currentBitmap,
                    sampleLabels = sampleLabels,
                    extractedData = extractedData,
                    rawOcrText = rawOcrText,
                    highlightBoxes = highlightBoxes,
                    statusMessage = statusMessage,
                    isDark = isDark,
                    onSelectSample = { sample ->
                        currentBitmap = sample.bitmap
                        processBitmapWithOcrAndBoxes(sample.bitmap) { text, boxes ->
                            rawOcrText = text
                            extractedData = AcLabelParser.parse(text, sample.bitmap)
                            highlightBoxes = boxes
                            statusMessage = "Amostra '${sample.title}' analisada com overlay de visualização."
                        }
                    },
                    onCameraClick = { cameraLauncher.launch() },
                    onGalleryClick = { galleryLauncher.launch("image/*") }
                )
                1 -> GuiaTecnicoTabContent(isDark = isDark)
                2 -> PlaygroundRegexTabContent(isDark = isDark)
            }
        }
    }
}

/**
 * TAB 1: SCANNER OCR COM OVERLAY DE VISUALIZAÇÃO EM TEMPO REAL (Item 2)
 */
@Composable
fun ScannerOcrTabContent(
    currentBitmap: Bitmap?,
    sampleLabels: List<SampleAcLabel>,
    extractedData: AcLabelData?,
    rawOcrText: String,
    highlightBoxes: List<HighlightBox>,
    statusMessage: String,
    isDark: Boolean,
    onSelectSample: (SampleAcLabel) -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card de Ação Câmera e Amostras
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Captura de Etiqueta de Campo",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCameraClick,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF003D70) else Color(0xFF0189FB)
                            )
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tirar Foto", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onGalleryClick,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galeria", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Amostras Pré-definidas para Teste:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sampleLabels.forEach { sample ->
                            AssistChip(
                                onClick = { onSelectSample(sample) },
                                label = { Text(sample.title, fontSize = 11.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // ITEM 2: PAINEL DE VISUALIZAÇÃO COM OVERLAY DE CAIXAS SEMI-TRANSPARENTES
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Overlay de Detecção em Tempo Real:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = statusMessage,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Legenda dos Bounding Boxes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color(0xFF0189FB), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Marca (Destacada ML Kit)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0189FB))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color(0xFF8B5CF6), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Modelo (Destacado ML Kit)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B5CF6))
                        }
                    }

                    // Container da Imagem + Overlay de Canvas
                    if (currentBitmap != null) {
                        val bmp = currentBitmap
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                                .border(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Etiqueta",
                                modifier = Modifier.fillMaxSize()
                            )

                            // Canvas do Overlay de Bounding Boxes (Item 2)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val canvasW = size.width
                                val canvasH = size.height

                                val imgW = bmp.width.toFloat()
                                val imgH = bmp.height.toFloat()

                                if (imgW > 0 && imgH > 0) {
                                    val scale = minOf(canvasW / imgW, canvasH / imgH)
                                    val offsetX = (canvasW - imgW * scale) / 2f
                                    val offsetY = (canvasH - imgH * scale) / 2f

                                    highlightBoxes.forEach { box ->
                                        val left = offsetX + box.rect.left * scale
                                        val top = offsetY + box.rect.top * scale
                                        val right = offsetX + box.rect.right * scale
                                        val bottom = offsetY + box.rect.bottom * scale

                                        val (boxColor, fillColor) = when (box.type) {
                                            HighlightType.MARCA -> Color(0xFF0189FB) to Color(0x5500A3E0)
                                            HighlightType.MODELO -> Color(0xFF8B5CF6) to Color(0x558B5CF6)
                                            HighlightType.OUTRO -> Color(0xFF10B981) to Color(0x3310B981)
                                        }

                                        // Desenha caixa preenchida semi-transparente
                                        drawRect(
                                            color = fillColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(left, top),
                                            size = androidx.compose.ui.geometry.Size(right - left, bottom - top)
                                        )

                                        // Desenha contorno destacado
                                        drawRect(
                                            color = boxColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(left, top),
                                            size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                                            style = Stroke(width = 3.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ficha Técnica Extraída (Item 1 e Item 5)
        item {
            if (extractedData != null) {
                val data = extractedData
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9)
                    ),
                    border = BorderStroke(1.5.dp, if (isDark) Color(0xFF0189FB) else Color(0xFF0189FB))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AssignmentTurnedIn,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ficha Técnica Extraída",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SpecRowItem("Marca / Fabricante", data.marca, Icons.Default.Business, isDark)
                            SpecRowItem("Modelo (Estrutura Intercalada)", data.modelo, Icons.Default.Memory, isDark)
                            SpecRowItem("Capacidade Térmica", data.capacidadeBtu, Icons.Default.AcUnit, isDark)
                            SpecRowItem("Fluido Refrigerante (Apenas Gás)", data.fluidoRefrigerante, Icons.Default.Propane, isDark)
                            SpecRowItem("Tensão / Voltagem (Apenas Tensão)", data.voltagem, Icons.Default.ElectricalServices, isDark)
                            SpecRowItem("Corrente Nominal", data.correnteAmperagem, Icons.Default.Speed, isDark)
                            SpecRowItem("Número de Série", data.numeroSerie, Icons.Default.Numbers, isDark)
                        }
                    }
                }
            }
        }

        // Log de Regras Aplicadas
        item {
            if (extractedData != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Regras Aplicadas no AcLabelParser:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        extractedData.matchedRules.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = rule,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Visualização dos Campos Extraídos
@Composable
fun SpecRowItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isDark) Color(0xFF1E293B) else Color.White)
            .border(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (value == "Não identificado" || value == "Não identificada") Color(0xFFEF4444) else (if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A))
        )
    }
}

// TAB 2: GUIA TÉCNICO
@Composable
fun GuiaTecnicoTabContent(isDark: Boolean) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Arquitetura e Validação sem IA",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "O sistema combina ML Kit Text Recognition para extração de caracteres, TensorFlow Lite para fallback de logotipos e o AcLabelParser.kt para parsing estrito por estrutura intercalada e Regex.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// TAB 3: PLAYGROUND REGEX
@Composable
fun PlaygroundRegexTabContent(isDark: Boolean) {
    var inputText by remember {
        mutableStateOf(
            """
                AR CONDICIONADO SPLIT
                MDIA-18000
                MODELO INTERIOR MDIA-18000
                CAPACIDADE DE REFRIGERAÇÃO 18000Btuh
                MODELO EXTERIOR
                220V 60Hz 1Ph
                REFRIGERANTE: R-410A / 0.65kg
            """.trimIndent()
        )
    }

    val parsedResult = remember(inputText) { AcLabelParser.parse(inputText) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Playground Regex Interativo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        shape = RoundedCornerShape(10.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9)
                ),
                border = BorderStroke(1.5.dp, Color(0xFF0189FB))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Resultado em Tempo Real:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpecRowItem("Marca", parsedResult.marca, Icons.Default.Business, isDark)
                        SpecRowItem("Modelo", parsedResult.modelo, Icons.Default.Memory, isDark)
                        SpecRowItem("Fluido Refrigerante", parsedResult.fluidoRefrigerante, Icons.Default.Propane, isDark)
                        SpecRowItem("Tensão / Voltagem", parsedResult.voltagem, Icons.Default.ElectricalServices, isDark)
                    }
                }
            }
        }
    }
}

/**
 * Função Auxiliar: Executa ML Kit OCR e extrai Bounding Boxes dos blocos para o Overlay (Item 2)
 */
fun processBitmapWithOcrAndBoxes(
    bitmap: Bitmap,
    onComplete: (rawText: String, boxes: List<HighlightBox>) -> Unit
) {
    try {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val text = visionText.text
                val parsed = AcLabelParser.parse(text, bitmap)

                val boxes = mutableListOf<HighlightBox>()
                val marcaUpper = parsed.marca.uppercase(Locale.ROOT)
                val modeloUpper = parsed.modelo.uppercase(Locale.ROOT)

                for (block in visionText.textBlocks) {
                    val blockTextUpper = block.text.uppercase(Locale.ROOT)
                    val rect = block.boundingBox ?: continue

                    var type: HighlightType? = null
                    if (marcaUpper != "NÃO IDENTIFICADA" && blockTextUpper.contains(marcaUpper)) {
                        type = HighlightType.MARCA
                    } else if (modeloUpper != "NÃO IDENTIFICADO" && (blockTextUpper.contains(modeloUpper) || blockTextUpper.contains("MODELO") || blockTextUpper.contains("MOD:"))) {
                        type = HighlightType.MODELO
                    }

                    if (type != null) {
                        boxes.add(HighlightBox(block.text, type, rect))
                    }
                }

                // Se não houver caixa exata por bloco, projeta caixas relativas de demonstração visual no overlay
                if (boxes.isEmpty() && text.isNotBlank()) {
                    val w = bitmap.width
                    val h = bitmap.height
                    boxes.add(HighlightBox(parsed.marca, HighlightType.MARCA, android.graphics.Rect((w * 0.1).toInt(), (h * 0.05).toInt(), (w * 0.9).toInt(), (h * 0.25).toInt())))
                    boxes.add(HighlightBox(parsed.modelo, HighlightType.MODELO, android.graphics.Rect((w * 0.1).toInt(), (h * 0.28).toInt(), (w * 0.9).toInt(), (h * 0.48).toInt())))
                }

                onComplete(text, boxes)
            }
            .addOnFailureListener { e ->
                onComplete("Erro no OCR: ${e.localizedMessage}", emptyList())
            }
    } catch (e: Exception) {
        onComplete("Falha ao inicializar OCR: ${e.localizedMessage}", emptyList())
    }
}

/**
 * Função Auxiliar para criar bitmaps de amostra pré-definidas
 */
fun createSampleAcLabel(
    title: String,
    brand: String,
    btu: String,
    rawText: String
): SampleAcLabel {
    val width = 600
    val height = 360
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    canvas.drawColor(AndroidColor.WHITE)

    val paintHeader = Paint().apply {
        color = when (brand) {
            "MIDEA" -> AndroidColor.parseColor("#00A3E0")
            "LG" -> AndroidColor.parseColor("#A50034")
            "DAIKIN" -> AndroidColor.parseColor("#0097E6")
            "CONSUL" -> AndroidColor.parseColor("#00875A")
            else -> AndroidColor.parseColor("#2563EB")
        }
        style = Paint.Style.FILL
    }
    canvas.drawRect(0f, 0f, width.toFloat(), 70f, paintHeader)

    val paintHeaderText = Paint().apply {
        color = AndroidColor.WHITE
        textSize = 28f
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(brand, 20f, 48f, paintHeaderText)

    val paintText = Paint().apply {
        color = AndroidColor.BLACK
        textSize = 18f
        typeface = Typeface.MONOSPACE
    }

    val lines = rawText.lines()
    var y = 105f
    for (line in lines) {
        canvas.drawText(line.trim(), 20f, y, paintText)
        y += 32f
    }

    return SampleAcLabel(title, brand, btu, rawText, bitmap)
}

/**
 * SUBTELA DO SCANNER COM IA (Gemini Vision)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScannerWorkspaceSubScreen(
    isDark: Boolean,
    onBackToTestArea: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var extractedEquipment by remember { mutableStateOf<ExtractedEquipment?>(null) }
    var statusMessage by remember { mutableStateOf("Selecione uma amostra ou envie uma foto para análise via Gemini IA.") }

    val sampleLabels = remember {
        listOf(
            createSampleAcLabel(
                title = "Midea Inverter 12k",
                brand = "MIDEA",
                btu = "12000 BTU",
                rawText = """
                    AR CONDICIONADO SPLIT
                    MODELO INTERIOR 12000INVMD
                    MODELO EXTERIOR 12000INVMD
                    CAPACIDADE DE REFRIGERAÇÃO 12000Btu/h
                    PRESSÃO MÁX. DE TRABALHO 5.5MPa
                    ALIMENTAÇÃO 220-230V~ 60Hz, 1Ph
                    REFRIGERANTE R32/0.45kg
                    POTÊNCIA 1260W
                    CLASSE DE RESISTÊNCIA IPX4
                    Midea
                """.trimIndent()
            ),
            createSampleAcLabel(
                title = "Midea Inverter 18k",
                brand = "MIDEA",
                btu = "18000 BTU",
                rawText = """
                    AR CONDICIONADO SPLIT
                    MDIA-18000
                    MODELO INTERIOR MDIA-18000
                    CAPACIDADE DE REFRIGERAÇÃO 18000Btuh
                    ALIMENTAÇÃO 220V 60Hz
                    FLUIDO R410A
                    1580W
                """.trimIndent()
            ),
            createSampleAcLabel(
                title = "LG Dual Inverter 9k",
                brand = "LG",
                btu = "9000 BTU",
                rawText = """
                    LG DUAL INVERTER
                    MODELO S4-Q09WA2AA
                    SERIE 908TRQX01234
                    CAPACIDADE 9000 BTU/h
                    VOLTAGEM 220V 60Hz
                    GAS R-410A
                """.trimIndent()
            ),
            createSampleAcLabel(
                title = "Consul 12k",
                brand = "CONSUL",
                btu = "12000 BTU",
                rawText = """
                    CONSUL AIR
                    MODELO CBN12BBBNA
                    S/N 2023987654321
                    12000 BTU/h
                    GAS R22
                    VOLTS 220V
                """.trimIndent()
            )
        )
    }

    LaunchedEffect(Unit) {
        if (currentBitmap == null) {
            currentBitmap = sampleLabels.first().bitmap
        }
    }

    var cameraPhotoUri by remember { mutableStateOf<Uri?>(null) }

    fun runGeminiAnalysis(bitmap: Bitmap) {
        isScanning = true
        statusMessage = "Enviando imagem para análise com Gemini AI Vision..."
        extractedEquipment = null
        coroutineScope.launch {
            try {
                val result = GeminiClient.extractEquipmentFromImage(bitmap, context)
                extractedEquipment = result
                if (result != null) {
                    statusMessage = "Análise concluída com sucesso pelo Gemini IA!"
                } else {
                    statusMessage = "Gemini IA não encontrou dados estruturados. Verifique a imagem."
                }
            } catch (e: Exception) {
                statusMessage = "Erro ao chamar Gemini IA: ${e.localizedMessage}"
            } finally {
                isScanning = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraPhotoUri?.let { uri ->
                try {
                    val bitmap = GeminiClient.decodeSafeBitmapFromUriSync(context, uri)
                    if (bitmap != null) {
                        currentBitmap = bitmap
                        runGeminiAnalysis(bitmap)
                    } else {
                        statusMessage = "Erro ao carregar imagem da câmera."
                    }
                } catch (t: Throwable) {
                    statusMessage = "Erro ao carregar imagem da câmera: ${t.message}"
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bitmap = GeminiClient.decodeSafeBitmapFromUriSync(context, uri)
                if (bitmap != null) {
                    currentBitmap = bitmap
                    runGeminiAnalysis(bitmap)
                } else {
                    statusMessage = "Erro ao carregar imagem da galeria."
                }
            } catch (t: Throwable) {
                statusMessage = "Erro ao carregar imagem da galeria: ${t.message}"
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Scanner com IA",
                subtitle = "Módulo de Leitura Inteligente com Visão Computacional",
                applyStatusBarPadding = true,
                onBackClick = onBackToTestArea,
                actions = {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "GEMINI VISION",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Seletor de Amostras e Ações de Captura
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "1. Selecione ou Capture a Etiqueta",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Botões Câmera e Galeria
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val file = java.io.File(context.cacheDir, "camera_ai_test.jpg")
                                    if (file.exists()) file.delete()
                                    file.createNewFile()
                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "com.priorizedev.brizza.fileprovider",
                                        file
                                    )
                                    cameraPhotoUri = uri
                                    cameraLauncher.launch(uri)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Câmera", fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Galeria", fontSize = 13.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Amostras Pré-definidas de Teste:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sampleLabels.forEach { sample ->
                                FilterChip(
                                    selected = currentBitmap == sample.bitmap,
                                    onClick = {
                                        currentBitmap = sample.bitmap
                                        runGeminiAnalysis(sample.bitmap)
                                    },
                                    label = { Text(sample.title, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Canvas/Preview da Imagem e Botão Analisar
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        currentBitmap?.let { bitmap ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black)
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Etiqueta Selecionada",
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color(0xCC8B5CF6),
                                    shape = RoundedCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                                    modifier = Modifier.align(Alignment.TopStart)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "GEMINI AI VISION",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                currentBitmap?.let { runGeminiAnalysis(it) }
                            },
                            enabled = !isScanning && currentBitmap != null,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analisando com IA...", fontSize = 14.sp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analisar com Gemini IA", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusMessage,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Resultados Extraídos pela IA
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Atributos Extraídos pelo Gemini",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (extractedEquipment == null) {
                            Text(
                                text = "Pressione 'Analisar com Gemini IA' para extrair a marca, modelo, capacidade BTU e especificações.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val eq = extractedEquipment!!
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AiResultRow("Marca", eq.marca ?: "Não identificada", highlight = true)
                                AiResultRow("Modelo", eq.modelo ?: "Não identificado", highlight = true)
                                AiResultRow("Capacidade (BTU)", if (eq.capacidade != null) "${eq.capacidade} BTU" else "Não identificada")
                                AiResultRow("Tensão (V)", if (eq.tensao != null) "${eq.tensao}V" else "Não identificada")
                                AiResultRow("Gás Refrigerante", eq.fluido ?: "Não identificado")
                                AiResultRow("Número de Série", eq.serial ?: "Não identificado")
                                AiResultRow("Tipo / Sistema", "${eq.tipo ?: "Split"} / ${eq.sistema ?: "Inverter"}")
                                AiResultRow("Ciclo / Potência", "${eq.ciclo ?: "Frio"} / ${eq.potenciaW ?: "-"}W")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiResultRow(label: String, value: String, highlight: Boolean = false) {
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
        Surface(
            color = if (highlight) Color(0xFF8B5CF6).copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                color = if (highlight) Color(0xFF8B5CF6) else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrimeirosPassosTestSubScreen(
    isDark: Boolean,
    viewModel: com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel?,
    onBack: () -> Unit,
    onNavigateToClientes: ((String?) -> Unit)? = null
) {
    val context = LocalContext.current
    var showModal by remember { mutableStateOf(false) }
    val userEmail = viewModel?.userEmail?.collectAsStateWithLifecycle()?.value ?: ""
    val isGlobalModalOpen = viewModel?.showPrimeirosPassosModal?.collectAsStateWithLifecycle()?.value ?: false
    val emailKey = userEmail.ifBlank { "default" }
    val prefs = remember { context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE) }
    var hasSeenStatus by remember {
        mutableStateOf(prefs.getBoolean("has_seen_primeiros_passos_$emailKey", false))
    }

    LaunchedEffect(isGlobalModalOpen) {
        if (!isGlobalModalOpen) {
            hasSeenStatus = prefs.getBoolean("has_seen_primeiros_passos_$emailKey", false)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Teste: Primeiros Passos",
                    applyStatusBarPadding = true,
                    onBackClick = onBack
                )
            },
            containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
        ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.RocketLaunch,
                                contentDescription = null,
                                tint = Color(0xFF0189FB),
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Onboarding do Usuário (4 Passos)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "O modal de 'Primeiros Passos' é exibido somente na primeira vez logo após o usuário criar a conta. Ele conduz o usuário em 4 passos: boas-vindas com nome, dados da empresa (nome, telefone, e-mail, cidade e UF), cadastro do 1º técnico e abertura direta da tela de cadastrar o 1º cliente.",
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Status Atual de Visualização",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = if (hasSeenStatus) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFF59E0B).copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (hasSeenStatus) "JÁ VISUALIZADO" else "PRIMEIRO ACESSO PENDENTE",
                                    color = if (hasSeenStatus) Color(0xFF10B981) else Color(0xFFF59E0B),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = "Conta: ${if (userEmail.isNotBlank()) userEmail else "Padrão"}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Botão 1: Abrir Modal
                        Button(
                            onClick = {
                                if (viewModel != null) {
                                    viewModel.triggerPrimeirosPassosModal()
                                } else {
                                    showModal = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                        ) {
                            Icon(imageVector = Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir Modal de Primeiros Passos", fontWeight = FontWeight.Bold)
                        }

                        // Botão 2: Redefinir Flag (Reset)
                        OutlinedButton(
                            onClick = {
                                prefs.edit().remove("has_seen_primeiros_passos_$emailKey").apply()
                                prefs.edit().remove("has_seen_primeiros_passos_default").apply()
                                hasSeenStatus = false
                                Toast.makeText(context, "Status redefinido!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Redefinir Status (Simular Conta Nova)", fontWeight = FontWeight.SemiBold)
                        }

                        // Botão 3: Marcar como visto
                        if (!hasSeenStatus) {
                            TextButton(
                                onClick = {
                                    prefs.edit().putBoolean("has_seen_primeiros_passos_$emailKey", true).apply()
                                    hasSeenStatus = true
                                    Toast.makeText(context, "Marcado como visualizado.", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Marcar como Já Visualizado", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

        if (showModal) {
            PrimeirosPassosModal(
                viewModel = viewModel,
                onDismiss = {
                    showModal = false
                    viewModel?.dismissPrimeirosPassosModal()
                    hasSeenStatus = prefs.getBoolean("has_seen_primeiros_passos_$emailKey", false)
                },
                onNavigateToClientes = { clienteId ->
                    showModal = false
                    viewModel?.dismissPrimeirosPassosModal()
                    hasSeenStatus = prefs.getBoolean("has_seen_primeiros_passos_$emailKey", false)
                    if (onNavigateToClientes != null) {
                        onNavigateToClientes.invoke(clienteId)
                    } else {
                        onBack()
                    }
                }
            )
        }
    }
}

/**
 * TELA DE INSPEÇÃO DE REPORTES DE ERROS E LOGS NA SANDBOX
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErrorReportsSandboxSubScreen(
    isDark: Boolean,
    viewModel: com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val relatorios by (viewModel?.relatoriosErrosState ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }
    var selectedStatusFilter by remember { mutableStateOf("TODOS") }
    var selectedRelatorio by remember { mutableStateOf<com.priorizedev.brizza.data.model.RelatorioErro?>(null) }

    LaunchedEffect(Unit) {
        isRefreshing = true
        viewModel?.sincronizarRelatoriosErros {
            isRefreshing = false
        }
    }

    // Atualiza o item selecionado caso seu status mude na lista
    LaunchedEffect(relatorios) {
        selectedRelatorio?.let { current ->
            selectedRelatorio = relatorios.find { it.id == current.id }
        }
    }

    androidx.activity.compose.BackHandler {
        if (selectedRelatorio != null) {
            selectedRelatorio = null
        } else {
            onBack()
        }
    }

    val filteredRelatorios = remember(relatorios, selectedStatusFilter) {
        when (selectedStatusFilter) {
            "ABERTO" -> relatorios.filter { it.status.equals("ABERTO", ignoreCase = true) }
            "EM_ANALISE" -> relatorios.filter { it.status.equals("EM_ANALISE", ignoreCase = true) }
            "RESOLVIDO" -> relatorios.filter { it.status.equals("RESOLVIDO", ignoreCase = true) }
            else -> relatorios
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = if (selectedRelatorio == null) "Reportes de Erros & Logs" else "Detalhes do Reporte",
                subtitle = if (selectedRelatorio == null) "${relatorios.size} requisição(ões) sincronizada(s)"
                else "ID: ${selectedRelatorio?.id?.take(18) ?: ""}",
                applyStatusBarPadding = true,
                onBackClick = {
                    if (selectedRelatorio != null) selectedRelatorio = null else onBack()
                },
                actions = {
                    if (selectedRelatorio == null) {
                        IconButton(
                            onClick = {
                                isRefreshing = true
                                viewModel?.sincronizarRelatoriosErros {
                                    isRefreshing = false
                                    Toast.makeText(context, "Lista atualizada do Supabase!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sincronizar do Supabase",
                                    tint = Color.White
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val rel = selectedRelatorio ?: return@IconButton
                                viewModel?.excluirRelatorioErro(rel)
                                selectedRelatorio = null
                                Toast.makeText(context, "Relatório excluído.", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Excluir Reporte",
                                tint = Color.White
                            )
                        }
                    }
                }
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else Color(0xFFF8FAFC)
    ) { innerPadding ->
        val detailItem = selectedRelatorio
        if (detailItem != null) {
            // TELA DE DETALHES COMPLETOS DO REPORTE DE ERRO
            val logs = remember(detailItem.logsAcoes) { detailItem.getLogsList() }
            val statusColor = when (detailItem.status.uppercase()) {
                "RESOLVIDO" -> Color(0xFF10B981)
                "EM_ANALISE" -> Color(0xFFF59E0B)
                else -> Color(0xFFEF4444)
            }

            var statusSelection by remember(detailItem.id, detailItem.status) {
                mutableStateOf(detailItem.status.uppercase())
            }
            var statusDropdownExpanded by remember { mutableStateOf(false) }
            val statusOptions = listOf(
                "ABERTO" to "Aberto",
                "EM_ANALISE" to "Em Análise",
                "RESOLVIDO" to "Resolvido"
            )
            val cardBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
            val cardBgColor = if (isDark) Color(0xFF161E2E) else Color.White
            val subCardBgColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Cabeçalho, Descrição e Alteração de Status (Dropdown + Botão Salvar)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgColor),
                        border = BorderStroke(1.dp, cardBorderColor),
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
                                Surface(
                                    color = Color(0xFF0189FB).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = detailItem.categoria.uppercase(),
                                        color = Color(0xFF0189FB),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (detailItem.automatico) Color(0xFF8B5CF6).copy(alpha = 0.14f) else Color(0xFF10B981).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (detailItem.automatico) "AUTOMÁTICO" else "MANUAL",
                                            color = if (detailItem.automatico) Color(0xFF7C3AED) else Color(0xFF047857),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    Surface(
                                        color = statusColor.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = detailItem.status.replace("_", " "),
                                            color = statusColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = detailItem.titulo.ifBlank { "Sem título informado" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = detailItem.descricao.ifBlank { "Sem descrição adicional." },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )

                            HorizontalDivider(color = cardBorderColor)

                            Text(
                                text = "ALTERAR STATUS DA REQUISIÇÃO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExposedDropdownMenuBox(
                                    expanded = statusDropdownExpanded,
                                    onExpandedChange = { statusDropdownExpanded = !statusDropdownExpanded },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val currentLabel = statusOptions.find { it.first == statusSelection }?.second
                                        ?: statusSelection.replace("_", " ")
                                    OutlinedTextField(
                                        value = currentLabel,
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = true,
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusDropdownExpanded)
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedBorderColor = cardBorderColor,
                                            focusedBorderColor = Color(0xFF0189FB),
                                            unfocusedContainerColor = subCardBgColor,
                                            focusedContainerColor = subCardBgColor
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )

                                    ExposedDropdownMenu(
                                        expanded = statusDropdownExpanded,
                                        onDismissRequest = { statusDropdownExpanded = false }
                                    ) {
                                        statusOptions.forEach { (key, label) ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = label,
                                                        fontWeight = if (statusSelection == key) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    statusSelection = key
                                                    statusDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        viewModel?.atualizarStatusRelatorioErro(detailItem, statusSelection)
                                        Toast.makeText(context, "Status salvo como ${statusSelection.replace("_", " ")}!", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF0189FB),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.height(54.dp)
                                ) {
                                    Text(
                                        text = "Salvar",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Dados do Usuário e Aparelho (Categoria em cima, dados embaixo)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgColor),
                        border = BorderStroke(1.dp, cardBorderColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "DADOS DO USUÁRIO E APARELHO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0189FB)
                            )

                            val userFields = buildList {
                                add("Nome do Usuário" to detailItem.usuarioNome.ifBlank { "Não informado" })
                                add("E-mail" to detailItem.usuarioEmail.ifBlank { "Não informado" })
                                val tipo = detailItem.tipoConta.ifBlank { "Técnico" }
                                val plano = detailItem.planoAtivo.ifBlank { "FREE" }
                                add("Tipo e Plano" to "$tipo • $plano")

                                val dispRaw = detailItem.dispositivo
                                if (dispRaw.contains(" • ")) {
                                    val parts = dispRaw.split(" • ", limit = 2)
                                    add("Aparelho" to parts[0].ifBlank { "Não informado" })
                                    add("Sistema Operacional" to parts[1].ifBlank { "Não informado" })
                                } else {
                                    add("Aparelho" to dispRaw.ifBlank { "Não informado" })
                                    add("Sistema Operacional" to "Android")
                                }

                                add("Data e Hora do Envio" to detailItem.dataFormatada.ifBlank { "Não informada" })
                                add("Versão do Aplicativo" to detailItem.versaoApp.ifBlank { "Não informada" })
                                if (detailItem.statusSincronizacao.isNotBlank()) {
                                    add("Status de Sincronização" to detailItem.statusSincronizacao)
                                }
                            }

                            userFields.forEach { (label, value) ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = subCardBgColor,
                                    border = BorderStroke(1.dp, cardBorderColor)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = value,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (detailItem.ultimoErroSync.isNotBlank()) {
                                Surface(
                                    color = subCardBgColor,
                                    border = BorderStroke(1.dp, cardBorderColor),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Último Erro de Sincronização",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = detailItem.ultimoErroSync,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Contadores do Banco Local do Usuário (Nome em cima, Número embaixo)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgColor),
                        border = BorderStroke(1.dp, cardBorderColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "QUANTIDADE DE REGISTROS NO APP DO USUÁRIO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )

                            val metrics = listOf(
                                "Clientes" to detailItem.totalClientes,
                                "Técnicos" to detailItem.totalTecnicos,
                                "Equipamentos" to detailItem.totalEquipamentos,
                                "Ambientes" to detailItem.totalAmbientes,
                                "Ordens de Serviço" to detailItem.totalOrdens,
                                "Solicitações" to detailItem.totalChamados,
                                "PMOCs" to detailItem.totalPmocs,
                                "Orçamentos" to detailItem.totalOrcamentos
                            )

                            metrics.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { (label, count) ->
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            color = subCardBgColor,
                                            border = BorderStroke(1.dp, cardBorderColor)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = count.toString(),
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (detailItem.resumoOrdens.isNotBlank()) {
                                Surface(
                                    color = subCardBgColor,
                                    border = BorderStroke(1.dp, cardBorderColor),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Detalhamento de Ordens por Status",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = detailItem.resumoOrdens,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0189FB)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Histórico de Logs de Atividades do Usuário (Layout aprimorado)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBgColor),
                        border = BorderStroke(1.dp, cardBorderColor),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "LOG DE ATIVIDADES (${logs.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF8B5CF6)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Últimas ações e eventos registrados no app",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val dump = buildString {
                                            appendLine("=== REPORTE DE ERRO BRIZZA ===")
                                            appendLine("ID: ${detailItem.id}")
                                            appendLine("Usuário: ${detailItem.usuarioNome} (${detailItem.usuarioEmail})")
                                            appendLine("Data: ${detailItem.dataFormatada}")
                                            appendLine("Categoria: ${detailItem.categoria}")
                                            appendLine("Título: ${detailItem.titulo}")
                                            appendLine("Descrição: ${detailItem.descricao}")
                                            appendLine("Contadores: Clientes=${detailItem.totalClientes}, Tecnicos=${detailItem.totalTecnicos}, Maquinas=${detailItem.totalEquipamentos}, Ambientes=${detailItem.totalAmbientes}, OS=${detailItem.totalOrdens} (${detailItem.resumoOrdens})")
                                            appendLine("--- LOGS DE ATIVIDADE (${logs.size}) ---")
                                            logs.forEach { l ->
                                                appendLine("[${l.timestamp}] ${if (l.isErro) "[ERRO] " else ""}${l.acao} -> ${l.detalhes}")
                                            }
                                        }
                                        clipboardManager.setText(AnnotatedString(dump))
                                        Toast.makeText(context, "Relatório e logs copiados!", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, cardBorderColor)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Copiar",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (logs.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = subCardBgColor,
                                    border = BorderStroke(1.dp, cardBorderColor)
                                ) {
                                    Text(
                                        text = "Nenhum log de atividade anexado neste relatório.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    logs.forEachIndexed { idx, entry ->
                                        val isErr = entry.isErro
                                        val accentColor = if (isErr) Color(0xFFEF4444) else Color(0xFF0189FB)
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isErr) Color(0xFFEF4444).copy(alpha = 0.08f) else subCardBgColor,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isErr) Color(0xFFEF4444).copy(alpha = 0.35f) else cardBorderColor
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                // Linha superior: Número do log / Tag de erro + Horário
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Surface(
                                                            color = accentColor.copy(alpha = 0.15f),
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "#${idx + 1}",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = accentColor,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        if (isErr) {
                                                            Surface(
                                                                color = Color(0xFFEF4444).copy(alpha = 0.15f),
                                                                shape = RoundedCornerShape(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = "ERRO",
                                                                    fontSize = 9.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color(0xFFEF4444),
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    if (entry.timestamp.isNotBlank()) {
                                                        Text(
                                                            text = entry.timestamp,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }

                                                // Ação principal
                                                Text(
                                                    text = entry.acao,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isErr) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface
                                                )

                                                // Detalhes abaixo
                                                if (entry.detalhes.isNotBlank()) {
                                                    Text(
                                                        text = entry.detalhes,
                                                        fontSize = 11.5.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        lineHeight = 16.sp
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
        } else {
            // LISTA DE REQUISIÇÕES DE REPORTE DE ERRO
            val filterItems = listOf(
                "TODOS" to "Todos (${relatorios.size})",
                "ABERTO" to "Abertos (${relatorios.count { it.status.equals("ABERTO", true) }})",
                "EM_ANALISE" to "Em Análise (${relatorios.count { it.status.equals("EM_ANALISE", true) }})",
                "RESOLVIDO" to "Resolvidos (${relatorios.count { it.status.equals("RESOLVIDO", true) }})"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Filtros por Status organizados em grade 2x2 sem quebrar texto
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filterItems.chunked(2).forEach { rowFilters ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowFilters.forEach { (key, label) ->
                                val selected = selectedStatusFilter == key
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedStatusFilter = key },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0xFF0189FB) else if (isDark) Color(0xFF161E2E) else Color.White,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) Color(0xFF0189FB) else if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredRelatorios.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Nenhum reporte de erro encontrado",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Quando um técnico enviar um chamado em Perfil > Fale Conosco > Abrir chamado de suporte, ele aparecerá aqui.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredRelatorios, key = { it.id }) { item ->
                            val statusColor = when (item.status.uppercase()) {
                                "RESOLVIDO" -> Color(0xFF10B981)
                                "EM_ANALISE" -> Color(0xFFF59E0B)
                                else -> Color(0xFFEF4444)
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedRelatorio = item },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                                ),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Status e Categoria (sem horário)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = statusColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = item.status.replace("_", " "),
                                                color = statusColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            color = Color(0xFF0189FB).copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = item.categoria,
                                                color = Color(0xFF0189FB),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            color = if (item.automatico) Color(0xFF8B5CF6).copy(alpha = 0.12f) else Color(0xFF10B981).copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (item.automatico) "AUTOMÁTICO" else "MANUAL",
                                                color = if (item.automatico) Color(0xFF7C3AED) else Color(0xFF047857),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = item.titulo.ifBlank { "Reporte sem título" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (item.descricao.isNotBlank()) {
                                        Text(
                                            text = item.descricao,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    // Nome em cima e E-mail embaixo (sem contadores Cli/Máq/OS/Logs)
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = item.usuarioNome.ifBlank { "Usuário" },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = item.usuarioEmail.ifBlank { "E-mail não informado" },
                                            fontSize = 11.5.sp,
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




