package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.api.GeminiClient
import com.priorizedev.brizza.data.local.AiUsageRecord
import com.priorizedev.brizza.data.local.AiUsageSummary
import com.priorizedev.brizza.data.local.AiUsageTracker
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Subtela do Sandbox para monitorar o uso local da API de IA e o custo estimado em Reais (R$)
 * consumido pela conta atual, salvo exclusivamente no aparelho (sem alterar Supabase).
 */
@Composable
fun AiUsageSandboxSubScreen(
    isDark: Boolean,
    viewModel: ClimaGestViewModel?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val vmEmailState = viewModel?.userEmail?.collectAsStateWithLifecycle()
    val explicitEmail = vmEmailState?.value?.takeIf { it.isNotBlank() }

    var summary by remember {
        mutableStateOf(AiUsageTracker.getSummary(context, explicitEmail))
    }
    var dollarRateInput by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", summary.usdToBrlRate))
    }
    var showConfirmClearDialog by remember { mutableStateOf(false) }

    val brizzaKeyOk = remember { GeminiClient.hasBrizzaAiKeyConfigured() }
    val existingKeyOk = remember { GeminiClient.hasExistingGeminiKeyConfigured() }

    fun reloadSummary() {
        val fresh = AiUsageTracker.getSummary(context, explicitEmail)
        summary = fresh
        dollarRateInput = String.format(Locale.US, "%.2f", fresh.usdToBrlRate)
    }

    LaunchedEffect(explicitEmail) {
        reloadSummary()
    }

    if (showConfirmClearDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmClearDialog = false },
            title = { Text("Zerar uso local da API?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Isso limpará o contador de chamadas, tokens e o histórico salvo no celular para a conta '${summary.accountEmail}'. Nenhum dado no Supabase será afetado.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AiUsageTracker.clearAccountUsage(context, explicitEmail)
                        reloadSummary()
                        showConfirmClearDialog = false
                        Toast.makeText(context, "Histórico local da API zerado.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Zerar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val cardBg = if (isDark) Color(0xFF161E2E) else Color.White
    val cardBorder = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Uso da API de IA",
                subtitle = "Consumo e custo em R$ salvo no aparelho",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = { reloadSummary() },
                        modifier = Modifier.testTag("ai_usage_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Atualizar",
                            tint = Color.White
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card da conta + armazenamento local + status das chaves
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(Color(0xFF0189FB).copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Conta monitorada",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = summary.accountEmail,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xFF0EA5E9).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "LOCAL",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0284C7)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = cardBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ApiKeyStatusChip(
                                label = "IA Brizza (2.5-flash-lite)",
                                configured = brizzaKeyOk,
                                modifier = Modifier.weight(1f)
                            )
                            ApiKeyStatusChip(
                                label = "IA Existente",
                                configured = existingKeyOk,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Hero Card: Valor em Reais (R$) usado pela conta
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_usage_cost_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "VALOR ESTIMADO USADO PELA CONTA",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF93C5FD),
                                    letterSpacing = 0.6.sp
                                )
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "US$ 1 = R$ ${String.format(Locale("pt", "BR"), "%.2f", summary.usdToBrlRate)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = formatBrl(summary.totalCostBrl),
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Equivalente em dólar: ${formatUsd(summary.totalCostUsd)}",
                                    fontSize = 12.sp,
                                    color = Color(0xFFCBD5E1)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CostPeriodBox(
                                    label = "HOJE",
                                    valueBrl = formatBrl(summary.todayCostBrl),
                                    callsText = "${summary.todayCalls} req.",
                                    modifier = Modifier.weight(1f)
                                )
                                CostPeriodBox(
                                    label = "ESTE MÊS",
                                    valueBrl = formatBrl(summary.monthCostBrl),
                                    callsText = "${summary.monthCalls} req.",
                                    modifier = Modifier.weight(1f)
                                )
                                CostPeriodBox(
                                    label = "TOTAL",
                                    valueBrl = formatBrl(summary.totalCostBrl),
                                    callsText = "${summary.totalCalls} req.",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Surface(
                                color = Color(0xFF10B981).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "Nota: o modelo gemini-2.5-flash-lite possui camada gratuita (R$ 0,00 dentro da cota) e roda no modo mínimo (OCR local + miniatura apenas p/ marca). O valor em R$ acima reflete a equivalência pela tabela padrão por token.",
                                    fontSize = 11.sp,
                                    color = Color(0xFFD1FAE5),
                                    lineHeight = 15.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // KPIs de chamadas e tokens
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UsageMetricCard(
                        title = "Chamadas",
                        primaryValue = "${summary.totalCalls}",
                        secondaryValue = "${summary.successCalls} ok • ${summary.failedCalls} erro",
                        accent = Color(0xFF0189FB),
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f)
                    )
                    UsageMetricCard(
                        title = "Por Motor",
                        primaryValue = "${summary.brizzaCalls} Brizza",
                        secondaryValue = "${summary.existingAiCalls} IA existente",
                        accent = Color(0xFF059669),
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UsageMetricCard(
                        title = "Tokens Entrada",
                        primaryValue = formatInteger(summary.totalInputTokens),
                        secondaryValue = "Prompt + Imagem",
                        accent = Color(0xFF7C3AED),
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f)
                    )
                    UsageMetricCard(
                        title = "Tokens Saída",
                        primaryValue = formatInteger(summary.totalOutputTokens),
                        secondaryValue = "Total: ${formatInteger(summary.totalTokens)}",
                        accent = Color(0xFFEA580C),
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Configuração local da cotação do Dólar (USD -> BRL)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AttachMoney,
                                contentDescription = null,
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Cotação do Dólar (USD → BRL)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = dollarRateInput,
                                onValueChange = { dollarRateInput = it },
                                label = { Text("Valor de US$ 1 em R$") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_usage_dollar_rate_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = {
                                    val parsed = dollarRateInput.replace(",", ".").toDoubleOrNull()
                                    if (parsed != null && parsed > 0.0) {
                                        AiUsageTracker.setUsdToBrlRate(context, parsed)
                                        reloadSummary()
                                        Toast.makeText(context, "Cotação atualizada localmente!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Informe um valor válido (ex: 5.80)", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("ai_usage_save_rate_button")
                            ) {
                                Text("Salvar", fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = "Tabela usada: gemini-2.5-flash-lite ($0,10/1M entrada • $0,40/1M saída) | gemini-2.0-flash-lite ($0,075/1M entrada • $0,30/1M saída) | gemini-2.0-flash ($0,10/1M entrada • $0,40/1M saída).",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // Cabeçalho do histórico + botão limpar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Histórico Recente (${summary.recentRecords.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = { showConfirmClearDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("ai_usage_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Zerar local", fontSize = 12.sp, color = Color(0xFFDC2626))
                    }
                }
            }

            if (summary.recentRecords.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Nenhuma chamada de IA registrada ainda",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Segure por 5s o botão de câmera no cadastro de equipamento e escolha 'Ler com IA' ou 'Ler com IA Brizza' para começar a medir.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            } else {
                items(summary.recentRecords) { record ->
                    AiUsageRecordCard(
                        record = record,
                        cardBg = cardBg,
                        cardBorder = cardBorder
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ApiKeyStatusChip(
    label: String,
    configured: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (configured) Color(0xFF059669) else Color(0xFFD97706)
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (configured) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Column {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = if (configured) "Chave ativa" else "Sem chave Secrets",
                    fontSize = 9.5.sp,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CostPeriodBox(
    label: String,
    valueBrl: String,
    callsText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.10f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF93C5FD)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = valueBrl,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = callsText,
                fontSize = 10.sp,
                color = Color(0xFFCBD5E1)
            )
        }
    }
}

@Composable
private fun UsageMetricCard(
    title: String,
    primaryValue: String,
    secondaryValue: String,
    accent: Color,
    cardBg: Color,
    cardBorder: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title.uppercase(Locale.getDefault()),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = primaryValue,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = secondaryValue,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AiUsageRecordCard(
    record: AiUsageRecord,
    cardBg: Color,
    cardBorder: Color
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR")) }
    val statusColor = if (record.success) Color(0xFF059669) else Color(0xFFDC2626)
    val engineColor = if (record.engine == AiUsageTracker.ENGINE_BRIZZA_AI) Color(0xFF059669) else Color(0xFF7C3AED)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (record.engine == AiUsageTracker.ENGINE_BRIZZA_AI) Icons.Default.Bolt else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = engineColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = record.engine,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = statusColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (record.success) "OK ${record.httpCode}" else "ERRO ${if (record.httpCode > 0) record.httpCode else ""}".trim(),
                            color = statusColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = formatBrl(record.costBrl),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = Color(0xFF0F172A)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Modelo: ${record.model.ifBlank { "-" }}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = dateFmt.format(Date(record.timestamp)),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Tokens: ${formatInteger(record.inputTokens)} entrada • ${formatInteger(record.outputTokens)} saída • ${formatInteger(record.totalTokens)} total (${formatUsd(record.costUsd)})",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (record.errorMessage.isNotBlank()) {
                Text(
                    text = record.errorMessage,
                    fontSize = 11.sp,
                    color = Color(0xFFDC2626),
                    lineHeight = 14.sp
                )
            }
        }
    }
}

private fun formatBrl(value: Double): String {
    return if (value == 0.0) {
        "R$ 0,00"
    } else if (value < 0.01) {
        "R$ " + String.format(Locale("pt", "BR"), "%.5f", value)
    } else {
        "R$ " + String.format(Locale("pt", "BR"), "%.4f", value)
    }
}

private fun formatUsd(value: Double): String {
    return if (value == 0.0) {
        "US$ 0.00"
    } else if (value < 0.01) {
        "US$ " + String.format(Locale.US, "%.5f", value)
    } else {
        "US$ " + String.format(Locale.US, "%.4f", value)
    }
}

private fun formatInteger(value: Long): String {
    return NumberFormat.getIntegerInstance(Locale("pt", "BR")).format(value)
}
