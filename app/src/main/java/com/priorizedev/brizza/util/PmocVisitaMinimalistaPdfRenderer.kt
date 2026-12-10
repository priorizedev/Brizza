package com.priorizedev.brizza.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.Tecnico
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Renderizador do modelo Moderno & Minimalista para o PDF de Visita Individual do PMOC.
 * Segue exatamente a identidade visual editorial do Relatório Completo PMOC Minimalista.
 */
internal object PmocVisitaMinimalistaPdfRenderer {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f

    fun render(
        context: Context,
        pmoc: PmocReport,
        visita: PmocVisitaHistoricoItem,
        cliente: Cliente?,
        tecnico: Tecnico?,
        visitEquipments: List<PmocVisitaEquipamentoSnapshot>,
        totalPages: Int?
    ): Pair<File?, Int> {
        val prefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = prefs.getString("company_name", "Ar Control Climatização")
            ?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (prefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (prefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (prefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (prefs.getString("company_slogan", "") ?: "").trim()

        val accent = ReportUtils.getCompanyPrimaryColor(context)
        val ink = Color.parseColor("#0F172A")
        val body = Color.parseColor("#334155")
        val muted = Color.parseColor("#64748B")
        val subtle = Color.parseColor("#94A3B8")
        val hairline = Color.parseColor("#E2E8F0")
        val softSurface = Color.parseColor("#F8FAFC")
        val emerald = Color.parseColor("#059669")
        val emeraldDotBg = Color.parseColor("#ECFDF5")
        val amber = Color.parseColor("#B45309")
        val ptBr = Locale.forLanguageTag("pt-BR")

        val totalEquips = visita.totalEquipamentos.takeIf { it > 0 } ?: visitEquipments.size
        val concluidosEquips = visita.equipamentosConcluidos.takeIf { it > 0 } ?: visitEquipments.size
        val totalPrevistas = visitEquipments.sumOf { it.rotinas.size }.takeIf { it > 0 } ?: visita.totalRotinasPrevistas
        val totalRealizadas = visitEquipments.sumOf { eq -> eq.rotinas.count { it.realizada } }
            .takeIf { visitEquipments.isNotEmpty() } ?: visita.totalRotinasMarcadas
        val pctConformidade = if (totalPrevistas > 0) {
            ((totalRealizadas * 100f) / totalPrevistas).toInt().coerceIn(0, 100)
        } else 100

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fun drawFooter(c: Canvas, currentPage: Int) {
            if (totalPages == null) return
            strokePaint.color = hairline
            strokePaint.strokeWidth = 0.7f
            c.drawLine(MARGIN, 804f, PAGE_WIDTH - MARGIN, 804f, strokePaint)

            textPaint.color = subtle
            textPaint.textSize = 7.5f
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textAlign = Paint.Align.LEFT
            c.drawText(
                "$companyName  ·  PMOC ${pmoc.numeroPmoc}  ·  Visita ${visita.numeroVisita}/${PmocRotinasHelper.TOTAL_VISITAS_CICLO}  ·  ${visita.data}",
                MARGIN,
                820f,
                textPaint
            )

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = muted
            textPaint.typeface = Typeface.DEFAULT_BOLD
            c.drawText("$currentPage / $totalPages", PAGE_WIDTH - MARGIN, 820f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }

        var y = 0f

        fun ensureSpace(needed: Float) {
            if (y + needed > 790f) {
                drawFooter(canvas, pageNum)
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas

                fillPaint.color = accent
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 2.5f, fillPaint)

                textPaint.color = subtle
                textPaint.textSize = 7.5f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    "VISITA ${visita.numeroVisita}/${PmocRotinasHelper.TOTAL_VISITAS_CICLO}  ·  ${pmoc.numeroPmoc}  ·  ${cliente?.nome ?: "Cliente"}",
                    MARGIN,
                    24f,
                    textPaint
                )
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(visita.data, PAGE_WIDTH - MARGIN, 24f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = hairline
                strokePaint.strokeWidth = 0.6f
                canvas.drawLine(MARGIN, 32f, PAGE_WIDTH - MARGIN, 32f, strokePaint)
                y = 48f
            }
        }

        fun drawMinimalSection(number: String, title: String, meta: String? = null) {
            ensureSpace(34f)
            textPaint.color = accent
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(number, MARGIN, y + 10f, textPaint)

            textPaint.color = ink
            textPaint.textSize = 10.5f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(title, MARGIN + 20f, y + 10.5f, textPaint)

            if (!meta.isNullOrBlank()) {
                textPaint.color = muted
                textPaint.textSize = 7.8f
                textPaint.typeface = Typeface.DEFAULT
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(meta, PAGE_WIDTH - MARGIN, y + 10f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
            }

            strokePaint.color = hairline
            strokePaint.strokeWidth = 0.8f
            canvas.drawLine(MARGIN, y + 16f, PAGE_WIDTH - MARGIN, y + 16f, strokePaint)
            y += 26f
        }

        // ==================== 1. CABEÇALHO MINIMALISTA EDITORIAL ====================
        fillPaint.color = accent
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 4f, fillPaint)

        y = 30f
        textPaint.color = accent
        textPaint.textSize = 7.4f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.letterSpacing = 0.14f
        canvas.drawText("RELATÓRIO DE VISITA TÉCNICA · PMOC (LEI 13.589/2018)", MARGIN, y, textPaint)
        textPaint.letterSpacing = 0f

        // Direita: Número da Visita, PMOC e Data
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = ink
        textPaint.textSize = 15.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(
            "VISITA ${String.format(ptBr, "%02d", visita.numeroVisita)} / 12",
            PAGE_WIDTH - MARGIN,
            y + 16f,
            textPaint
        )

        textPaint.color = muted
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.DEFAULT
        canvas.drawText(
            "${pmoc.numeroPmoc}  ·  ${visita.data.ifBlank { PmocRotinasHelper.todayBr() }}",
            PAGE_WIDTH - MARGIN,
            y + 30f,
            textPaint
        )
        textPaint.textAlign = Paint.Align.LEFT

        // Esquerda: Empresa + Contatos
        textPaint.color = ink
        textPaint.textSize = 16.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(
            PmocCompletoPdfGenerator.clipText(companyName, 315f, textPaint),
            MARGIN,
            y + 20f,
            textPaint
        )

        val companyMeta = listOfNotNull(
            companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ $it" },
            companyPhone.takeIf { it.isNotBlank() },
            companyEmail.takeIf { it.isNotBlank() }
        ).joinToString("  ·  ")
        if (companyMeta.isNotBlank()) {
            textPaint.color = muted
            textPaint.textSize = 7.8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(
                PmocCompletoPdfGenerator.clipText(companyMeta, 325f, textPaint),
                MARGIN,
                y + 34f,
                textPaint
            )
        } else if (companySlogan.isNotBlank()) {
            textPaint.color = muted
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(
                PmocCompletoPdfGenerator.clipText(companySlogan, 325f, textPaint),
                MARGIN,
                y + 34f,
                textPaint
            )
        }

        y += 48f
        strokePaint.color = ink
        strokePaint.strokeWidth = 1.2f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint)
        y += 16f

        // ==================== 2. KPI STRIP MINIMALISTA ====================
        val kpiH = 48f
        val kpiRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + kpiH)
        fillPaint.color = softSurface
        canvas.drawRoundRect(kpiRect, 8f, 8f, fillPaint)
        strokePaint.color = hairline
        strokePaint.strokeWidth = 0.7f
        canvas.drawRoundRect(kpiRect, 8f, 8f, strokePaint)

        val kpiCols = listOf(
            Triple("VISITA DO CICLO", "${visita.numeroVisita} / 12", accent),
            Triple("EQUIPAMENTOS", "$concluidosEquips / $totalEquips", emerald),
            Triple("ATIVIDADES", "$totalRealizadas / $totalPrevistas", ink),
            Triple("CONFORMIDADE", "$pctConformidade%", if (pctConformidade >= 80) emerald else amber)
        )
        val colW = CONTENT_WIDTH / 4f
        kpiCols.forEachIndexed { idx, (label, value, color) ->
            val left = MARGIN + idx * colW
            if (idx > 0) {
                strokePaint.color = hairline
                strokePaint.strokeWidth = 0.7f
                canvas.drawLine(left, y + 10f, left, y + kpiH - 10f, strokePaint)
            }
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = subtle
            textPaint.textSize = 6.6f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(label, left + colW / 2f, y + 16f, textPaint)

            textPaint.color = color
            textPaint.textSize = 13.5f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(value, left + colW / 2f, y + 36f, textPaint)
        }
        textPaint.textAlign = Paint.Align.LEFT
        y += kpiH + 20f

        // ==================== 3. IDENTIFICAÇÃO CLIENTE & RESPONSÁVEL TÉCNICO ====================
        drawMinimalSection("01", "IDENTIFICAÇÃO DO CLIENTE E RESPONSÁVEL TÉCNICO")

        val halfW = (CONTENT_WIDTH - 24f) / 2f
        val rightColX = MARGIN + halfW + 24f

        fun drawKeyValue(x: Float, rowY: Float, label: String, value: String) {
            textPaint.color = subtle
            textPaint.textSize = 7f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(label.uppercase(Locale.ROOT), x, rowY, textPaint)

            textPaint.color = ink
            textPaint.textSize = 8.4f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(
                PmocCompletoPdfGenerator.clipText(value, halfW, textPaint),
                x,
                rowY + 11f,
                textPaint
            )
        }

        val infoStartY = y
        drawKeyValue(MARGIN, y, "Cliente / Estabelecimento", cliente?.nome ?: "Não informado")
        drawKeyValue(MARGIN, y + 25f, "CNPJ / CPF", cliente?.documento?.ifBlank { "-" } ?: "-")
        drawKeyValue(MARGIN, y + 50f, "Endereço", cliente?.endereco?.ifBlank { "-" } ?: "-")
        drawKeyValue(MARGIN, y + 75f, "Telefone", cliente?.telefone?.ifBlank { "-" } ?: "-")

        strokePaint.color = hairline
        strokePaint.strokeWidth = 0.7f
        canvas.drawLine(MARGIN + halfW + 12f, infoStartY - 4f, MARGIN + halfW + 12f, infoStartY + 90f, strokePaint)

        val tecName = visita.tecnicoNome.ifBlank { tecnico?.nome ?: "Não informado" }
        val regText = visita.tecnicoRegistro.ifBlank { tecnico?.creaCft ?: "" }
        val rtDisplay = if (regText.isNotBlank()) "$tecName · $regText" else tecName

        drawKeyValue(rightColX, y, "Responsável Técnico", rtDisplay)
        drawKeyValue(rightColX, y + 25f, "Data da Conclusão", visita.data.ifBlank { "-" })
        drawKeyValue(rightColX, y + 50f, "Referência PMOC", pmoc.mesRef.ifBlank { "-" })
        drawKeyValue(rightColX, y + 75f, "ART / TRT", pmoc.artTrt.ifBlank { "Não informada" })

        y = infoStartY + 104f

        // ==================== 4. CHECKLIST EXECUTADO POR EQUIPAMENTO ====================
        drawMinimalSection(
            number = "02",
            title = "CHECKLIST EXECUTADO POR EQUIPAMENTO",
            meta = "${visitEquipments.size} ${if (visitEquipments.size == 1) "equipamento" else "equipamentos"}"
        )

        if (visitEquipments.isEmpty()) {
            ensureSpace(26f)
            textPaint.color = muted
            textPaint.textSize = 8.4f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Nenhum equipamento registrado nesta visita.", MARGIN, y + 10f, textPaint)
            y += 24f
        } else {
            visitEquipments.forEachIndexed { eqIdx, eqSnap ->
                val eqDone = eqSnap.rotinas.count { it.realizada }
                val eqTotal = eqSnap.rotinas.size
                val allEqDone = eqTotal > 0 && eqDone == eqTotal

                ensureSpace(46f)

                // Faixa limpa do equipamento (estilo editorial minimalista)
                val eqBandH = 28f
                fillPaint.color = softSurface
                canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + eqBandH), 6f, 6f, fillPaint)
                fillPaint.color = if (allEqDone) emerald else accent
                canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 3f, y + eqBandH), 1.5f, 1.5f, fillPaint)

