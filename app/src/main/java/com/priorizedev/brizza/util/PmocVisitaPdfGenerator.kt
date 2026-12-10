package com.priorizedev.brizza.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.PmocEquipamento
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.Tecnico
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object PmocVisitaPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 28f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f

    fun generateVisitPdf(
        context: Context,
        pmoc: PmocReport,
        visita: PmocVisitaHistoricoItem,
        cliente: Cliente?,
        tecnico: Tecnico?,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        pmocEquipamentos: List<PmocEquipamento>,
        style: PmocPdfStyle = PmocPdfStyle.PADRAO
    ): File? {
        return try {
            if (style == PmocPdfStyle.MINIMALISTA) {
                val visitEquipments = resolveVisitEquipments(visita, equipamentos, ambientes, pmocEquipamentos)
                val (_, totalPages) = PmocVisitaMinimalistaPdfRenderer.render(
                    context = context,
                    pmoc = pmoc,
                    visita = visita,
                    cliente = cliente,
                    tecnico = tecnico,
                    visitEquipments = visitEquipments,
                    totalPages = null
                )
                val (file, _) = PmocVisitaMinimalistaPdfRenderer.render(
                    context = context,
                    pmoc = pmoc,
                    visita = visita,
                    cliente = cliente,
                    tecnico = tecnico,
                    visitEquipments = visitEquipments,
                    totalPages = totalPages
                )
                return file
            }

            val (_, totalPages) = renderInternal(
                context = context,
                pmoc = pmoc,
                visita = visita,
                cliente = cliente,
                tecnico = tecnico,
                equipamentos = equipamentos,
                ambientes = ambientes,
                pmocEquipamentos = pmocEquipamentos,
                totalPages = null
            )
            val (file, _) = renderInternal(
                context = context,
                pmoc = pmoc,
                visita = visita,
                cliente = cliente,
                tecnico = tecnico,
                equipamentos = equipamentos,
                ambientes = ambientes,
                pmocEquipamentos = pmocEquipamentos,
                totalPages = totalPages
            )
            file
        } catch (e: Exception) {
            Log.e("PmocVisitaPdfGenerator", "Erro ao gerar PDF da visita PMOC", e)
            null
        }
    }

    private fun resolveVisitEquipments(
        visita: PmocVisitaHistoricoItem,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        pmocEquipamentos: List<PmocEquipamento>
    ): List<PmocVisitaEquipamentoSnapshot> {
        return if (visita.equipamentos.isNotEmpty()) {
            visita.equipamentos
        } else {
            pmocEquipamentos.map { pEq ->
                val live = equipamentos.find { it.id == pEq.equipamentoId }
                val amb = live?.let { eq -> ambientes.find { it.id == eq.ambienteId }?.nome }
                    ?.takeIf { it.isNotBlank() } ?: pEq.ambienteNome
                val rots = PmocRotinasHelper.decodeRotinas(pEq.rotinasJson)
                    .filter { PmocRotinasHelper.appliesToVisit(it, visita.numeroVisita) }
                    .map { r ->
                        val slotDone = r.datas.any { it.concluido && it.dataRealizacao == visita.data } ||
                            (r.datas.isEmpty() && r.concluido)
                        PmocVisitaRotinaSnapshot(
                            atividade = r.atividade,
                            periodicidade = r.periodicidade,
                            realizada = slotDone
                        )
                    }
                PmocVisitaEquipamentoSnapshot(
                    equipamentoId = pEq.equipamentoId,
                    tag = (live?.tag ?: pEq.equipamentoTag).ifBlank { "EQ" },
                    nome = live?.marca?.ifBlank { pEq.equipamentoNome } ?: pEq.equipamentoNome,
                    modelo = live?.modelo ?: "",
                    ambiente = amb.ifBlank { "Não informado" },
                    capacidadeBtu = live?.capacidadeBtu ?: 0,
                    fluido = live?.fluidoRefrigerante ?: "",
                    numeroSerie = live?.numeroSerie ?: "",
                    observacoes = pEq.observacoes,
                    rotinas = rots
                )
            }
        }
    }

    private fun renderInternal(
        context: Context,
        pmoc: PmocReport,
        visita: PmocVisitaHistoricoItem,
        cliente: Cliente?,
        tecnico: Tecnico?,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        pmocEquipamentos: List<PmocEquipamento>,
        totalPages: Int?
    ): Pair<File?, Int> {
        val prefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = prefs.getString("company_name", "Ar Control Climatização")
            ?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (prefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (prefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (prefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (prefs.getString("company_slogan", "") ?: "").trim()

        val primaryColor = ReportUtils.getCompanyPrimaryColor(context)
        val primaryDark = darkenColor(primaryColor, 0.72f)
        val emerald = Color.parseColor("#059669")
        val emeraldBg = Color.parseColor("#ECFDF5")
        val emeraldBorder = Color.parseColor("#6EE7B7")
        val slateDark = Color.parseColor("#0F172A")
        val slateBody = Color.parseColor("#334155")
        val slateMuted = Color.parseColor("#64748B")
        val slateLightBg = Color.parseColor("#F8FAFC")
        val slateTrack = Color.parseColor("#E2E8F0")
        val amberBg = Color.parseColor("#FFFBEB")
        val amberText = Color.parseColor("#B45309")
        val amberBorder = Color.parseColor("#FCD34D")

        val ptBr = Locale.forLanguageTag("pt-BR")

        // Constrói lista de equipamentos da visita (usa snapshot salvo; fallback para pmocEquipamentos atuais)
        val visitEquipments: List<PmocVisitaEquipamentoSnapshot> = if (visita.equipamentos.isNotEmpty()) {
            visita.equipamentos
        } else {
            pmocEquipamentos.map { pEq ->
                val live = equipamentos.find { it.id == pEq.equipamentoId }
                val amb = live?.let { eq -> ambientes.find { it.id == eq.ambienteId }?.nome }
                    ?.takeIf { it.isNotBlank() } ?: pEq.ambienteNome
                val rots = PmocRotinasHelper.decodeRotinas(pEq.rotinasJson)
                    .filter { PmocRotinasHelper.appliesToVisit(it, visita.numeroVisita) }
                    .map { r ->
                        val slotDone = r.datas.any { it.concluido && it.dataRealizacao == visita.data } ||
                            (r.datas.isEmpty() && r.concluido)
                        PmocVisitaRotinaSnapshot(
                            atividade = r.atividade,
                            periodicidade = r.periodicidade,
                            realizada = slotDone
                        )
                    }
                PmocVisitaEquipamentoSnapshot(
                    equipamentoId = pEq.equipamentoId,
                    tag = (live?.tag ?: pEq.equipamentoTag).ifBlank { "EQ" },
                    nome = live?.marca?.ifBlank { pEq.equipamentoNome } ?: pEq.equipamentoNome,
                    modelo = live?.modelo ?: "",
                    ambiente = amb.ifBlank { "Não informado" },
                    capacidadeBtu = live?.capacidadeBtu ?: 0,
                    fluido = live?.fluidoRefrigerante ?: "",
                    numeroSerie = live?.numeroSerie ?: "",
                    observacoes = pEq.observacoes,
                    rotinas = rots
                )
            }
        }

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

        fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
            val clean = text.trim()
            if (clean.isEmpty()) return emptyList()
            val lines = mutableListOf<String>()
            clean.split("\n").forEach { paragraph ->
                val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isEmpty()) return@forEach
                var current = ""
                words.forEach { word ->
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        current = candidate
                    } else {
                        if (current.isNotEmpty()) lines.add(current)
                        current = word
                    }
                }
                if (current.isNotEmpty()) lines.add(current)
            }
            return lines
        }

        fun drawFooter(c: Canvas, currentPage: Int) {
            if (totalPages == null) return
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.8f
            c.drawLine(MARGIN, 804f, PAGE_WIDTH - MARGIN, 804f, strokePaint)

            textPaint.color = slateMuted
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textAlign = Paint.Align.LEFT
            c.drawText(
                "$companyName  •  Relatório de Visita PMOC ${pmoc.numeroPmoc} (Visita ${visita.numeroVisita}/${PmocRotinasHelper.TOTAL_VISITAS_CICLO})",
                MARGIN,
                820f,
                textPaint
            )

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.typeface = Typeface.DEFAULT_BOLD
            c.drawText("Página $currentPage de $totalPages", PAGE_WIDTH - MARGIN, 820f, textPaint)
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

                // Mini barra superior nas páginas seguintes
                fillPaint.shader = null
                fillPaint.color = primaryColor
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 4f, fillPaint)

                textPaint.color = slateMuted
                textPaint.textSize = 8f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    "RELATÓRIO DE VISITA PMOC • ${pmoc.numeroPmoc} • VISITA ${visita.numeroVisita}/${PmocRotinasHelper.TOTAL_VISITAS_CICLO}",
                    MARGIN,
                    24f,
                    textPaint
                )
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText("Data: ${visita.data}", PAGE_WIDTH - MARGIN, 24f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = slateTrack
                strokePaint.strokeWidth = 0.8f
                canvas.drawLine(MARGIN, 32f, PAGE_WIDTH - MARGIN, 32f, strokePaint)
                y = 44f
            }
        }

        // ==================== CABEÇALHO MODERNO (PÁGINA 1) ====================
        val headerHeight = 114f
        fillPaint.shader = LinearGradient(
            0f, 0f, PAGE_WIDTH.toFloat(), headerHeight,
            primaryDark, primaryColor, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, fillPaint)
        fillPaint.shader = null

        // Faixa sutil inferior esmeralda de destaque
        fillPaint.color = emerald
        canvas.drawRect(0f, headerHeight - 3.5f, PAGE_WIDTH.toFloat(), headerHeight, fillPaint)

        // Esquerda: Empresa + Título do relatório
        textPaint.color = Color.argb(215, 255, 255, 255)
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("RELATÓRIO DE VISITA TÉCNICA • PMOC (LEI 13.589/2018)", MARGIN, 25f, textPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 17f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        val displayCompany = if (companyName.length > 34) companyName.take(31) + "..." else companyName
        canvas.drawText(displayCompany, MARGIN, 48f, textPaint)

        if (companySlogan.isNotBlank()) {
            textPaint.color = Color.argb(230, 224, 242, 254)
            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.DEFAULT
            val sloganStr = if (companySlogan.length > 62) companySlogan.take(59) + "..." else companySlogan
            canvas.drawText(sloganStr, MARGIN, 63f, textPaint)
        }

        val contactLine = listOfNotNull(
            companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
            companyPhone.takeIf { it.isNotBlank() },
            companyEmail.takeIf { it.isNotBlank() }
        ).joinToString("  •  ")
        if (contactLine.isNotBlank()) {
            textPaint.color = Color.argb(215, 255, 255, 255)
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            val contactTrim = if (contactLine.length > 72) contactLine.take(69) + "..." else contactLine
            canvas.drawText(contactTrim, MARGIN, 80f, textPaint)
        }

        // Badge "CONCLUÍDA" discreto no rodapé esquerdo do header
        val statusPill = RectF(MARGIN, 88f, MARGIN + 88f, 103f)
        fillPaint.color = emerald
        canvas.drawRoundRect(statusPill, 7.5f, 7.5f, fillPaint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("VISITA CONCLUÍDA", statusPill.centerX(), 98.2f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        // Direita: Card de destaque com Número da Visita, PMOC e Data
        val badgeBox = RectF(PAGE_WIDTH - MARGIN - 160f, 16f, PAGE_WIDTH - MARGIN, 98f)
        fillPaint.color = Color.argb(36, 255, 255, 255)
        canvas.drawRoundRect(badgeBox, 10f, 10f, fillPaint)
        strokePaint.color = Color.argb(90, 255, 255, 255)
        strokePaint.strokeWidth = 0.9f
        canvas.drawRoundRect(badgeBox, 10f, 10f, strokePaint)

        textPaint.color = Color.argb(220, 255, 255, 255)
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("CICLO PMOC", badgeBox.centerX(), 31f, textPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 16.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("VISITA ${String.format(ptBr, "%02d", visita.numeroVisita)} / 12", badgeBox.centerX(), 51f, textPaint)

        textPaint.color = Color.argb(235, 255, 255, 255)
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(pmoc.numeroPmoc, badgeBox.centerX(), 68f, textPaint)

        textPaint.color = Color.argb(220, 255, 255, 255)
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.DEFAULT
        val dateHourStr = if (visita.hora.isNotBlank()) "${visita.data} às ${visita.hora}" else visita.data
        canvas.drawText(dateHourStr, badgeBox.centerX(), 84f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        y = headerHeight + 16f

        // ==================== KPI SUMMARY CARDS (4 COLUNAS) ====================
        val kpiGap = 8f
        val kpiW = (CONTENT_WIDTH - kpiGap * 3f) / 4f
        val kpiH = 52f
        val kpiItems = listOf(
            Triple("VISITA DO CICLO", "${visita.numeroVisita} de 12", primaryColor),
            Triple("EQUIPAMENTOS", "$concluidosEquips / $totalEquips", emerald),
            Triple("ATIVIDADES", "$totalRealizadas / $totalPrevistas", primaryColor),
            Triple("CONFORMIDADE", "$pctConformidade%", if (pctConformidade >= 80) emerald else amberText)
        )
        kpiItems.forEachIndexed { i, (label, value, accent) ->
            val left = MARGIN + i * (kpiW + kpiGap)
            val rect = RectF(left, y, left + kpiW, y + kpiH)
            fillPaint.color = slateLightBg
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            // Mini barra topo colorida
            fillPaint.color = accent
            canvas.drawRoundRect(RectF(left + 10f, y + 6f, left + 34f, y + 8.5f), 2f, 2f, fillPaint)

            textPaint.color = slateMuted
            textPaint.textSize = 7f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(label, left + 10f, y + 21f, textPaint)

            textPaint.color = slateDark
            textPaint.textSize = 14f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(value, left + 10f, y + 40f, textPaint)
        }
        y += kpiH + 14f

        // ==================== DADOS DO CLIENTE & RESPONSÁVEL TÉCNICO ====================
        val infoCardH = 82f
        val infoRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + infoCardH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(infoRect, 9f, 9f, fillPaint)
        strokePaint.color = slateTrack
        strokePaint.strokeWidth = 1f
        canvas.drawRoundRect(infoRect, 9f, 9f, strokePaint)

        // Barra lateral primária
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 4f, y + infoCardH), 2f, 2f, fillPaint)

        // Divisor central
        val midX = MARGIN + CONTENT_WIDTH * 0.52f
        strokePaint.color = slateTrack
        strokePaint.strokeWidth = 0.8f
        canvas.drawLine(midX, y + 10f, midX, y + infoCardH - 10f, strokePaint)

        // Coluna Esquerda: Cliente
        var lx = MARGIN + 14f
        textPaint.color = primaryColor
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("PROPRIETÁRIO / ESTABELECIMENTO", lx, y + 17f, textPaint)

        textPaint.color = slateDark
        textPaint.textSize = 10.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        val cliName = (cliente?.nome ?: "Não informado").let { if (it.length > 36) it.take(33) + "..." else it }
        canvas.drawText(cliName, lx, y + 33f, textPaint)

        textPaint.color = slateBody
        textPaint.textSize = 8.2f
        textPaint.typeface = Typeface.DEFAULT
        val docTel = listOfNotNull(
            cliente?.documento?.takeIf { it.isNotBlank() }?.let { "Doc: $it" },
            cliente?.telefone?.takeIf { it.isNotBlank() }?.let { "Tel: $it" }
        ).joinToString("  •  ").ifBlank { "Documento / Telefone não informados" }
        canvas.drawText(if (docTel.length > 48) docTel.take(45) + "..." else docTel, lx, y + 48f, textPaint)

        val endTxt = cliente?.endereco?.ifBlank { "Endereço não informado" } ?: "Endereço não informado"
        val endLines = wrapText(endTxt, midX - lx - 10f, textPaint).take(2)
        endLines.forEachIndexed { idx, line ->
            canvas.drawText(line, lx, y + 62f + idx * 11f, textPaint)
        }

        // Coluna Direita: Técnico & PMOC
        val rx = midX + 12f
        textPaint.color = primaryColor
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("RESPONSÁVEL TÉCNICO & PLANO", rx, y + 17f, textPaint)

        val tecName = visita.tecnicoNome.ifBlank { tecnico?.nome ?: "Não informado" }
        textPaint.color = slateDark
        textPaint.textSize = 10.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(if (tecName.length > 32) tecName.take(29) + "..." else tecName, rx, y + 33f, textPaint)

        textPaint.color = slateBody
        textPaint.textSize = 8.2f
        textPaint.typeface = Typeface.DEFAULT
        val regText = visita.tecnicoRegistro.ifBlank { tecnico?.creaCft ?: "" }
        canvas.drawText("Registro CREA/CFT: ${regText.ifBlank { "N/I" }}", rx, y + 48f, textPaint)
        canvas.drawText("Referência PMOC: ${pmoc.mesRef}", rx, y + 62f, textPaint)
        if (pmoc.artTrt.isNotBlank()) {
            canvas.drawText("ART / TRT: ${pmoc.artTrt}", rx, y + 74f, textPaint)
        }

        y += infoCardH + 16f

        // ==================== TÍTULO DA SEÇÃO DE EQUIPAMENTOS ====================
        ensureSpace(26f)
        fillPaint.color = slateLightBg
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f), 6f, 6f, fillPaint)
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 4f, y + 22f), 2f, 2f, fillPaint)
        textPaint.color = slateDark
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("CHECKLIST EXECUTADO POR EQUIPAMENTO", MARGIN + 12f, y + 14.5f, textPaint)
        textPaint.color = slateMuted
        textPaint.textSize = 8f
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("${visitEquipments.size} equipamentos", PAGE_WIDTH - MARGIN - 10f, y + 14.5f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
        y += 30f

        // ==================== CARDS POR EQUIPAMENTO ====================
        visitEquipments.forEachIndexed { eqIdx, eqSnap ->
            val eqDone = eqSnap.rotinas.count { it.realizada }
            val eqTotal = eqSnap.rotinas.size
            val allEqDone = eqTotal > 0 && eqDone == eqTotal

            ensureSpace(78f)

            // Header do Equipamento
            val eqHeaderH = 42f
            val eqHeaderRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + eqHeaderH)
            fillPaint.color = Color.parseColor("#F1F5F9")
            canvas.drawRoundRect(eqHeaderRect, 8f, 8f, fillPaint)
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(eqHeaderRect, 8f, 8f, strokePaint)

            // TAG pill
            val tagStr = eqSnap.tag.ifBlank { "EQ-${eqIdx + 1}" }
            textPaint.textSize = 9f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            val tagW = (textPaint.measureText(tagStr) + 16f).coerceIn(44f, 92f)
            val tagRect = RectF(MARGIN + 10f, y + 9f, MARGIN + 10f + tagW, y + 33f)
            fillPaint.color = primaryColor
            canvas.drawRoundRect(tagRect, 6f, 6f, fillPaint)
            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(tagStr, tagRect.centerX(), y + 24.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            // Marca + Modelo + BTU e Ambiente
            val titleX = tagRect.right + 10f
            val btuPart = eqSnap.capacidadeBtu.takeIf { it > 0 }?.let { "${String.format(ptBr, "%,d", it)} BTU" } ?: ""
            val titleMain = listOf(
                listOf(eqSnap.nome, eqSnap.modelo).filter { it.isNotBlank() }.joinToString(" "),
                btuPart
            ).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Equipamento Climatizador" }

            textPaint.color = slateDark
            textPaint.textSize = 10f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(if (titleMain.length > 44) titleMain.take(41) + "..." else titleMain, titleX, y + 18.5f, textPaint)

            val subMeta = listOfNotNull(
                eqSnap.ambiente.takeIf { it.isNotBlank() }?.let { "Ambiente: $it" },
                eqSnap.fluido.takeIf { it.isNotBlank() }?.let { "Fluido: $it" },
                eqSnap.numeroSerie.takeIf { it.isNotBlank() }?.let { "Série: $it" }
            ).joinToString("  •  ")
            textPaint.color = slateMuted
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(if (subMeta.length > 62) subMeta.take(59) + "..." else subMeta, titleX, y + 32.5f, textPaint)

            // Badge de progresso do equipamento à direita
            val eqStatusStr = "$eqDone/$eqTotal realizadas"
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            val stW = textPaint.measureText(eqStatusStr) + 16f
            val stRect = RectF(PAGE_WIDTH - MARGIN - 10f - stW, y + 11f, PAGE_WIDTH - MARGIN - 10f, y + 31f)
            fillPaint.color = if (allEqDone) emeraldBg else amberBg
            canvas.drawRoundRect(stRect, 10f, 10f, fillPaint)
            strokePaint.color = if (allEqDone) emeraldBorder else amberBorder
            strokePaint.strokeWidth = 0.8f
            canvas.drawRoundRect(stRect, 10f, 10f, strokePaint)
            textPaint.color = if (allEqDone) emerald else amberText
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(eqStatusStr, stRect.centerX(), y + 24f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += eqHeaderH + 4f

            // Lista de Rotinas do Equipamento
            if (eqSnap.rotinas.isEmpty()) {
                ensureSpace(22f)
                textPaint.color = slateMuted
                textPaint.textSize = 8.5f
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText("Nenhuma atividade programada para esta visita neste equipamento.", MARGIN + 12f, y + 13f, textPaint)
                y += 22f
            } else {
                eqSnap.rotinas.forEachIndexed { rIdx, rot ->
                    textPaint.textSize = 8.5f
                    textPaint.typeface = Typeface.DEFAULT
                    val activityMaxW = CONTENT_WIDTH - 165f
                    val wrappedLines = wrapText(rot.atividade, activityMaxW, textPaint)
                    val rowH = (wrappedLines.size.coerceAtLeast(1) * 11.5f + 10f).coerceAtLeast(22f)
                    ensureSpace(rowH + 2f)

                    // Fundo zebra
                    fillPaint.color = if (rIdx % 2 == 0) Color.WHITE else slateLightBg
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)

                    // Linha inferior sutil
                    strokePaint.color = slateTrack
                    strokePaint.strokeWidth = 0.5f
                    canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

                    // Ícone check / pendente à esquerda
                    val cx = MARGIN + 13f
                    val cy = y + rowH / 2f
                    if (rot.realizada) {
                        fillPaint.color = emerald
                        canvas.drawCircle(cx, cy, 5.5f, fillPaint)
                        strokePaint.color = Color.WHITE
                        strokePaint.strokeWidth = 1.4f
                        strokePaint.strokeCap = Paint.Cap.ROUND
                        canvas.drawLine(cx - 2.4f, cy, cx - 0.5f, cy + 2.1f, strokePaint)
                        canvas.drawLine(cx - 0.5f, cy + 2.1f, cx + 2.8f, cy - 2.0f, strokePaint)
                    } else {
                        strokePaint.color = Color.parseColor("#CBD5E1")
                        strokePaint.strokeWidth = 1.2f
                        canvas.drawCircle(cx, cy, 5.2f, strokePaint)
                    }

                    // Texto da atividade
                    textPaint.color = if (rot.realizada) slateDark else slateMuted
                    textPaint.textSize = 8.5f
                    textPaint.typeface = if (rot.realizada) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    var lineY = y + 13.5f
                    wrappedLines.forEach { line ->
                        canvas.drawText(line, MARGIN + 26f, lineY, textPaint)
                        lineY += 11.5f
                    }

                    // Pill de periodicidade
                    val perLabel = rot.periodicidade.uppercase(Locale.ROOT)
                    textPaint.textSize = 6.8f
                    textPaint.typeface = Typeface.DEFAULT_BOLD
                    val perW = (textPaint.measureText(perLabel) + 10f).coerceAtLeast(46f)
                    val perRight = PAGE_WIDTH - MARGIN - 62f
                    val perRect = RectF(perRight - perW, cy - 7f, perRight, cy + 7f)
                    fillPaint.color = Color.parseColor("#EFF6FF")
                    canvas.drawRoundRect(perRect, 4f, 4f, fillPaint)
                    textPaint.color = Color.parseColor("#0369A1")
                    textPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText(perLabel, perRect.centerX(), cy + 2.5f, textPaint)

                    // Status à direita
                    textPaint.textSize = 7.5f
                    textPaint.typeface = Typeface.DEFAULT_BOLD
                    textPaint.color = if (rot.realizada) emerald else slateMuted
                    textPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(
                        if (rot.realizada) "Realizada" else "Não realiz.",
                        PAGE_WIDTH - MARGIN - 6f,
                        cy + 2.8f,
                        textPaint
                    )
                    textPaint.textAlign = Paint.Align.LEFT

                    y += rowH
                }
            }

            // Observações do equipamento (se preenchidas)
            if (eqSnap.observacoes.isNotBlank()) {
                textPaint.textSize = 8.2f
                textPaint.typeface = Typeface.DEFAULT
                val obsLines = wrapText(eqSnap.observacoes, CONTENT_WIDTH - 26f, textPaint)
                val obsH = 18f + obsLines.size * 11f + 6f
                ensureSpace(obsH + 6f)

                y += 4f
                val obsRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + obsH)
                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(obsRect, 6f, 6f, fillPaint)
                strokePaint.color = slateTrack
                strokePaint.strokeWidth = 0.8f
                canvas.drawRoundRect(obsRect, 6f, 6f, strokePaint)
                fillPaint.color = primaryColor
                canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 3f, y + obsH), 1.5f, 1.5f, fillPaint)

                textPaint.color = primaryColor
                textPaint.textSize = 7.5f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("OBSERVAÇÕES TÉCNICAS", MARGIN + 10f, y + 12.5f, textPaint)

                textPaint.color = slateBody
                textPaint.textSize = 8.2f
                textPaint.typeface = Typeface.DEFAULT
                var oy = y + 24f
                obsLines.forEach { line ->
                    canvas.drawText(line, MARGIN + 10f, oy, textPaint)
                    oy += 11f
                }
                y += obsH
            }

            y += 12f
        }

        // ==================== BLOCO DE ASSINATURAS ====================
        ensureSpace(105f)
        y += 4f
        val sigBoxH = 86f
        val sigGap = 12f
        val sigW = (CONTENT_WIDTH - sigGap) / 2f

        val sigSpecs = listOf(
            Triple("RESPONSÁVEL TÉCNICO", visita.tecnicoNome.ifBlank { tecnico?.nome ?: "Técnico Responsável" }, pmoc.assinaturaDigitalTecnico),
            Triple("REPRESENTANTE DO CLIENTE", cliente?.nome ?: "Cliente", pmoc.assinaturaDigitalCliente)
        )
        sigSpecs.forEachIndexed { i, (roleTitle, personName, base64Sig) ->
            val sx = MARGIN + i * (sigW + sigGap)
            val sRect = RectF(sx, y, sx + sigW, y + sigBoxH)
            fillPaint.color = slateLightBg
            canvas.drawRoundRect(sRect, 8f, 8f, fillPaint)
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(sRect, 8f, 8f, strokePaint)

            textPaint.color = slateMuted
            textPaint.textSize = 7.2f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(roleTitle, sRect.centerX(), y + 13f, textPaint)

            val bmp = if (base64Sig.isNotBlank()) ReportUtils.base64ToBitmap(base64Sig) else null
            if (bmp != null) {
                val maxW = sigW - 36f
                val maxH = 36f
                val ratio = minOf(maxW / bmp.width.coerceAtLeast(1), maxH / bmp.height.coerceAtLeast(1))
                val dw = (bmp.width * ratio).toInt().coerceAtLeast(1)
                val dh = (bmp.height * ratio).toInt().coerceAtLeast(1)
                val left = (sRect.centerX() - dw / 2f).toInt()
                val top = (y + 18f + (maxH - dh) / 2f).toInt()
                canvas.drawBitmap(bmp, null, Rect(left, top, left + dw, top + dh), null)
            }

            strokePaint.color = Color.parseColor("#CBD5E1")
            strokePaint.strokeWidth = 0.8f
            canvas.drawLine(sx + 18f, y + 60f, sx + sigW - 18f, y + 60f, strokePaint)

            textPaint.color = slateDark
            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            val trimmedName = if (personName.length > 34) personName.take(31) + "..." else personName
            canvas.drawText(trimmedName, sRect.centerX(), y + 73f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }
        y += sigBoxH + 8f

        drawFooter(canvas, pageNum)
        pdfDocument.finishPage(page)

        val outFile: File? = if (totalPages != null) {
            val safeNum = pmoc.numeroPmoc.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(context.cacheDir, "Visita_${visita.numeroVisita}_${safeNum}.pdf")
            FileOutputStream(file).use { pdfDocument.writeTo(it) }
            file
        } else {
            null
        }
        pdfDocument.close()
        return outFile to pageNum
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
