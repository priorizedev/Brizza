package com.priorizedev.brizza.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoNotDisturbAlt
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.priorizedev.brizza.util.PmocResponsabilidadeTecnica
import com.priorizedev.brizza.util.PmocRotinasHelper
import java.util.Locale

@Composable
internal fun PmocResponsabilidadeTecnicaContent(
    responsabilidade: PmocResponsabilidadeTecnica,
    onChange: (PmocResponsabilidadeTecnica) -> Unit,
    tecnicoNome: String,
    tecnicoRegistroDefault: String,
    totalBtus: Int
) {
    val ptBr = Locale.forLanguageTag("pt-BR")
    val equivalenciaTr = totalBtus / 12000.0
    val acimaDe5Tr = totalBtus >= 60000

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner de Cabeçalho da Etapa 4
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(PmocIceBlueBg, MaterialTheme.colorScheme.surface)
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RESPONSABILIDADE TÉCNICA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Escolha Nenhum, ART (CREA) ou TRT (CFT/CRT)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PmocSlateTextMuted
                    )
                }
            }
        }

        // Indicador de Carga Térmica & Referência Legal (Lei 13.589/2018)
        if (totalBtus > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (acimaDe5Tr) PmocAmberBg else PmocIceBlueBg.copy(alpha = 0.7f),
                border = BorderStroke(
                    1.dp,
                    if (acimaDe5Tr) PmocAmberBorder
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(
                        imageVector = if (acimaDe5Tr) Icons.Default.WarningAmber else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (acimaDe5Tr) PmocAmberText else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp).padding(top = 1.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Carga térmica total: ${String.format(ptBr, "%,d", totalBtus)} BTU/h (${String.format(ptBr, "%.2f", equivalenciaTr)} TR)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (acimaDe5Tr) PmocAmberText else PmocSlateTextDark
                        )
                        Text(
                            text = if (acimaDe5Tr) {
                                "Acima de 60.000 BTU/h (5 TR): recomenda-se vincular ART (CREA) ou TRT (CFT/CRT) conforme a Lei 13.589/2018."
                            } else {
                                "Abaixo de 60.000 BTU/h (5 TR): a vinculação de ART ou TRT é opcional."
                            },
                            fontSize = 11.sp,
                            color = if (acimaDe5Tr) PmocAmberText.copy(alpha = 0.9f) else PmocSlateTextMuted,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Card de Seleção: Nenhum | ART | TRT
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, PmocSlateBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OrcamentoCardHeader(
                    title = "Tipo de Documento Técnico",
                    icon = Icons.Default.Badge
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PmocRespOptionCard(
                        title = "Nenhum",
                        subtitle = "Sem registro",
                        icon = Icons.Default.DoNotDisturbAlt,
                        selected = responsabilidade.isNenhum,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pmoc_resp_option_nenhum"),
                        onClick = {
                            onChange(
                                responsabilidade.copy(tipo = PmocRotinasHelper.RESP_NENHUM)
                            )
                        }
                    )
                    PmocRespOptionCard(
                        title = "ART",
                        subtitle = "CREA",
                        icon = Icons.Default.VerifiedUser,
                        selected = responsabilidade.isArt,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pmoc_resp_option_art"),
                        onClick = {
                            val nextConselho = if (
                                responsabilidade.conselho.isBlank() ||
                                responsabilidade.conselho.startsWith("CRT", ignoreCase = true) ||
                                responsabilidade.conselho.startsWith("CFT", ignoreCase = true)
                            ) "CREA" else responsabilidade.conselho
                            val nextRegistro = responsabilidade.registroProfissional.ifBlank { tecnicoRegistroDefault }
                            val nextEmissao = responsabilidade.dataEmissao.ifBlank { PmocRotinasHelper.todayBr() }
                            onChange(
                                responsabilidade.copy(
                                    tipo = PmocRotinasHelper.RESP_ART,
                                    conselho = nextConselho,
                                    registroProfissional = nextRegistro,
                                    dataEmissao = nextEmissao
                                )
                            )
                        }
                    )
                    PmocRespOptionCard(
                        title = "TRT",
                        subtitle = "CFT / CRT",
                        icon = Icons.Default.Badge,
                        selected = responsabilidade.isTrt,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pmoc_resp_option_trt"),
                        onClick = {
                            val nextConselho = if (
                                responsabilidade.conselho.isBlank() ||
                                responsabilidade.conselho.startsWith("CREA", ignoreCase = true)
                            ) "CFT / CRT" else responsabilidade.conselho
                            val nextRegistro = responsabilidade.registroProfissional.ifBlank { tecnicoRegistroDefault }
                            val nextEmissao = responsabilidade.dataEmissao.ifBlank { PmocRotinasHelper.todayBr() }
                            onChange(
                                responsabilidade.copy(
                                    tipo = PmocRotinasHelper.RESP_TRT,
                                    conselho = nextConselho,
                                    registroProfissional = nextRegistro,
                                    dataEmissao = nextEmissao
                                )
                            )
                        }
                    )
                }

                if (tecnicoNome.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = PmocCanvasBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PmocSlateBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Engineering,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Técnico vinculado: $tecnicoNome" +
                                    (tecnicoRegistroDefault.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PmocSlateTextLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Estado: Nenhum selecionado
        AnimatedVisibility(
            visible = responsabilidade.isNenhum,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, PmocSlateBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PmocSlateTrack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = PmocSlateTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Sem ART ou TRT vinculada",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextDark
                        )
                        Text(
                            text = "O PMOC será gerado sem número de ART/TRT. Caso possua emissão no CREA ou CFT/CRT, selecione ART ou TRT acima.",
                            fontSize = 12.sp,
                            color = PmocSlateTextMuted,
                            lineHeight = 16.5.sp
                        )
                    }
                }
            }
        }

        // Campos específicos para ART ou TRT
        AnimatedVisibility(
            visible = responsabilidade.isArt || responsabilidade.isTrt,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
        ) {
            val isArt = responsabilidade.isArt
            val docTitle = if (isArt) "Dados da ART (CREA)" else "Dados do TRT (CFT / CRT)"
            val numLabel = if (isArt) "Número da ART *" else "Número do TRT *"
            val numPlaceholder = if (isArt) "Ex: 28027230261234567" else "Ex: BR2026000123456"
            val conselhoLabel = if (isArt) "CREA / UF" else "Conselho (CFT / CRT)"
            val conselhoPlaceholder = if (isArt) "Ex: CREA-SP" else "Ex: CRT-SP / CFT"
            val regLabel = if (isArt) "Registro CREA" else "Registro CFT / CRT"
            val regPlaceholder = if (isArt) "Nº do registro CREA" else "Nº do registro CFT/CRT"
            val obsPlaceholder = if (isArt) {
                "Ex: Responsabilidade técnica de manutenção preventiva e corretiva (Lei 13.589/2018)"
            } else {
                "Ex: Termo de responsabilidade técnica pela execução e acompanhamento do PMOC"
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OrcamentoCardHeader(
                        title = docTitle,
                        icon = if (isArt) Icons.Default.VerifiedUser else Icons.Default.Badge
                    )

                    // Número da ART / TRT
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = numLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextLabel
                        )
                        CompactOutlinedTextField(
                            value = responsabilidade.numero,
                            onValueChange = { onChange(responsabilidade.copy(numero = it)) },
                            placeholder = numPlaceholder,
                            leadingIcon = Icons.Default.Tag,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pmoc_resp_numero_input")
                        )
                    }

                    // Conselho / UF e Registro Profissional
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = conselhoLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextLabel
                            )
                            CompactOutlinedTextField(
                                value = responsabilidade.conselho,
                                onValueChange = { onChange(responsabilidade.copy(conselho = it)) },
                                placeholder = conselhoPlaceholder,
                                leadingIcon = Icons.Default.Badge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pmoc_resp_conselho_input")
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = regLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextLabel
                            )
                            CompactOutlinedTextField(
                                value = responsabilidade.registroProfissional,
                                onValueChange = { onChange(responsabilidade.copy(registroProfissional = it)) },
                                placeholder = regPlaceholder,
                                leadingIcon = Icons.Default.Engineering,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pmoc_resp_registro_input")
                            )
                        }
                    }

                    // Data de Emissão e Validade / Vigência
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Data de Emissão",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextLabel
                            )
                            CompactOutlinedTextField(
                                value = responsabilidade.dataEmissao,
                                onValueChange = { if (it.length <= 10) onChange(responsabilidade.copy(dataEmissao = it)) },
                                placeholder = "dd/MM/aaaa",
                                leadingIcon = Icons.Default.CalendarMonth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pmoc_resp_emissao_input")
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Validade / Vigência",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextLabel
                            )
                            CompactOutlinedTextField(
                                value = responsabilidade.validade,
                                onValueChange = { onChange(responsabilidade.copy(validade = it)) },
                                placeholder = "Ex: 12 meses",
                                leadingIcon = Icons.Default.EventAvailable,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pmoc_resp_validade_input")
                            )
                        }
                    }

                    // Observações / Descrição
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Observações / Escopo (Opcional)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextLabel
                        )
                        OutlinedTextField(
                            value = responsabilidade.observacoes,
                            onValueChange = { onChange(responsabilidade.copy(observacoes = it)) },
                            placeholder = {
                                Text(
                                    text = obsPlaceholder,
                                    fontSize = 12.sp,
                                    color = PmocSlateTextSubtle
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = PmocSlateBorder,
                                focusedContainerColor = PmocCanvasBg,
                                unfocusedContainerColor = PmocCanvasBg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pmoc_resp_obs_input")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PmocRespOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) PmocIceBlueBg else PmocCanvasBg,
        animationSpec = tween(200),
        label = "respOptionBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else PmocSlateBorder,
        animationSpec = tween(200),
        label = "respOptionBorder"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selecionado",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(15.dp)
                        .align(Alignment.TopEnd)
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) Color.White else PmocSlateTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) MaterialTheme.colorScheme.primary else PmocSlateTextDark,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f) else PmocSlateTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
