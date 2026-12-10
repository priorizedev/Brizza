package com.priorizedev.brizza.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.ui.components.NovoEquipamentoForm
import com.priorizedev.brizza.ui.components.EquipamentoDetalhesFotosCard
import com.priorizedev.brizza.ui.components.EquipamentoDetalhesSectionCard
import com.priorizedev.brizza.ui.components.EtiquetaFullscreenViewerDialog
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import androidx.compose.ui.platform.testTag
import java.text.SimpleDateFormat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import android.app.Activity
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipamentoDetalhesScreen(
    equipamentoId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onNavigateToOrdemDetalhes: (String) -> Unit,
    onNavigateToOrdensServico: () -> Unit
) {
    val equipamentoState = viewModel.getEquipamentoByIdFlow(equipamentoId).collectAsStateWithLifecycle(initialValue = null)
    val ordensState = viewModel.getOrdensPorEquipamentoFlow(equipamentoId).collectAsStateWithLifecycle(initialValue = emptyList())
    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
    val context = androidx.compose.ui.platform.LocalContext.current
    
    var specsExpanded by remember { mutableStateOf(true) }
    var locationExpanded by remember { mutableStateOf(true) }
    var obsExpanded by remember { mutableStateOf(true) }
    var expandedEtiquetaPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showAddOrdemDialog by remember { mutableStateOf(false) }
    var showEditEquipamentoDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showTimelineScreen by remember { mutableStateOf(false) }
    var showMoveEquipamentoDialog by remember { mutableStateOf(false) }
    var targetMoveAmbiente by remember { mutableStateOf<Ambiente?>(null) }
    var showMoveConfirmDialog by remember { mutableStateOf(false) }
    
    val ordensConcluidas = remember(ordensState.value) {
        ordensState.value.filter { os ->
            val st = os.status.trim().lowercase()
            st == "concluída" || st == "concluído" || st == "concluido"
        }.sortedWith(Comparator { o1, o2 ->
            val d1 = o1.dataAgendada.ifEmpty { "00/00/0000" }
            val d2 = o2.dataAgendada.ifEmpty { "00/00/0000" }
            d2.compareTo(d1)
        })
    }
    
    val equipamento = equipamentoState.value

    if (showTimelineScreen && equipamento != null) {
        EquipamentoTimelineScreen(
            equipamento = equipamento,
            ordensConcluidas = ordensConcluidas,
            tecnicos = tecnicos,
            onBack = { showTimelineScreen = false },
            onNavigateToOrdemDetalhes = onNavigateToOrdemDetalhes,
            onNavigateToOrdensServico = onNavigateToOrdensServico,
            viewModel = viewModel
        )
        return
    }

    val ambienteState = remember(equipamento?.ambienteId) {
        val ambId = equipamento?.ambienteId ?: ""
        if (ambId.isNotBlank()) {
            viewModel.getAmbienteFlow(ambId)
        } else {
            kotlinx.coroutines.flow.flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    val allAmbientes by viewModel.getAmbientesPorClienteFlow(equipamento?.clienteId ?: "").collectAsStateWithLifecycle(initialValue = emptyList())

    if (showEditEquipamentoDialog && equipamento != null) {
        NovoEquipamentoForm(
            clienteId = equipamento.clienteId,
            preselectedAmbiente = ambienteState.value,
            ambientes = allAmbientes,
            equipamentoToEdit = equipamento,
            viewModel = viewModel,
            onDismiss = { showEditEquipamentoDialog = false },
            onSuccess = {
                showEditEquipamentoDialog = false
            }
        )
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Ficha do Equipamento",
                    subtitle = if (equipamento != null) listOf(equipamento.tag, equipamento.marca).filter { it.isNotBlank() }.joinToString(" • ") else "",
                    applyStatusBarPadding = true,
                    onBackClick = onBack,
                    actions = {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Mais Opções",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Linha do Tempo de Serviços") },
                                    leadingIcon = { Icon(Icons.Default.Timeline, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        menuExpanded = false
                                        showTimelineScreen = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Adicionar Ordem de Serviço") },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.requestNewOrderFlow(equipamento)
                                        onNavigateToOrdensServico()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Editar Equipamento") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        showEditEquipamentoDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Mover Equipamento") },
                                    leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        menuExpanded = false
                                        targetMoveAmbiente = null
                                        showMoveEquipamentoDialog = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Excluir", color = MaterialTheme.colorScheme.error) },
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
        if (equipamento == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Carregando informações...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }
        } else {
            val ambiente = ambienteState.value
            val cliente = clientes.find { it.id == equipamento.clienteId }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // HIGHLIGHT CARD: Modern white card with Brand & BTUs side-by-side, TAG below, and Status on the right
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(22.dp)
                            ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                // Brand and BTUs side-by-side without snowflake (asterisk) icon - larger font
                                Text(
                                    text = "${equipamento.marca} ${equipamento.capacidadeBtu}",
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                
                                Spacer(modifier = Modifier.height(2.dp))
                                
                                // Tag under brand and BTUs
                                Text(
                                    text = "TAG: ${equipamento.tag}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                
                                Spacer(modifier = Modifier.height(2.dp))
                                
                                // Ambiente under Tag
                                Text(
                                    text = ambiente?.nome ?: "Ambiente não cadastrado",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            
                            // Status Badge on the right side
                            val statusColors = when (equipamento.status.lowercase()) {
                                "ativo" -> Color(0xFF10B981) to Color(0xFFECFDF5)
                                "inativo" -> Color(0xFF64748B) to Color(0xFFF8FAFC)
                                "manutenção", "manutencao" -> Color(0xFFF59E0B) to Color(0xFFFFF3E0)
                                else -> Color(0xFF10B981) to Color(0xFFECFDF5)
                            }
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(statusColors.second)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(statusColors.first)
                                    )
                                    Text(
                                        text = equipamento.status.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColors.first
                                    )
                                }
                            }
                        }
                    }
                }

                // Section: Especificações Técnicas
                item {
                    EquipamentoDetalhesSectionCard(
                        title = "ESPECIFICAÇÕES TÉCNICAS",
                        icon = Icons.Default.Description,
                        expanded = specsExpanded,
                        onToggle = { specsExpanded = !specsExpanded }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    ModernSpecGridItem(
                                        label = "Modelo",
                                        value = equipamento.modelo.ifEmpty { "Não Informado" },
                                        icon = Icons.Default.Description,
                                        iconTint = Color(0xFF0189FB),
                                        iconBgColor = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF)
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    ModernSpecGridItem(
                                        label = "Tipo",
                                        value = equipamento.tipo,
                                        icon = Icons.Default.Dashboard,
                                        iconTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF0F172A),
                                        iconBgColor = if (isDark) Color(0xFF1E293B) else Color(0xFFEBF5FF)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    ModernSpecGridItem(
                                        label = "Gás Refrigerante",
                                        value = equipamento.fluidoRefrigerante,
                                        icon = Icons.Default.Opacity,
                                        iconTint = Color(0xFF10B981),
                                        iconBgColor = if (isDark) Color(0xFF064E3B).copy(alpha = 0.4f) else Color(0xFFECFDF5)
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    ModernSpecGridItem(
                                        label = "Ciclo",
                                        value = equipamento.ciclo,
                                        icon = Icons.Default.Sync,
                                        iconTint = Color(0xFFF59E0B),
                                        iconBgColor = if (isDark) Color(0xFF78350F).copy(alpha = 0.4f) else Color(0xFFFEF3C7)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    ModernSpecGridItem(
                                        label = "Sistema",
                                        value = equipamento.sistema,
                                        icon = Icons.Default.Settings,
                                        iconTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        iconBgColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    val formattedTensao = if (equipamento.tensao.endsWith("V", ignoreCase = true)) equipamento.tensao else "${equipamento.tensao}V"
                                    ModernSpecGridItem(
                                        label = "Tensão / Potência",
                                        value = "$formattedTensao / ${if (equipamento.potenciaW.isEmpty()) "N/I" else "${equipamento.potenciaW}W"}",
                                        icon = Icons.Default.Bolt,
                                        iconTint = Color(0xFF8B5CF6),
                                        iconBgColor = if (isDark) Color(0xFF581C87).copy(alpha = 0.4f) else Color(0xFFF3E8FF)
                                    )
                                }
                            }
                        }
                    }
                }

                // Section: Instalação & Localização
                item {
                    EquipamentoDetalhesSectionCard(
                        title = "INSTALAÇÃO & LOCALIZAÇÃO",
                        icon = Icons.Default.LocationOn,
                        expanded = locationExpanded,
                        onToggle = { locationExpanded = !locationExpanded }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Item 1: Cliente
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Business,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cliente",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = cliente?.nome ?: "Não Informado",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            HorizontalDivider(
                                color = if (isDark) Color(0xFF243249) else Color(0xFFF1F5F9),
                                thickness = 1.dp
                            )

                            // Item 2: Ambiente
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ambiente",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = ambiente?.nome ?: "Não Informado",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            HorizontalDivider(
                                color = if (isDark) Color(0xFF243249) else Color(0xFFF1F5F9),
                                thickness = 1.dp
                            )

                            // Item 3: Data de Instalação
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFEBF5FF),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Data de Instalação",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = equipamento.dataInstalacao.ifEmpty { "Não Registrada" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Section: Fotos do Equipamento (fechada por padrão, mesmo design das fotos na OS)
                item {
                    EquipamentoDetalhesFotosCard(
                        fotos = equipamento.getFotos(),
                        onViewPhoto = { label, uri ->
                            expandedEtiquetaPhoto = label to uri
                        },
                        onAddFotosClick = {
                            if (!viewModel.premiumAtivo.value) {
                                viewModel.triggerLimitation("Limite do Plano FREE! O anexo de fotos nos Equipamentos é exclusivo do plano PREMIUM.")
                            } else {
                                showEditEquipamentoDialog = true
                            }
                        }
                    )
                }

                // Section: Observações
                if (equipamento.observacoes.isNotEmpty()) {
                    item {
                        EquipamentoDetalhesSectionCard(
                            title = "OBSERVAÇÕES",
                            icon = Icons.Default.Comment,
                            expanded = obsExpanded,
                            onToggle = { obsExpanded = !obsExpanded }
                        ) {
                            Text(
                                text = equipamento.observacoes,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Bottom Section: Work Orders List (Ordens de Serviço do Equipamento)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Histórico de Ordens de Serviço",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${ordensState.value.size}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (ordensState.value.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Nenhuma Ordem de Serviço registrada para esta máquina.",
                                    fontSize = 13.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(ordensState.value) { os ->
                        val statusColor = when (os.status) {
                            "Aberta" -> Color(0xFF0189FB)
                            "Programada" -> Color(0xFF8B5CF6)
                            "Em Andamento", "Em andamento", "Pendente" -> Color(0xFFF59E0B)
                            "Concluída", "Concluído", "Concluido" -> Color(0xFF10B981)
                            else -> Color(0xFF64748B)
                        }
                        
                        val statusLabel = when (os.status) {
                            "Aberta" -> "Aberta"
                            "Programada" -> "Programada"
                            "Em Andamento", "Em andamento", "Pendente" -> "Pendente"
                            "Concluída", "Concluído", "Concluido" -> "Concluída"
                            else -> os.status
                        }

                        val tecnico = tecnicos.find { it.id == os.tecnicoId }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onNavigateToOrdemDetalhes(os.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                // Left colored stripe/border matching status
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(statusColor)
                                )

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        // Title: Service Type | Scheduled Date
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val displayTipo = if (os.tipoServico.uppercase() == "PROGRAMADA") "Programada" else os.tipoServico
                                            val tipoColor = if (displayTipo == "Programada") Color(0xFF8B5CF6) else MaterialTheme.colorScheme.onSurface
                                            Text(
                                                text = displayTipo,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tipoColor
                                            )
                                            Text(
                                                text = "| ${os.dataAgendada}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color.Gray
                                            )
                                        }
 
                                        // Brand & BTU
                                        Text(
                                            text = "${equipamento.marca} ${equipamento.capacidadeBtu} BTU/h",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
 
                                        // Tech Name
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Téc:",
                                                fontSize = 12.sp,
                                                color = Color.Gray
                                            )
                                            Text(
                                                text = tecnico?.nome ?: "Não Atribuído",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
 
                                    // Status Badge on the right
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(statusColor)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // End spacing in LazyColumn
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
    }

    if (showDeleteConfirmDialog && equipamento != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Excluir Equipamento") },
            text = { Text("Aviso importante: Ao excluir o equipamento \"${equipamento.marca} (${equipamento.tag})\", todas as ordens de serviço vinculadas a ele também serão excluídas definitivamente. Deseja prosseguir?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.excluirEquipamentoComOrdens(equipamento, ordensState.value)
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

    expandedEtiquetaPhoto?.let { (label, path) ->
        EtiquetaFullscreenViewerDialog(
            title = label,
            imageModel = path,
            onDismiss = { expandedEtiquetaPhoto = null }
        )
    }

    if (showMoveEquipamentoDialog && equipamento != null) {
        val currentAmbienteObj = ambienteState.value
        val currentAmbienteNome = currentAmbienteObj?.nome ?: "Sem ambiente vinculado"
        val allAmbientes by viewModel.ambientesState.collectAsStateWithLifecycle()
        val clientAmbientes = remember(allAmbientes, equipamento.clienteId) {
            allAmbientes.filter { it.clienteId == equipamento.clienteId }
        }
        var destinationDropdownExpanded by remember { mutableStateOf(false) }
        var isDestinationChosen by remember { mutableStateOf(false) }

        val isSameAsCurrent = isDestinationChosen && (
            (targetMoveAmbiente == null && currentAmbienteObj == null) ||
            (targetMoveAmbiente?.id == currentAmbienteObj?.id)
        )
        val canConfirm = isDestinationChosen && !isSameAsCurrent

        AlertDialog(
            onDismissRequest = {
                showMoveEquipamentoDialog = false
                targetMoveAmbiente = null
            },
            icon = {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DriveFileMove,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Mover Equipamento",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${equipamento.tag} • ${equipamento.marca} ${equipamento.modelo}".trim(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Card 1: Ambiente Atual
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (currentAmbienteObj != null) Icons.Default.MeetingRoom else Icons.Default.Block,
                                    contentDescription = null,
                                    tint = if (currentAmbienteObj != null) MaterialTheme.colorScheme.primary else Color.Gray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ambiente Atual",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = currentAmbienteNome,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Seta indicativa
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Card 2: Novo Destino (Dropdown)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Novo Ambiente (Destino) *",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            val displayText = if (!isDestinationChosen) {
                                "Selecione o destino..."
                            } else if (targetMoveAmbiente == null) {
                                "Sem ambiente (Desvincular)"
                            } else {
                                targetMoveAmbiente!!.nome
                            }

                            OutlinedTextField(
                                value = displayText,
                                onValueChange = {},
                                readOnly = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isDestinationChosen && targetMoveAmbiente == null) Icons.Default.Block else Icons.Default.MeetingRoom,
                                        contentDescription = null,
                                        tint = if (!isDestinationChosen) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                textStyle = LocalTextStyle.current.copy(
                                    color = if (!isDestinationChosen) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isDestinationChosen) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 13.5.sp
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { destinationDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = destinationDropdownExpanded,
                                onDismissRequest = { destinationDropdownExpanded = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)), RoundedCornerShape(14.dp))
                                    .widthIn(min = 260.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Block,
                                            contentDescription = null,
                                            tint = Color.Gray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Column {
                                            Text(
                                                "Sem ambiente (Desvincular)",
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (currentAmbienteObj == null) {
                                                Text("(Já está sem ambiente)", fontSize = 10.sp, color = Color.Gray)
                                            }
                                        }
                                    },
                                    onClick = {
                                        targetMoveAmbiente = null
                                        isDestinationChosen = true
                                        destinationDropdownExpanded = false
                                    }
                                )
                                if (clientAmbientes.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    clientAmbientes.forEach { amb ->
                                        val isCurrent = amb.id == currentAmbienteObj?.id
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.MeetingRoom,
                                                    contentDescription = null,
                                                    tint = if (isCurrent) Color.Gray else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = amb.nome,
                                                        fontWeight = if (isCurrent) FontWeight.Normal else FontWeight.SemiBold,
                                                        color = if (isCurrent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (isCurrent) {
                                                        Text(
                                                            text = "Atual",
                                                            fontSize = 10.5.sp,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                targetMoveAmbiente = amb
                                                isDestinationChosen = true
                                                destinationDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (isSameAsCurrent) {
                            Text(
                                text = "⚠️ O equipamento já está neste ambiente.",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )
                        } else if (isDestinationChosen) {
                            Text(
                                text = "Será movido para: ${targetMoveAmbiente?.nome ?: "Sem ambiente vinculado"}",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val novoAmbienteNome = targetMoveAmbiente?.nome ?: "Sem ambiente (Desvinculado)"
                        val updated = equipamento.copy(ambienteId = targetMoveAmbiente?.id ?: "")
                        viewModel.salvarEquipamento(updated)
                        Toast.makeText(context, "Equipamento movido com sucesso para '$novoAmbienteNome'!", Toast.LENGTH_LONG).show()
                        showMoveEquipamentoDialog = false
                        targetMoveAmbiente = null
                    },
                    enabled = canConfirm,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mover Equipamento", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMoveEquipamentoDialog = false
                        targetMoveAmbiente = null
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancelar", fontWeight = FontWeight.SemiBold)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    if (showEditEquipamentoDialog && equipamento != null) {
        // old dialog code replaced
    }

    if (showAddOrdemDialog && equipamento != null) {
        var selectedTecnico by remember { mutableStateOf(tecnicos.firstOrNull()) }
        var tipoServico by remember { mutableStateOf("Corretiva") }
        var prioridade by remember { mutableStateOf("Média") }
        var descricao by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("Aberta") }
        var dataAgendada by remember {
            mutableStateOf(
                java.text.SimpleDateFormat(
                    "dd/MM/yyyy",
                    java.util.Locale.getDefault()
                ).format(java.util.Date())
            )
        }

        var tecExpanded by remember { mutableStateOf(false) }
        var tipoExpanded by remember { mutableStateOf(false) }
        var prioExpanded by remember { mutableStateOf(false) }
        var showCadastroTecnicoDialog by remember { mutableStateOf(false) }
        val context = androidx.compose.ui.platform.LocalContext.current

        LaunchedEffect(tecnicos, showCadastroTecnicoDialog) {
            if (!showCadastroTecnicoDialog && selectedTecnico == null && tecnicos.size == 1) {
                selectedTecnico = tecnicos.firstOrNull()
            }
        }

        if (showCadastroTecnicoDialog) {
            Dialog(
                onDismissRequest = { showCadastroTecnicoDialog = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                CadastroTecnicoScreen(
                    viewModel = viewModel,
                    onBack = { showCadastroTecnicoDialog = false }
                )
            }
        }

        AlertDialog(
            onDismissRequest = { showAddOrdemDialog = false },
            title = { Text("Nova Ordem de Serviço", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedTecnico?.nome ?: "Selecionar Técnico...",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Técnico Responsável") },
                            trailingIcon = {
                                IconButton(onClick = { tecExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tecExpanded = true }
                        )
                        DropdownMenu(
                            expanded = tecExpanded,
                            onDismissRequest = { tecExpanded = false }
                        ) {
                            if (tecnicos.isEmpty()) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                    text = { Text("Nenhum técnico cadastrado") },
                                    onClick = { tecExpanded = false }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color(0xFF0189FB)) },
                                    text = { Text("Cadastrar técnico", fontWeight = FontWeight.Bold, color = Color(0xFF0189FB)) },
                                    onClick = {
                                        tecExpanded = false
                                        showCadastroTecnicoDialog = true
                                    }
                                )
                            } else {
                                tecnicos.forEach { tec ->
                                    DropdownMenuItem(
                                        text = { Text(tec.nome) },
                                        onClick = {
                                            selectedTecnico = tec
                                            tecExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = tipoServico,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tipo de Serviço") },
                            trailingIcon = {
                                IconButton(onClick = { tipoExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tipoExpanded = true }
                        )
                        DropdownMenu(
                            expanded = tipoExpanded,
                            onDismissRequest = { tipoExpanded = false }
                        ) {
                            listOf("Preventiva", "Corretiva", "Instalação", "Orçamento").forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t) },
                                    onClick = {
                                        tipoServico = t
                                        tipoExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = prioridade,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Prioridade") },
                            trailingIcon = {
                                IconButton(onClick = { prioExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { prioExpanded = true }
                        )
                        DropdownMenu(
                            expanded = prioExpanded,
                            onDismissRequest = { prioExpanded = false }
                        ) {
                            listOf("Baixa", "Média", "Alta").forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p) },
                                    onClick = {
                                        prioridade = p
                                        prioExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = dataAgendada,
                        onValueChange = { dataAgendada = it },
                        label = { Text("Data Agendada") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = descricao,
                        onValueChange = { descricao = it },
                        label = { Text("Descrição / Sintomas") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedTecnico == null) {
                            Toast.makeText(context, "Por favor, cadastre ou selecione um Técnico!", Toast.LENGTH_SHORT).show()
                        } else if (descricao.isBlank()) {
                            Toast.makeText(context, "O campo Descrição é obrigatório!", Toast.LENGTH_SHORT).show()
                        } else {
                            val novaOrdem = com.priorizedev.brizza.data.model.OrdemServico(
                                id = com.priorizedev.brizza.data.model.generateOrdemServicoId(),
                                clienteId = equipamento.clienteId,
                                tecnicoId = selectedTecnico!!.id,
                                equipamentoId = equipamento.id,
                                tipoServico = tipoServico,
                                dataAgendada = dataAgendada.trim(),
                                descricao = descricao.trim(),
                                status = status,
                                prioridade = prioridade
                            )
                            viewModel.salvarOrdemServico(novaOrdem)
                            showAddOrdemDialog = false
                            Toast.makeText(context, "Ordem de serviço aberta com sucesso!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Criar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddOrdemDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun TechnicalSpecItem(
    label: String,
    value: String,
    icon: ImageVector,
    valueUnderneath: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = value,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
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
fun ModernSpecGridItem(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBgColor: Color = iconTint.copy(alpha = 0.12f)
) {
    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0xFF161E2E) else Color.White,
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(iconBgColor, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = value,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipamentoTimelineScreen(
    equipamento: Equipamento,
    ordensConcluidas: List<OrdemServico>,
    tecnicos: List<Tecnico>,
    onBack: () -> Unit,
    onNavigateToOrdemDetalhes: (String) -> Unit,
    onNavigateToOrdensServico: () -> Unit,
    viewModel: ClimaGestViewModel
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Linha do Tempo",
                subtitle = "${equipamento.tipo} ${equipamento.marca} (${equipamento.tag})",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "${ordensConcluidas.size} Concluída(s)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (ordensConcluidas.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = "Nenhuma Ordem Concluída",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "As ordens de serviço finalizadas para este equipamento aparecerão aqui em ordem cronológica.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            onBack()
                            viewModel.requestNewOrderFlow(equipamento)
                            onNavigateToOrdensServico()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Criar Ordem de Serviço")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                itemsIndexed(ordensConcluidas) { index, os ->
                    val tecnico = tecnicos.find { it.id == os.tecnicoId }
                    val tecNome = tecnico?.nome ?: "Técnico Não Atribuído"

                    EquipamentoTimelineItem(
                        ordem = os,
                        tecnicoNome = tecNome,
                        isFirst = index == 0,
                        isLast = index == ordensConcluidas.size - 1,
                        onClick = {
                            onNavigateToOrdemDetalhes(os.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun EquipamentoTimelineItem(
    ordem: OrdemServico,
    tecnicoNome: String,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val serviceColor = when (ordem.tipoServico.lowercase()) {
        "preventiva", "pmoc" -> Color(0xFF10B981)
        "corretiva" -> Color(0xFFF59E0B)
        "instalação", "instalacao" -> Color(0xFF0189FB)
        "higienização", "higienizacao", "limpeza" -> Color(0xFF06B6D4)
        "orçamento", "orcamento" -> Color(0xFF8B5CF6)
        else -> Color(0xFF10B981)
    }

    val serviceIcon = when (ordem.tipoServico.lowercase()) {
        "preventiva", "pmoc" -> Icons.Default.Verified
        "corretiva" -> Icons.Default.Build
        "instalação", "instalacao" -> Icons.Default.Settings
        "higienização", "higienizacao", "limpeza" -> Icons.Default.AcUnit
        else -> Icons.Default.CheckCircle
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // TIMELINE AXIS
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(36.dp)
        ) {
            // Top connecting line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(14.dp)
                    .background(if (isFirst) Color.Transparent else serviceColor.copy(alpha = 0.35f))
            )

            // Timeline Node Circle
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(serviceColor)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = serviceIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Bottom connecting line extending down
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else serviceColor.copy(alpha = 0.35f))
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // TIMELINE CONTENT CARD - Thin light gray border, 0.dp elevation, modern layout
        Card(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 12.dp)
                .clickable { onClick() },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header row: Service Type Badge ON THE LEFT, Date WITHOUT CONTAINER ON THE RIGHT
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT: Service Type Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(serviceColor.copy(alpha = 0.12f))
                            .border(0.5.dp, serviceColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = serviceIcon,
                                contentDescription = null,
                                tint = serviceColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = ordem.tipoServico.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = serviceColor,
                                maxLines = 1
                            )
                        }
                    }

                    // RIGHT: Date WITHOUT CONTAINER
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = ordem.dataAgendada.ifEmpty { "Data N/I" },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Order Number & Price/Value
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ordem #${ordem.numeroOrdem}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (ordem.valorServico > 0) {
                        Text(
                            text = String.format(Locale.getDefault(), "R$ %.2f", ordem.valorServico),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Technician: person icon + technician name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = tecnicoNome,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
