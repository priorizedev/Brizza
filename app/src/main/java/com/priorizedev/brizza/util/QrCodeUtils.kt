package com.priorizedev.brizza.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.camera.core.ImageProxy
import androidx.core.content.FileProvider
import androidx.print.PrintHelper
import android.graphics.Matrix
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import java.io.File
import java.io.FileOutputStream

object QrCodeUtils {

    const val BASE_DEEP_LINK_URL = "https://brizza.app/equipamento"

    /**
     * Gera a URL de Deep Link do equipamento que pode ser aberta fora do app
     */
    fun buildEquipmentQrUrl(equipamentoId: String): String {
        return "$BASE_DEEP_LINK_URL/$equipamentoId"
    }

    /**
     * Extrai o ID do equipamento tanto de uma URL de Deep Link quanto de um ID puro
     */
    fun extractEquipmentIdFromQr(qrContent: String): String {
        val trimmed = qrContent.trim()
        if (trimmed.isBlank() || trimmed.contains("reset-password") || trimmed.contains("recovery") || trimmed.contains("auth/v1/verify")) {
            return ""
        }
        return when {
            trimmed.contains("/equipamento/") -> {
                trimmed.substringAfterLast("/equipamento/").substringBefore("?").substringBefore("/")
            }
            trimmed.startsWith("brizza://equipamento/") -> {
                trimmed.removePrefix("brizza://equipamento/").substringBefore("?").substringBefore("/")
            }
            trimmed.contains("brizza.app") && trimmed.contains("id=") -> {
                trimmed.substringAfter("id=").substringBefore("&")
            }
            !trimmed.startsWith("http://") && !trimmed.startsWith("https://") && !trimmed.startsWith("brizza://") -> {
                // IDs puros escaneados do QR Code físico (sem esquemas HTTP ou Deep Link)
                trimmed
            }
            else -> ""
        }
    }

