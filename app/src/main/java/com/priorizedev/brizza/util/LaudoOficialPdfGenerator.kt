package com.priorizedev.brizza.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Laudo
import com.priorizedev.brizza.data.model.Tecnico
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Gerador do Modelo Oficial de Laudos Técnicos (PDF Executivo / Institucional).
 * Layout dedicado e padronizado para laudos técnicos de climatização e higienização,
 * independente do timbrado configurado em Documentos -> Configurar.
 */
object LaudoOficialPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 32f
    private const val MARGIN_RIGHT = 563f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT
    private const val CONTENT_BOTTOM_LIMIT = 780f

    // Paleta institucional oficial de engenharia e qualidade do ar
    private val COLOR_NAVY = Color.parseColor("#0F172A")
    private val COLOR_BLUE = Color.parseColor("#1D4ED8")
    private val COLOR_CYAN = Color.parseColor("#0284C7")
    private val COLOR_ICE_BG = Color.parseColor("#EFF6FF")
    private val COLOR_ICE_BORDER = Color.parseColor("#BFDBFE")
    private val COLOR_SURFACE_ALT = Color.parseColor("#F8FAFC")
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")
    private val COLOR_DIVIDER = Color.parseColor("#E2E8F0")
    private val COLOR_TEXT_MAIN = Color.parseColor("#0F172A")
    private val COLOR_TEXT_BODY = Color.parseColor("#334155")
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
    private val COLOR_EMERALD = Color.parseColor("#047857")
    private val COLOR_EMERALD_BG = Color.parseColor("#ECFDF5")

    fun generate(
        context: Context,
        laudo: Laudo,
        clienteFallback: Cliente? = null,
        tecnicoFallback: Tecnico? = null,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null,
        showOrdensExecutadas: Boolean = true,
        showRegistroProfissional: Boolean = true,
        showCamposAssinatura: Boolean = true
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = (companyNameOverride?.takeIf { it.isNotBlank() }
            ?: sharedPrefs.getString("company_name", "Brizza Climatização")?.takeIf { it.isNotBlank() }
            ?: "Brizza Climatização").trim()
        val companyCnpj = (companyCnpjOverride ?: sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (companyPhoneOverride ?: sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (companyEmailOverride ?: sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (companySloganOverride ?: sharedPrefs.getString("company_slogan", "") ?: "").trim()
        val companyPrimaryColor = ReportUtils.getCompanyPrimaryColor(context)

        val clienteSnap = LaudoSnapshotHelper.decodeCliente(laudo, clienteFallback)
        val tecnicoSnap = LaudoSnapshotHelper.decodeTecnico(laudo, tecnicoFallback)
        val ordensSnap = LaudoSnapshotHelper.decodeOrdens(laudo.ordensJson)
        val equipamentosSnap = LaudoSnapshotHelper.decodeEquipamentos(laudo.equipamentosJson)
        val produtosSnap = LaudoSnapshotHelper.decodeProdutos(laudo.produtosJson)

        val numeroDoc = laudo.numeroLaudo.ifBlank { laudo.id.take(6).uppercase(Locale.getDefault()) }
        val numeroDocFormatted = if (numeroDoc.startsWith("#")) numeroDoc else "#$numeroDoc"
        val tipoDoc = laudo.tipo.ifBlank { "Higienização" }
        val dataEmissaoLabel = laudo.dataEmissao.ifBlank {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(laudo.dataCriacao))
        }
        val periodoLabel = LaudoSnapshotHelper.formatPeriodoLabel(laudo.periodoInicio, laudo.periodoFim)
        val eqCount = equipamentosSnap.size.coerceAtLeast(laudo.quantidadeEquipamentos)
        val brNumberFormat = NumberFormat.getIntegerInstance(Locale("pt", "BR"))

        val pdfDocument = PdfDocument()

        val paintFill = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL }
        val paintStroke = Paint().apply { isAntiAlias = true; style = Paint.Style.STROKE; strokeWidth = 0.85f }
        val paintText = Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            color = COLOR_TEXT_BODY
            textSize = 9f
        }
        val paintBold = Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = COLOR_TEXT_MAIN
            textSize = 9f
        }

        var pageNum = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas

        fun fitText(text: String, maxWidth: Float, paint: Paint): String {
            if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
            val ellipsis = "..."
            val ellipsisW = paint.measureText(ellipsis)
            var end = text.length
            while (end > 1 && paint.measureText(text, 0, end) + ellipsisW > maxWidth) {
                end--
            }
            return text.substring(0, end).trimEnd() + ellipsis
        }

        fun wrapLines(text: String, maxWidth: Float, paint: Paint): List<String> {
            val result = mutableListOf<String>()
            for (rawLine in text.split("\n")) {
                if (rawLine.isBlank()) {
                    result.add("")
                    continue
                }
                val words = rawLine.trim().split(Regex("\\s+"))
                var current = StringBuilder()
                for (w in words) {
                    val candidate = if (current.isEmpty()) w else "$current $w"
                    if (paint.measureText(candidate) > maxWidth && current.isNotEmpty()) {
                        result.add(current.toString())
                        current = StringBuilder(w)
                    } else if (paint.measureText(candidate) > maxWidth) {
                        result.add(fitText(w, maxWidth, paint))
                        current = StringBuilder()
                    } else {
                        current = StringBuilder(candidate)
                    }
                }
                if (current.isNotEmpty()) result.add(current.toString())
            }
            return result
        }

        fun drawFooter() {
            paintStroke.color = COLOR_BORDER
            paintStroke.strokeWidth = 0.8f
            canvas.drawLine(MARGIN_LEFT, 792f, MARGIN_RIGHT, 792f, paintStroke)

            paintText.color = COLOR_TEXT_MUTED
            paintText.textSize = 7.4f
            paintText.textAlign = Paint.Align.LEFT
            canvas.drawText(
                fitText("Documento emitido por: $companyName", 430f, paintText),
                MARGIN_LEFT,
                804f,
                paintText
            )
            paintText.textSize = 7.4f
            canvas.drawText(
                "Data de emissão: $dataEmissaoLabel",
                MARGIN_LEFT,
                815f,
                paintText
            )

            // Badge de página à direita
            val pgBadge = RectF(MARGIN_RIGHT - 64f, 798f, MARGIN_RIGHT, 818f)
            paintFill.color = COLOR_NAVY
            canvas.drawRoundRect(pgBadge, 4f, 4f, paintFill)
            paintBold.color = Color.WHITE
            paintBold.textSize = 7.8f
            paintBold.textAlign = Paint.Align.CENTER
            canvas.drawText("Página $pageNum", pgBadge.centerX(), 811f, paintBold)
            paintBold.textAlign = Paint.Align.LEFT
        }

        fun drawPageOneHeader(): Float {
            // Faixa superior na cor da empresa
            paintFill.color = companyPrimaryColor
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 9f, paintFill)

            // Identificação da empresa
            val infoX = MARGIN_LEFT
            val infoMaxW = CONTENT_WIDTH
            paintBold.color = COLOR_NAVY
            paintBold.textSize = 14.5f
            paintBold.textAlign = Paint.Align.LEFT
            canvas.drawText(fitText(companyName.uppercase(Locale.getDefault()), infoMaxW, paintBold), infoX, 34f, paintBold)

            var curY = 47f
            if (companySlogan.isNotBlank()) {
                paintBold.color = companyPrimaryColor
                paintBold.textSize = 8.4f
                canvas.drawText(fitText(companySlogan, infoMaxW, paintBold), infoX, curY, paintBold)
                curY += 12f
            }
            val cnpjFone = listOfNotNull(
                companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
                companyPhone.takeIf { it.isNotBlank() }?.let { "Tel: $it" }
            ).joinToString("  •  ")
            if (cnpjFone.isNotBlank()) {
                paintText.color = COLOR_TEXT_MUTED
                paintText.textSize = 8f
                canvas.drawText(fitText(cnpjFone, infoMaxW, paintText), infoX, curY, paintText)
                curY += 11.5f
            }
            if (companyEmail.isNotBlank()) {
                paintText.color = COLOR_TEXT_MUTED
                paintText.textSize = 8f
                canvas.drawText(fitText("E-mail: $companyEmail", infoMaxW, paintText), infoX, curY, paintText)
                curY += 11.5f
            }

            // Faixa de Título Principal do Documento
            val bannerTop = (curY + 8f).coerceAtLeast(66f)
            val titleBanner = RectF(MARGIN_LEFT, bannerTop, MARGIN_RIGHT, bannerTop + 30f)
            paintFill.color = COLOR_NAVY
            canvas.drawRoundRect(titleBanner, 6f, 6f, paintFill)

            // Selo de Tipo do Laudo (ex: HIGIENIZAÇÃO) à direita da faixa
            val tipoBadgeLabel = tipoDoc.uppercase(Locale.getDefault())
            paintBold.textSize = 7.6f
            val typePillW = (paintBold.measureText(tipoBadgeLabel) + 18f).coerceIn(72f, 155f)
            val typeRect = RectF(MARGIN_RIGHT - typePillW - 8f, bannerTop + 7f, MARGIN_RIGHT - 8f, bannerTop + 23f)
            paintFill.color = COLOR_ICE_BG
            canvas.drawRoundRect(typeRect, 4f, 4f, paintFill)
            paintBold.color = COLOR_BLUE
            paintBold.textAlign = Paint.Align.CENTER
            canvas.drawText(fitText(tipoBadgeLabel, typePillW - 10f, paintBold), typeRect.centerX(), bannerTop + 17.5f, paintBold)
            paintBold.textAlign = Paint.Align.LEFT

            paintBold.color = Color.WHITE
            paintBold.textSize = 10.2f
            val titleMaxW = (typeRect.left - (MARGIN_LEFT + 12f) - 10f).coerceAtLeast(180f)
            canvas.drawText(
                fitText("LAUDO TÉCNICO DE ${tipoDoc.uppercase(Locale.getDefault())} DE SISTEMAS DE CLIMATIZAÇÃO", titleMaxW, paintBold),
                MARGIN_LEFT + 12f,
                bannerTop + 19f,
                paintBold
            )

            // Cards Executivos de Resumo (KPIs)
            val kpiTop = bannerTop + 38f
            val kpiHeight = 42f
            val gap = 8f
            val kpis = buildList {
                add(Triple("PERÍODO AVALIADO", periodoLabel, COLOR_BLUE))
                if (showOrdensExecutadas) {
                    add(Triple("ORDENS CONCLUÍDAS", "${ordensSnap.size} ${if (ordensSnap.size == 1) "ordem" else "ordens"}", COLOR_EMERALD))
                }
                add(Triple("EQUIPAMENTOS", "$eqCount ${if (eqCount == 1) "unidade" else "unidades"}", COLOR_CYAN))
                add(Triple("LAUDO Nº", numeroDocFormatted, COLOR_NAVY))
            }
            val cardW = (CONTENT_WIDTH - gap * (kpis.size - 1)) / kpis.size.toFloat()
            kpis.forEachIndexed { index, (label, value, accent) ->
                val left = MARGIN_LEFT + index * (cardW + gap)
                val rect = RectF(left, kpiTop, left + cardW, kpiTop + kpiHeight)
                paintFill.color = COLOR_SURFACE_ALT
                canvas.drawRoundRect(rect, 6f, 6f, paintFill)
                paintStroke.color = COLOR_DIVIDER
                paintStroke.strokeWidth = 0.85f
                canvas.drawRoundRect(rect, 6f, 6f, paintStroke)

                // Filete superior de cor
                paintFill.color = accent
                canvas.drawRoundRect(RectF(left, kpiTop, left + cardW, kpiTop + 3.5f), 2f, 2f, paintFill)

                paintBold.color = COLOR_TEXT_MUTED
                paintBold.textSize = 6.8f
                canvas.drawText(label, left + 8f, kpiTop + 16f, paintBold)

                paintBold.color = COLOR_NAVY
                paintBold.textSize = if (index == 0) 8.4f else 10.5f
                canvas.drawText(fitText(value, cardW - 16f, paintBold), left + 8f, kpiTop + 32f, paintBold)
            }

            return kpiTop + kpiHeight + 16f
        }

        fun drawContinuationHeader(): Float {
            paintFill.color = companyPrimaryColor
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 7.5f, paintFill)

            paintBold.color = COLOR_NAVY
            paintBold.textSize = 9.5f
            paintBold.textAlign = Paint.Align.LEFT
            canvas.drawText(
                fitText("${companyName.uppercase(Locale.getDefault())}  •  LAUDO TÉCNICO DE ${tipoDoc.uppercase(Locale.getDefault())} #$numeroDoc", 350f, paintBold),
                MARGIN_LEFT,
                25f,
                paintBold
            )

            paintText.color = COLOR_TEXT_MUTED
            paintText.textSize = 8f
            paintText.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                fitText("Cliente: ${clienteSnap.nome.ifBlank { "-" }}  •  Emissão: $dataEmissaoLabel", 200f, paintText),
                MARGIN_RIGHT,
                25f,
                paintText
            )
            paintText.textAlign = Paint.Align.LEFT

            paintStroke.color = COLOR_BORDER
            paintStroke.strokeWidth = 0.8f
            canvas.drawLine(MARGIN_LEFT, 33f, MARGIN_RIGHT, 33f, paintStroke)
            return 48f
        }

        var y = drawPageOneHeader()
        drawFooter()

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > CONTENT_BOTTOM_LIMIT) {
                pdfDocument.finishPage(page)
                pageNum++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = drawContinuationHeader()
                drawFooter()
            }
        }

        fun drawSectionHeader(sectionNumber: String, title: String, minContentHeight: Float = 86f) {
            // Evita títulos/tópicos numerados órfãos muito próximos ao final da página
            ensureSpace(30f + minContentHeight)
            // Selo numérico redondo/quadrado
            val badgeRect = RectF(MARGIN_LEFT, y, MARGIN_LEFT + 22f, y + 18f)
            paintFill.color = COLOR_NAVY
            canvas.drawRoundRect(badgeRect, 4f, 4f, paintFill)
            paintBold.color = Color.WHITE
            paintBold.textSize = 8.5f
            paintBold.textAlign = Paint.Align.CENTER
            canvas.drawText(sectionNumber, badgeRect.centerX(), y + 12.2f, paintBold)
            paintBold.textAlign = Paint.Align.LEFT

            paintBold.color = COLOR_NAVY
            paintBold.textSize = 10f
            canvas.drawText(title.uppercase(Locale.getDefault()), MARGIN_LEFT + 29f, y + 12.8f, paintBold)

            paintStroke.color = COLOR_BLUE
            paintStroke.strokeWidth = 1.2f
            canvas.drawLine(MARGIN_LEFT, y + 21f, MARGIN_LEFT + 70f, y + 21f, paintStroke)
            paintStroke.color = COLOR_DIVIDER
            paintStroke.strokeWidth = 0.8f
            canvas.drawLine(MARGIN_LEFT + 70f, y + 21f, MARGIN_RIGHT, y + 21f, paintStroke)

            y += 30f
        }

        var sectionIndex = 1
        fun nextSectionCode(): String = String.format(Locale.US, "%02d", sectionIndex++)

        // =====================================================================
        // SEÇÃO 01 — IDENTIFICAÇÃO DO CONTRATANTE E RESPONSÁVEL TÉCNICO
        // =====================================================================
        val colWidth = (CONTENT_WIDTH - 10f) / 2f
        val leftX = MARGIN_LEFT
        val rightX = MARGIN_LEFT + colWidth + 10f

        paintText.textSize = 8.3f
        val cliEnderecoLines = if (clienteSnap.endereco.isNotBlank()) {
            wrapLines("Endereço: ${clienteSnap.endereco}", colWidth - 20f, paintText).take(2)
        } else {
            listOf("Endereço: Não informado")
        }
        val card1Height = (74f + (cliEnderecoLines.size - 1) * 11f).coerceAtLeast(82f)
        drawSectionHeader(
            nextSectionCode(),
            "Identificação do Contratante e Responsável Técnico",
            minContentHeight = card1Height + 12f
        )

        // Card Esquerdo: Contratante (sem barra colorida vertical)
        val leftCard = RectF(leftX, y, leftX + colWidth, y + card1Height)
        paintFill.color = COLOR_SURFACE_ALT
        canvas.drawRoundRect(leftCard, 6f, 6f, paintFill)
        paintStroke.color = COLOR_DIVIDER
        paintStroke.strokeWidth = 0.85f
        canvas.drawRoundRect(leftCard, 6f, 6f, paintStroke)

        paintBold.color = COLOR_BLUE
        paintBold.textSize = 7.4f
        canvas.drawText("CONTRATANTE / CLIENTE", leftX + 10f, y + 14f, paintBold)

        paintBold.color = COLOR_NAVY
        paintBold.textSize = 9.5f
        val cliDisplayName = clienteSnap.nomeCompleto.ifBlank { clienteSnap.nome }.ifBlank { "Não informado" }
        canvas.drawText(fitText(cliDisplayName, colWidth - 20f, paintBold), leftX + 10f, y + 28f, paintBold)

        paintText.color = COLOR_TEXT_BODY
        paintText.textSize = 8.2f
        val cliDocTel = listOfNotNull(
            clienteSnap.documento.takeIf { it.isNotBlank() }?.let { "Doc.: $it" },
            clienteSnap.telefone.takeIf { it.isNotBlank() }?.let { "Tel.: $it" }
        ).joinToString("  •  ").ifBlank { "Documento / Telefone não informados" }
        canvas.drawText(fitText(cliDocTel, colWidth - 20f, paintText), leftX + 10f, y + 41f, paintText)

        val cliEmailText = if (clienteSnap.email.isNotBlank()) "E-mail: ${clienteSnap.email}" else "E-mail: Não informado"
        canvas.drawText(fitText(cliEmailText, colWidth - 20f, paintText), leftX + 10f, y + 53f, paintText)

        var endY = y + 65f
        cliEnderecoLines.forEach { line ->
            canvas.drawText(line, leftX + 10f, endY, paintText)
            endY += 11f
        }

        // Card Direito: Responsável Técnico (sem barra colorida vertical)
        val rightCard = RectF(rightX, y, rightX + colWidth, y + card1Height)
        paintFill.color = COLOR_SURFACE_ALT
        canvas.drawRoundRect(rightCard, 6f, 6f, paintFill)
        paintStroke.color = COLOR_DIVIDER
        canvas.drawRoundRect(rightCard, 6f, 6f, paintStroke)

        paintBold.color = COLOR_BLUE
        paintBold.textSize = 7.4f
        canvas.drawText("RESPONSÁVEL TÉCNICO", rightX + 10f, y + 14f, paintBold)

        paintBold.color = COLOR_NAVY
        paintBold.textSize = 9.5f
        val tecDisplayName = tecnicoSnap.nomeCompleto.ifBlank { tecnicoSnap.nome }.ifBlank { "Não informado" }
        canvas.drawText(fitText(tecDisplayName, colWidth - 20f, paintBold), rightX + 10f, y + 28f, paintBold)

        paintText.color = COLOR_TEXT_BODY
        paintText.textSize = 8.2f
        var tecLineY = y + 41f
        if (showRegistroProfissional) {
            val tecReg = if (tecnicoSnap.creaCft.isNotBlank()) {
                "Registro Profissional (CREA/CFT): ${tecnicoSnap.creaCft}"
            } else {
                "Registro Profissional: Não informado"
            }
            canvas.drawText(fitText(tecReg, colWidth - 20f, paintText), rightX + 10f, tecLineY, paintText)
            tecLineY += 12f
        }

        val tecCpfTel = listOfNotNull(
            tecnicoSnap.cpf.takeIf { it.isNotBlank() }?.let { "CPF: $it" },
            tecnicoSnap.telefone.takeIf { it.isNotBlank() }?.let { "Tel.: $it" }
        ).joinToString("  •  ").ifBlank { "CPF / Telefone não informados" }
        canvas.drawText(fitText(tecCpfTel, colWidth - 20f, paintText), rightX + 10f, tecLineY, paintText)
        tecLineY += 12f

        val tecEmail = if (tecnicoSnap.email.isNotBlank()) "E-mail: ${tecnicoSnap.email}" else "Empresa: $companyName"
        canvas.drawText(fitText(tecEmail, colWidth - 20f, paintText), rightX + 10f, tecLineY, paintText)

        y += card1Height + 16f

        // =====================================================================
        // SEÇÃO — QUADRO DE ORDENS DE SERVIÇO EXECUTADAS (OPCIONAL VIA TOGGLE)
        // =====================================================================
        if (showOrdensExecutadas) {
            drawSectionHeader(nextSectionCode(), "Ordens de Serviço Concluídas (${ordensSnap.size})")
            if (ordensSnap.isEmpty()) {
                ensureSpace(24f)
                paintText.color = COLOR_TEXT_MUTED
                paintText.textSize = 8.8f
                canvas.drawText("Nenhuma ordem de serviço vinculada a este laudo.", MARGIN_LEFT + 6f, y + 10f, paintText)
                y += 26f
            } else {
                val colOsX = MARGIN_LEFT + 6f
                val colDataX = MARGIN_LEFT + 62f
                val colServX = MARGIN_LEFT + 118f
                val colTagX = MARGIN_LEFT + 294f
                val colAmbX = MARGIN_LEFT + 374f
                val colStatStart = MARGIN_LEFT + 468f
                val colStatEnd = MARGIN_RIGHT - 4f
                val colStatCenter = (colStatStart + colStatEnd) / 2f

                fun drawOrdensTableHeader() {
                    ensureSpace(24f)
                    paintFill.color = COLOR_NAVY
                    canvas.drawRoundRect(RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + 20f), 4f, 4f, paintFill)
                    paintBold.color = Color.WHITE
                    paintBold.textSize = 7.6f
                    paintBold.textAlign = Paint.Align.LEFT
                    canvas.drawText("OS Nº", colOsX, y + 12.8f, paintBold)
                    canvas.drawText("DATA", colDataX, y + 12.8f, paintBold)
                    canvas.drawText("SERVIÇO / ATIVIDADE EXECUTADA", colServX, y + 12.8f, paintBold)
                    canvas.drawText("TAG EQUIP.", colTagX, y + 12.8f, paintBold)
                    canvas.drawText("AMBIENTE", colAmbX, y + 12.8f, paintBold)
                    paintBold.textAlign = Paint.Align.CENTER
                    canvas.drawText("STATUS", colStatCenter, y + 12.8f, paintBold)
                    paintBold.textAlign = Paint.Align.LEFT
                    y += 22f
                }

                drawOrdensTableHeader()

                ordensSnap.forEachIndexed { idx, ord ->
                    paintText.textSize = 8.1f
                    val servText = listOf(ord.tipoServico, ord.atividadeEspecifica)
                        .filter { it.isNotBlank() }
                        .joinToString(" — ")
                        .ifBlank { ord.descricao.ifBlank { "Higienização" } }
                    val servLines = wrapLines(servText, 170f, paintText).take(3)
                    val ambLines = wrapLines(ord.ambienteNome.ifBlank { "-" }, 88f, paintText).take(2)
                    val maxLines = maxOf(servLines.size, ambLines.size, 1)
                    val rowH = (maxLines * 10.5f + 10f).coerceAtLeast(21f)

                    if (y + rowH > CONTENT_BOTTOM_LIMIT) {
                        ensureSpace(rowH + 26f)
                        drawOrdensTableHeader()
                    }

                    if (idx % 2 == 1) {
                        paintFill.color = COLOR_SURFACE_ALT
                        canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + rowH, paintFill)
                    }

                    val textBaseY = y + 13f
                    paintBold.color = COLOR_NAVY
                    paintBold.textSize = 8.1f
                    canvas.drawText(fitText("#${ord.numeroOrdem}", 52f, paintBold), colOsX, textBaseY, paintBold)

                    paintText.color = COLOR_TEXT_BODY
                    paintText.textSize = 8f
                    canvas.drawText(fitText(LaudoSnapshotHelper.resolveOrdemSnapshotDateDisplay(ord), 52f, paintText), colDataX, textBaseY, paintText)

                    var sy = textBaseY
                    servLines.forEach { line ->
                        canvas.drawText(line, colServX, sy, paintText)
                        sy += 10.5f
                    }

                    paintBold.color = COLOR_BLUE
                    paintBold.textSize = 8f
                    canvas.drawText(fitText(ord.equipamentoTag.ifBlank { "-" }, 76f, paintBold), colTagX, textBaseY, paintBold)

                    paintText.color = COLOR_TEXT_BODY
                    paintText.textSize = 8f
                    var ay = textBaseY
                    ambLines.forEach { line ->
                        canvas.drawText(line, colAmbX, ay, paintText)
                        ay += 10.5f
                    }

                    // Selo Concluída centralizado horizontal e verticalmente na coluna STATUS
                    val pillH = 13.5f
                    val pillTop = y + (rowH - pillH) / 2f
                    val pillRect = RectF(colStatStart, pillTop, colStatEnd, pillTop + pillH)
                    paintFill.color = COLOR_EMERALD_BG
                    canvas.drawRoundRect(pillRect, 3.5f, 3.5f, paintFill)
                    paintBold.color = COLOR_EMERALD
                    paintBold.textSize = 7.2f
                    paintBold.textAlign = Paint.Align.CENTER
                    val statusBaseline = pillRect.centerY() + 2.5f
                    canvas.drawText(fitText(ord.status.ifBlank { "Concluída" }, pillRect.width() - 6f, paintBold), colStatCenter, statusBaseline, paintBold)
                    paintBold.textAlign = Paint.Align.LEFT

                    paintStroke.color = COLOR_DIVIDER
                    paintStroke.strokeWidth = 0.65f
                    canvas.drawLine(MARGIN_LEFT, y + rowH, MARGIN_RIGHT, y + rowH, paintStroke)
                    y += rowH
                }
                y += 14f
            }
        }

        // =====================================================================
        // SEÇÃO — RELAÇÃO DE EQUIPAMENTOS HIGIENIZADOS
        // =====================================================================
        drawSectionHeader(nextSectionCode(), "Relação de Equipamentos Higienizados (${equipamentosSnap.size})")
        if (equipamentosSnap.isEmpty()) {
            ensureSpace(24f)
            paintText.color = COLOR_TEXT_MUTED
            paintText.textSize = 8.8f
            canvas.drawText("Nenhum equipamento registrado no snapshot deste laudo.", MARGIN_LEFT + 6f, y + 10f, paintText)
            y += 26f
        } else {
            val eTagX = MARGIN_LEFT + 6f
            val eMarcaX = MARGIN_LEFT + 70f
            val eCapX = MARGIN_LEFT + 218f
            val eSerieX = MARGIN_LEFT + 292f
            val eFluidoX = MARGIN_LEFT + 378f
            val eAmbX = MARGIN_LEFT + 432f

            fun drawEquipsTableHeader() {
                ensureSpace(24f)
                paintFill.color = COLOR_NAVY
                canvas.drawRoundRect(RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + 20f), 4f, 4f, paintFill)
                paintBold.color = Color.WHITE
                paintBold.textSize = 7.6f
                canvas.drawText("TAG", eTagX, y + 12.8f, paintBold)
                canvas.drawText("MARCA / MODELO", eMarcaX, y + 12.8f, paintBold)
                canvas.drawText("CAPACIDADE", eCapX, y + 12.8f, paintBold)
                canvas.drawText("Nº DE SÉRIE", eSerieX, y + 12.8f, paintBold)
                canvas.drawText("FLUIDO", eFluidoX, y + 12.8f, paintBold)
                canvas.drawText("AMBIENTE", eAmbX, y + 12.8f, paintBold)
                y += 22f
            }

            drawEquipsTableHeader()

            equipamentosSnap.forEachIndexed { idx, eq ->
                paintText.textSize = 8.1f
                val marcaMod = listOf(eq.marca, eq.modelo).filter { it.isNotBlank() }.joinToString(" ")
                    .ifBlank { eq.tipo.ifBlank { "-" } }
                val marcaLines = wrapLines(marcaMod, 142f, paintText).take(2)
                val ambLines = wrapLines(eq.ambienteNome.ifBlank { "-" }, MARGIN_RIGHT - eAmbX - 4f, paintText).take(2)
                val maxLines = maxOf(marcaLines.size, ambLines.size, 1)
                val rowH = (maxLines * 10.5f + 10f).coerceAtLeast(21f)

                if (y + rowH > CONTENT_BOTTOM_LIMIT) {
                    ensureSpace(rowH + 26f)
                    drawEquipsTableHeader()
                }

                if (idx % 2 == 1) {
                    paintFill.color = COLOR_SURFACE_ALT
                    canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + rowH, paintFill)
                }

                val textBaseY = y + 13f
                paintBold.color = COLOR_NAVY
                paintBold.textSize = 8.1f
                canvas.drawText(fitText(eq.tag.ifBlank { "-" }, 60f, paintBold), eTagX, textBaseY, paintBold)

                paintText.color = COLOR_TEXT_BODY
                paintText.textSize = 8.1f
                var my = textBaseY
                marcaLines.forEach { line ->
                    canvas.drawText(line, eMarcaX, my, paintText)
                    my += 10.5f
                }

                val capStr = if (eq.capacidadeBtu > 0) "${brNumberFormat.format(eq.capacidadeBtu)} BTU/h" else "-"
                canvas.drawText(fitText(capStr, 70f, paintText), eCapX, textBaseY, paintText)
                canvas.drawText(fitText(eq.numeroSerie.ifBlank { "-" }, 82f, paintText), eSerieX, textBaseY, paintText)
                canvas.drawText(fitText(eq.fluidoRefrigerante.ifBlank { "-" }, 50f, paintText), eFluidoX, textBaseY, paintText)

                var ay = textBaseY
                ambLines.forEach { line ->
                    canvas.drawText(line, eAmbX, ay, paintText)
                    ay += 10.5f
                }

                paintStroke.color = COLOR_DIVIDER
                paintStroke.strokeWidth = 0.65f
                canvas.drawLine(MARGIN_LEFT, y + rowH, MARGIN_RIGHT, y + rowH, paintStroke)
                y += rowH
            }
            y += 14f
        }

        // =====================================================================
        // SEÇÃO — PRODUTOS QUÍMICOS E SANITIZANTES UTILIZADOS
        // =====================================================================
        drawSectionHeader(nextSectionCode(), "Produtos Químicos e Sanitizantes Utilizados (${produtosSnap.size})")
        if (produtosSnap.isEmpty()) {
            ensureSpace(24f)
            paintText.color = COLOR_TEXT_MUTED
            paintText.textSize = 8.8f
            canvas.drawText("Nenhum produto químico informado neste laudo.", MARGIN_LEFT + 6f, y + 10f, paintText)
            y += 26f
        } else {
            produtosSnap.forEachIndexed { idx, prod ->
                paintText.textSize = 8.2f
                val obsLines = if (prod.observacoes.isNotBlank()) {
                    wrapLines("Observações / Aplicação: ${prod.observacoes}", CONTENT_WIDTH - 46f, paintText)
                } else {
                    emptyList()
                }
                val boxH = 38f + (obsLines.size * 11.2f)
                ensureSpace(boxH + 8f)

                val pRect = RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + boxH)
                paintFill.color = COLOR_SURFACE_ALT
                canvas.drawRoundRect(pRect, 6f, 6f, paintFill)
                paintStroke.color = COLOR_DIVIDER
                paintStroke.strokeWidth = 0.85f
                canvas.drawRoundRect(pRect, 6f, 6f, paintStroke)

                // Número do produto em círculo/badge
                val numRect = RectF(MARGIN_LEFT + 9f, y + 9f, MARGIN_LEFT + 27f, y + 27f)
                paintFill.color = COLOR_ICE_BG
                canvas.drawRoundRect(numRect, 5f, 5f, paintFill)
                paintStroke.color = COLOR_ICE_BORDER
                canvas.drawRoundRect(numRect, 5f, 5f, paintStroke)
                paintBold.color = COLOR_BLUE
                paintBold.textSize = 8.5f
                paintBold.textAlign = Paint.Align.CENTER
                canvas.drawText("${idx + 1}", numRect.centerX(), y + 21f, paintBold)
                paintBold.textAlign = Paint.Align.LEFT

                val pTextX = MARGIN_LEFT + 36f
                paintBold.color = COLOR_NAVY
                paintBold.textSize = 9.2f
                val nomeProd = prod.nomeComercial.ifBlank { "Produto higienizante" }
                canvas.drawText(fitText(nomeProd, 330f, paintBold), pTextX, y + 17f, paintBold)

                // Badge de Finalidade à direita
                if (prod.finalidade.isNotBlank()) {
                    paintBold.textSize = 7.4f
                    val finLabel = fitText(prod.finalidade.uppercase(Locale.getDefault()), 140f, paintBold)
                    val finW = (paintBold.measureText(finLabel) + 14f).coerceAtMost(155f)
                    val finRect = RectF(MARGIN_RIGHT - finW - 9f, y + 7f, MARGIN_RIGHT - 9f, y + 22f)
                    paintFill.color = COLOR_ICE_BG
                    canvas.drawRoundRect(finRect, 4f, 4f, paintFill)
                    paintBold.color = COLOR_BLUE
                    paintBold.textAlign = Paint.Align.CENTER
                    canvas.drawText(finLabel, finRect.centerX(), y + 17f, paintBold)
                    paintBold.textAlign = Paint.Align.LEFT
                }

                paintText.color = COLOR_TEXT_MUTED
                paintText.textSize = 8.1f
                val fabText = if (prod.fabricante.isNotBlank()) "Fabricante: ${prod.fabricante}" else "Fabricante: Não informado"
                canvas.drawText(fitText(fabText, CONTENT_WIDTH - 48f, paintText), pTextX, y + 30f, paintText)

                var oy = y + 42.5f
                paintText.color = COLOR_TEXT_BODY
                obsLines.forEach { line ->
                    canvas.drawText(line, pTextX, oy, paintText)
                    oy += 11.2f
                }

                y += boxH + 7f
            }
            y += 8f
        }

        // =====================================================================
        // SEÇÃO — METODOLOGIA E PROCEDIMENTOS TÉCNICOS APLICADOS
        // =====================================================================
        drawSectionHeader(nextSectionCode(), "Metodologia e Procedimentos Técnicos Aplicados")
        paintText.color = COLOR_TEXT_BODY
        paintText.textSize = 8.8f
        val metodosText = laudo.metodos.ifBlank {
            "Higienização técnica completa das unidades evaporadoras, turbinas, bandejas de drenagem, filtros de ar e serpentinas, utilizando produtos saneantes registrados conforme boas práticas de climatização."
        }
        val metodosLines = wrapLines(metodosText, CONTENT_WIDTH - 24f, paintText)

        // Renderiza em blocos paginados com barra lateral azul
        var lineIdx = 0
        while (lineIdx < metodosLines.size) {
            val remainingSpace = CONTENT_BOTTOM_LIMIT - y - 18f
            val maxLinesOnPage = ((remainingSpace / 12.8f).toInt()).coerceAtLeast(1)
            if (remainingSpace < 28f) {
                ensureSpace(40f)
                continue
            }
            val chunkEnd = (lineIdx + maxLinesOnPage).coerceAtMost(metodosLines.size)
            val chunk = metodosLines.subList(lineIdx, chunkEnd)
            val boxH = chunk.size * 12.8f + 16f

            val boxRect = RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + boxH)
            paintFill.color = COLOR_SURFACE_ALT
            canvas.drawRoundRect(boxRect, 6f, 6f, paintFill)
            paintStroke.color = COLOR_DIVIDER
            paintStroke.strokeWidth = 0.85f
            canvas.drawRoundRect(boxRect, 6f, 6f, paintStroke)
            paintFill.color = COLOR_BLUE
            canvas.drawRect(MARGIN_LEFT, y + 4f, MARGIN_LEFT + 3.2f, y + boxH - 4f, paintFill)

            var py = y + 16f
            chunk.forEach { line ->
                if (line.isNotEmpty()) {
                    canvas.drawText(line, MARGIN_LEFT + 12f, py, paintText)
                }
                py += 12.8f
            }
            y += boxH + 12f
            lineIdx = chunkEnd
        }

        // =====================================================================
        // SEÇÃO — OBSERVAÇÕES E RECOMENDAÇÕES TÉCNICAS (SE HOUVER)
        // =====================================================================
        if (laudo.observacoes.isNotBlank() || laudo.recomendacoes.isNotBlank()) {
            drawSectionHeader(nextSectionCode(), "Observações e Recomendações Técnicas")

            fun drawLabeledNoteBox(label: String, accent: Int, body: String) {
                paintText.color = COLOR_TEXT_BODY
                paintText.textSize = 8.6f
                val lines = wrapLines(body, CONTENT_WIDTH - 24f, paintText)
                val boxH = 22f + lines.size * 12.2f + 10f
                ensureSpace(boxH.coerceAtMost(120f))

                var idx = 0
                while (idx < lines.size) {
                    val isFirstChunk = idx == 0
                    val headerOffset = if (isFirstChunk) 18f else 4f
                    val available = CONTENT_BOTTOM_LIMIT - y - headerOffset - 12f
                    if (available < 24f) {
                        ensureSpace(40f)
                        continue
                    }
                    val capLines = (available / 12.2f).toInt().coerceAtLeast(1)
                    val end = (idx + capLines).coerceAtMost(lines.size)
                    val chunk = lines.subList(idx, end)
                    val chunkH = headerOffset + chunk.size * 12.2f + 10f

                    val rect = RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + chunkH)
                    paintFill.color = Color.WHITE
                    canvas.drawRoundRect(rect, 6f, 6f, paintFill)
                    paintStroke.color = COLOR_DIVIDER
                    paintStroke.strokeWidth = 0.85f
                    canvas.drawRoundRect(rect, 6f, 6f, paintStroke)
                    paintFill.color = accent
                    canvas.drawRect(MARGIN_LEFT, y + 4f, MARGIN_LEFT + 3.2f, y + chunkH - 4f, paintFill)

                    var cy = y + 14f
                    if (isFirstChunk) {
                        paintBold.color = accent
                        paintBold.textSize = 8.2f
                        canvas.drawText(label.uppercase(Locale.getDefault()), MARGIN_LEFT + 12f, cy, paintBold)
                        cy += 14f
                    }
                    chunk.forEach { line ->
                        if (line.isNotEmpty()) {
                            canvas.drawText(line, MARGIN_LEFT + 12f, cy, paintText)
                        }
                        cy += 12.2f
                    }
                    y += chunkH + 8f
                    idx = end
                }
            }

            if (laudo.observacoes.isNotBlank()) {
                drawLabeledNoteBox("Observações Técnicas", COLOR_NAVY, laudo.observacoes)
            }
            if (laudo.recomendacoes.isNotBlank()) {
                drawLabeledNoteBox("Recomendações Preventivas", COLOR_CYAN, laudo.recomendacoes)
            }
            y += 4f
        }

        // =====================================================================
        // CAMPOS DE ASSINATURAS
        // =====================================================================
        if (showCamposAssinatura) {
            val sigLineW = 215f
            val leftSigStart = MARGIN_LEFT + 16f
            val rightSigStart = MARGIN_RIGHT - sigLineW - 16f
            val hasDigitalSig = laudo.assinaturaDigitalTecnico.isNotBlank() || laudo.assinaturaDigitalCliente.isNotBlank()
            val sigTopPadding = if (hasDigitalSig) 58f else 36f
            ensureSpace(sigTopPadding + 36f)
            y += sigTopPadding

            fun drawSignatureBitmap(base64: String, centerX: Float, lineY: Float) {
                val bmp = ReportUtils.base64ToBitmap(base64) ?: return
                val maxW = sigLineW - 28f
                val maxH = 44f
                val aspect = if (bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else 2.5f
                var drawW = maxW
                var drawH = drawW / aspect
                if (drawH > maxH) {
                    drawH = maxH
                    drawW = drawH * aspect
                }
                val left = centerX - drawW / 2f
                val bottom = lineY - 3f
                val top = bottom - drawH
                canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, bottom), null)
            }

            if (laudo.assinaturaDigitalTecnico.isNotBlank()) {
                drawSignatureBitmap(laudo.assinaturaDigitalTecnico, leftSigStart + sigLineW / 2f, y)
            }
            if (laudo.assinaturaDigitalCliente.isNotBlank()) {
                drawSignatureBitmap(laudo.assinaturaDigitalCliente, rightSigStart + sigLineW / 2f, y)
            }

            // Linhas de Assinatura
            paintStroke.color = COLOR_NAVY
            paintStroke.strokeWidth = 0.9f
            canvas.drawLine(leftSigStart, y, leftSigStart + sigLineW, y, paintStroke)
            canvas.drawLine(rightSigStart, y, rightSigStart + sigLineW, y, paintStroke)

            paintBold.color = COLOR_NAVY
            paintBold.textSize = 8.8f
            paintBold.textAlign = Paint.Align.CENTER
            val tecSignName = tecnicoSnap.nomeCompleto.ifBlank { tecnicoSnap.nome }.ifBlank { "Responsável Técnico" }
            val cliSignName = clienteSnap.nomeCompleto.ifBlank { clienteSnap.nome }.ifBlank { "Cliente / Contratante" }
            canvas.drawText(fitText(tecSignName, sigLineW, paintBold), leftSigStart + sigLineW / 2f, y + 13f, paintBold)
            canvas.drawText(fitText(cliSignName, sigLineW, paintBold), rightSigStart + sigLineW / 2f, y + 13f, paintBold)

            paintText.color = COLOR_TEXT_MUTED
            paintText.textSize = 7.6f
            paintText.textAlign = Paint.Align.CENTER
            val tecSubLabel = if (showRegistroProfissional && tecnicoSnap.creaCft.isNotBlank()) {
                "Responsável Técnico • ${tecnicoSnap.creaCft}"
            } else {
                "Responsável Técnico"
            }
            canvas.drawText(fitText(tecSubLabel, sigLineW, paintText), leftSigStart + sigLineW / 2f, y + 24f, paintText)
            canvas.drawText("Contratante / Responsável pelo Recebimento", rightSigStart + sigLineW / 2f, y + 24f, paintText)
        }
        paintText.textAlign = Paint.Align.LEFT
        paintBold.textAlign = Paint.Align.LEFT

        pdfDocument.finishPage(page)

        val safeNumero = numeroDoc.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outputFile = File(context.cacheDir, "Laudo_Oficial_${safeNumero}_${laudo.id}.pdf")
        return try {
            FileOutputStream(outputFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
            pdfDocument.close()
            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }
}
