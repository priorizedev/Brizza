package com.priorizedev.brizza.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.HistoricoAssinatura
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import java.util.Locale

@Composable
fun HistoricoAssinaturasScreen(
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val historico by viewModel.historicoAssinaturas.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingHistoricoAssinaturas.collectAsStateWithLifecycle()
    val premiumAtivo by viewModel.premiumAtivo.collectAsStateWithLifecycle()
    val userPlan by viewModel.userPlan.collectAsStateWithLifecycle()
    val faturamentoData by viewModel.faturamentoData.collectAsStateWithLifecycle()
    val dataRegistro by viewModel.dataRegistro.collectAsStateWithLifecycle()

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        viewModel.carregarHistoricoAssinaturas(forceRefresh = true)
    }

    val assinaturaAtual = remember(historico) {
        val subs = historico.filter { it.tipoRegistro.equals("ASSINATURA", ignoreCase = true) }
        subs.firstOrNull {
            it.status.equals("ATIVA", ignoreCase = true) ||
                it.status.contains("AGENDAD", ignoreCase = true)
        } ?: subs.firstOrNull()
    }

    val pagamentosList = remember(historico) {
        historico.filter {
            it.tipoRegistro.equals("MENSALIDADE", ignoreCase = true) ||
                it.tipoRegistro.equals("LIBERACAO_MANUAL", ignoreCase = true)
        }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            HeaderModel8ElegantBlueGradient(
                eyebrow = "CONFIGURAÇÕES DO PLANO",
                title = "Histórico de Pagamentos",
                subtitle = "Assinatura atual e pagamentos registrados",
                applyStatusBarPadding = true,
                showBackButton = true,
                backButtonTestTag = "btn_voltar_historico_assinaturas",
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = { viewModel.carregarHistoricoAssinaturas(forceRefresh = true) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_refresh_historico_assinaturas")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Atualizar histórico",
                                tint = Color.White
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Container Assinatura (atual) por primeiro
                item {
                    AssinaturaAtualCard(
                        assinatura = assinaturaAtual,
                        premiumAtivo = premiumAtivo,
                        userPlan = userPlan,
                        faturamentoData = faturamentoData,
                        dataRegistro = dataRegistro,
                        isDark = isDark
                    )
                }

                // 2. Cabeçalho da lista de histórico
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Histórico",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (pagamentosList.isNotEmpty()) {
                            Text(
                                text = if (pagamentosList.size == 1) "1 pagamento" else "${pagamentosList.size} pagamentos",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isLoading && pagamentosList.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(30.dp))
                                Text(
                                    text = "Carregando histórico de pagamentos...",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (pagamentosList.isEmpty()) {
                    item {
                        EmptyPagamentosCard(premiumAtivo = premiumAtivo)
                    }
                } else {
                    items(pagamentosList, key = { it.id }) { item ->
                        PagamentoHistoryItemCard(
                            item = item,
                            isDark = isDark,
                            onClick = {
                                if (item.faturaUrl.isNotBlank()) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.faturaUrl))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Não foi possível abrir o comprovante.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AssinaturaAtualCard(
    assinatura: HistoricoAssinatura?,
    premiumAtivo: Boolean,
    userPlan: String,
    faturamentoData: String?,
    dataRegistro: String,
    isDark: Boolean
) {
    val isManualPlan = userPlan == "PREMIUM_MANUAL" || userPlan == "TESTE_PREMIUM"
    val isAtiva = premiumAtivo ||
        assinatura?.status.equals("ATIVA", ignoreCase = true) ||
        assinatura?.status?.contains("AGENDAD", ignoreCase = true) == true

    val statusLabel = if (isAtiva) "ATIVA" else "INATIVA"
    val statusColor = if (isAtiva) Color(0xFF10B981) else Color(0xFFEF4444)

    val resolvedPlanName = when {
        assinatura?.plano.equals("ANUAL", ignoreCase = true) || userPlan.equals("ANUAL", ignoreCase = true) -> "Brizza PRO Anual"
        isManualPlan -> "Premium Liberado pelo ADM"
        assinatura?.plano.equals("PREMIUM", ignoreCase = true) || isAtiva -> "Brizza PRO Mensal"
        assinatura != null && assinatura.plano.isNotBlank() -> assinatura.plano
        else -> "Sem assinatura ativa"
    }

    val resolvedValor = when {
        assinatura != null && assinatura.valorFormatado.isNotBlank() -> assinatura.valorFormatado
        isManualPlan -> "R$ 0,00"
        userPlan.equals("ANUAL", ignoreCase = true) -> "R$ 132,00"
        isAtiva -> "R$ 16,99"
        else -> "R$ 0,00"
    }

    val resolvedData = when {
        assinatura != null && assinatura.dataPagamento.isNotBlank() -> assinatura.dataPagamento
        !faturamentoData.isNullOrBlank() -> faturamentoData
        dataRegistro.isNotBlank() -> dataRegistro
        else -> "—"
    }

    val resolvedPeriodo = when {
        assinatura != null && (assinatura.periodoInicio.isNotBlank() || assinatura.periodoFim.isNotBlank()) -> {
            listOf(assinatura.periodoInicio, assinatura.periodoFim)
                .filter { it.isNotBlank() }
                .joinToString(" até ")
        }
        !faturamentoData.isNullOrBlank() -> "Até $faturamentoData"
        isManualPlan -> "Liberado"
        userPlan.equals("ANUAL", ignoreCase = true) -> "Anual"
        isAtiva -> "Mensal"
        else -> "—"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_assinatura_atual"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAtiva) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ASSINATURA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = resolvedPlanName,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SubscriptionInfoRow(label = "Valor", value = resolvedValor)
                SubscriptionInfoRow(label = "Data", value = resolvedData)
                SubscriptionInfoRow(label = "Período", value = resolvedPeriodo)
            }
        }
    }
}

@Composable
private fun SubscriptionInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun PagamentoHistoryItemCard(
    item: HistoricoAssinatura,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val isManual = item.tipoRegistro.equals("LIBERACAO_MANUAL", ignoreCase = true) ||
        item.origem.equals("MANUAL_ADM", ignoreCase = true)

    val statusUpper = item.status.uppercase(Locale.ROOT).replace("_", " ").ifBlank { "PAGO" }
    val statusColor = when {
        statusUpper.contains("PAGO") || statusUpper == "ATIVA" -> Color(0xFF10B981)
        statusUpper.contains("LIBERAD") || isManual -> MaterialTheme.colorScheme.primary
        statusUpper.contains("PENDENTE") -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    val mesLabel = item.mesReferencia.ifBlank { item.competenciaYm.ifBlank { "Pagamento" } }
    val dataLabel = item.dataPagamento.ifBlank { "—" }
    val valorLabel = item.valorFormatado.ifBlank { "R$ 0,00" }

    val cardModifier = if (item.faturaUrl.isNotBlank()) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("historico_item_${item.id}")
    } else {
        Modifier
            .fillMaxWidth()
            .testTag("historico_item_${item.id}")
    }

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = mesLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = dataLabel,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = valorLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                ) {
                    Text(
                        text = statusUpper,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPagamentosCard(
    premiumAtivo: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = "Nenhum pagamento registrado",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (premiumAtivo) {
                Text(
                    text = "Assim que cada ciclo de faturamento for compensado, ele aparecerá listado automaticamente aqui.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
