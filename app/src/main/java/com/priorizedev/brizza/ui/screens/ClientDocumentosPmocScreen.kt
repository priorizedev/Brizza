package com.priorizedev.brizza.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PmocRotinasHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface ClientDocumentosRoute {
    data object Hub : ClientDocumentosRoute
    data object PmocList : ClientDocumentosRoute
    data class PmocDetalhes(val pmocId: String) : ClientDocumentosRoute
    data class PmocCronograma(val pmocId: String) : ClientDocumentosRoute
    data class PmocRotinas(val pmocId: String, val initialVisitNumber: Int) : ClientDocumentosRoute
    data class PmocVisitaDetalhe(val pmocId: String, val visitaId: String) : ClientDocumentosRoute
    data class PmocAssinaturas(val pmocId: String) : ClientDocumentosRoute
}

/**
 * Fluxo completo de Documentos na Área do Cliente (100% somente leitura).
 * Permite navegar em Documentos -> PMOC (Planos de Controle do cliente) ->
 * Detalhes, Cronograma de visitas, Rotinas da visita, Detalhes da visita, Assinaturas e PDF Minimalista.
 */
@Composable
fun ClientDocumentosPmocFlowScreen(
    client: Cliente,
    clientPmocs: List<PmocReport>,
    isAcessoAtivo: Boolean,
    viewModel: ClimaGestViewModel,
    onClose: () -> Unit
) {
    var route by remember { mutableStateOf<ClientDocumentosRoute>(ClientDocumentosRoute.Hub) }

    fun navigateBack() {
        route = when (val current = route) {
            ClientDocumentosRoute.Hub -> {
                onClose()
                ClientDocumentosRoute.Hub
            }
            ClientDocumentosRoute.PmocList -> ClientDocumentosRoute.Hub
            is ClientDocumentosRoute.PmocDetalhes -> ClientDocumentosRoute.PmocList
            is ClientDocumentosRoute.PmocCronograma -> ClientDocumentosRoute.PmocDetalhes(current.pmocId)
            is ClientDocumentosRoute.PmocRotinas -> ClientDocumentosRoute.PmocCronograma(current.pmocId)
            is ClientDocumentosRoute.PmocVisitaDetalhe -> ClientDocumentosRoute.PmocDetalhes(current.pmocId)
            is ClientDocumentosRoute.PmocAssinaturas -> ClientDocumentosRoute.PmocDetalhes(current.pmocId)
        }
    }

    BackHandler {
        navigateBack()
    }

    when (val current = route) {
        ClientDocumentosRoute.Hub -> {
            ClientDocumentosHubScreen(
                pmocsCount = clientPmocs.size,
                isAcessoAtivo = isAcessoAtivo,
                onOpenPmoc = { route = ClientDocumentosRoute.PmocList },
                onBack = onClose
            )
        }

        ClientDocumentosRoute.PmocList -> {
            ClientPmocListScreen(
                client = client,
                clientPmocs = clientPmocs,
                isAcessoAtivo = isAcessoAtivo,
                onSelectPmoc = { pmocId ->
                    // Garante que apenas PMOCs pertencentes ao cliente logado possam ser abertos
                    if (clientPmocs.any { it.id == pmocId && it.clienteId == client.id }) {
                        route = ClientDocumentosRoute.PmocDetalhes(pmocId)
                    }
                },
                onBack = { navigateBack() }
            )
        }

        is ClientDocumentosRoute.PmocDetalhes -> {
            PmocVisitaDetalhesScreen(
                pmocId = current.pmocId,
                viewModel = viewModel,
                onBack = { navigateBack() },
                onStartVisit = { _, _ -> /* Somente leitura na área do cliente */ },
                onOpenCronograma = { id ->
                    route = ClientDocumentosRoute.PmocCronograma(id)
                },
                onOpenAssinaturas = { id ->
                    route = ClientDocumentosRoute.PmocAssinaturas(id)
                },
                onOpenVisitDetail = { id, visitaId ->
                    route = ClientDocumentosRoute.PmocVisitaDetalhe(id, visitaId)
                },
                isReadOnly = true
            )
        }

        is ClientDocumentosRoute.PmocCronograma -> {
            PmocCronogramaVisitasScreen(
                pmocId = current.pmocId,
                viewModel = viewModel,
                onSelectVisit = { id, visitNum ->
                    route = ClientDocumentosRoute.PmocRotinas(id, visitNum)
                },
                onBack = { navigateBack() }
            )
        }

        is ClientDocumentosRoute.PmocRotinas -> {
            PmocCronogramaRotinasScreen(
                pmocId = current.pmocId,
                initialVisitNumber = current.initialVisitNumber,
                viewModel = viewModel,
                onBack = { navigateBack() },
                isReadOnly = true
            )
        }

        is ClientDocumentosRoute.PmocVisitaDetalhe -> {
            PmocVisitaHistoricoDetalheScreen(
                pmocId = current.pmocId,
                visitaId = current.visitaId,
                viewModel = viewModel,
                onBack = { navigateBack() },
                onContinueVisit = { _, _ -> /* Somente leitura na área do cliente */ },
                isReadOnly = true
            )
        }

        is ClientDocumentosRoute.PmocAssinaturas -> {
            PmocAssinaturasScreen(
                pmocId = current.pmocId,
                viewModel = viewModel,
                onBack = { navigateBack() },
                isReadOnly = true
            )
        }
    }
}

