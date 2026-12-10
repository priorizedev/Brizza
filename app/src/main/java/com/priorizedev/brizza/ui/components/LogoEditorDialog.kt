package com.priorizedev.brizza.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.priorizedev.brizza.ui.screens.HeaderModel8ElegantBlueGradient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class LogoAspectPreset(val label: String, val ratio: Float?) {
    FREE("Livre", null),
    SQUARE("1:1 Quadrada", 1f),
    RECT_2_1("2:1 Retangular", 2f),
    RECT_16_9("16:9 Horizontal", 16f / 9f),
    CLASSIC_4_3("4:3 Clássica", 4f / 3f)
}

private enum class DragHandle {
    NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
}

fun decodeLogoBitmapFromUri(context: Context, uri: Uri, maxSidePx: Int = 1200): Bitmap? {
    // Caminho principal (Android 9+): ImageDecoder trata EXIF, HEIC/WebP/PNG/JPEG e subamostragem em 1 passo
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                val w = info.size.width
                val h = info.size.height
                val longest = max(w, h)
                if (longest > maxSidePx && longest > 0) {
                    val scale = maxSidePx.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
            return if (decoded.config != Bitmap.Config.ARGB_8888) {
                decoded.copy(Bitmap.Config.ARGB_8888, false) ?: decoded
            } else {
                decoded
            }
        } catch (_: Throwable) {
            // Prossegue para o fallback com arquivo temporário único
        }
    }

    // Fallback universal: copia o stream do URI uma única vez para arquivo temporário e decodifica com BitmapFactory
    val tempFile = File(context.cacheDir, "temp_logo_pick_${System.currentTimeMillis()}.tmp")
    return try {
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
            true
        } ?: false

        if (!copied || !tempFile.exists() || tempFile.length() <= 0L) {
            null
        } else {
            decodeLogoBitmapFromFile(tempFile, maxSidePx)
        }
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { if (tempFile.exists()) tempFile.delete() }
    }
}

