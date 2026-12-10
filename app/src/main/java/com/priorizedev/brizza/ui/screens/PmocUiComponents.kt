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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun isPmocDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

internal val PmocCanvasBg: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF0B0F19) else Color(0xFFF8FAFC)

internal val PmocSlateTrack: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF1E293B) else Color(0xFFF1F5F9)

internal val PmocSlateBorder: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF243249) else Color(0xFFE2E8F0)

internal val PmocSlateBorderStrong: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF334155) else Color(0xFFCBD5E1)

internal val PmocSlateTextDark: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFFF8FAFC) else Color(0xFF0F172A)

internal val PmocSlateTextLabel: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFFCBD5E1) else Color(0xFF475569)

internal val PmocSlateTextMuted: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF94A3B8) else Color(0xFF64748B)

internal val PmocSlateTextSubtle: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF64748B) else Color(0xFF94A3B8)

internal val PmocIceBlueBg: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF0F2942) else Color(0xFFEFF6FF)

internal val PmocEmeraldBg: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF063729) else Color(0xFFECFDF5)

internal val PmocEmeraldText: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF34D399) else Color(0xFF059669)

internal val PmocEmeraldTextDark: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF6EE7B7) else Color(0xFF047857)

internal val PmocEmeraldBorder: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF10B981).copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.35f)

internal val PmocAmberBg: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF3B2608) else Color(0xFFFFFBEB)

internal val PmocAmberText: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFFFBBF24) else Color(0xFFB45309)

internal val PmocAmberBorder: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFFF59E0B).copy(alpha = 0.45f) else Color(0xFFF59E0B).copy(alpha = 0.4f)

internal val PmocDangerBg: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFF3B1219) else Color(0xFFFEF2F2)

internal val PmocDangerBorder: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFFEF4444).copy(alpha = 0.45f) else Color(0xFFFECACA)

internal val PmocDangerText: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFFF87171) else Color(0xFFDC2626)

internal val PmocDangerTextDeep: Color
    @Composable get() = if (isPmocDarkTheme()) Color(0xFFFCA5A5) else Color(0xFF991B1B)

@Composable
internal fun pmocPeriodicityColors(periodicity: String): Triple<Color, Color, Color> {
    val isDark = isPmocDarkTheme()
    return when {
        periodicity.equals("Mensal", ignoreCase = true) -> Triple(
            MaterialTheme.colorScheme.primary,
            PmocIceBlueBg,
            if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
        )
        periodicity.equals("Bimestral", ignoreCase = true) -> Triple(
            Color(0xFF06B6D4),
            if (isDark) Color(0xFF083344) else Color(0xFFECFEFF),
            if (isDark) Color(0xFF67E8F9) else Color(0xFF0E7490)
        )
        periodicity.equals("Trimestral", ignoreCase = true) -> Triple(
            Color(0xFFF59E0B),
            PmocAmberBg,
            PmocAmberText
        )
        periodicity.equals("Semestral", ignoreCase = true) -> Triple(
            Color(0xFF8B5CF6),
            if (isDark) Color(0xFF2E1065) else Color(0xFFF5F3FF),
            if (isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9)
        )
        periodicity.equals("Anual", ignoreCase = true) -> Triple(
            Color(0xFF10B981),
            PmocEmeraldBg,
            PmocEmeraldTextDark
        )
        periodicity.contains("ocorr", ignoreCase = true) -> Triple(
            Color(0xFFF43F5E),
            if (isDark) Color(0xFF3B0E1D) else Color(0xFFFFF1F2),
            if (isDark) Color(0xFFFDA4AF) else Color(0xFFBE123C)
        )
        else -> Triple(PmocSlateTextMuted, PmocSlateTrack, PmocSlateTextLabel)
    }
}