                val tagStr = eqSnap.tag.ifBlank { "EQ-${eqIdx + 1}" }
                textPaint.color = accent
                textPaint.textSize = 8.6f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(tagStr, MARGIN + 11f, y + 12.5f, textPaint)
                val tagW = textPaint.measureText("$tagStr  ")

                val btuPart = eqSnap.capacidadeBtu.takeIf { it > 0 }?.let { "${String.format(ptBr, "%,d", it)} BTU" } ?: ""
                val titleMain = listOf(
                    listOf(eqSnap.nome, eqSnap.modelo).filter { it.isNotBlank() }.joinToString(" "),
                    btuPart
                ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Equipamento" }

                textPaint.color = ink
                textPaint.textSize = 8.6f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                val maxTitleW = (PAGE_WIDTH - MARGIN - 96f) - (MARGIN + 11f + tagW)
                canvas.drawText(
                    PmocCompletoPdfGenerator.clipText(titleMain, maxTitleW.coerceAtLeast(100f), textPaint),
                    MARGIN + 11f + tagW,
                    y + 12.5f,
                    textPaint
                )

                val subMeta = listOfNotNull(
                    eqSnap.ambiente.takeIf { it.isNotBlank() }?.let { "Ambiente: $it" },
                    eqSnap.fluido.takeIf { it.isNotBlank() }?.let { "Fluido: $it" },
                    eqSnap.numeroSerie.takeIf { it.isNotBlank() }?.let { "Série: $it" }
                ).joinToString("  ·  ")
                if (subMeta.isNotBlank()) {
                    textPaint.color = muted
                    textPaint.textSize = 7.4f
                    textPaint.typeface = Typeface.DEFAULT
                    canvas.drawText(
                        PmocCompletoPdfGenerator.clipText(subMeta, CONTENT_WIDTH - 115f, textPaint),
                        MARGIN + 11f,
                        y + 23f,
                        textPaint
                    )
                }

                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = if (allEqDone) emerald else amber
                textPaint.textSize = 7.8f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("$eqDone/$eqTotal realizadas", PAGE_WIDTH - MARGIN - 10f, y + 16.5f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y += eqBandH + 6f

                if (eqSnap.rotinas.isEmpty()) {
                    ensureSpace(18f)
                    textPaint.color = subtle
                    textPaint.textSize = 7.8f
                    textPaint.typeface = Typeface.DEFAULT
                    canvas.drawText("Nenhuma rotina programada para este equipamento nesta visita.", MARGIN + 10f, y + 9f, textPaint)
                    y += 16f
                } else {
                    eqSnap.rotinas.forEach { rot ->
                        textPaint.textSize = 8.1f
                        textPaint.typeface = Typeface.DEFAULT
                        val lines = PmocCompletoPdfGenerator.wrapText(rot.atividade, CONTENT_WIDTH - 175f, textPaint)
                        val rowH = maxOf(17f, lines.size * 10.8f + 5.5f)
                        ensureSpace(rowH + 3f)

                        val cy = y + rowH / 2f
                        if (rot.realizada) {
                            fillPaint.color = emeraldDotBg
                            canvas.drawCircle(MARGIN + 14f, cy, 4.8f, fillPaint)
                            textPaint.color = emerald
                            textPaint.textSize = 7.2f
                            textPaint.typeface = Typeface.DEFAULT_BOLD
                            textPaint.textAlign = Paint.Align.CENTER
                            canvas.drawText("✓", MARGIN + 14f, cy + 2.5f, textPaint)
                            textPaint.textAlign = Paint.Align.LEFT
                        } else {
                            strokePaint.color = subtle
                            strokePaint.strokeWidth = 0.8f
                            canvas.drawCircle(MARGIN + 14f, cy, 3.8f, strokePaint)
                        }

                        textPaint.color = if (rot.realizada) body else subtle
                        textPaint.textSize = 8.1f
                        textPaint.typeface = Typeface.DEFAULT
                        var ly = y + 11f
                        lines.forEach { line ->
                            canvas.drawText(line, MARGIN + 25f, ly, textPaint)
                            ly += 10.8f
                        }

                        textPaint.textAlign = Paint.Align.RIGHT
                        textPaint.textSize = 7.2f
                        textPaint.color = subtle
                        textPaint.typeface = Typeface.DEFAULT
                        canvas.drawText(rot.periodicidade, PAGE_WIDTH - MARGIN - 72f, cy + 2.5f, textPaint)

                        textPaint.textSize = 7.4f
                        textPaint.typeface = Typeface.DEFAULT_BOLD
                        textPaint.color = if (rot.realizada) emerald else subtle
                        canvas.drawText(
                            if (rot.realizada) "Realizada" else "Pendente",
                            PAGE_WIDTH - MARGIN,
                            cy + 2.5f,
                            textPaint
                        )
                        textPaint.textAlign = Paint.Align.LEFT

                        strokePaint.color = Color.parseColor("#F1F5F9")
                        strokePaint.strokeWidth = 0.5f
                        canvas.drawLine(MARGIN + 10f, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)
                        y += rowH
                    }
                }

                if (eqSnap.observacoes.isNotBlank()) {
                    textPaint.textSize = 7.8f
                    textPaint.typeface = Typeface.DEFAULT
                    val obsLines = PmocCompletoPdfGenerator.wrapText("Obs.: ${eqSnap.observacoes}", CONTENT_WIDTH - 24f, textPaint)
                    val obsH = obsLines.size * 10.5f + 8f
                    ensureSpace(obsH + 4f)
                    textPaint.color = muted
                    var oy = y + 11f
                    obsLines.forEach { line ->
                        canvas.drawText(line, MARGIN + 10f, oy, textPaint)
                        oy += 10.5f
                    }
                    y += obsH
                }

                y += 12f
            }
        }

