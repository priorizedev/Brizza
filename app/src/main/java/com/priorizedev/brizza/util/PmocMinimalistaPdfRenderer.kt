package com.priorizedev.brizza.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Renderizador do modelo Moderno & Minimalista para o Relatório Completo do PMOC.
 * Contém exatamente todas as seções na ordem solicitada:
 * Cabeçalho -> KPIs -> Cliente & Resp. Técnico -> Ambientes -> Equipamentos ->
 * Cronograma das 12 Visitas -> Visitas Realizadas e Rotinas -> Assinaturas.
 */
internal object PmocMinimalistaPdfRenderer {

    private const val PAGE_WIDTH = PmocCompletoPdfGenerator.PAGE_WIDTH
    private const val PAGE_HEIGHT = PmocCompletoPdfGenerator.PAGE_HEIGHT
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f

    fun render(
        context: Context,
        data: PmocPdfCompiledData,
        totalPages: Int?
    ): Pair<File?, Int> {
        val pmoc = data.pmoc
        val cliente = data.cliente
        val tecnico = data.tecnico
        val accent = data.primaryColor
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
                "${data.companyName}  ·  PMOC ${pmoc.numeroPmoc}  ·  ${PmocRotinasHelper.todayBr()}",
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

                // Barra finíssima no topo das páginas subsequentes
                fillPaint.color = accent
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 2.5f, fillPaint)

