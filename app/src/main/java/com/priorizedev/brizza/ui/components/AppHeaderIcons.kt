package com.priorizedev.brizza.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Ícone 'V' (Check) padronizado e equilibrado para os botões de ação dos cabeçalhos.
 */
@Composable
fun BoldCheckIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    sizeDp: Dp = 15.dp,
    strokeDp: Dp = 2.2.dp
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val stroke = strokeDp.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.52f)
            lineTo(size.width * 0.44f, size.height * 0.75f)
            lineTo(size.width * 0.80f, size.height * 0.26f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Botão V de salvar padronizado:
 * Quadrado 30.dp x 30.dp, cantos arredondados de 8.dp, fundo azul do app e V elegante.
 */
@Composable
fun HeaderSaveSquareButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color? = null,
    sizeDp: Dp = 30.dp,
    cornerRadiusDp: Dp = 8.dp
) {
    val shape = RoundedCornerShape(cornerRadiusDp)
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderColor != null) Modifier.border(BorderStroke(1.dp, borderColor), shape)
                else Modifier
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        BoldCheckIcon(
            sizeDp = 15.dp,
            strokeDp = 2.2.dp,
            color = Color.White
        )
    }
}

private const val HOLD_5S_DURATION_MS = 5000L
private const val HOLD_FEEDBACK_DELAY_MS = 900L

/**
 * Botão de Câmera padronizado:
 * Toque normal executa [onClick].
 * Pressionar continuamente por 5 segundos executa [onFiveSecondHold] (quando fornecido).
 */
@Composable
fun HeaderCameraSquareButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color? = null,
    sizeDp: Dp = 30.dp,
    cornerRadiusDp: Dp = 8.dp,
    onFiveSecondHold: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(cornerRadiusDp)
    val haptic = LocalHapticFeedback.current
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val interactionModifier = if (onFiveSecondHold != null) {
        Modifier.pointerInput(enabled, onClick, onFiveSecondHold) {
            if (!enabled) return@pointerInput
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
                            if (elapsed >= HOLD_5S_DURATION_MS) {
                                holdProgress = 1f
                                triggered5s = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onFiveSecondHold()
                                break
                            }
                            if (elapsed >= HOLD_FEEDBACK_DELAY_MS) {
                                holdProgress = ((elapsed - HOLD_FEEDBACK_DELAY_MS).toFloat() /
                                    (HOLD_5S_DURATION_MS - HOLD_FEEDBACK_DELAY_MS).toFloat()).coerceIn(0f, 1f)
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
                    if (!triggered5s && !cancelled) {
                        onClick()
                    }
                }
            }
        }
    } else {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderColor != null) Modifier.border(BorderStroke(1.dp, borderColor), shape)
                else Modifier
            )
            .then(interactionModifier)
            .testTag("camera_label_scan_button"),
        contentAlignment = Alignment.Center
    ) {
        if (holdProgress > 0f) {
            Canvas(modifier = Modifier.size(sizeDp - 4.dp)) {
                drawArc(
                    color = Color.White.copy(alpha = 0.9f),
                    startAngle = -90f,
                    sweepAngle = 360f * holdProgress,
                    useCenter = false,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = "Preencher com Foto (IA)",
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

/**
 * Botão circular de câmera para listas/ações inline com suporte a toque normal e pressão contínua de 5s.
 */
@Composable
fun Hold5sCameraIconButton(
    onClick: () -> Unit,
    onFiveSecondHold: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val haptic = LocalHapticFeedback.current
    var holdProgress by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .pointerInput(onClick, onFiveSecondHold) {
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
                                if (elapsed >= HOLD_5S_DURATION_MS) {
                                    holdProgress = 1f
                                    triggered5s = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onFiveSecondHold()
                                    break
                                }
                                if (elapsed >= HOLD_FEEDBACK_DELAY_MS) {
                                    holdProgress = ((elapsed - HOLD_FEEDBACK_DELAY_MS).toFloat() /
                                        (HOLD_5S_DURATION_MS - HOLD_FEEDBACK_DELAY_MS).toFloat()).coerceIn(0f, 1f)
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
                        if (!triggered5s && !cancelled) {
                            onClick()
                        }
                    }
                }
            }
            .testTag("camera_label_inline_button"),
        contentAlignment = Alignment.Center
    ) {
        if (holdProgress > 0f) {
            Canvas(modifier = Modifier.size(34.dp)) {
                drawArc(
                    color = tint,
                    startAngle = -90f,
                    sweepAngle = 360f * holdProgress,
                    useCenter = false,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = "Cadastrar por foto",
            tint = tint
        )
    }
}