        // ==================== 5. ASSINATURAS E VALIDAÇÃO ====================
        ensureSpace(122f)
        y += 4f
        drawMinimalSection("03", "ASSINATURAS E VALIDAÇÃO")

        val sigGap = 36f
        val sigW = (CONTENT_WIDTH - sigGap) / 2f
        val sigBlockH = 76f

        val sigSpecs = listOf(
            Triple("RESPONSÁVEL TÉCNICO", visita.tecnicoNome.ifBlank { tecnico?.nome ?: "Técnico Responsável" }, pmoc.assinaturaDigitalTecnico),
            Triple("REPRESENTANTE DO CLIENTE", cliente?.nome ?: "Cliente", pmoc.assinaturaDigitalCliente)
        )
        sigSpecs.forEachIndexed { idx, (role, name, base64Sig) ->
            val sx = MARGIN + idx * (sigW + sigGap)
            val centerX = sx + sigW / 2f

            val bmp = if (base64Sig.isNotBlank()) ReportUtils.base64ToBitmap(base64Sig) else null
            if (bmp != null) {
                val maxW = sigW - 24f
                val maxH = 38f
                val ratio = minOf(maxW / bmp.width.coerceAtLeast(1), maxH / bmp.height.coerceAtLeast(1))
                val dw = (bmp.width * ratio).toInt().coerceAtLeast(1)
                val dh = (bmp.height * ratio).toInt().coerceAtLeast(1)
                val left = (centerX - dw / 2f).toInt()
                val top = (y + (maxH - dh) / 2f).toInt()
                canvas.drawBitmap(bmp, null, Rect(left, top, left + dw, top + dh), null)
            }

            strokePaint.color = Color.parseColor("#CBD5E1")
            strokePaint.strokeWidth = 0.9f
            canvas.drawLine(sx, y + 44f, sx + sigW, y + 44f, strokePaint)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = ink
            textPaint.textSize = 8.6f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(PmocCompletoPdfGenerator.clipText(name, sigW, textPaint), centerX, y + 57f, textPaint)

            textPaint.color = subtle
            textPaint.textSize = 7f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(role, centerX, y + 68f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }
        y += sigBlockH + 8f

        drawFooter(canvas, pageNum)
        pdfDocument.finishPage(page)

        val outFile: File? = if (totalPages != null) {
            val safeNum = pmoc.numeroPmoc.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(context.cacheDir, "Visita_${visita.numeroVisita}_Minimalista_${safeNum}.pdf")
            FileOutputStream(file).use { pdfDocument.writeTo(it) }
            file
        } else {
            null
        }
        pdfDocument.close()
        return outFile to pageNum
    }
}