@Composable
fun PmocWizardStepperHeader(
    currentStep: Int,
    numeroPmoc: String,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        1 to "Geral",
        2 to "Rotinas",
        3 to "Proced.",
        4 to "Resp. Téc.",
        5 to "Revisão"
    )
    val stepTitle = when (currentStep) {
        1 -> "Dados & Equipamentos"
        2 -> "Rotinas de Manutenção"
        3 -> "Procedimentos Operac. e Emerg."
        4 -> "Responsabilidade Técnica"
        else -> "Revisão & Assinaturas"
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
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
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
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        color = PmocIceBlueBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = "#${numeroPmoc.ifBlank { "PMOC" }}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                                else -> PmocSlateTrack
                            },
                            animationSpec = tween(250),
                            label = "pmocStepCircleBg"
                        )
                        val circleBorder by animateColorAsState(
                            targetValue = when {
                                isCompleted || isCurrent -> MaterialTheme.colorScheme.primary
                                else -> PmocSlateBorderStrong
                            },
                            animationSpec = tween(250),
                            label = "pmocStepCircleBorder"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(50.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(28.dp)
                            ) {
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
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
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Text(
                                            text = stepNum.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) Color.White else PmocSlateTextMuted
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
                                    else -> PmocSlateTextSubtle
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (index < steps.lastIndex) {
                            val lineDone = currentStep > stepNum
                            val lineColor by animateColorAsState(
                                targetValue = if (lineDone) MaterialTheme.colorScheme.primary else PmocSlateBorder,
                                animationSpec = tween(250),
                                label = "pmocStepConnector"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 13.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(lineColor)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = PmocSlateBorder)
        }
    }
}

