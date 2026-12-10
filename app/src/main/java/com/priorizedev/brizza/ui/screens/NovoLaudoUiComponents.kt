package com.priorizedev.brizza.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.priorizedev.brizza.data.model.Laudo
import com.priorizedev.brizza.util.LaudoSnapshotHelper
import com.priorizedev.brizza.util.ProdutoLaudoItem
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class LaudoUiPalette(
    val isDark: Boolean,
    val track: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val iceBlueBg: Color,
    val iceBlueText: Color,
    val dangerBg: Color,
    val dangerTint: Color,
    val successText: Color,
    val successBg: Color,
    val warningText: Color,
    val warningBg: Color,
    val warningBorder: Color,
    val disabledIconBg: Color,
    val disabledIconTint: Color,
    val scrimColor: Color
)

@Composable
private fun rememberLaudoUiPalette(): LaudoUiPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            LaudoUiPalette(
                isDark = true,
                track = Color(0xFF1E293B),
                border = Color(0xFF243249),
                borderStrong = Color(0xFF334155),
                textPrimary = Color(0xFFF8FAFC),
                textMuted = Color(0xFF94A3B8),
                textSubtle = Color(0xFF64748B),
                iceBlueBg = Color(0xFF0F2942),
                iceBlueText = Color(0xFF7DD3FC),
                dangerBg = Color(0xFF450A0A).copy(alpha = 0.75f),
                dangerTint = Color(0xFFF87171),
                successText = Color(0xFF34D399),
                successBg = Color(0xFF064E3B).copy(alpha = 0.65f),
                warningText = Color(0xFFFBBF24),
                warningBg = Color(0xFF451A03).copy(alpha = 0.75f),
                warningBorder = Color(0xFFF59E0B).copy(alpha = 0.45f),
                disabledIconBg = Color(0xFF1E293B),
                disabledIconTint = Color(0xFF64748B),
                scrimColor = Color.Black.copy(alpha = 0.58f)
            )
        } else {
            LaudoUiPalette(
                isDark = false,
                track = Color(0xFFF1F5F9),
                border = Color(0xFFE2E8F0),
                borderStrong = Color(0xFFCBD5E1),
                textPrimary = Color(0xFF0F172A),
                textMuted = Color(0xFF64748B),
                textSubtle = Color(0xFF94A3B8),
                iceBlueBg = Color(0xFFEFF6FF),
                iceBlueText = Color(0xFF0369A1),
                dangerBg = Color(0xFFFEF2F2),
                dangerTint = Color(0xFFEF4444),
                successText = Color(0xFF047857),
                successBg = Color(0xFFECFDF5),
                warningText = Color(0xFFB45309),
                warningBg = Color(0xFFFEF3C7),
                warningBorder = Color(0xFFF59E0B).copy(alpha = 0.35f),
                disabledIconBg = Color(0xFFCBD5E1),
                disabledIconTint = Color(0xFF64748B),
                scrimColor = Color(0xFF0F172A).copy(alpha = 0.28f)
            )
        }
    }
}