/**
 * Tela Documentos da Área do Cliente:
 * Orçamentos (Em breve), Laudos (Em breve), PMOC (Ativo) e Garantias (Em breve).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientDocumentosHubScreen(
    pmocsCount: Int,
    isAcessoAtivo: Boolean,
    onOpenPmoc: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Documentos",
                subtitle = "Central de documentos do cliente",
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PmocCanvasBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Orçamentos (Desativado - EM BREVE)
            ClientDocumentoOptionCard(
                title = "Orçamentos",
                subtitle = "Propostas comerciais e orçamentos técnicos",
                icon = Icons.Default.Calculate,
                enabled = false,
                badgeText = "EM BREVE",
                onClick = {},
                modifier = Modifier.testTag("client_docs_orcamentos_card")
            )

            // 2. Laudos (Desativado - EM BREVE)
            ClientDocumentoOptionCard(
                title = "Laudos",
                subtitle = "Laudos técnicos e relatórios de inspeção",
                icon = Icons.Default.AssignmentTurnedIn,
                enabled = false,
                badgeText = "EM BREVE",
                onClick = {},
                modifier = Modifier.testTag("client_docs_laudos_card")
            )

            // 3. PMOC (Ativo)
            val pmocSubtitle = when {
                !isAcessoAtivo -> "Planos de Manutenção, Operação e Controle"
                pmocsCount == 0 -> "Planos de Controle • Nenhum plano cadastrado"
                pmocsCount == 1 -> "Planos de Controle • 1 plano disponível"
                else -> "Planos de Controle • $pmocsCount planos disponíveis"
            }
            ClientDocumentoOptionCard(
                title = "PMOC",
                subtitle = pmocSubtitle,
                icon = Icons.Default.FactCheck,
                enabled = true,
                badgeText = if (isAcessoAtivo && pmocsCount > 0) "$pmocsCount" else null,
                onClick = onOpenPmoc,
                modifier = Modifier.testTag("client_docs_pmoc_card")
            )

            // 4. Garantias (Desativado - EM BREVE)
            ClientDocumentoOptionCard(
                title = "Garantias",
                subtitle = "Certificados e termos de garantia de serviços",
                icon = Icons.Default.VerifiedUser,
                enabled = false,
                badgeText = "EM BREVE",
                onClick = {},
                modifier = Modifier.testTag("client_docs_garantias_card")
            )
        }
    }
}

@Composable
private fun ClientDocumentoOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    badgeText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = if (enabled) MaterialTheme.colorScheme.surface else PmocSlateTrack
    val borderColor = if (enabled) primaryColor.copy(alpha = 0.25f) else PmocSlateBorder
    val iconBgColor = if (enabled) PmocIceBlueBg else PmocSlateBorder
    val iconTint = if (enabled) primaryColor else PmocSlateTextMuted

    Card(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (enabled) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (enabled) 1.2.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            if (enabled) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(primaryColor)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 15.dp)
                    .alpha(if (enabled) 1f else 0.72f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (enabled) PmocSlateTextDark else PmocSlateTextLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (enabled && !badgeText.isNullOrBlank()) {
                            Surface(
                                color = PmocIceBlueBg,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = PmocSlateTextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }

                if (enabled) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PmocIceBlueBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Abrir $title",
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = PmocSlateBorder,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, PmocSlateBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = PmocSlateTextMuted,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = badgeText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                                color = PmocSlateTextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tela PMOC • Planos de Controle da Área do Cliente (somente visualização, sem FAB '+' nem edição).
 * Exibe exclusivamente os PMOCs vinculados ao cliente autenticado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientPmocListScreen(
    client: Cliente,
    clientPmocs: List<PmocReport>,
    isAcessoAtivo: Boolean,
    onSelectPmoc: (String) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")) }

    val ownPmocs = remember(clientPmocs, client.id, isAcessoAtivo) {
        if (!isAcessoAtivo) emptyList()
        else clientPmocs
            .filter { it.clienteId == client.id }
            .sortedByDescending { it.dataGeracao }
    }

    val filteredPmocs = remember(ownPmocs, searchQuery) {
        if (searchQuery.isBlank()) {
            ownPmocs
        } else {
            ownPmocs.filter { pmoc ->
                pmoc.numeroPmoc.contains(searchQuery, ignoreCase = true) ||
                    pmoc.mesRef.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "PMOC • Planos de Controle",
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PmocCanvasBg)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (ownPmocs.isNotEmpty()) {
                CompactOutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Buscar por número do PMOC ou referência...",
                    leadingIcon = Icons.Default.Search,
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { searchQuery = "" },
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
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_pmoc_search_field")
                )
            }

            if (filteredPmocs.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, PmocSlateBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(PmocIceBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (!isAcessoAtivo) Icons.Default.FolderOpen else Icons.Default.Description,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when {
                                !isAcessoAtivo -> "Acesso em vinculação"
                                ownPmocs.isEmpty() -> "Nenhum plano PMOC disponível"
                                else -> "Nenhum PMOC encontrado"
                            },
                            color = PmocSlateTextDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                !isAcessoAtivo -> "Assim que sua conta for vinculada pelo técnico responsável, seus planos PMOC aparecerão aqui."
                                ownPmocs.isEmpty() -> "Quando o técnico gerar um plano de manutenção PMOC para seus equipamentos, ele ficará disponível aqui para consulta."
                                else -> "Tente buscar com outro termo."
                            },
                            fontSize = 12.5.sp,
                            color = PmocSlateTextMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredPmocs, key = { it.id }) { pmoc ->
                        val isSigned = pmoc.assinaturaDigitalTecnico.isNotEmpty() && pmoc.assinaturaDigitalCliente.isNotEmpty()
                        val statusColor = if (isSigned) PmocEmeraldTextDark else PmocAmberText
                        val statusBg = if (isSigned) PmocEmeraldBg else PmocAmberBg
                        val stripeColor = if (isSigned) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                        val completedVisitsCount = remember(pmoc.historicoVisitasJson, pmoc.totalVisitas) {
                            val decoded = PmocRotinasHelper.decodeHistoricoVisitas(pmoc.historicoVisitasJson)
                            if (decoded.isNotEmpty()) {
                                decoded.filter { it.isConcluida }
                                    .map { it.numeroVisita }
                                    .filter { it in 1..PmocRotinasHelper.TOTAL_VISITAS_CICLO }
                                    .toSet()
                                    .size
                            } else {
                                pmoc.totalVisitas.coerceIn(0, PmocRotinasHelper.TOTAL_VISITAS_CICLO)
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPmoc(pmoc.id) }
                                .testTag("client_pmoc_card_${pmoc.id}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = pmoc.numeroPmoc,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.5.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(
                                                color = statusBg,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isSigned) "Assinado" else "Pendente",
                                                    color = statusColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = client.nome.ifBlank { "Cliente" },
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PmocSlateTextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Ref: ${pmoc.mesRef} • Emissão: ${dateFormat.format(Date(pmoc.dataGeracao))}",
                                            fontSize = 11.5.sp,
                                            color = PmocSlateTextMuted
                                        )
                                        Text(
                                            text = "Progresso: $completedVisitsCount de ${PmocRotinasHelper.TOTAL_VISITAS_CICLO} visitas concluídas",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PmocIceBlueBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Visualizar PMOC",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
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