@Composable
fun PmocBottomBar(
    step: Int,
    summaryLabel: String,
    summaryValue: String,
    onBackOrCancel: () -> Unit,
    onNextOrSave: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            HorizontalDivider(color = PmocSlateBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (summaryLabel.isNotBlank() || summaryValue.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PmocIceBlueBg)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = summaryLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PmocSlateTextDark
                        )
                        Text(
                            text = summaryValue,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackOrCancel,
                        modifier = Modifier
                            .weight(0.44f)
                            .height(48.dp)
                            .testTag("pmoc_bottom_prev_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PmocSlateBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = PmocSlateTextDark
                        )
                    ) {
                        if (step > 1) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Voltar", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Cancelar", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onNextOrSave,
                        modifier = Modifier
                            .weight(0.56f)
                            .height(48.dp)
                            .testTag("pmoc_bottom_next_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        if (step < 5) {
                            Text("Avançar", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gerar PMOC", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PmocMultilineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeightDp: Int = 110
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = if (isFocused) MaterialTheme.colorScheme.primary else PmocSlateBorder
    val borderWidth = if (isFocused) 1.5.dp else 1.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeightDp.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = PmocSlateTextSubtle
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
        )
    }
}

@Composable
fun PmocRoutineItemCard(
    title: String,
    periodicity: String,
    periodicities: List<String>,
    onPeriodicityChange: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val (accentColor, badgeBg, badgeText) = pmocPeriodicityColors(periodicity)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, PmocSlateBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = PmocSlateTextDark,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Box {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { menuExpanded = true },
                        color = badgeBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = periodicity.uppercase(),
                                color = badgeText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Alterar periodicidade",
                                tint = badgeText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface)
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)), RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        periodicities.forEach { p ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = p,
                                        fontWeight = if (p == periodicity) FontWeight.Bold else FontWeight.Normal,
                                        color = if (p == periodicity) MaterialTheme.colorScheme.primary else PmocSlateTextDark,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    onPeriodicityChange(p)
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pmoc_routine_remove_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(PmocDangerBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remover rotina",
                        tint = PmocDangerText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PmocProcedureCard(
    codeBadge: String,
    title: String,
    description: String,
    isEmergency: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val stripeColor = if (isEmergency) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary
    val badgeBg = if (isEmergency) PmocDangerBg else PmocIceBlueBg
    val badgeFg = if (isEmergency) PmocDangerText else MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) stripeColor.copy(alpha = 0.4f) else PmocSlateBorder
        ),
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
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleExpand() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = codeBadge,
                                color = badgeFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = title.ifBlank { "Novo procedimento" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextDark,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isExpanded && description.isNotBlank()) {
                                Text(
                                    text = description.replace("\n", " ").trim(),
                                    fontSize = 12.sp,
                                    color = PmocSlateTextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PmocSlateTrack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.Edit,
                                contentDescription = if (isExpanded) "Recolher" else "Editar procedimento",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(color = PmocSlateTrack)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Título do Procedimento",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextLabel
                            )
                            CompactOutlinedTextField(
                                value = title,
                                onValueChange = onTitleChange,
                                placeholder = "Ex: 1. Acionamento e desligamento",
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isEmergency) "Procedimento / Medidas Emergenciais" else "Descrição / Instruções de Operação",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmocSlateTextLabel
                            )
                            PmocMultilineTextField(
                                value = description,
                                onValueChange = onDescriptionChange,
                                placeholder = "Descreva as orientações e parâmetros...",
                                minHeightDp = 120
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (onRemove != null) Arrangement.SpaceBetween else Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onRemove != null) {
                                TextButton(
                                    onClick = onRemove,
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF4444))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remover", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleExpand() },
                                color = PmocIceBlueBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Concluir edição",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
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

@Composable
fun PmocCompactSelectorField(
    label: String,
    value: String,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val hasValue = value.isNotBlank()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(width = 1.dp, color = PmocSlateBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PmocIceBlueBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = if (hasValue) value else placeholder,
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Normal,
                            lineHeight = 15.sp,
                            color = if (hasValue) PmocSlateTextDark else PmocSlateTextSubtle,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = label,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PmocEditNumeroDialog(
    prefix: String,
    digits: String,
    onDigitsChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, PmocSlateBorder),
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(PmocIceBlueBg, MaterialTheme.colorScheme.surface)
                            )
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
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
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "IDENTIFICAÇÃO DO PLANO",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = "Alterar Número",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PmocSlateTextDark,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = PmocSlateTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = PmocSlateBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Últimos 4 dígitos do PMOC *",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextLabel
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = PmocIceBlueBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = prefix,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            CompactOutlinedTextField(
                                value = digits,
                                onValueChange = { input ->
                                    onDigitsChange(input.filter { it.isDigit() }.take(4))
                                },
                                placeholder = "0000",
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(0.42f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PmocSlateTextDark)
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier
                                .weight(0.58f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salvar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PmocAddRoutineDialog(
    routineTitle: String,
    onRoutineTitleChange: (String) -> Unit,
    periodicity: String,
    periodicities: List<String>,
    onPeriodicityChange: (String) -> Unit,
    currentEquipmentLabel: String,
    totalEquipmentsCount: Int,
    applyToAllEquipments: Boolean,
    onApplyToAllChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var periodMenuExpanded by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, PmocSlateBorder),
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header matching container/dialog visual identity
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(PmocIceBlueBg, MaterialTheme.colorScheme.surface)
                            )
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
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
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "MANUTENÇÃO PREVENTIVA",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = "Adicionar Nova Rotina",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PmocSlateTextDark,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = PmocSlateTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = PmocSlateBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Descrição da Rotina *",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextLabel
                        )
                        CompactOutlinedTextField(
                            value = routineTitle,
                            onValueChange = onRoutineTitleChange,
                            placeholder = "Ex: Higienização química da serpentina",
                            leadingIcon = Icons.Default.Build,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pmoc_dialog_routine_title_input"),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                        )
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        PmocCompactSelectorField(
                            label = "Periodicidade",
                            value = periodicity,
                            placeholder = "Selecionar",
                            leadingIcon = Icons.Default.Schedule,
                            modifier = Modifier.testTag("pmoc_dialog_routine_period_selector"),
                            onClick = { periodMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = periodMenuExpanded,
                            onDismissRequest = { periodMenuExpanded = false },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                    RoundedCornerShape(14.dp)
                                ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            periodicities.forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = p,
                                            fontWeight = if (p == periodicity) FontWeight.Bold else FontWeight.Normal,
                                            color = if (p == periodicity) MaterialTheme.colorScheme.primary else PmocSlateTextDark,
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {
                                        onPeriodicityChange(p)
                                        periodMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Scope selector: current equipment vs all equipments
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Aplicar rotina em *",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PmocSlateTextLabel
                        )

                        PmocRoutineScopeOptionRow(
                            title = "Equipamento atual",
                            subtitle = currentEquipmentLabel.ifBlank { "Equipamento selecionado" },
                            selected = !applyToAllEquipments,
                            onClick = { onApplyToAllChange(false) },
                            modifier = Modifier.testTag("pmoc_dialog_scope_current")
                        )

                        PmocRoutineScopeOptionRow(
                            title = "Todos os equipamentos",
                            subtitle = "Adicionar nos $totalEquipmentsCount ${if (totalEquipmentsCount == 1) "equipamento selecionado" else "equipamentos selecionados"}",
                            selected = applyToAllEquipments,
                            onClick = { onApplyToAllChange(true) },
                            modifier = Modifier.testTag("pmoc_dialog_scope_all")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(0.42f)
                                .height(48.dp)
                                .testTag("pmoc_dialog_routine_cancel"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PmocSlateTextDark)
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = onConfirm,
                            modifier = Modifier
                                .weight(0.58f)
                                .height(48.dp)
                                .testTag("pmoc_add_routine_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Adicionar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PmocRoutineScopeOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else PmocSlateBorder
    val bgColor = if (selected) PmocIceBlueBg.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = PmocSlateTextSubtle
                )
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else PmocSlateTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = PmocSlateTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

