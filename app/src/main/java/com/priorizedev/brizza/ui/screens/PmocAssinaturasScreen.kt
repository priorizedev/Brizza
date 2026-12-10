package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.ui.components.SignaturePad
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PmocRotinasHelper
import com.priorizedev.brizza.util.ReportUtils
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmocAssinaturasScreen(
    pmocId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    isReadOnly: Boolean = false
) {
    val context = LocalContext.current
    val cardBgColor = MaterialTheme.colorScheme.surface

    val pmocState = viewModel.getPmocReportFlow(pmocId).collectAsStateWithLifecycle(initialValue = null)
    val pmoc = pmocState.value ?: return

    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val equipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()
    val pmocEquipamentos by viewModel.getPmocEquipamentosByPmocFlow(pmocId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val cliente = clientes.find { it.id == pmoc.clienteId }
    val tecnico = tecnicos.find { it.id == pmoc.tecnicoId }

    val totalBtus = remember(pmocEquipamentos, equipamentos) {
        pmocEquipamentos.sumOf { pEq ->
            equipamentos.find { it.id == pEq.equipamentoId }?.capacidadeBtu ?: 0
        }
    }
    val equivalenciaTr = totalBtus / 12000.0

    val respInfo = remember(pmoc.responsabilidadeTecnicaJson, pmoc.tipoResponsabilidade, pmoc.artTrt) {
        PmocRotinasHelper.decodeResponsabilidadeTecnica(
            json = pmoc.responsabilidadeTecnicaJson,
            fallbackTipo = pmoc.tipoResponsabilidade,
            fallbackArtTrt = pmoc.artTrt
        )
    }
    val respDisplay = remember(respInfo, pmoc.artTrt) {
        PmocRotinasHelper.formatResponsabilidadeDisplay(respInfo, pmoc.artTrt)
    }

    val hasTecSig = pmoc.assinaturaDigitalTecnico.isNotEmpty()
    val hasCliSig = pmoc.assinaturaDigitalCliente.isNotEmpty()
    val isFullySigned = hasTecSig && hasCliSig

    var sigTecBase64 by remember { mutableStateOf("") }
    var sigCliBase64 by remember { mutableStateOf("") }
    var showTecSigning by remember { mutableStateOf(false) }
    var showCliSigning by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Assinaturas do PMOC",
                subtitle = "${pmoc.numeroPmoc} • ${cliente?.nome ?: "Cliente"}",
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card de Cabeçalho / Status no mesmo padrão visual das telas do PMOC
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pmoc_assinaturas_header_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    PmocIceBlueBg.copy(alpha = 0.7f),
                                    cardBgColor
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "VALIDAÇÃO DO PMOC",
                                style = TextStyle(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = pmoc.numeroPmoc,
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = PmocSlateTextDark,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }

                        Surface(
                            color = if (isFullySigned) PmocEmeraldBg else PmocAmberBg,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isFullySigned) PmocEmeraldBorder else PmocAmberBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFullySigned) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = if (isFullySigned) PmocEmeraldText else PmocAmberText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isFullySigned) "Assinado" else "Pendente",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFullySigned) PmocEmeraldText else PmocAmberText
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PmocSignatureStatusPill(
                            label = "Técnico",
                            signed = hasTecSig,
                            modifier = Modifier.weight(1f)
                        )
                        PmocSignatureStatusPill(
                            label = "Cliente",
                            signed = hasCliSig,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Card Informações Básicas do PMOC (mesmo layout de Detalhes do PMOC)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pmoc_assinaturas_info_card"),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrcamentoCardHeader(
                        title = "Informações do PMOC",
                        icon = Icons.Default.Info
                    )

                    PmocInfoLine(
                        icon = Icons.Default.Business,
                        label = "Cliente",
                        value = cliente?.nome ?: "Não identificado"
                    )
                    if (!cliente?.endereco.isNullOrBlank()) {
                        PmocInfoLine(
                            icon = Icons.Default.Business,
                            label = "Endereço",
                            value = cliente!!.endereco
                        )
                    }

                    HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.75f))

                    PmocInfoLine(
                        icon = Icons.Default.Person,
                        label = "Responsável Técnico",
                        value = tecnico?.let {
                            val reg = it.creaCft.takeIf { c -> c.isNotBlank() }?.let { c -> " • $c" } ?: ""
                            "${it.nome}$reg"
                        } ?: "Não vinculado"
                    )

                    HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.75f))

                    PmocInfoLine(
                        icon = Icons.Default.CalendarMonth,
                        label = "Mês de Referência",
                        value = pmoc.mesRef
                    )

                    if (respDisplay.isNotBlank()) {
                        val extraResp = listOfNotNull(
                            respInfo.dataEmissao.trim().takeIf { it.isNotBlank() }?.let { "Emissão: $it" },
                            respInfo.validade.trim().takeIf { it.isNotBlank() }?.let { "Validade: $it" }
                        ).joinToString(" • ")
                        PmocInfoLine(
                            icon = Icons.Default.Build,
                            label = if (respInfo.isArt) "ART (CREA)" else if (respInfo.isTrt) "TRT (CFT/CRT)" else "ART / TRT",
                            value = if (extraResp.isNotBlank()) "$respDisplay • $extraResp" else respDisplay
                        )
                    }

                    if (totalBtus > 0) {
                        HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.75f))
                        val ptBr = Locale.forLanguageTag("pt-BR")
                        PmocInfoLine(
                            icon = Icons.Default.AcUnit,
                            label = "Carga Térmica",
                            value = "${String.format(ptBr, "%,d", totalBtus)} BTU/h (${String.format(ptBr, "%.2f", equivalenciaTr)} TR)"
                        )
                    }
                }
            }

            // Card Assinatura e Validação do PMOC
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pmoc_assinaturas_validacao_card"),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OrcamentoCardHeader(
                        title = "Assinatura e Validação do PMOC",
                        icon = Icons.Default.Draw
                    )

                    // 1. Responsável Técnico
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Responsável Técnico",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = PmocSlateTextDark
                                )
                                if (!tecnico?.nome.isNullOrBlank()) {
                                    Text(
                                        text = tecnico!!.nome,
                                        fontSize = 11.5.sp,
                                        color = PmocSlateTextMuted
                                    )
                                }
                            }
                            Surface(
                                color = if (hasTecSig) PmocEmeraldBg else PmocAmberBg,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasTecSig) PmocEmeraldBorder else PmocAmberBorder
                                )
                            ) {
                                Text(
                                    text = if (hasTecSig) "Assinado" else "Pendente",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasTecSig) PmocEmeraldText else PmocAmberText,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (hasTecSig && (!showTecSigning || isReadOnly)) {
                            val bitmap = remember(pmoc.assinaturaDigitalTecnico) {
                                ReportUtils.base64ToBitmap(pmoc.assinaturaDigitalTecnico)
                            }
                            if (bitmap != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Assinatura do Responsável Técnico",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                }
                            }
                            if (!isReadOnly) {
                                TextButton(
                                    onClick = { showTecSigning = true },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("pmoc_assinatura_tec_substituir")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Substituir Assinatura", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else if (showTecSigning && !isReadOnly) {
                            SignaturePad(
                                labelText = "Assinar como Técnico",
                                onSignatureCaptured = { sigTecBase64 = it }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showTecSigning = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pmoc_assinatura_tec_cancelar"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder)
                                ) {
                                    Text("Cancelar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PmocSlateTextLabel)
                                }
                                Button(
                                    onClick = {
                                        if (sigTecBase64.isNotEmpty()) {
                                            val updated = pmoc.copy(assinaturaDigitalTecnico = sigTecBase64)
                                            viewModel.salvarPmocReport(updated)
                                            showTecSigning = false
                                            sigTecBase64 = ""
                                            Toast.makeText(context, "Assinatura do técnico salva!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Por favor desenhe sua assinatura", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pmoc_assinatura_tec_salvar"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Salvar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if (isReadOnly) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = PmocCanvasBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PmocSlateBorder)
                            ) {
                                Text(
                                    text = "Assinatura do responsável técnico ainda não registrada.",
                                    fontSize = 12.sp,
                                    color = PmocSlateTextMuted,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showTecSigning = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pmoc_assinatura_tec_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = PmocIceBlueBg.copy(alpha = 0.45f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.Gesture, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Registrar Assinatura do Técnico", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    HorizontalDivider(color = PmocSlateBorder.copy(alpha = 0.75f))

                    // 2. Representante do Cliente
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Representante do Cliente",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = PmocSlateTextDark
                                )
                                if (!cliente?.nome.isNullOrBlank()) {
                                    Text(
                                        text = cliente!!.nome,
                                        fontSize = 11.5.sp,
                                        color = PmocSlateTextMuted
                                    )
                                }
                            }
                            Surface(
                                color = if (hasCliSig) PmocEmeraldBg else PmocAmberBg,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasCliSig) PmocEmeraldBorder else PmocAmberBorder
                                )
                            ) {
                                Text(
                                    text = if (hasCliSig) "Assinado" else "Pendente",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasCliSig) PmocEmeraldText else PmocAmberText,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (hasCliSig && (!showCliSigning || isReadOnly)) {
                            val bitmap = remember(pmoc.assinaturaDigitalCliente) {
                                ReportUtils.base64ToBitmap(pmoc.assinaturaDigitalCliente)
                            }
                            if (bitmap != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Assinatura do Representante do Cliente",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                }
                            }
                            if (!isReadOnly) {
                                TextButton(
                                    onClick = { showCliSigning = true },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("pmoc_assinatura_cli_substituir")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Substituir Assinatura", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else if (showCliSigning && !isReadOnly) {
                            SignaturePad(
                                labelText = "Assinar como Representante do Cliente",
                                onSignatureCaptured = { sigCliBase64 = it }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showCliSigning = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pmoc_assinatura_cli_cancelar"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder)
                                ) {
                                    Text("Cancelar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PmocSlateTextLabel)
                                }
                                Button(
                                    onClick = {
                                        if (sigCliBase64.isNotEmpty()) {
                                            val updated = pmoc.copy(assinaturaDigitalCliente = sigCliBase64)
                                            viewModel.salvarPmocReport(updated)
                                            showCliSigning = false
                                            sigCliBase64 = ""
                                            Toast.makeText(context, "Assinatura do cliente salva!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Por favor desenhe sua assinatura", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pmoc_assinatura_cli_salvar"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Salvar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if (isReadOnly) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = PmocCanvasBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PmocSlateBorder)
                            ) {
                                Text(
                                    text = "Assinatura do representante do cliente ainda não registrada.",
                                    fontSize = 12.sp,
                                    color = PmocSlateTextMuted,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showCliSigning = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pmoc_assinatura_cli_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = PmocIceBlueBg.copy(alpha = 0.45f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.Gesture, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Registrar Assinatura do Cliente", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.navigationBarsPadding().height(12.dp))
        }
    }
}

@Composable
private fun PmocSignatureStatusPill(
    label: String,
    signed: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = if (signed) PmocEmeraldBg else PmocCanvasBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (signed) PmocEmeraldBorder else PmocSlateBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (signed) Icons.Default.CheckCircle else Icons.Default.Schedule,
                contentDescription = null,
                tint = if (signed) PmocEmeraldText else PmocAmberText,
                modifier = Modifier.size(15.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = PmocSlateTextMuted,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
                Text(
                    text = if (signed) "Assinado" else "Pendente",
                    style = TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (signed) PmocEmeraldText else PmocAmberText,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}