                textPaint.color = subtle
                textPaint.textSize = 7.5f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    "PMOC ${pmoc.numeroPmoc}  ·  ${cliente?.nome ?: "Cliente"}",
                    MARGIN,
                    24f,
                    textPaint
                )
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(PmocRotinasHelper.todayBr(), PAGE_WIDTH - MARGIN, 24f, textPaint)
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
        canvas.drawText("PLANO DE MANUTENÇÃO, OPERAÇÃO E CONTROLE", MARGIN, y, textPaint)
        textPaint.letterSpacing = 0f

        // Número do PMOC destacado à direita
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = ink
        textPaint.textSize = 15.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(pmoc.numeroPmoc, PAGE_WIDTH - MARGIN, y + 16f, textPaint)

        textPaint.color = muted
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.DEFAULT
        canvas.drawText(
            "Ref.: ${pmoc.mesRef.ifBlank { "-" }}  ·  Emissão: ${PmocRotinasHelper.todayBr()}",
            PAGE_WIDTH - MARGIN,
            y + 30f,
            textPaint
        )
        textPaint.textAlign = Paint.Align.LEFT

        // Nome da empresa à esquerda
        textPaint.color = ink
        textPaint.textSize = 16.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(PmocCompletoPdfGenerator.clipText(data.companyName, 315f, textPaint), MARGIN, y + 20f, textPaint)

        val companyMeta = listOfNotNull(
            data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ $it" },
            data.companyPhone.takeIf { it.isNotBlank() },
            data.companyEmail.takeIf { it.isNotBlank() }
        ).joinToString("  ·  ")
        if (companyMeta.isNotBlank()) {
            textPaint.color = muted
            textPaint.textSize = 7.8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(PmocCompletoPdfGenerator.clipText(companyMeta, 325f, textPaint), MARGIN, y + 34f, textPaint)
        } else if (data.companySlogan.isNotBlank()) {
            textPaint.color = muted
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(PmocCompletoPdfGenerator.clipText(data.companySlogan, 325f, textPaint), MARGIN, y + 34f, textPaint)
        }

        y += 48f
        strokePaint.color = ink
        strokePaint.strokeWidth = 1.2f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint)
        y += 16f

        // ==================== 2. CARDS RESUMO (KPI STRIP MINIMALISTA) ====================
        val kpiH = 48f
        val kpiRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + kpiH)
        fillPaint.color = softSurface
        canvas.drawRoundRect(kpiRect, 8f, 8f, fillPaint)
        strokePaint.color = hairline
        strokePaint.strokeWidth = 0.7f
        canvas.drawRoundRect(kpiRect, 8f, 8f, strokePaint)

        val kpiCols = listOf(
            Triple("VISITAS REALIZADAS", "${data.completedVisitsCount}/12", emerald),
            Triple("PROGRESSO", "${data.cyclePct}%", accent),
            Triple("EQUIPAMENTOS", "${data.totalEquipamentos}", ink),
            Triple("PRÓXIMA PREVISTA", data.nextScheduledDate, if (data.nextVisitNumber != null) accent else emerald)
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
            textPaint.textSize = if (value.length > 10) 10.5f else 13.5f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(value, left + colW / 2f, y + 36f, textPaint)
        }
        textPaint.textAlign = Paint.Align.LEFT
        y += kpiH + 20f

        // ==================== 3. CLIENTE & RESPONSÁVEL TÉCNICO ====================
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
            canvas.drawText(PmocCompletoPdfGenerator.clipText(value, halfW, textPaint), x, rowY + 11f, textPaint)
        }

        val infoStartY = y
        // Coluna esquerda — Cliente
        drawKeyValue(MARGIN, y, "Cliente / Estabelecimento", cliente?.nome ?: "Não identificado")
        drawKeyValue(MARGIN, y + 25f, "CNPJ / CPF", cliente?.documento?.ifBlank { "-" } ?: "-")
        drawKeyValue(MARGIN, y + 50f, "Endereço", cliente?.endereco?.ifBlank { "-" } ?: "-")
        drawKeyValue(MARGIN, y + 75f, "Telefone", cliente?.telefone?.ifBlank { "-" } ?: "-")

        // Linha divisória central bem sutil
        strokePaint.color = hairline
        strokePaint.strokeWidth = 0.7f
        canvas.drawLine(MARGIN + halfW + 12f, infoStartY - 4f, MARGIN + halfW + 12f, infoStartY + 90f, strokePaint)

        // Coluna direita — Responsável Técnico & Plano
        val rtDisplay = tecnico?.let {
            val reg = it.creaCft.takeIf { r -> r.isNotBlank() }?.let { r -> " · $r" } ?: ""
            "${it.nome}$reg"
        } ?: "Não vinculado"
        val cargaStr = if (data.totalBtus > 0) {
            "${String.format(ptBr, "%,d", data.totalBtus)} BTU/h (${String.format(ptBr, "%.2f", data.equivalenciaTr)} TR)"
        } else "Não informada"

        drawKeyValue(rightColX, y, "Responsável Técnico", rtDisplay)
        drawKeyValue(rightColX, y + 25f, data.artTrtLabel, data.artTrtDisplay)
        drawKeyValue(rightColX, y + 50f, "Carga Térmica Total", cargaStr)
        drawKeyValue(rightColX, y + 75f, "Última Visita Concluída", data.lastVisitDate)

        y = infoStartY + 104f

        // ==================== 4. RELAÇÃO DE AMBIENTES ====================
        drawMinimalSection(
            number = "02",
            title = "RELAÇÃO DE AMBIENTES",
            meta = "${data.ambientesRows.size} ${if (data.ambientesRows.size == 1) "ambiente" else "ambientes"}"
        )

        if (data.ambientesRows.isEmpty()) {
            ensureSpace(24f)
            textPaint.color = muted
            textPaint.textSize = 8.4f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Nenhum ambiente vinculado a este PMOC.", MARGIN, y + 10f, textPaint)
            y += 22f
        } else {
            ensureSpace(40f)
            val headH = 19f
            fillPaint.color = softSurface
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + headH, fillPaint)
            strokePaint.color = hairline
            strokePaint.strokeWidth = 0.7f
            canvas.drawLine(MARGIN, y + headH, PAGE_WIDTH - MARGIN, y + headH, strokePaint)

            textPaint.color = muted
            textPaint.textSize = 7f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("AMBIENTE", MARGIN + 6f, y + 12.5f, textPaint)
            canvas.drawText("ÁREA", MARGIN + 225f, y + 12.5f, textPaint)
            canvas.drawText("OCUPANTES", MARGIN + 295f, y + 12.5f, textPaint)
            canvas.drawText("EQUIP.", MARGIN + 382f, y + 12.5f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("CARGA TÉRMICA", PAGE_WIDTH - MARGIN - 6f, y + 12.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += headH

            data.ambientesRows.forEach { amb ->
                val rowH = 21f
                ensureSpace(rowH + 4f)
                val cy = y + 13.5f

                textPaint.color = ink
                textPaint.textSize = 8.3f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(PmocCompletoPdfGenerator.clipText(amb.nome, 210f, textPaint), MARGIN + 6f, cy, textPaint)

                textPaint.color = body
                textPaint.textSize = 8f
                textPaint.typeface = Typeface.DEFAULT
                val areaStr = if (amb.areaM2 > 0.0) "${String.format(ptBr, "%.1f", amb.areaM2)} m²" else "—"
                canvas.drawText(areaStr, MARGIN + 225f, cy, textPaint)

                val totalOcup = amb.ocupantesFixos + amb.ocupantesFlutuantes
                val ocupStr = if (totalOcup > 0) "${amb.ocupantesFixos}F / ${amb.ocupantesFlutuantes}Fl" else "—"
                canvas.drawText(ocupStr, MARGIN + 295f, cy, textPaint)

                textPaint.color = ink
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("${amb.qtdEquipamentos}", MARGIN + 390f, cy, textPaint)

                val btuStr = if (amb.cargaTermicaBtu > 0) "${String.format(ptBr, "%,d", amb.cargaTermicaBtu)} BTU/h" else "—"
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = body
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(btuStr, PAGE_WIDTH - MARGIN - 6f, cy, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = hairline
                strokePaint.strokeWidth = 0.5f
                canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)
                y += rowH
            }
            y += 18f
        }

        // ==================== 5. RELAÇÃO DE EQUIPAMENTOS ====================
        drawMinimalSection(
            number = "03",
            title = "RELAÇÃO DE EQUIPAMENTOS",
            meta = "${data.equipamentosRows.size} ${if (data.equipamentosRows.size == 1) "unidade" else "unidades"}"
        )

        if (data.equipamentosRows.isEmpty()) {
            ensureSpace(24f)
            textPaint.color = muted
            textPaint.textSize = 8.4f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Nenhum equipamento cadastrado neste PMOC.", MARGIN, y + 10f, textPaint)
            y += 22f
        } else {
            ensureSpace(40f)
            val headH = 19f
            fillPaint.color = softSurface
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + headH, fillPaint)
            strokePaint.color = hairline
            strokePaint.strokeWidth = 0.7f
            canvas.drawLine(MARGIN, y + headH, PAGE_WIDTH - MARGIN, y + headH, strokePaint)

            textPaint.color = muted
            textPaint.textSize = 7f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("TAG", MARGIN + 6f, y + 12.5f, textPaint)
            canvas.drawText("EQUIPAMENTO / MODELO", MARGIN + 62f, y + 12.5f, textPaint)
            canvas.drawText("TIPO", MARGIN + 218f, y + 12.5f, textPaint)
            canvas.drawText("AMBIENTE", MARGIN + 280f, y + 12.5f, textPaint)
            canvas.drawText("CAPACIDADE", MARGIN + 394f, y + 12.5f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("FLUIDO", PAGE_WIDTH - MARGIN - 6f, y + 12.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += headH

            data.equipamentosRows.forEach { eq ->
                val rowH = 21f
                ensureSpace(rowH + 4f)
                val cy = y + 13.5f

                textPaint.color = accent
                textPaint.textSize = 8f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(PmocCompletoPdfGenerator.clipText(eq.tag, 50f, textPaint), MARGIN + 6f, cy, textPaint)

                textPaint.color = ink
                textPaint.textSize = 8.1f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(PmocCompletoPdfGenerator.clipText(eq.marcaModelo, 148f, textPaint), MARGIN + 62f, cy, textPaint)

                textPaint.color = body
                textPaint.textSize = 7.8f
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(PmocCompletoPdfGenerator.clipText(eq.tipo, 56f, textPaint), MARGIN + 218f, cy, textPaint)
                canvas.drawText(PmocCompletoPdfGenerator.clipText(eq.ambiente, 108f, textPaint), MARGIN + 280f, cy, textPaint)

                val capStr = if (eq.capacidadeBtu > 0) "${String.format(ptBr, "%,d", eq.capacidadeBtu)} BTU" else "—"
                textPaint.color = ink
                canvas.drawText(capStr, MARGIN + 394f, cy, textPaint)

                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = muted
                canvas.drawText(PmocCompletoPdfGenerator.clipText(eq.fluido, 52f, textPaint), PAGE_WIDTH - MARGIN - 6f, cy, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = hairline
                strokePaint.strokeWidth = 0.5f
                canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)
                y += rowH
            }
            y += 18f
        }

        // ==================== 6. CRONOGRAMA ANUAL (TODAS AS 12 VISITAS) ====================
        drawMinimalSection(
            number = "04",
            title = "CRONOGRAMA DE VISITAS (1 A 12)",
            meta = "${data.completedVisitsCount} de 12 concluídas"
        )

        ensureSpace(40f)
        val schedHeadH = 19f
        fillPaint.color = softSurface
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + schedHeadH, fillPaint)
        strokePaint.color = hairline
        strokePaint.strokeWidth = 0.7f
        canvas.drawLine(MARGIN, y + schedHeadH, PAGE_WIDTH - MARGIN, y + schedHeadH, strokePaint)

        textPaint.color = muted
        textPaint.textSize = 7f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("VISITA", MARGIN + 6f, y + 12.5f, textPaint)
        canvas.drawText("PREVISTA", MARGIN + 92f, y + 12.5f, textPaint)
        canvas.drawText("REALIZADA", MARGIN + 170f, y + 12.5f, textPaint)
        canvas.drawText("PERIODICIDADES", MARGIN + 252f, y + 12.5f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("STATUS", PAGE_WIDTH - MARGIN - 6f, y + 12.5f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
        y += schedHeadH

        data.scheduleRows.forEach { row ->
            val rowH = 21f
            ensureSpace(rowH + 4f)
            val cy = y + 13.5f

            val statusColor = when {
                row.isConcluida -> emerald
                row.isEmAndamento -> amber
                else -> subtle
            }

            // Pequeno indicador minimalista (dot) à esquerda do nome da visita
            fillPaint.color = statusColor
            canvas.drawCircle(MARGIN + 10f, cy - 2.6f, 2.6f, fillPaint)

            textPaint.color = ink
            textPaint.textSize = 8.2f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("Visita ${row.numeroVisita}", MARGIN + 18f, cy, textPaint)

            textPaint.color = body
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(row.dataPrevista.ifBlank { "—" }, MARGIN + 92f, cy, textPaint)

            textPaint.color = if (row.isConcluida) emerald else subtle
            textPaint.typeface = if (row.isConcluida) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            canvas.drawText(row.dataRealizada.ifBlank { "—" }, MARGIN + 170f, cy, textPaint)

            textPaint.color = body
            textPaint.textSize = 7.8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(PmocCompletoPdfGenerator.clipText(row.periodicidades, 185f, textPaint), MARGIN + 252f, cy, textPaint)

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.textSize = 7.6f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            textPaint.color = statusColor
            canvas.drawText(row.status, PAGE_WIDTH - MARGIN - 6f, cy, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            strokePaint.color = hairline
            strokePaint.strokeWidth = 0.5f
            canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)
            y += rowH
        }
        y += 20f

        // ==================== 7. VISITAS REALIZADAS E ROTINAS EXECUTADAS ====================
        drawMinimalSection(
            number = "05",
            title = "VISITAS REALIZADAS E ROTINAS EXECUTADAS",
            meta = "${data.completedVisits.size} ${if (data.completedVisits.size == 1) "visita" else "visitas"}"
        )

        if (data.completedVisits.isEmpty()) {
            ensureSpace(28f)
            textPaint.color = muted
            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Nenhuma visita foi concluída até a data de emissão deste documento.", MARGIN, y + 12f, textPaint)
            y += 26f
        } else {
            data.completedVisits.forEach { block ->
                val visita = block.visita
                val visitEquips = block.equipamentos

                ensureSpace(38f)
                val vHeadH = 26f
                fillPaint.color = softSurface
                canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + vHeadH), 6f, 6f, fillPaint)
                fillPaint.color = emerald
                canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 3f, y + vHeadH), 1.5f, 1.5f, fillPaint)

                textPaint.color = ink
                textPaint.textSize = 9.5f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("Visita ${visita.numeroVisita}", MARGIN + 11f, y + 12.5f, textPaint)

                val totalRots = visitEquips.sumOf { it.rotinas.size }
                val doneRots = visitEquips.sumOf { eq -> eq.rotinas.count { it.realizada } }
                val metaLeft = buildList {
                    add("Concluída em ${visita.data}")
                    add("${visitEquips.size} equip.")
                    if (totalRots > 0) add("$doneRots/$totalRots rotinas")
                    if (visita.tecnicoNome.isNotBlank()) add(visita.tecnicoNome)
                }.joinToString("  ·  ")

                textPaint.color = muted
                textPaint.textSize = 7.6f
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(metaLeft, MARGIN + 11f, y + 22f, textPaint)

                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = emerald
                textPaint.textSize = 7.6f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("CONCLUÍDA", PAGE_WIDTH - MARGIN - 10f, y + 15.5f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y += vHeadH + 10f

                visitEquips.forEach { eqSnap ->
                    ensureSpace(40f)

                    // Cabeçalho limpo do equipamento com linha lateral fina
                    val eqTitleY = y + 10f
                    fillPaint.color = accent
                    canvas.drawRect(MARGIN + 4f, y, MARGIN + 6f, y + 14f, fillPaint)

                    val tagText = eqSnap.tag.ifBlank { "EQ" }
                    textPaint.color = accent
                    textPaint.textSize = 8.4f
                    textPaint.typeface = Typeface.DEFAULT_BOLD
                    canvas.drawText(tagText, MARGIN + 12f, eqTitleY, textPaint)
                    val tagW = textPaint.measureText("$tagText  ")

                    val btuStr = if (eqSnap.capacidadeBtu > 0) "${String.format(ptBr, "%,d", eqSnap.capacidadeBtu)} BTU" else ""
                    val eqSummary = listOf(
                        listOf(eqSnap.nome, eqSnap.modelo).filter { it.isNotBlank() }.joinToString(" "),
                        btuStr,
                        eqSnap.ambiente
                    ).filter { it.isNotBlank() }.joinToString(" · ")

                    textPaint.color = ink
                    textPaint.textSize = 8.4f
                    textPaint.typeface = Typeface.DEFAULT_BOLD
                    val maxSumW = (PAGE_WIDTH - MARGIN - 85f) - (MARGIN + 12f + tagW)
                    canvas.drawText(
                        PmocCompletoPdfGenerator.clipText(eqSummary, maxSumW.coerceAtLeast(100f), textPaint),
                        MARGIN + 12f + tagW,
                        eqTitleY,
                        textPaint
                    )

                    textPaint.textAlign = Paint.Align.RIGHT
                    textPaint.color = muted
                    textPaint.textSize = 7.5f
                    textPaint.typeface = Typeface.DEFAULT
                    canvas.drawText(visita.data, PAGE_WIDTH - MARGIN, eqTitleY, textPaint)
                    textPaint.textAlign = Paint.Align.LEFT

                    y += 18f

                    if (eqSnap.rotinas.isEmpty()) {
                        ensureSpace(16f)
                        textPaint.color = subtle
                        textPaint.textSize = 7.8f
                        textPaint.typeface = Typeface.DEFAULT
                        canvas.drawText("Sem rotinas registradas nesta visita.", MARGIN + 12f, y + 9f, textPaint)
                        y += 15f
                    } else {
                        eqSnap.rotinas.forEach { rot ->
                            textPaint.textSize = 8f
                            textPaint.typeface = Typeface.DEFAULT
                            val lines = PmocCompletoPdfGenerator.wrapText(rot.atividade, CONTENT_WIDTH - 175f, textPaint)
                            val rowH = maxOf(15.5f, lines.size * 10.5f + 4.5f)
                            ensureSpace(rowH + 3f)

                            val cy = y + rowH / 2f
                            if (rot.realizada) {
                                fillPaint.color = emeraldDotBg
                                canvas.drawCircle(MARGIN + 16f, cy, 4.5f, fillPaint)
                                textPaint.color = emerald
                                textPaint.textSize = 7f
                                textPaint.typeface = Typeface.DEFAULT_BOLD
                                textPaint.textAlign = Paint.Align.CENTER
                                canvas.drawText("✓", MARGIN + 16f, cy + 2.4f, textPaint)
                                textPaint.textAlign = Paint.Align.LEFT
                            } else {
                                strokePaint.color = subtle
                                strokePaint.strokeWidth = 0.8f
                                canvas.drawCircle(MARGIN + 16f, cy, 3.6f, strokePaint)
                            }

                            textPaint.color = if (rot.realizada) body else subtle
                            textPaint.textSize = 8f
                            textPaint.typeface = Typeface.DEFAULT
                            var ly = y + 10.2f
                            lines.forEach { line ->
                                canvas.drawText(line, MARGIN + 26f, ly, textPaint)
                                ly += 10.5f
                            }

                            textPaint.textAlign = Paint.Align.RIGHT
                            textPaint.textSize = 7.2f
                            textPaint.color = subtle
                            textPaint.typeface = Typeface.DEFAULT
                            canvas.drawText(rot.periodicidade, PAGE_WIDTH - MARGIN - 72f, cy + 2.4f, textPaint)

                            textPaint.textSize = 7.4f
                            textPaint.typeface = Typeface.DEFAULT_BOLD
                            textPaint.color = if (rot.realizada) emerald else subtle
                            canvas.drawText(
                                if (rot.realizada) "Realizada" else "Pendente",
                                PAGE_WIDTH - MARGIN,
                                cy + 2.4f,
                                textPaint
                            )
                            textPaint.textAlign = Paint.Align.LEFT

                            strokePaint.color = Color.parseColor("#F1F5F9")
                            strokePaint.strokeWidth = 0.5f
                            canvas.drawLine(MARGIN + 12f, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)
                            y += rowH
                        }
                    }

                    if (eqSnap.observacoes.isNotBlank()) {
                        textPaint.textSize = 7.8f
                        textPaint.typeface = Typeface.DEFAULT
                        val obsLines = PmocCompletoPdfGenerator.wrapText("Obs.: ${eqSnap.observacoes}", CONTENT_WIDTH - 24f, textPaint)
                        val obsH = obsLines.size * 10.5f + 6f
                        ensureSpace(obsH + 4f)
                        textPaint.color = muted
                        var oy = y + 10f
                        obsLines.forEach { line ->
                            canvas.drawText(line, MARGIN + 12f, oy, textPaint)
                            oy += 10.5f
                        }
                        y += obsH + 2f
                    }

                    y += 10f
                }

                y += 6f
            }
        }

        // ==================== 8. ASSINATURAS E VALIDAÇÃO ====================
        ensureSpace(125f)
        y += 4f
        drawMinimalSection("06", "ASSINATURAS E VALIDAÇÃO")

        val sigGap = 36f
        val sigW = (CONTENT_WIDTH - sigGap) / 2f
        val sigBlockH = 76f

        val sigSpecs = listOf(
            Triple("RESPONSÁVEL TÉCNICO", tecnico?.nome ?: "Técnico Responsável", pmoc.assinaturaDigitalTecnico),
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
            val file = File(context.cacheDir, "Relatorio_PMOC_Minimalista_${safeNum}.pdf")
            FileOutputStream(file).use { pdfDocument.writeTo(it) }
            file
        } else {
            null
        }
        pdfDocument.close()
        return outFile to pageNum
    }
}