    /**
     * Gera um Bitmap do QR Code para o conteúdo fornecido
     */
    fun generateQrBitmap(
        content: String,
        size: Int = 512,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE
    ): Bitmap? {
        return try {
            val hints = hashMapOf<EncodeHintType, Any>(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) foregroundColor else backgroundColor)
                }
            }
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Decodifica o texto contido em uma imagem de QR Code com suporte a múltiplos binarizadores e alta tolerância
     */
    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return try {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            var currentSource: com.google.zxing.LuminanceSource = RGBLuminanceSource(width, height, pixels)
            val hints = mapOf<DecodeHintType, Any>(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to java.lang.Boolean.TRUE,
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
            val reader = MultiFormatReader().apply { setHints(hints) }

            // Tenta decodificar em até 4 rotações (0°, 90°, 180°, 270°)
            for (attempt in 0..3) {
                // 1. Tentar com HybridBinarizer (padrão ZXing)
                try {
                    val res = reader.decodeWithState(BinaryBitmap(HybridBinarizer(currentSource)))
                    reader.reset()
                    return res.text
                } catch (_: Exception) {
                    reader.reset()
                }

                // 2. Tentar com GlobalHistogramBinarizer (superior para baixa luminosidade / reflexos de tela)
                try {
                    val res = reader.decodeWithState(BinaryBitmap(GlobalHistogramBinarizer(currentSource)))
                    reader.reset()
                    return res.text
                } catch (_: Exception) {
                    reader.reset()
                }

                // 3. Tentar invertido (negativo)
                try {
                    val res = reader.decodeWithState(BinaryBitmap(HybridBinarizer(currentSource.invert())))
                    reader.reset()
                    return res.text
                } catch (_: Exception) {
                    reader.reset()
                }

                // Rotaciona 90 graus para tentar caso o código esteja inclinado/em retrato
                if (currentSource.isRotateSupported) {
                    currentSource = currentSource.rotateCounterClockwise()
                } else {
                    break
                }
            }

            null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Decodifica com alta precisão frames vindos diretamente do CameraX ImageProxy,
     * tratando automaticamente orientação do sensor, rowStride e múltiplos binarizadores.
     */
    fun decodeQrFromImageProxy(imageProxy: ImageProxy): String? {
        // Tentativa primária: conversão oficial CameraX toBitmap() + correção de rotação nativa do sensor
        try {
            val rawBitmap = imageProxy.toBitmap()
            val rotation = imageProxy.imageInfo.rotationDegrees
            val orientedBitmap = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
            } else {
                rawBitmap
            }
            val text = decodeQrFromBitmap(orientedBitmap)
            if (!text.isNullOrBlank()) {
                return text
            }

            // Se falhou com a imagem rotacionada, testa também no Bitmap bruto (caso de orientação alternativa)
            if (rotation != 0) {
                val rawText = decodeQrFromBitmap(rawBitmap)
                if (!rawText.isNullOrBlank()) {
                    return rawText
                }
            }
        } catch (_: Exception) {
            // Se toBitmap() falhar, recorre à extração de buffer direto
        }

        // Tentativa de fallback: extração do plano YUV respeitando rowStride
        try {
            val plane = imageProxy.planes[0]
            val buffer = plane.buffer
            val width = imageProxy.width
            val height = imageProxy.height
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride

            val yBytes = ByteArray(width * height)
            var offset = 0
            for (row in 0 until height) {
                buffer.position(row * rowStride)
                if (pixelStride == 1) {
                    buffer.get(yBytes, offset, width)
                    offset += width
                } else {
                    for (col in 0 until width) {
                        yBytes[offset++] = buffer.get(row * rowStride + col * pixelStride)
                    }
                }
            }

            val source = PlanarYUVLuminanceSource(yBytes, width, height, 0, 0, width, height, false)
            val hints = mapOf<DecodeHintType, Any>(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to java.lang.Boolean.TRUE
            )
            val reader = MultiFormatReader().apply { setHints(hints) }

            try {
                return reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
            } catch (_: Exception) {
                reader.reset()
                try {
                    return reader.decodeWithState(BinaryBitmap(GlobalHistogramBinarizer(source))).text
                } catch (_: Exception) {
                    reader.reset()
                    if (source.isRotateSupported) {
                        try {
                            val rotSource = source.rotateCounterClockwise()
                            return reader.decodeWithState(BinaryBitmap(HybridBinarizer(rotSource))).text
                        } catch (_: Exception) {
                            reader.reset()
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Ignora erro de frame
        }

        return null
    }

    /**
     * Gera uma etiqueta pronta para impressão no padrão técnico A4 ou térmica
     */
    fun generatePrintableEquipmentLabel(
        equipamento: Equipamento,
        clienteNome: String = "Cliente",
        ambienteNome: String = "Geral",
        empresaNome: String = "",
        empresaCor: String = ""
    ): Bitmap {
        // Geração do QR Code exclusivamente com o ID do equipamento (sem link)
        val qrBitmap = generateQrBitmap(equipamento.id, size = 300) ?: Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)

        val labelWidth = 900
        val labelHeight = 450
        val labelBitmap = Bitmap.createBitmap(labelWidth, labelHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(labelBitmap)

        // Fundo Branco
        canvas.drawColor(Color.WHITE)

        val brandHex = if (empresaCor.isNotBlank()) empresaCor.trim() else "#0284C7"
        val brandColor = try {
            Color.parseColor(if (brandHex.startsWith("#")) brandHex else "#$brandHex")
        } catch (e: Exception) {
            Color.rgb(37, 99, 235)
        }

        val borderPaint = Paint().apply {
            color = brandColor // Cor padrão da empresa
            style = Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        val rect = RectF(12f, 12f, (labelWidth - 12).toFloat(), (labelHeight - 12).toFloat())
        canvas.drawRoundRect(rect, 16f, 16f, borderPaint)

        // Header Superior com Nome e Cor Padrão da Empresa
        val headerPaint = Paint().apply {
            color = brandColor // Cor padrão da empresa
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(12f, 12f, (labelWidth - 12).toFloat(), 75f), 16f, 16f, headerPaint)
        // Cobre os cantos inferiores do cabeçalho
        canvas.drawRect(RectF(12f, 50f, (labelWidth - 12).toFloat(), 75f), headerPaint)

        val companyHeader = empresaNome.trim().ifBlank { "AR-CONTROL CLIMATIZAÇÃO" }.uppercase()
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = when {
                companyHeader.length > 36 -> 20f
                companyHeader.length > 25 -> 24f
                else -> 28f
            }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(companyHeader.take(45), 30f, 52f, titlePaint)

        // Desenhar QR Code na Esquerda
        val qrLeft = 35f
        val qrTop = 100f
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)

        // Desenhar Borda do QR
        val qrBorderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        canvas.drawRect(RectF(qrLeft - 4f, qrTop - 4f, qrLeft + 304f, qrTop + 304f), qrBorderPaint)

        // Textos Técnicos na Direita
        val textX = 370f
        var currentY = 135f

        // Badge destacada com a TAG do Equipamento com fundo na cor padrão da empresa
        val tagBgPaint = Paint().apply {
            color = brandColor
            isAntiAlias = true
        }
        val tagText = "TAG: ${equipamento.tag.ifBlank { "S/ TAG" }}"
        val tagPaint = Paint().apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val tagTextWidth = tagPaint.measureText(tagText)
        val tagPillRect = RectF(textX, currentY - 26f, textX + tagTextWidth + 24f, currentY + 12f)
        canvas.drawRoundRect(tagPillRect, 8f, 8f, tagBgPaint)
        canvas.drawText(tagText, textX + 12f, currentY - 1f, tagPaint)

        currentY += 54f
        val labelSubPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        val boldSubPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText("Marca / Modelo: ", textX, currentY, labelSubPaint)
        canvas.drawText("${equipamento.marca} ${equipamento.modelo}".take(35), textX + 180f, currentY, boldSubPaint)

        currentY += 46f
        canvas.drawText("N° Série: ", textX, currentY, labelSubPaint)
        canvas.drawText(equipamento.numeroSerie.ifBlank { "NÃO INFORMADO" }, textX + 110f, currentY, boldSubPaint)

        currentY += 46f
        canvas.drawText("Capacidade: ", textX, currentY, labelSubPaint)
        canvas.drawText("${equipamento.capacidadeBtu} BTU (${equipamento.tipo})", textX + 145f, currentY, boldSubPaint)

        currentY += 46f
        canvas.drawText(clienteNome.take(34), textX, currentY, boldSubPaint)

        currentY += 46f
        canvas.drawText("Ambiente: ", textX, currentY, labelSubPaint)
        canvas.drawText(ambienteNome.take(30), textX + 125f, currentY, boldSubPaint)

        // Bem abaixo, centralizado ao QR Code: "Gerado com Brizza Pro"
        val brizzaProPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        // Centro do QR Code = 35 + 150 = 185f
        canvas.drawText("Gerado com Brizza Pro", 185f, 430f, brizzaProPaint)

        return labelBitmap
    }

    /**
     * Gera imagem contendo apenas o QR Code puro com margem branca, sem as outras informações
     */
    fun generatePureQrWithMargin(
        qrContent: String,
        size: Int = 512,
        margin: Int = 32
    ): Bitmap {
        val qrBitmap = generateQrBitmap(qrContent, size) ?: Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val bordered = Bitmap.createBitmap(size + margin * 2, size + margin * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bordered)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(qrBitmap, margin.toFloat(), margin.toFloat(), null)
        return bordered
    }

    /**
     * Gera um PDF de página única com a etiqueta do equipamento pronta para impressão/envio
     */
    fun generateSingleEquipmentLabelPdf(
        context: Context,
        clienteNome: String,
        ambienteNome: String,
        equipamento: Equipamento,
        empresaNome: String = "",
        empresaCor: String = ""
    ): File? {
        return try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595 // A4 width em pontos
            val pageHeight = 842 // A4 height em pontos

            val compCor = if (empresaCor.isNotBlank()) empresaCor
            else context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
                .getString("company_color", "#0284C7") ?: "#0284C7"

            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            val compName = empresaNome.trim().ifBlank { "AR-CONTROL CLIMATIZAÇÃO" }.uppercase()
            val headerTextPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("$compName • ETIQUETA QR CODE - ${equipamento.tag.ifBlank { "EQUIPAMENTO" }}", 30f, 40f, headerTextPaint)

            val subHeaderPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 10f
                isAntiAlias = true
            }
            canvas.drawText("${clienteNome.uppercase()} • Ambiente: $ambienteNome", 30f, 56f, subHeaderPaint)

            val dividerPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1f
            }
            canvas.drawLine(30f, 65f, pageWidth - 30f, 65f, dividerPaint)

            val labelBitmap = generatePrintableEquipmentLabel(equipamento, clienteNome, ambienteNome, empresaNome, compCor)
            val destW = 535f
            val destH = (destW * (labelBitmap.height.toFloat() / labelBitmap.width.toFloat()))
            val destRect = RectF(30f, 85f, 30f + destW, 85f + destH)
            val srcRect = Rect(0, 0, labelBitmap.width, labelBitmap.height)
            canvas.drawBitmap(labelBitmap, srcRect, destRect, null)

            pdfDocument.finishPage(page)

            val cachePath = File(context.cacheDir, "etiquetas_pdf")
            cachePath.mkdirs()
            val safeTag = equipamento.tag.ifBlank { "Equipamento_${equipamento.id.take(6)}" }.replace(" ", "_")
            val pdfFile = File(cachePath, "Etiqueta_QRCode_$safeTag.pdf")
            val outputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            pdfDocument.close()

            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Gera um PDF contendo exclusivamente o QR Code puro em formato de impressão
     */
    fun generateSinglePureQrPdf(
        context: Context,
        equipamento: Equipamento
    ): File? {
        return try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595 // A4 width em pontos
            val pageHeight = 842 // A4 height em pontos

            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            // Cabeçalho da página
            val headerTextPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("BRIZZA PRO • QR CODE TÉCNICO - ${equipamento.tag.ifBlank { "EQUIPAMENTO" }}", 30f, 40f, headerTextPaint)

            val subHeaderPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 10f
                isAntiAlias = true
            }
            canvas.drawText("${equipamento.marca} • ${equipamento.capacidadeBtu} BTU/h", 30f, 56f, subHeaderPaint)

            val dividerPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1f
            }
            canvas.drawLine(30f, 65f, pageWidth - 30f, 65f, dividerPaint)

            // QR Code em tamanho equilibrado e profissional (200f ~ 7cm)
            val pureQr = generatePureQrWithMargin(equipamento.id, size = 512)
            val qrSize = 200f
            val left = (pageWidth - qrSize) / 2f
            val top = 140f

            // Moldura suave de corte ao redor do QR
            val framePaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                isAntiAlias = true
            }
            canvas.drawRoundRect(RectF(left - 20f, top - 20f, left + qrSize + 20f, top + qrSize + 90f), 16f, 16f, framePaint)

            val destRect = RectF(left, top, left + qrSize, top + qrSize)
            val srcRect = Rect(0, 0, pureQr.width, pureQr.height)
            canvas.drawBitmap(pureQr, srcRect, destRect, null)

            val tagTextPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("TAG: ${equipamento.tag.ifBlank { "S/ TAG" }}", pageWidth / 2f, top + qrSize + 30f, tagTextPaint)

            val descPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("${equipamento.marca} • ${equipamento.capacidadeBtu} BTU/h", pageWidth / 2f, top + qrSize + 50f, descPaint)

            val footerPaint = Paint().apply {
                color = Color.rgb(148, 163, 184)
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("Gerado com Brizza Pro", pageWidth / 2f, top + qrSize + 70f, footerPaint)

            pdfDocument.finishPage(page)

            val cachePath = File(context.cacheDir, "etiquetas_pdf")
            cachePath.mkdirs()
            val safeTag = equipamento.tag.ifBlank { "Equipamento_${equipamento.id.take(6)}" }.replace(" ", "_")
            val pdfFile = File(cachePath, "QRCode_Puro_$safeTag.pdf")
            val outputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            pdfDocument.close()

            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Gera um PDF completo contendo todas as etiquetas dos equipamentos do cliente para impressão A4
     */
    fun generateClientAllEquipmentLabelsPdf(
        context: Context,
        cliente: Cliente,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        empresaNome: String = "",
        empresaCor: String = ""
    ): File? {
        if (equipamentos.isEmpty()) return null
        return try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595 // A4 width em pontos
            val pageHeight = 842 // A4 height em pontos

            val compCor = if (empresaCor.isNotBlank()) empresaCor
            else context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
                .getString("company_color", "#0284C7") ?: "#0284C7"

            // Disposição: Grade otimizada de 2 colunas x 4 linhas (8 por página), proporção 2:1 exata (sem achatamento)
            val labelW = 260f
            val labelH = 130f // 260x130 = proporção 2:1 exata (900x450)
            val labelsPerPage = 8
            val colGap = 19f
            val rowGap = 20f
            val leftMargin = (pageWidth - (2 * labelW + colGap)) / 2f // 28f
            val startY = 70f

            val totalPages = (equipamentos.size + labelsPerPage - 1) / labelsPerPage

            val bitmapPaint = Paint().apply {
                isFilterBitmap = true
                isAntiAlias = true
                isDither = true
            }

            val cutGuidePaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                isAntiAlias = true
            }

            for (pageIndex in 0 until totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                // Fundo da página A4
                canvas.drawColor(Color.WHITE)

                // Cabeçalho da página do lote de etiquetas
                val headerTextPaint = Paint().apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                val compHeader = empresaNome.trim().ifBlank { "BRIZZA PRO" }.uppercase()
                canvas.drawText("$compHeader • ETIQUETAS QR CODE - CLIENTE: ${cliente.nome.uppercase()}", 28f, 30f, headerTextPaint)

                val subHeaderPaint = Paint().apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 9f
                    isAntiAlias = true
                }
                canvas.drawText("Página ${pageIndex + 1} de $totalPages • Total de ${equipamentos.size} etiqueta(s) • Grade Proporcional (8 por página)", 28f, 46f, subHeaderPaint)

                val dividerPaint = Paint().apply {
                    color = Color.rgb(226, 232, 240)
                    strokeWidth = 1f
                }
                canvas.drawLine(28f, 54f, pageWidth - 28f, 54f, dividerPaint)

                // Desenhar as etiquetas em grade de 2 colunas x 4 linhas com tamanho fixo proporcional
                val startIdx = pageIndex * labelsPerPage
                val endIdx = minOf(startIdx + labelsPerPage, equipamentos.size)

                for (i in startIdx until endIdx) {
                    val eq = equipamentos[i]
                    val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Geral"
                    val labelBitmap = generatePrintableEquipmentLabel(eq, cliente.nome, ambNome, empresaNome, compCor)

                    val posInPage = i - startIdx
                    val col = posInPage % 2
                    val row = posInPage / 2

                    val labelX = leftMargin + col * (labelW + colGap)
                    val labelY = startY + row * (labelH + rowGap)

                    // Guia de corte sutil
                    canvas.drawRoundRect(RectF(labelX - 1f, labelY - 1f, labelX + labelW + 1f, labelY + labelH + 1f), 8f, 8f, cutGuidePaint)

                    val destRect = RectF(labelX, labelY, labelX + labelW, labelY + labelH)
                    val srcRect = Rect(0, 0, labelBitmap.width, labelBitmap.height)
                    canvas.drawBitmap(labelBitmap, srcRect, destRect, bitmapPaint)
                }

                pdfDocument.finishPage(page)
            }

            val cachePath = File(context.cacheDir, "etiquetas_pdf")
            cachePath.mkdirs()
            val pdfFile = File(cachePath, "Etiquetas_QRCodes_${cliente.nome.replace(" ", "_").take(20)}.pdf")
            val outputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            pdfDocument.close()

            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Gera um PDF com os equipamentos selecionados pelo usuário, no formato escolhido ("INTEIRO" ou "SOMENTE_QR")
     */
    fun generateSelectedEquipmentsPdf(
        context: Context,
        cliente: Cliente,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        empresaNome: String = "",
        formatType: String = "INTEIRO",
        empresaCor: String = ""
    ): File? {
        if (equipamentos.isEmpty()) return null
        return try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595 // A4 width em pontos
            val pageHeight = 842 // A4 height em pontos

            val compCor = if (empresaCor.isNotBlank()) empresaCor
            else context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
                .getString("company_color", "#0284C7") ?: "#0284C7"

            val brandColorInt = try {
                Color.parseColor(if (compCor.startsWith("#")) compCor else "#$compCor")
            } catch (e: Exception) {
                Color.rgb(37, 99, 235)
            }

            if (formatType == "SOMENTE_QR") {
                // Grade compacta de alta densidade: 12 QR codes por página (3 colunas x 4 linhas), tamanho balanceado (68f ~ 2.4cm)
                val labelsPerPage = 12
                val totalPages = (equipamentos.size + labelsPerPage - 1) / labelsPerPage

                val cardW = 168f
                val cardH = 134f
                val colGap = 18f
                val rowGap = 18f
                val leftMargin = (pageWidth - (3 * cardW + 2 * colGap)) / 2f // 27.5f
                val startY = 70f
                val qrSize = 68f // Tamanho compacto, nítido e sem ficar excessivamente grande

                val borderPaint = Paint().apply {
                    color = Color.rgb(226, 232, 240)
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                    isAntiAlias = true
                }

                val tagPaint = Paint().apply {
                    color = brandColorInt // Destaca a TAG na cor padrão da empresa
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }

                val infoPaint = Paint().apply {
                    color = Color.rgb(51, 65, 85)
                    textSize = 8f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }

                val envPaint = Paint().apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 7.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }

                val footerPaint = Paint().apply {
                    color = Color.rgb(148, 163, 184)
                    textSize = 6.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }

                val qrBitmapPaint = Paint().apply {
                    isFilterBitmap = true
                    isAntiAlias = true
                    isDither = true
                }

                for (pageIndex in 0 until totalPages) {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas

                    canvas.drawColor(Color.WHITE)

                    val headerTextPaint = Paint().apply {
                        color = Color.rgb(30, 41, 59)
                        textSize = 12f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }
                    val compHeader = empresaNome.trim().ifBlank { "BRIZZA PRO" }.uppercase()
                    canvas.drawText("$compHeader • QR CODES - CLIENTE: ${cliente.nome.uppercase()}", 28f, 30f, headerTextPaint)

                    val subHeaderPaint = Paint().apply {
                        color = Color.rgb(100, 116, 139)
                        textSize = 9f
                        isAntiAlias = true
                    }
                    canvas.drawText("Página ${pageIndex + 1} de $totalPages • Total de ${equipamentos.size} QR Code(s) • Alta Densidade (12 por página)", 28f, 46f, subHeaderPaint)

                    val dividerPaint = Paint().apply {
                        color = Color.rgb(226, 232, 240)
                        strokeWidth = 1f
                    }
                    canvas.drawLine(28f, 54f, pageWidth - 28f, 54f, dividerPaint)

                    val startIdx = pageIndex * labelsPerPage
                    val endIdx = minOf(startIdx + labelsPerPage, equipamentos.size)

                    for (i in startIdx until endIdx) {
                        val eq = equipamentos[i]
                        val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Geral"
                        val pureQr = generatePureQrWithMargin(eq.id, size = 350)

                        val posInPage = i - startIdx
                        val col = posInPage % 3
                        val row = posInPage / 3

                        val cardX = leftMargin + col * (cardW + colGap)
                        val cardY = startY + row * (cardH + rowGap)

                        // Desenha moldura de recorte limpa e profissional
                        canvas.drawRoundRect(RectF(cardX, cardY, cardX + cardW, cardY + cardH), 8f, 8f, borderPaint)

                        // QR Code centralizado dentro do card
                        val qrX = cardX + (cardW - qrSize) / 2f
                        val qrY = cardY + 7f

                        val destRect = RectF(qrX, qrY, qrX + qrSize, qrY + qrSize)
                        val srcRect = Rect(0, 0, pureQr.width, pureQr.height)
                        canvas.drawBitmap(pureQr, srcRect, destRect, qrBitmapPaint)

                        // Informações do equipamento abaixo do QR Code
                        val centerX = cardX + cardW / 2f
                        canvas.drawText("TAG: ${eq.tag.ifBlank { "S/ TAG" }}", centerX, qrY + qrSize + 16f, tagPaint)
                        canvas.drawText("${eq.marca} • ${eq.capacidadeBtu} BTU/h", centerX, qrY + qrSize + 28f, infoPaint)
                        canvas.drawText("$ambNome • ${eq.tipo}", centerX, qrY + qrSize + 40f, envPaint)
                        canvas.drawText("Brizza Pro", centerX, cardY + cardH - 6f, footerPaint)
                    }

                    pdfDocument.finishPage(page)
                }
            } else {
                // Formato INTEIRO: Grade otimizada de 2 colunas x 4 linhas (8 por página), proporção 2:1 exata (sem achatamento)
                val labelW = 260f
                val labelH = 130f // 260x130 = proporção 2:1 exata (900x450), sem achatamento
                val labelsPerPage = 8
                val colGap = 19f
                val rowGap = 20f
                val leftMargin = (pageWidth - (2 * labelW + colGap)) / 2f // 28f
                val startY = 70f

                val totalPages = (equipamentos.size + labelsPerPage - 1) / labelsPerPage

                val bitmapPaint = Paint().apply {
                    isFilterBitmap = true
                    isAntiAlias = true
                    isDither = true
                }

                val cutGuidePaint = Paint().apply {
                    color = Color.rgb(226, 232, 240)
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                    isAntiAlias = true
                }

                for (pageIndex in 0 until totalPages) {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas

                    canvas.drawColor(Color.WHITE)

                    val headerTextPaint = Paint().apply {
                        color = Color.rgb(30, 41, 59)
                        textSize = 12f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }
                    val compHeader = empresaNome.trim().ifBlank { "BRIZZA PRO" }.uppercase()
                    canvas.drawText("$compHeader • ETIQUETAS QR CODE - CLIENTE: ${cliente.nome.uppercase()}", 28f, 30f, headerTextPaint)

                    val subHeaderPaint = Paint().apply {
                        color = Color.rgb(100, 116, 139)
                        textSize = 9f
                        isAntiAlias = true
                    }
                    canvas.drawText("Página ${pageIndex + 1} de $totalPages • Total de ${equipamentos.size} etiqueta(s) • Grade Proporcional (8 por página)", 28f, 46f, subHeaderPaint)

                    val dividerPaint = Paint().apply {
                        color = Color.rgb(226, 232, 240)
                        strokeWidth = 1f
                    }
                    canvas.drawLine(28f, 54f, pageWidth - 28f, 54f, dividerPaint)

                    val startIdx = pageIndex * labelsPerPage
                    val endIdx = minOf(startIdx + labelsPerPage, equipamentos.size)

                    for (i in startIdx until endIdx) {
                        val eq = equipamentos[i]
                        val ambNome = ambientes.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Geral"
                        val labelBitmap = generatePrintableEquipmentLabel(eq, cliente.nome, ambNome, empresaNome, compCor)

                        val posInPage = i - startIdx
                        val col = posInPage % 2
                        val row = posInPage / 2

                        val labelX = leftMargin + col * (labelW + colGap)
                        val labelY = startY + row * (labelH + rowGap)

                        // Moldura de corte sutil
                        canvas.drawRoundRect(RectF(labelX - 1f, labelY - 1f, labelX + labelW + 1f, labelY + labelH + 1f), 8f, 8f, cutGuidePaint)

                        val destRect = RectF(labelX, labelY, labelX + labelW, labelY + labelH)
                        val srcRect = Rect(0, 0, labelBitmap.width, labelBitmap.height)
                        canvas.drawBitmap(labelBitmap, srcRect, destRect, bitmapPaint)
                    }

                    pdfDocument.finishPage(page)
                }
            }

            val cachePath = File(context.cacheDir, "etiquetas_pdf")
            cachePath.mkdirs()
            val pdfFile = File(cachePath, "Etiquetas_Lote_${cliente.nome.replace(" ", "_").take(15)}_${formatType.lowercase()}.pdf")
            val outputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            pdfDocument.close()

            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Envia o arquivo PDF gerado para a central de impressão nativa do Android ou abre visualizador de impressão
     */
    fun printPdfFile(context: Context, pdfFile: File, jobName: String = "Imprimir_Etiquetas_QR") {
        try {
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "com.priorizedev.brizza.fileprovider",
                pdfFile
            )

            val printIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(printIntent, "Imprimir ou Visualizar PDF"))
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao abrir central de impressão: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Abre a tela nativa do Android para imprimir o QR Code / Etiqueta
     */
    fun printQrCodeLabel(context: Context, labelBitmap: Bitmap, jobName: String = "Etiqueta_Equipamento_QR") {
        try {
            val printHelper = PrintHelper(context)
            printHelper.scaleMode = 1 // PrintHelper.SCALE_FIT
            printHelper.printBitmap(jobName, labelBitmap)
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao enviar para impressão: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Salva a imagem da etiqueta no cache e abre o menu de compartilhamento
     */
    fun shareQrCodeImage(context: Context, bitmap: Bitmap, title: String) {
        try {
            val cachePath = File(context.cacheDir, "qr_labels")
            cachePath.mkdirs()
            val file = File(cachePath, "${title.replace(" ", "_")}.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "com.priorizedev.brizza.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "Etiqueta QR Code do Equipamento gerada pelo Brizza ClimaGest")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Etiqueta QR Code"))
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao compartilhar imagem: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Compartilha o arquivo PDF gerado com todas as etiquetas
     */
    fun shareLabelsPdf(context: Context, file: File) {
        try {
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "com.priorizedev.brizza.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
                putExtra(Intent.EXTRA_TEXT, "Etiquetas QR Code em PDF geradas pelo Brizza ClimaGest")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Imprimir / Compartilhar Etiquetas em PDF"))
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao abrir PDF das etiquetas: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Envia qualquer arquivo diretamente para o WhatsApp (com fallback para Chooser padrão)
     */
    fun shareFileToWhatsApp(
        context: Context,
        file: File,
        mimeType: String,
        messageText: String = "Etiqueta QR Code do equipamento gerada pelo Brizza ClimaGest"
    ) {
        try {
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "com.priorizedev.brizza.fileprovider",
                file
            )

            val targetPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
            var sent = false

            for (pkg in targetPackages) {
                try {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        putExtra(Intent.EXTRA_TEXT, messageText)
                        setPackage(pkg)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(intent)
                    sent = true
                    break
                } catch (_: Exception) {}
            }

            if (!sent) {
                val chooserIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_TEXT, messageText)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(chooserIntent, "Compartilhar via WhatsApp"))
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao enviar arquivo para o WhatsApp: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Salva a imagem da etiqueta no cache e envia diretamente para o WhatsApp
     */
    fun shareBitmapToWhatsApp(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        messageText: String = "Etiqueta QR Code do equipamento gerada pelo Brizza ClimaGest"
    ) {
        try {
            val cachePath = File(context.cacheDir, "qr_labels")
            cachePath.mkdirs()
            val file = File(cachePath, "${fileName.replace(" ", "_")}.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.flush()
            stream.close()

            shareFileToWhatsApp(context, file, "image/png", messageText)
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao preparar imagem para o WhatsApp: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
