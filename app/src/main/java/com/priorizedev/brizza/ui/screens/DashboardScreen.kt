package com.priorizedev.brizza.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Vibrator
import android.os.VibrationEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import android.widget.Toast
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.QrCodeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ClimaGestViewModel,
    onNavigateToSection: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = false

    LaunchedEffect(Unit) {
        viewModel.triggerAutoSync()
    }

    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val ambientes by viewModel.ambientesState.collectAsStateWithLifecycle()
    val ordens by viewModel.ordensServicoState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val pmocs by viewModel.pmocReportsState.collectAsStateWithLifecycle()
    val chamados by viewModel.chamadosClientesState.collectAsStateWithLifecycle()

    val chamadosPendentesCount = remember(chamados) {
        chamados.count { it.status.equals("SOLICITADO", ignoreCase = true) }
    }

    var showAllActions by remember { mutableStateOf(false) }
    var showScannerModal by remember { mutableStateOf(false) }
    var isReadingActive by remember { mutableStateOf(true) }
    var detectedEquipment by remember { mutableStateOf<Equipamento?>(null) }
    var unknownScannedCode by remember { mutableStateOf<String?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(showScannerModal) {
        if (showScannerModal) {
            hasCameraPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (!hasCameraPermission) {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            isReadingActive = true
            detectedEquipment = null
            unknownScannedCode = null
        }
    }

    val upcomingOrders = remember(ordens) {
        fun parseOrderDate(dateStr: String): java.util.Date? {
            if (dateStr.isBlank()) return null
            val cleaned = dateStr.trim()
            val pattern = Regex("""(\d{2})/(\d{2})/(\d{4})""")
            val match = pattern.find(cleaned) ?: return null
            val (day, month, year) = match.destructured
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
            return try {
                sdf.parse("$day/$month/$year")
            } catch (e: Exception) {
                null
            }
        }

        ordens.filter { order ->
            val isStatusMatch = order.status.equals("Aberta", ignoreCase = true) ||
                    order.status.equals("Programada", ignoreCase = true) ||
                    order.status.equals("Pendente", ignoreCase = true)
            if (!isStatusMatch) return@filter false

            parseOrderDate(order.dataAgendada) != null
        }
        .sortedWith(compareBy { parseOrderDate(it.dataAgendada) ?: java.util.Date(0) })
        .take(10)
    }

    val openOrdersCount = ordens.count { it.status != "Concluída" && it.status != "Cancelada" }
    val activePmocsCount = pmocs.size
    var isManualRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    val onRefreshAction: () -> Unit = {
        if (!isManualRefreshing) {
            isManualRefreshing = true
            viewModel.syncWithSupabase { _, _ ->
                isManualRefreshing = false
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // Sleek Application Header - Matches Design HTML perfectly
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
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
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Painel do Técnico",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Notification Icon (Solicitações de Atendimento)
                        Box(
                            modifier = Modifier.size(42.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
                                    .clickable { onNavigateToSection("solicitacoes_clientes") },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Solicitações",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            if (chamadosPendentesCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (chamadosPendentesCount > 9) "9+" else "$chamadosPendentesCount",
                                        color = Color.White,
                                        fontSize = 9.5.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // User Avatar Icon - Matches Design HTML
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
                                .clickable { onNavigateToSection("perfil") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Perfil",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isManualRefreshing,
            onRefresh = onRefreshAction,
            state = pullToRefreshState,
            indicator = {
                if (isManualRefreshing) {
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
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            
            // Search / Filter Banner placeholder to mimic Tailwind M3 search bar in HTML
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable { onNavigateToSection("ordens_servico") } // Quick jump to search
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Buscar Clientes ou OS...",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }



            // Quick Stats Section - Beautifully asymmetric, styled like HTML
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Estatísticas Rápidas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Primary Indigo Styled Card from HTML
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { onNavigateToSection("ordens_servico") }
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Assignment,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                
                                Column {
                                    Text(
                                        text = openOrdersCount.toString(),
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "OS EM ABERTO",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        // 2. White/Slate Framed Emerald Card from HTML
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                                .clickable { onNavigateToSection("pmoc") }
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                
                                Column {
                                    Text(
                                        text = activePmocsCount.toString(),
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "PMOCS ATIVOS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Action Grid - Perfect alignment and modern circular background cards
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Navegação e Ações",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        Text(
                            text = if (showAllActions) "Mostrar menos" else "Mostrar todos",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAllActions = !showAllActions }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Linha 1 padrão: Clientes, Scanner QR (no lugar de Técnicos), Ordens S., Relatório
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionMenuBtn(
                            label = "Clientes",
                            icon = Icons.Default.Groups,
                            onClick = { onNavigateToSection("clientes") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionMenuBtn(
                            label = "Scanner QR",
                            icon = Icons.Default.QrCodeScanner,
                            onClick = {
                                if (!viewModel.premiumAtivo.value) {
                                    viewModel.triggerLimitation("Limite do Plano FREE! A leitura e escaneamento de QR Code é exclusiva para membros do plano PREMIUM.")
                                } else {
                                    showScannerModal = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ActionMenuBtn(
                            label = "Ordens de Serviço",
                            icon = Icons.Default.Assignment,
                            onClick = { onNavigateToSection("ordens_servico") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionMenuBtn(
                            label = "Relatório",
                            icon = Icons.Default.Assessment,
                            onClick = { onNavigateToSection("relatorio") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    // Linha 2 padrão: Calendário, Programas, Documentos, Orçamento
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionMenuBtn(
                            label = "Calendário",
                            icon = Icons.Default.CalendarMonth,
                            onClick = { onNavigateToSection("calendario") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionMenuBtn(
                            label = "Programas",
                            icon = Icons.Default.EventRepeat,
                            onClick = { onNavigateToSection("programas") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionMenuBtn(
                            label = "Documentos",
                            icon = Icons.Default.Folder,
                            onClick = { onNavigateToSection("laudos") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionMenuBtn(
                            label = "Orçamento",
                            icon = Icons.Default.ReceiptLong,
                            onClick = { onNavigateToSection("laudos?section=orcamentos") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Linhas expandidas exibindo todos os outros ícones de acesso ao app
                    AnimatedVisibility(
                        visible = showAllActions,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            // Linha 3: Técnicos, Peças, Indicadores, Perfil
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ActionMenuBtn(
                                    label = "Técnicos",
                                    icon = Icons.Default.Engineering,
                                    onClick = { onNavigateToSection("tecnicos") },
                                    modifier = Modifier.weight(1f)
                                )
                                ActionMenuBtn(
                                    label = "Peças",
                                    icon = Icons.Default.Inventory2,
                                    onClick = { onNavigateToSection("pecas") },
                                    modifier = Modifier.weight(1f)
                                )
                                ActionMenuBtn(
                                    label = "Indicadores",
                                    icon = Icons.Default.BarChart,
                                    onClick = { onNavigateToSection("indicadores_dashboard") },
                                    modifier = Modifier.weight(1f)
                                )
                                ActionMenuBtn(
                                    label = "Perfil",
                                    icon = Icons.Default.AccountCircle,
                                    onClick = { onNavigateToSection("perfil") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // Linha 4: Planos PRO, Empresa, Laudos, Parâmetros
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ActionMenuBtn(
                                    label = "Planos PRO",
                                    icon = Icons.Default.WorkspacePremium,
                                    onClick = { onNavigateToSection("stripe_subscriptions") },
                                    modifier = Modifier.weight(1f)
                                )
                                ActionMenuBtn(
                                    label = "Empresa",
                                    icon = Icons.Default.Business,
                                    onClick = { onNavigateToSection("config_empresa") },
                                    modifier = Modifier.weight(1f)
                                )
                                ActionMenuBtn(
                                    label = "Laudos",
                                    icon = Icons.Default.FactCheck,
                                    onClick = { onNavigateToSection("laudos?section=laudos") },
                                    modifier = Modifier.weight(1f)
                                )
                                ActionMenuBtn(
                                    label = "Parâmetros",
                                    icon = Icons.Default.Settings,
                                    onClick = { onNavigateToSection("parametros") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Maintenances List Layout
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Próximas Manutenções",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Ver tudo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onNavigateToSection("ordens_servico?filter=abertas_pendentes") }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (upcomingOrders.isEmpty()) {
                        // Custom empty card fitting "Sleek" UI
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Nenhuma manutenção programada.",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            upcomingOrders.forEach { order ->
                                val clientName = clientes.find { it.id == order.clienteId }?.nome ?: "Cliente Geral"
                                val techName = tecnicos.find { it.id == order.tecnicoId }?.nome ?: "Sem Técnico"

                                val parsedDate = remember(order.dataAgendada) {
                                    if (order.dataAgendada.isBlank()) return@remember null
                                    val pattern = Regex("""(\d{2})/(\d{2})/(\d{4})""")
                                    val match = pattern.find(order.dataAgendada)
                                    if (match != null) {
                                        val (day, month, year) = match.destructured
                                        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
                                        try { sdf.parse("$day/$month/$year") } catch (e: Exception) { null }
                                    } else null
                                }

                                val isToday = remember(parsedDate) {
                                    if (parsedDate != null) {
                                        val orderCal = java.util.Calendar.getInstance().apply {
                                            time = parsedDate
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        val todayCal = java.util.Calendar.getInstance().apply {
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        orderCal.timeInMillis == todayCal.timeInMillis
                                    } else {
                                        false
                                    }
                                }

                                val isOverdue = remember(parsedDate) {
                                    if (parsedDate != null) {
                                        val orderCal = java.util.Calendar.getInstance().apply {
                                            time = parsedDate
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        val todayCal = java.util.Calendar.getInstance().apply {
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        orderCal.timeInMillis < todayCal.timeInMillis
                                    } else {
                                        false
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        .clickable { onNavigateToSection("ordem_detalhes/${order.id}") }
                                        .padding(16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        // Empresa / Cliente
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = clientName,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(
                                                            if (order.status.equals("Pendente", ignoreCase = true)) Color(0xFFFEF3C7)
                                                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                        )
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = order.status.uppercase(),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (order.status.equals("Pendente", ignoreCase = true)) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }

                                        // Details: Tipo, Técnico, Data
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(
                                                    imageVector = Icons.Default.Handyman,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${order.tipoServico} • Técnico: $techName",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CalendarToday,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Agendado para: ${order.dataAgendada}",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                if (isToday) {
                                                     Box(
                                                         modifier = Modifier
                                                             .clip(RoundedCornerShape(4.dp))
                                                             .background(Color(0xFF22C55E)) // Green for HOJE
                                                             .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                                     ) {
                                                         Text(
                                                             text = "HOJE",
                                                             fontSize = 9.sp,
                                                             fontWeight = FontWeight.Black,
                                                             color = Color.White
                                                         )
                                                     }
                                                } else if (isOverdue) {
                                                     Box(
                                                         modifier = Modifier
                                                             .clip(RoundedCornerShape(4.dp))
                                                             .background(Color(0xFFEF4444)) // Red for ATRASADA
                                                             .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                                     ) {
                                                         Text(
                                                             text = "ATRASADA",
                                                             fontSize = 9.sp,
                                                             fontWeight = FontWeight.Black,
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
                }
            }
            // System Actions Grid or other remaining content after operations
        }
    }
}

    // Modal de Câmera para leitura do QR Code
    if (showScannerModal) {
        Dialog(
            onDismissRequest = {
                showScannerModal = false
                isReadingActive = false
                detectedEquipment = null
                unknownScannedCode = null
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = false
            )
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (hasCameraPermission) {
                        CameraXQrScannerView(
                            isReadingActive = isReadingActive && detectedEquipment == null && unknownScannedCode == null,
                            onQrCodeScanned = { rawText ->
                                val cleanId = QrCodeUtils.extractEquipmentIdFromQr(rawText)
                                // Feedback tátil imediato
                                try {
                                    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        vibrator?.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE))
                                    } else {
                                        @Suppress("DEPRECATION")
                                        vibrator?.vibrate(70)
                                    }
                                } catch (_: Exception) {}

                                val found = equipamentos.firstOrNull {
                                    it.id.equals(cleanId, ignoreCase = true) ||
                                    it.tag.equals(cleanId, ignoreCase = true) ||
                                    it.numeroSerie.equals(cleanId, ignoreCase = true) ||
                                    (cleanId.isNotBlank() && (it.id.contains(cleanId, ignoreCase = true) || cleanId.contains(it.id, ignoreCase = true)))
                                }
                                if (found != null) {
                                    isReadingActive = false
                                    detectedEquipment = found
                                } else {
                                    isReadingActive = false
                                    unknownScannedCode = cleanId
                                }
                            }
                        )
                        ScannerOverlayBox()
                    } else {
                        // Sem permissão de câmera
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0189FB).copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Permissão da Câmera",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Para escanear o QR code da etiqueta do equipamento, permita o acesso à câmera.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB))
                            ) {
                                Text("Permitir Câmera", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Barra superior com botão fechar e título
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    showScannerModal = false
                                    isReadingActive = false
                                    detectedEquipment = null
                                    unknownScannedCode = null
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fechar Scanner",
                                    tint = Color.White
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Black.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "Escanear QR Code",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }

                            Spacer(modifier = Modifier.size(48.dp))
                        }
                    }

                    // Instrução e Opção de Simulação/Teste inferior
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(20.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.75f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Aponte a câmera para a etiqueta do equipamento",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                                if (equipamentos.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Simular: Encontrado",
                                            color = Color(0xFF35A2FF),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val sample = equipamentos.first()
                                                    isReadingActive = false
                                                    detectedEquipment = sample
                                                    unknownScannedCode = null
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                        Text(
                                            text = "Simular: Não Encontrado",
                                            color = Color(0xFFF87171),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    isReadingActive = false
                                                    detectedEquipment = null
                                                    unknownScannedCode = "UNKNOWN_CODE"
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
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

    // Popup de Equipamento Identificado com sucesso
    if (detectedEquipment != null) {
        val eq = detectedEquipment!!
        val clienteNome = clientes.firstOrNull { it.id == eq.clienteId }?.nome ?: "Cliente Geral"
        val ambienteNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Ambiente Geral"

        AlertDialog(
            onDismissRequest = {
                detectedEquipment = null
                isReadingActive = true
            },
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(34.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Equipamento Encontrado!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Crachá TAG
                    Surface(
                        color = Color(0xFF0189FB).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "TAG: ${eq.tag.ifBlank { "S/ TAG" }}",
                            color = Color(0xFF0189FB),
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = "${eq.marca} • ${eq.capacidadeBtu} BTU/h",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Modelo: ${eq.modelo.ifBlank { "Não informado" }}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Cliente:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(clienteNome, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ambiente:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(ambienteNome, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tipo:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(eq.tipo, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Botão 1: Abrir Tela do Equipamento
                    Button(
                        onClick = {
                            val targetId = eq.id
                            detectedEquipment = null
                            showScannerModal = false
                            isReadingActive = false
                            onNavigateToSection("equipamento_detalhes/$targetId")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir Tela do Equipamento", fontWeight = FontWeight.Bold)
                    }

                    // Botão 2: Cadastrar Ordem de Serviço
                    Button(
                        onClick = {
                            val targetId = eq.id
                            detectedEquipment = null
                            showScannerModal = false
                            isReadingActive = false
                            onNavigateToSection("ordem_form?ordemId=0&equipamentoId=$targetId")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cadastrar Ordem de Serviço", fontWeight = FontWeight.Bold)
                    }

                    // Botão 3: Escanear Outro
                    TextButton(
                        onClick = {
                            detectedEquipment = null
                            isReadingActive = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Escanear Outro", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            dismissButton = null,
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Popup de Equipamento Não Encontrado
    if (unknownScannedCode != null) {
        AlertDialog(
            onDismissRequest = {
                unknownScannedCode = null
                isReadingActive = true
            },
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(34.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Equipamento não encontrado",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Esse QR code não corresponde a nenhum equipamento cadastrado da sua conta.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        unknownScannedCode = null
                        isReadingActive = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tentar Novamente", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        unknownScannedCode = null
                        showScannerModal = false
                        isReadingActive = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Fechar")
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
fun ActionMenuBtn(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
    val bgColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val iconColor = if (isDark) Color(0xFF35A2FF) else MaterialTheme.colorScheme.primary
    val borderColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else Color(0xFFE2E8F0)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f) // Slightly horizontal for a modern grid balance
                .clip(RoundedCornerShape(20.dp))
                .background(bgColor)
                .border(
                    BorderStroke(0.5.dp, borderColor),
                    RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