fun decodeLogoBitmapFromFile(file: File, maxSidePx: Int = 1200): Bitmap? {
    return try {
        if (!file.exists() || file.length() <= 0L) return null
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        var sample = 1
        while ((rawW / sample) > maxSidePx * 2 || (rawH / sample) > maxSidePx * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawDecoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val decoded = if (rawDecoded.config != Bitmap.Config.ARGB_8888) {
            rawDecoded.copy(Bitmap.Config.ARGB_8888, false) ?: rawDecoded
        } else {
            rawDecoded
        }
        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val oriented = applyLogoExifOrientation(decoded, orientation)

        val w = oriented.width.coerceAtLeast(1)
        val h = oriented.height.coerceAtLeast(1)
        val longest = max(w, h)
        if (longest > maxSidePx) {
            val scale = maxSidePx.toFloat() / longest.toFloat()
            Bitmap.createScaledBitmap(
                oriented,
                (w * scale).roundToInt().coerceAtLeast(1),
                (h * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            oriented
        }
    } catch (_: Throwable) {
        null
    }
}

private fun applyLogoExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        else -> return bitmap
    }
    return try {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } catch (_: Exception) {
        bitmap
    }
}

private fun transformLogoOrientation(source: Bitmap, rotationDeg: Int, flipHorizontal: Boolean): Bitmap {
    val normRot = ((rotationDeg % 360) + 360) % 360
    if (normRot == 0 && !flipHorizontal) return source
    val matrix = Matrix().apply {
        if (flipHorizontal) postScale(-1f, 1f)
        if (normRot != 0) postRotate(normRot.toFloat())
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun applyWhiteRemoval(source: Bitmap, threshold: Int): Bitmap {
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)
    val cutoff = (255 - threshold).coerceIn(140, 254)
    val feather = (cutoff - 22).coerceAtLeast(120)

    for (i in pixels.indices) {
        val c = pixels[i]
        val a = (c ushr 24) and 0xFF
        if (a == 0) continue
        val r = (c ushr 16) and 0xFF
        val g = (c ushr 8) and 0xFF
        val b = c and 0xFF
        val minC = min(r, min(g, b))
        val maxC = max(r, max(g, b))
        val sat = maxC - minC

        if (minC >= cutoff && sat <= 32) {
            pixels[i] = 0x00000000
        } else if (minC >= feather && sat <= 36) {
            val ratio = ((cutoff - minC).toFloat() / (cutoff - feather).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val newA = (a * ratio).roundToInt().coerceIn(0, 255)
            pixels[i] = (newA shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

private fun detectAutoTrimBounds(bitmap: Bitmap): Rect {
    val w = bitmap.width.coerceAtLeast(1)
    val h = bitmap.height.coerceAtLeast(1)
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

    var minX = w
    var minY = h
    var maxX = -1
    var maxY = -1

    for (y in 0 until h) {
        val rowOffset = y * w
        for (x in 0 until w) {
            val c = pixels[rowOffset + x]
            val a = (c ushr 24) and 0xFF
            if (a < 18) continue
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val isNearWhite = r > 243 && g > 243 && b > 243
            if (!isNearWhite) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
    }

    if (maxX <= minX || maxY <= minY) {
        return Rect(0f, 0f, 1f, 1f)
    }

    val padX = max(2f, (maxX - minX) * 0.03f)
    val padY = max(2f, (maxY - minY) * 0.03f)
    val l = ((minX - padX) / w.toFloat()).coerceIn(0f, 0.85f)
    val t = ((minY - padY) / h.toFloat()).coerceIn(0f, 0.85f)
    val r = ((maxX + 1 + padX) / w.toFloat()).coerceIn(l + 0.1f, 1f)
    val b = ((maxY + 1 + padY) / h.toFloat()).coerceIn(t + 0.1f, 1f)
    return Rect(l, t, r, b)
}

private fun exportEditedLogoBitmap(
    baseBitmap: Bitmap,
    cropNorm: Rect,
    paddingFraction: Float,
    maxOutDim: Int = 1024
): Bitmap {
    if (baseBitmap.isRecycled) {
        return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }
    val imgW = baseBitmap.width.coerceAtLeast(1)
    val imgH = baseBitmap.height.coerceAtLeast(1)

    val cropX = (cropNorm.left * imgW).roundToInt().coerceIn(0, imgW - 1)
    val cropY = (cropNorm.top * imgH).roundToInt().coerceIn(0, imgH - 1)
    val cropW = ((cropNorm.right - cropNorm.left) * imgW).roundToInt().coerceIn(1, imgW - cropX)
    val cropH = ((cropNorm.bottom - cropNorm.top) * imgH).roundToInt().coerceIn(1, imgH - cropY)

    // IMPORTANTE: nunca reciclar 'cropped' ou 'scaled' se forem a mesma referência de 'baseBitmap'
    val cropped = Bitmap.createBitmap(baseBitmap, cropX, cropY, cropW, cropH)
    val longest = max(cropped.width, cropped.height)
    val scaled = if (longest > maxOutDim) {
        val sc = maxOutDim.toFloat() / longest.toFloat()
        Bitmap.createScaledBitmap(
            cropped,
            (cropped.width * sc).roundToInt().coerceAtLeast(1),
            (cropped.height * sc).roundToInt().coerceAtLeast(1),
            true
        )
    } else if (cropped === baseBitmap) {
        cropped.copy(Bitmap.Config.ARGB_8888, false) ?: cropped
    } else {
        cropped
    }

    val padPct = paddingFraction.coerceIn(0f, 0.25f)
    if (padPct <= 0.005f) return scaled

    val padX = (scaled.width * padPct).roundToInt()
    val padY = (scaled.height * padPct).roundToInt()
    val outW = (scaled.width + padX * 2).coerceAtLeast(1)
    val outH = (scaled.height + padY * 2).coerceAtLeast(1)
    val padded = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(padded)
    canvas.drawBitmap(scaled, padX.toFloat(), padY.toFloat(), null)
    return padded
}

@Composable
fun LogoEditorDialog(
    sourceBitmap: Bitmap,
    companyColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()

    var rotationDeg by remember(sourceBitmap) { mutableIntStateOf(0) }
    var flipHorizontal by remember(sourceBitmap) { mutableStateOf(false) }
    var selectedPreset by remember(sourceBitmap) { mutableStateOf(LogoAspectPreset.FREE) }
    var removeWhiteBg by remember(sourceBitmap) { mutableStateOf(false) }
    var whiteThreshold by remember(sourceBitmap) { mutableFloatStateOf(28f) }
    var paddingFraction by remember(sourceBitmap) { mutableFloatStateOf(0f) }

    // Normalized crop coordinates [0f..1f] inside the working bitmap
    var cropRect by remember(sourceBitmap) { mutableStateOf(Rect(0f, 0f, 1f, 1f)) }
    var isExporting by remember { mutableStateOf(false) }

    // Bitmap transformado (rotação + espelhamento + remoção opcional de fundo claro)
    val workingBitmap by produceState(
        initialValue = sourceBitmap,
        sourceBitmap,
        rotationDeg,
        flipHorizontal,
        removeWhiteBg,
        whiteThreshold
    ) {
        value = withContext(Dispatchers.Default) {
            try {
                if (sourceBitmap.isRecycled) return@withContext sourceBitmap
                val oriented = transformLogoOrientation(sourceBitmap, rotationDeg, flipHorizontal)
                if (removeWhiteBg) {
                    applyWhiteRemoval(oriented, whiteThreshold.roundToInt())
                } else {
                    oriented
                }
            } catch (_: Throwable) {
                sourceBitmap
            }
        }
    }

    // Mini prévia ao vivo (atualiza com crop + padding + transparência)
    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        workingBitmap,
        cropRect,
        paddingFraction
    ) {
        value = withContext(Dispatchers.Default) {
            try {
                if (workingBitmap.isRecycled) null
                else exportEditedLogoBitmap(workingBitmap, cropRect, paddingFraction, maxOutDim = 320)
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun applyAspectPreset(preset: LogoAspectPreset) {
        selectedPreset = preset
        val ratio = preset.ratio ?: return
        val imgW = workingBitmap.width.toFloat().coerceAtLeast(1f)
        val imgH = workingBitmap.height.toFloat().coerceAtLeast(1f)
        val imgRatio = imgW / imgH

        val cx = (cropRect.left + cropRect.right) / 2f
        val cy = (cropRect.top + cropRect.bottom) / 2f

        var nw = (cropRect.width).coerceAtLeast(0.25f)
        var nh = (nw * imgRatio) / ratio
        if (nh > 1f) {
            nh = 1f
            nw = (nh * ratio) / imgRatio
        }
        if (nw > 1f) {
            nw = 1f
            nh = (nw * imgRatio) / ratio
        }
        val halfW = nw / 2f
        val halfH = nh / 2f
        val left = (cx - halfW).coerceIn(0f, 1f - nw)
        val top = (cy - halfH).coerceIn(0f, 1f - nh)
        cropRect = Rect(left, top, (left + nw).coerceAtMost(1f), (top + nh).coerceAtMost(1f))
    }

    BackHandler(enabled = !isExporting) { onDismiss() }

    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF8FAFC)
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val borderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("logo_editor_dialog"),
        containerColor = pageBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Editor de Logomarca",
                    subtitle = "Recorte, ajuste o padrão e prepare sua logo",
                    applyStatusBarPadding = true,
                    onBackClick = { if (!isExporting) onDismiss() }
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cardBg,
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = borderColor)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Cancelar", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    if (isExporting) return@Button
                                    isExporting = true
                                    scope.launch {
                                        val finalBmp = withContext(Dispatchers.Default) {
                                            exportEditedLogoBitmap(
                                                baseBitmap = workingBitmap,
                                                cropNorm = cropRect,
                                                paddingFraction = paddingFraction,
                                                maxOutDim = 1024
                                            )
                                        }
                                        isExporting = false
                                        onConfirm(finalBmp)
                                    }
                                },
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(48.dp)
                                    .testTag("logo_editor_confirm"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (isExporting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Aplicando...", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Salvar Logo", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. ÁREA INTERATIVA DE RECORTE
                var stageSize by remember { mutableStateOf(IntSize.Zero) }
                val density = LocalDensity.current
                val stagePaddingPx = with(density) { 14.dp.toPx() }
                val hitRadiusPx = with(density) { 26.dp.toPx() }

                val currentCropState by rememberUpdatedState(cropRect)
                val currentPresetState by rememberUpdatedState(selectedPreset)
                val currentBitmapState by rememberUpdatedState(workingBitmap)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Arraste os cantos para recortar",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${(cropRect.width * workingBitmap.width).roundToInt()} × ${(cropRect.height * workingBitmap.height).roundToInt()} px",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                .onSizeChanged { stageSize = it }
                        ) {
                            val bmpW = workingBitmap.width.toFloat().coerceAtLeast(1f)
                            val bmpH = workingBitmap.height.toFloat().coerceAtLeast(1f)

                            // Fundo xadrez para evidenciar transparência
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cell = 14.dp.toPx()
                                val cols = (size.width / cell).toInt() + 1
                                val rows = (size.height / cell).toInt() + 1
                                val c1 = if (isDark) Color(0xFF162032) else Color(0xFFE2E8F0)
                                val c2 = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                                for (r in 0..rows) {
                                    for (c in 0..cols) {
                                        drawRect(
                                            color = if ((r + c) % 2 == 0) c1 else c2,
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell, cell)
                                        )
                                    }
                                }
                            }

                            if (stageSize.width > 0 && stageSize.height > 0 && !workingBitmap.isRecycled) {
                                val availW = (stageSize.width - stagePaddingPx * 2f).coerceAtLeast(1f)
                                val availH = (stageSize.height - stagePaddingPx * 2f).coerceAtLeast(1f)
                                val fitScale = min(availW / bmpW, availH / bmpH)
                                val dispW = (bmpW * fitScale).coerceAtLeast(1f)
                                val dispH = (bmpH * fitScale).coerceAtLeast(1f)
                                val dispLeft = (stageSize.width - dispW) / 2f
                                val dispTop = (stageSize.height - dispH) / 2f

                                val imgBitmap = remember(workingBitmap) { workingBitmap.asImageBitmap() }
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            androidx.compose.ui.unit.IntOffset(
                                                dispLeft.roundToInt(),
                                                dispTop.roundToInt()
                                            )
                                        }
                                        .size(
                                            width = with(density) { dispW.toDp() },
                                            height = with(density) { dispH.toDp() }
                                        )
                                ) {
                                    Image(
                                        bitmap = imgBitmap,
                                        contentDescription = "Prévia para recorte da logomarca",
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                // Overlay interativo de recorte
                                var activeHandle by remember { mutableStateOf(DragHandle.NONE) }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(dispW, dispH, dispLeft, dispTop) {
                                            detectDragGestures(
                                                onDragStart = { start ->
                                                    val r = currentCropState
                                                    val cl = dispLeft + r.left * dispW
                                                    val ct = dispTop + r.top * dispH
                                                    val cr = dispLeft + r.right * dispW
                                                    val cb = dispTop + r.bottom * dispH

                                                    activeHandle = when {
                                                        (start - Offset(cl, ct)).getDistance() <= hitRadiusPx -> DragHandle.TOP_LEFT
                                                        (start - Offset(cr, ct)).getDistance() <= hitRadiusPx -> DragHandle.TOP_RIGHT
                                                        (start - Offset(cl, cb)).getDistance() <= hitRadiusPx -> DragHandle.BOTTOM_LEFT
                                                        (start - Offset(cr, cb)).getDistance() <= hitRadiusPx -> DragHandle.BOTTOM_RIGHT
                                                        start.x in cl..cr && start.y in ct..cb -> DragHandle.MOVE
                                                        else -> DragHandle.NONE
                                                    }
                                                },
                                                onDragEnd = { activeHandle = DragHandle.NONE },
                                                onDragCancel = { activeHandle = DragHandle.NONE },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (activeHandle == DragHandle.NONE) return@detectDragGestures
                                                    val r = currentCropState
                                                    val dx = dragAmount.x / dispW.coerceAtLeast(1f)
                                                    val dy = dragAmount.y / dispH.coerceAtLeast(1f)
                                                    val minSize = 0.12f
                                                    val presetRatio = currentPresetState.ratio
                                                    val curBmp = currentBitmapState
                                                    val imgRatio = curBmp.width.toFloat().coerceAtLeast(1f) /
                                                        curBmp.height.toFloat().coerceAtLeast(1f)

                                                    if (activeHandle == DragHandle.MOVE) {
                                                        val w = r.width
                                                        val h = r.height
                                                        val nl = (r.left + dx).coerceIn(0f, 1f - w)
                                                        val nt = (r.top + dy).coerceIn(0f, 1f - h)
                                                        cropRect = Rect(nl, nt, nl + w, nt + h)
                                                    } else if (presetRatio == null) {
                                                        val nl = if (activeHandle == DragHandle.TOP_LEFT || activeHandle == DragHandle.BOTTOM_LEFT) {
                                                            (r.left + dx).coerceIn(0f, r.right - minSize)
                                                        } else r.left
                                                        val nr = if (activeHandle == DragHandle.TOP_RIGHT || activeHandle == DragHandle.BOTTOM_RIGHT) {
                                                            (r.right + dx).coerceIn(r.left + minSize, 1f)
                                                        } else r.right
                                                        val nt = if (activeHandle == DragHandle.TOP_LEFT || activeHandle == DragHandle.TOP_RIGHT) {
                                                            (r.top + dy).coerceIn(0f, r.bottom - minSize)
                                                        } else r.top
                                                        val nb = if (activeHandle == DragHandle.BOTTOM_LEFT || activeHandle == DragHandle.BOTTOM_RIGHT) {
                                                            (r.bottom + dy).coerceIn(r.top + minSize, 1f)
                                                        } else r.bottom
                                                        cropRect = Rect(nl, nt, nr, nb)
                                                    } else {
                                                        // Mantém proporção exata ancorada no canto oposto
                                                        val anchorX = when (activeHandle) {
                                                            DragHandle.TOP_LEFT, DragHandle.BOTTOM_LEFT -> r.right
                                                            else -> r.left
                                                        }
                                                        val anchorY = when (activeHandle) {
                                                            DragHandle.TOP_LEFT, DragHandle.TOP_RIGHT -> r.bottom
                                                            else -> r.top
                                                        }
                                                        val signX = if (activeHandle == DragHandle.TOP_LEFT || activeHandle == DragHandle.BOTTOM_LEFT) -1f else 1f
                                                        val signY = if (activeHandle == DragHandle.TOP_LEFT || activeHandle == DragHandle.TOP_RIGHT) -1f else 1f

                                                        val curX = if (signX < 0) r.left + dx else r.right + dx
                                                        val maxAvailW = if (signX < 0) anchorX else 1f - anchorX
                                                        val maxAvailH = if (signY < 0) anchorY else 1f - anchorY
                                                        val maxWFromH = (maxAvailH * presetRatio) / imgRatio
                                                        val maxW = min(maxAvailW, maxWFromH).coerceAtLeast(minSize)
                                                        val minW = max(minSize, (minSize * presetRatio) / imgRatio).coerceAtMost(maxW)

                                                        val rawW = abs(curX - anchorX).coerceIn(minW, maxW)
                                                        val rawH = ((rawW * imgRatio) / presetRatio).coerceIn(0.05f, maxAvailH)
                                                        val finalW = ((rawH * presetRatio) / imgRatio).coerceIn(minW, maxW)

                                                        val nl = if (signX < 0) (anchorX - finalW).coerceAtLeast(0f) else anchorX
                                                        val nr = if (signX < 0) anchorX else (anchorX + finalW).coerceAtMost(1f)
                                                        val nt = if (signY < 0) (anchorY - rawH).coerceAtLeast(0f) else anchorY
                                                        val nb = if (signY < 0) anchorY else (anchorY + rawH).coerceAtMost(1f)
                                                        cropRect = Rect(nl, nt, nr, nb)
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    val cl = dispLeft + cropRect.left * dispW
                                    val ct = dispTop + cropRect.top * dispH
                                    val cr = dispLeft + cropRect.right * dispW
                                    val cb = dispTop + cropRect.bottom * dispH
                                    val cw = (cr - cl).coerceAtLeast(1f)
                                    val ch = (cb - ct).coerceAtLeast(1f)

                                    val scrim = Color.Black.copy(alpha = 0.56f)
                                    // Scrim fora do recorte
                                    drawRect(scrim, Offset(0f, 0f), Size(size.width, ct.coerceAtLeast(0f)))
                                    drawRect(scrim, Offset(0f, cb), Size(size.width, (size.height - cb).coerceAtLeast(0f)))
                                    drawRect(scrim, Offset(0f, ct), Size(cl.coerceAtLeast(0f), ch))
                                    drawRect(scrim, Offset(cr, ct), Size((size.width - cr).coerceAtLeast(0f), ch))

                                    // Grade de terços
                                    val gridColor = Color.White.copy(alpha = 0.4f)
                                    drawLine(gridColor, Offset(cl + cw / 3f, ct), Offset(cl + cw / 3f, cb), 1f)
                                    drawLine(gridColor, Offset(cl + 2f * cw / 3f, ct), Offset(cl + 2f * cw / 3f, cb), 1f)
                                    drawLine(gridColor, Offset(cl, ct + ch / 3f), Offset(cr, ct + ch / 3f), 1f)
                                    drawLine(gridColor, Offset(cl, ct + 2f * ch / 3f), Offset(cr, ct + 2f * ch / 3f), 1f)

                                    // Moldura tracejada + borda principal
                                    drawRect(
                                        color = Color.White,
                                        topLeft = Offset(cl, ct),
                                        size = Size(cw, ch),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawRect(
                                        color = primary,
                                        topLeft = Offset(cl, ct),
                                        size = Size(cw, ch),
                                        style = Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                        )
                                    )

                                    // Alças dos 4 cantos
                                    val handleR = 7.dp.toPx()
                                    listOf(
                                        Offset(cl, ct),
                                        Offset(cr, ct),
                                        Offset(cl, cb),
                                        Offset(cr, cb)
                                    ).forEach { corner ->
                                        drawCircle(color = primary, radius = handleR, center = corner)
                                        drawCircle(
                                            color = Color.White,
                                            radius = handleR,
                                            center = corner,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. PADRÃO / PROPORÇÃO (QUADRADA OU RETANGULAR)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Padrão e Formato da Logo",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LogoAspectPreset.entries.forEach { preset ->
                                val selected = selectedPreset == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = { applyAspectPreset(preset) },
                                    label = {
                                        Text(
                                            text = preset.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = primary.copy(alpha = 0.16f),
                                        selectedLabelColor = primary
                                    )
                                )
                            }
                        }

                        // Ferramentas rápidas: Girar, Espelhar, Auto-Ajuste, Resetar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    rotationDeg = (rotationDeg + 270) % 360
                                    cropRect = Rect(0f, 0f, 1f, 1f)
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Girar esquerda", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("-90°", fontSize = 11.5.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    rotationDeg = (rotationDeg + 90) % 360
                                    cropRect = Rect(0f, 0f, 1f, 1f)
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Girar direita", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+90°", fontSize = 11.5.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { flipHorizontal = !flipHorizontal },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Icon(Icons.Default.Flip, contentDescription = "Espelhar", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Espelhar", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    selectedPreset = LogoAspectPreset.FREE
                                    cropRect = detectAutoTrimBounds(workingBitmap)
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ajustar Bordas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    rotationDeg = 0
                                    flipHorizontal = false
                                    selectedPreset = LogoAspectPreset.FREE
                                    removeWhiteBg = false
                                    whiteThreshold = 28f
                                    paddingFraction = 0f
                                    cropRect = Rect(0f, 0f, 1f, 1f)
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Resetar", fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }

                // 3. AJUSTES DE FUNDO E MARGEM
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { removeWhiteBg = !removeWhiteBg }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Remover fundo branco",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Deixa o fundo transparente para combinar com qualquer modelo de PDF",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = removeWhiteBg,
                                onCheckedChange = { removeWhiteBg = it }
                            )
                        }

                        if (removeWhiteBg) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Intensidade da remoção",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${whiteThreshold.roundToInt()}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primary
                                    )
                                }
                                Slider(
                                    value = whiteThreshold,
                                    onValueChange = { whiteThreshold = it },
                                    valueRange = 8f..70f
                                )
                            }
                        }

                        HorizontalDivider(color = borderColor.copy(alpha = 0.6f))

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Margem interna (respiro)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${(paddingFraction * 100).roundToInt()}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primary
                                )
                            }
                            Slider(
                                value = paddingFraction,
                                onValueChange = { paddingFraction = it },
                                valueRange = 0f..0.20f
                            )
                        }
                    }
                }

                // 4. PRÉ-VISUALIZAÇÃO NO CABEÇALHO DO PDF (FUNDO CLARO E COR DA EMPRESA)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Pré-visualização nos documentos",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                Triple("Fundo Claro", Color.White, Color(0xFF0F172A)),
                                Triple("Cor da Empresa", companyColor, Color.White)
                            ).forEach { (title, bgCol, fgCol) ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(68.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bgCol)
                                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val pBmp = previewBitmap
                                        if (pBmp != null && !pBmp.isRecycled) {
                                            Image(
                                                bitmap = pBmp.asImageBitmap(),
                                                contentDescription = "Prévia em $title",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Text(
                                        text = title,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
}