@Composable
fun LaudoCriacaoGrid(
    onStartHigienizacao: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LaudoTipoCriacaoCard(
            title = "Higienização",
            icon = Icons.Default.CleaningServices,
            onStartNew = onStartHigienizacao,
            modifier = Modifier
                .weight(1f)
                .testTag("laudo_higienizacao_hero_card")
        )
        // Segunda coluna reservada para futuros modelos de laudo
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun LaudoTipoCriacaoCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onStartNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onStartNew),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.iceBlueBg,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "NOVO LAUDO",
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.primary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onStartNew,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("iniciar_laudo_higienizacao_button"),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Criar",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun LaudoHistoricoCard(
    laudo: Laudo,
    clienteNomeResolved: String,
    equipamentosCountResolved: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    val numeroDoc = laudo.numeroLaudo.ifBlank { laudo.id.take(6).uppercase() }
    val tipoDoc = laudo.tipo.ifBlank { "Higienização" }
    val emissaoLabel = laudo.dataEmissao.ifBlank { "-" }
    val periodoLabel = LaudoSnapshotHelper.formatPeriodoLabel(laudo.periodoInicio, laudo.periodoFim)
    val statusLabel = laudo.status.ifBlank { "Emitido" }
    val isEmitido = statusLabel.equals("Emitido", ignoreCase = true)

    val badgeColor = if (isEmitido) palette.successText else palette.warningText
    val badgeBg = if (isEmitido) palette.successBg else palette.warningBg

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("laudo_history_card_${laudo.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, palette.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = palette.iceBlueBg,
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = tipoDoc.uppercase(),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "#$numeroDoc",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text(
                        text = statusLabel,
                        color = badgeColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = clienteNomeResolved.ifBlank { "Cliente não informado" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = palette.track)

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Emissão: $emissaoLabel",
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Período: $periodoLabel",
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AcUnit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$equipamentosCountResolved ${if (equipamentosCountResolved == 1) "equipamento" else "equipamentos"}",
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun LaudoWizardStepperHeader(
    currentStep: Int,
    numeroLaudo: String,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    val steps = listOf(
        1 to "Identif.",
        2 to "Ordens",
        3 to "Produtos",
        4 to "Proced.",
        5 to "Revisão"
    )
    val stepTitle = when (currentStep) {
        1 -> "Identificação do Laudo"
        2 -> "Ordens de Serviço Concluídas"
        3 -> "Produtos Utilizados"
        4 -> "Procedimentos e Recomendações"
        else -> "Revisão e Emissão"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = "ETAPA $currentStep DE 5",
                            style = TextStyle(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                lineHeight = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                        Text(
                            text = stepTitle,
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }

                    Surface(
                        color = palette.iceBlueBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = "#$numeroLaudo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    steps.forEachIndexed { index, (stepNum, label) ->
                        val isCompleted = currentStep > stepNum
                        val isCurrent = currentStep == stepNum

                        val circleBg by animateColorAsState(
                            targetValue = when {
                                isCompleted || isCurrent -> MaterialTheme.colorScheme.primary
                                else -> palette.track
                            },
                            animationSpec = tween(250),
                            label = "laudoStepCircleBg"
                        )
                        val circleBorder by animateColorAsState(
                            targetValue = when {
                                isCompleted || isCurrent -> MaterialTheme.colorScheme.primary
                                else -> palette.borderStrong
                            },
                            animationSpec = tween(250),
                            label = "laudoStepCircleBorder"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(50.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(26.dp)
                            ) {
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(circleBg)
                                        .border(1.dp, circleBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    } else {
                                        Text(
                                            text = stepNum.toString(),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) Color.White else palette.textMuted
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else if (isCompleted) FontWeight.SemiBold else FontWeight.Medium,
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    isCompleted -> MaterialTheme.colorScheme.onSurface
                                    else -> palette.textSubtle
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (index < steps.lastIndex) {
                            val lineDone = currentStep > stepNum
                            val lineColor by animateColorAsState(
                                targetValue = if (lineDone) MaterialTheme.colorScheme.primary else palette.border,
                                animationSpec = tween(250),
                                label = "laudoStepConnector"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 12.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(lineColor)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = palette.border)
        }
    }
}

@Composable
fun LaudoProdutoItemCard(
    produto: ProdutoLaudoItem,
    index: Int,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, palette.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = palette.iceBlueBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "PRODUTO ${index + 1}",
                                color = palette.iceBlueText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (produto.fabricante.isNotBlank()) {
                            Text(
                                text = produto.fabricante,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = produto.nomeComercial,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (produto.finalidade.isNotBlank()) {
                        Text(
                            text = "Finalidade: ${produto.finalidade}",
                            fontSize = 12.sp,
                            color = palette.textMuted
                        )
                    }
                    if (produto.observacoes.isNotBlank()) {
                        Text(
                            text = "Obs.: ${produto.observacoes}",
                            fontSize = 11.5.sp,
                            color = palette.textSubtle
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar produto",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.dangerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remover produto",
                                tint = palette.dangerTint,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LaudoBottomBar(
    step: Int,
    ordensCount: Int,
    equipamentosCount: Int,
    produtosCount: Int,
    onBackOrCancel: () -> Unit,
    onNextOrEmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = palette.border)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step >= 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.iceBlueBg)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$ordensCount OS • $equipamentosCount equip.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "$produtosCount ${if (produtosCount == 1) "produto" else "produtos"}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackOrCancel,
                        modifier = Modifier
                            .weight(if (step == 5) 0.35f else 0.42f)
                            .height(48.dp)
                            .testTag("laudo_wizard_back_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = palette.textPrimary
                        )
                    ) {
                        if (step > 1) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Voltar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            Text(
                                text = "Cancelar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Button(
                        onClick = onNextOrEmit,
                        modifier = Modifier
                            .weight(if (step == 5) 0.65f else 0.58f)
                            .height(48.dp)
                            .testTag("laudo_wizard_next_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        if (step < 5) {
                            Text(
                                text = "Avançar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Emitir Laudo e PDF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LaudoDateSelectorField(
    label: String,
    value: String,
    placeholder: String = "dd/mm/aaaa",
    onClear: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    val hasValue = value.isNotBlank()
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.iceBlueBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = if (hasValue) value else placeholder,
                    fontSize = 12.5.sp,
                    fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (hasValue) palette.textPrimary else palette.textSubtle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasValue && onClear != null) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpar $label",
                        tint = palette.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

data class LaudoPdfExportOptions(
    val useOfficialTemplate: Boolean = true,
    val showOrdensExecutadas: Boolean = true,
    val showRegistroProfissional: Boolean = true,
    val showCamposAssinatura: Boolean = true
)

@Composable
fun LaudoPdfTemplateChoiceDialog(
    configuredModelSummary: String = "",
    onConfirm: (LaudoPdfExportOptions) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = rememberLaudoUiPalette()
    var showOrdensExecutadas by remember { mutableStateOf(true) }
    var showRegistroProfissional by remember { mutableStateOf(true) }
    var showCamposAssinatura by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.iceBlueBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = "Opções de Geração do PDF",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (palette.isDark) Color(0xFF0F172A) else palette.track.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showOrdensExecutadas = !showOrdensExecutadas },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mostrar relação de ordens executadas",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Switch(
                                checked = showOrdensExecutadas,
                                onCheckedChange = { showOrdensExecutadas = it },
                                modifier = Modifier.testTag("laudo_pdf_toggle_ordens")
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showRegistroProfissional = !showRegistroProfissional },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mostrar registro do profissional",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Switch(
                                checked = showRegistroProfissional,
                                onCheckedChange = { showRegistroProfissional = it },
                                modifier = Modifier.testTag("laudo_pdf_toggle_registro")
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showCamposAssinatura = !showCamposAssinatura },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mostrar campos de assinatura",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Switch(
                                checked = showCamposAssinatura,
                                onCheckedChange = { showCamposAssinatura = it },
                                modifier = Modifier.testTag("laudo_pdf_toggle_assinaturas")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        LaudoPdfExportOptions(
                            useOfficialTemplate = true,
                            showOrdensExecutadas = showOrdensExecutadas,
                            showRegistroProfissional = showRegistroProfissional,
                            showCamposAssinatura = showCamposAssinatura
                        )
                    )
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .testTag("laudo_pdf_confirm_generate"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Gerar PDF",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("laudo_pdf_choice_cancelar")
            ) {
                Text("Cancelar", fontWeight = FontWeight.SemiBold, color = palette.textMuted)
            }
        }
    )
}

@Composable
fun CentralDocumentosHubGrid(
    orcamentosCount: Int,
    laudosCount: Int,
    onOpenOrcamentos: () -> Unit,
    onOpenLaudos: () -> Unit,
    onOpenPmoc: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "DOCUMENTOS",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = palette.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CentralDocumentoTipoCard(
                title = "Orçamentos",
                description = "Propostas comerciais e conversão em OS",
                icon = Icons.Default.ReceiptLong,
                enabled = true,
                badgeText = null,
                onClick = onOpenOrcamentos,
                modifier = Modifier.testTag("central_doc_card_orcamentos")
            )
            CentralDocumentoTipoCard(
                title = "Laudos",
                description = "Laudos de higienização e conformidade",
                icon = Icons.Default.Description,
                enabled = true,
                badgeText = null,
                onClick = onOpenLaudos,
                modifier = Modifier.testTag("central_doc_card_laudos")
            )
            CentralDocumentoTipoCard(
                title = "PMOC",
                description = "Plano de Manutenção Operação e Controle",
                icon = Icons.Default.FactCheck,
                enabled = true,
                badgeText = null,
                onClick = onOpenPmoc,
                modifier = Modifier.testTag("central_doc_card_pmoc")
            )
            CentralDocumentoTipoCard(
                title = "Garantias",
                description = "Termos de garantia de peças e serviços",
                icon = Icons.Default.VerifiedUser,
                enabled = false,
                badgeText = "EM BREVE",
                onClick = {},
                modifier = Modifier.testTag("central_doc_card_garantias")
            )
        }
    }
}

private const val DOC_HOLD_5S_DURATION_MS = 5000L
private const val DOC_HOLD_FEEDBACK_DELAY_MS = 900L

@Composable
private fun CentralDocumentoTipoCard(
    title: String,
    description: String,
    icon: ImageVector,
    enabled: Boolean,
    badgeText: String? = null,
    onClick: () -> Unit,
    onFiveSecondHold: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    val haptic = LocalHapticFeedback.current
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val cardBorder = if (enabled) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (palette.isDark) 0.35f else 0.25f)
    } else {
        palette.border
    }
    val startGradientColor = if (enabled) {
        palette.iceBlueBg.copy(alpha = if (palette.isDark) 0.72f else 0.65f)
    } else {
        palette.track.copy(alpha = if (palette.isDark) 0.45f else 0.55f)
    }
    val iconBg = if (enabled) MaterialTheme.colorScheme.primary else palette.disabledIconBg
    val iconTint = if (enabled) Color.White else palette.disabledIconTint
    val titleColor = if (enabled) palette.textPrimary else palette.textMuted

    val interactionModifier = if (onFiveSecondHold != null) {
        Modifier.pointerInput(enabled, onClick, onFiveSecondHold) {
            val slopPx = 32.dp.toPx()
            coroutineScope {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var triggered5s = false
                    var cancelled = false
                    val startTime = System.currentTimeMillis()
                    val holdJob = launch {
                        while (true) {
                            val elapsed = System.currentTimeMillis() - startTime
                            if (elapsed >= DOC_HOLD_5S_DURATION_MS) {
                                holdProgress = 1f
                                triggered5s = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onFiveSecondHold()
                                break
                            }
                            if (elapsed >= DOC_HOLD_FEEDBACK_DELAY_MS) {
                                holdProgress = ((elapsed - DOC_HOLD_FEEDBACK_DELAY_MS).toFloat() /
                                    (DOC_HOLD_5S_DURATION_MS - DOC_HOLD_FEEDBACK_DELAY_MS).toFloat()).coerceIn(0f, 1f)
                            }
                            delay(40L)
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            break
                        }
                        val pos = change.position
                        if (pos.x < -slopPx || pos.y < -slopPx || pos.x > size.width + slopPx || pos.y > size.height + slopPx) {
                            cancelled = true
                            break
                        }
                    }

                    holdJob.cancel()
                    holdProgress = 0f
                    if (!triggered5s && !cancelled && enabled) {
                        onClick()
                    }
                }
            }
        }
    } else if (enabled) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(interactionModifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                startGradientColor,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(23.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = TextStyle(
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleColor,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!badgeText.isNullOrBlank()) {
                            Surface(
                                color = palette.warningBg,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(
                                    1.dp,
                                    palette.warningBorder
                                )
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp,
                                    color = palette.warningText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = description,
                        style = TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = palette.textMuted,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (enabled) "Acessar $title" else "$title em breve",
                    tint = if (enabled) MaterialTheme.colorScheme.primary else palette.textSubtle,
                    modifier = Modifier.size(24.dp)
                )
            }

            if (holdProgress > 0f) {
                LinearProgressIndicator(
                    progress = { holdProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                )
            }
        }
    }
}

data class LaudoSpeedDialOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val iconBgColor: Color,
    val iconTintColor: Color,
    val onClick: () -> Unit
)

@Composable
fun LaudoSpeedDialOverlay(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectHigienizacao: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberLaudoUiPalette()
    val primaryColor = MaterialTheme.colorScheme.primary
    val options = remember(primaryColor, palette, onSelectHigienizacao) {
        listOf(
            LaudoSpeedDialOption(
                id = "higienizacao",
                label = "Higienização",
                icon = Icons.Default.CleaningServices,
                iconBgColor = palette.iceBlueBg,
                iconTintColor = primaryColor,
                onClick = onSelectHigienizacao
            )
        )
    }

    val fabRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "laudoSpeedDialRotation"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim para fechar ao tocar fora
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) }
                    )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(animationSpec = tween(180)) +
                    slideInVertically(
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                        initialOffsetY = { it / 3 }
                    ),
                exit = fadeOut(animationSpec = tween(140)) +
                    slideOutVertically(
                        animationSpec = tween(140),
                        targetOffsetY = { it / 3 }
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    options.forEach { option ->
                        Surface(
                            onClick = {
                                onExpandedChange(false)
                                option.onClick()
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("laudo_speed_dial_option_${option.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, palette.border),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = option.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(option.iconBgColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = option.label,
                                        tint = option.iconTintColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = { onExpandedChange(!expanded) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("laudo_speed_dial_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (expanded) "Fechar opções de laudo" else "Novo laudo",
                    modifier = Modifier.rotate(fabRotation)
                )
            }
        }
    }
}

