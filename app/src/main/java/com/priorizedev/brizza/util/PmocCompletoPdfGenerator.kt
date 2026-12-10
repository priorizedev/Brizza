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

enum class PmocPdfStyle {
    PADRAO,
    MINIMALISTA
}

internal data class PmocPdfAmbienteRow(
    val nome: String,
    val areaM2: Double,
    val ocupantesFixos: Int,
    val ocupantesFlutuantes: Int,
    val qtdEquipamentos: Int,
    val cargaTermicaBtu: Int
)

internal data class PmocPdfEquipamentoRow(
    val tag: String,
    val marcaModelo: String,
    val tipo: String,
    val ambiente: String,
    val capacidadeBtu: Int,
    val fluido: String
)

internal data class PmocPdfScheduleRow(
    val numeroVisita: Int,
    val dataPrevista: String,
    val dataRealizada: String,
    val periodicidades: String,
    val status: String, // "Concluída", "Em andamento", "Prevista"
    val isConcluida: Boolean,
    val isEmAndamento: Boolean
)

internal data class PmocPdfCompletedVisit(
    val visita: PmocVisitaHistoricoItem,
    val equipamentos: List<PmocVisitaEquipamentoSnapshot>
)

internal data class PmocPdfCompiledData(
    val pmoc: PmocReport,
    val cliente: Cliente?,
    val tecnico: Tecnico?,
    val companyName: String,
    val companyCnpj: String,
    val companyPhone: String,
    val companyEmail: String,
    val companySlogan: String,
    val primaryColor: Int,
    val artTrtDisplay: String,
    val artTrtLabel: String,
    val totalEquipamentos: Int,
    val totalBtus: Int,
    val equivalenciaTr: Double,
    val completedVisitsCount: Int,
    val cyclePct: Int,
    val lastVisitDate: String,
    val nextVisitNumber: Int?,
    val nextScheduledDate: String,
    val ambientesRows: List<PmocPdfAmbienteRow>,
    val equipamentosRows: List<PmocPdfEquipamentoRow>,
    val scheduleRows: List<PmocPdfScheduleRow>,
    val completedVisits: List<PmocPdfCompletedVisit>
)

object PmocCompletoPdfGenerator {

    internal const val PAGE_WIDTH = 595
    internal const val PAGE_HEIGHT = 842
    private const val MARGIN = 28f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f

    fun generateCompletePmocPdf(
        context: Context,
        pmoc: PmocReport,
        cliente: Cliente?,
        tecnico: Tecnico?,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        pmocEquipamentos: List<PmocEquipamento>,
        style: PmocPdfStyle = PmocPdfStyle.PADRAO
    ): File? {
        return try {
            val data = compileData(
                context = context,
                pmoc = pmoc,
                cliente = cliente,
                tecnico = tecnico,
                equipamentos = equipamentos,
                ambientes = ambientes,
                pmocEquipamentos = pmocEquipamentos
            )
            when (style) {
                PmocPdfStyle.PADRAO -> {
                    val (_, totalPages) = renderStandard(context, data, totalPages = null)
                    val (file, _) = renderStandard(context, data, totalPages = totalPages)
                    file
                }
                PmocPdfStyle.MINIMALISTA -> {
                    val (_, totalPages) = PmocMinimalistaPdfRenderer.render(context, data, totalPages = null)
                    val (file, _) = PmocMinimalistaPdfRenderer.render(context, data, totalPages = totalPages)
                    file
                }
            }
        } catch (e: Exception) {
            Log.e("PmocCompletoPdfGenerator", "Erro ao gerar PDF completo do PMOC", e)
            null
        }
    }

    internal fun periodicityLegend(visitNumber: Int): String {
        val labels = mutableListOf("Mensal")
        if (visitNumber in listOf(3, 6, 9, 12)) labels.add("Trimestral")
        if (visitNumber in listOf(1, 7)) labels.add("Semestral")
        if (visitNumber == 12) labels.add("Anual")
        return labels.joinToString(" • ")
    }

    internal fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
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

    internal fun clipText(text: String, maxWidth: Float, paint: Paint): String {
        val clean = text.trim()
        if (paint.measureText(clean) <= maxWidth) return clean
        var end = clean.length
        while (end > 1 && paint.measureText(clean.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return clean.substring(0, end).trimEnd() + "…"
    }

    private fun compileData(
        context: Context,
        pmoc: PmocReport,
        cliente: Cliente?,
        tecnico: Tecnico?,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        pmocEquipamentos: List<PmocEquipamento>
    ): PmocPdfCompiledData {
        val prefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = prefs.getString("company_name", "Ar Control Climatização")
            ?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (prefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (prefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (prefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (prefs.getString("company_slogan", "") ?: "").trim()
        val primaryColor = ReportUtils.getCompanyPrimaryColor(context)

        val orderedPmocEquips = pmocEquipamentos.sortedWith(
            compareBy({ it.equipamentoTag.lowercase(Locale.ROOT) }, { it.id })
        )
        val allRotinasFlat = orderedPmocEquips.flatMap { PmocRotinasHelper.decodeRotinas(it.rotinasJson) }

        val decodedHistory = PmocRotinasHelper.decodeHistoricoVisitas(pmoc.historicoVisitasJson)
        val completedRaw = decodedHistory
            .filter { it.isConcluida }
            .sortedBy { it.numeroVisita }
        val completedByNum = completedRaw.associateBy { it.numeroVisita }
        val inProgressVisit = decodedHistory.firstOrNull { it.isEmAndamento }

        val nextVisitNumber = inProgressVisit?.numeroVisita
            ?: (1..PmocRotinasHelper.TOTAL_VISITAS_CICLO).firstOrNull { it !in completedByNum.keys }
        val nextScheduledDate = nextVisitNumber?.let {
            PmocRotinasHelper.scheduledDateForVisit(it, allRotinasFlat, pmoc.mesRef, pmoc.dataGeracao)
        } ?: "Ciclo concluído"
        val lastVisitDate = completedRaw.lastOrNull()?.data
            ?: pmoc.ultimaVisita.ifBlank { "Nenhuma" }

        val totalBtus = orderedPmocEquips.sumOf { pEq ->
            equipamentos.find { it.id == pEq.equipamentoId }?.capacidadeBtu ?: 0
        }
        val equivalenciaTr = totalBtus / 12000.0
        val cyclePct = ((completedByNum.size * 100f) / PmocRotinasHelper.TOTAL_VISITAS_CICLO.toFloat())
            .toInt()
            .coerceIn(0, 100)

        val respInfo = PmocRotinasHelper.decodeResponsabilidadeTecnica(
            json = pmoc.responsabilidadeTecnicaJson,
            fallbackTipo = pmoc.tipoResponsabilidade,
            fallbackArtTrt = pmoc.artTrt
        )
        val artTrtDisplay = PmocRotinasHelper.formatResponsabilidadeDisplay(respInfo, pmoc.artTrt)
            .ifBlank { "Não informado" }
        val artTrtLabel = when {
            respInfo.isArt -> "ART (CREA)"
            respInfo.isTrt -> "TRT (CFT/CRT)"
            else -> "ART / TRT"
        }

        // Relação de Equipamentos
        val equipamentosRows = orderedPmocEquips.mapIndexed { idx, pEq ->
            val live = equipamentos.find { it.id == pEq.equipamentoId }
            val ambObj = live?.let { eq -> ambientes.find { it.id == eq.ambienteId } }
            val ambName = ambObj?.nome?.takeIf { it.isNotBlank() }
                ?: pEq.ambienteNome.ifBlank { "Não informado" }
            val tag = (live?.tag ?: pEq.equipamentoTag).ifBlank { "EQ-${idx + 1}" }
            val marcaModelo = listOf(
                live?.marca?.ifBlank { pEq.equipamentoNome } ?: pEq.equipamentoNome,
                live?.modelo.orEmpty()
            ).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Equipamento" }
            val tipo = live?.tipo?.ifBlank { "-" } ?: "-"
            val fluido = live?.fluidoRefrigerante?.ifBlank { "-" } ?: "-"
            PmocPdfEquipamentoRow(
                tag = tag,
                marcaModelo = marcaModelo,
                tipo = tipo,
                ambiente = ambName,
                capacidadeBtu = live?.capacidadeBtu ?: 0,
                fluido = fluido
            )
        }

        // Relação de Ambientes (agrupados a partir dos equipamentos vinculados ao PMOC)
        data class AmbAccumulator(
            val nome: String,
            val ambienteObj: Ambiente?,
            var qtdEquip: Int = 0,
            var somaBtu: Int = 0
        )

        val ambMap = linkedMapOf<String, AmbAccumulator>()
        orderedPmocEquips.forEach { pEq ->
            val live = equipamentos.find { it.id == pEq.equipamentoId }
            val ambObj = live?.let { eq -> ambientes.find { it.id == eq.ambienteId } }
            val nome = ambObj?.nome?.takeIf { it.isNotBlank() }
                ?: pEq.ambienteNome.ifBlank { "Ambiente não informado" }
            val key = ambObj?.id ?: nome.lowercase(Locale.ROOT)
            val acc = ambMap.getOrPut(key) { AmbAccumulator(nome = nome, ambienteObj = ambObj) }
            acc.qtdEquip += 1
            acc.somaBtu += (live?.capacidadeBtu ?: 0)
        }
        val ambientesRows = ambMap.values
            .sortedBy { it.nome.lowercase(Locale.ROOT) }
            .map { acc ->
                val obj = acc.ambienteObj
                val btu = if (acc.somaBtu > 0) acc.somaBtu else (obj?.cargaTermicaBtu ?: 0)
                PmocPdfAmbienteRow(
                    nome = acc.nome,
                    areaM2 = obj?.areaM2 ?: 0.0,
                    ocupantesFixos = obj?.fixos ?: 0,
                    ocupantesFlutuantes = obj?.flutuantes ?: 0,
                    qtdEquipamentos = acc.qtdEquip,
                    cargaTermicaBtu = btu
                )
            }

        // Cronograma Completo das 12 Visitas (1 a 12, incluindo já realizadas)
        val scheduleRows = (1..PmocRotinasHelper.TOTAL_VISITAS_CICLO).map { vNum ->
            val completed = completedByNum[vNum]
            val isDone = completed != null
            val isInProg = !isDone && inProgressVisit?.numeroVisita == vNum
            val plannedDate = PmocRotinasHelper.scheduledDateForVisit(
                visitNumber = vNum,
                allRotinas = allRotinasFlat,
                mesRef = pmoc.mesRef,
                baseTimestamp = pmoc.dataGeracao
            )
            val statusStr = when {
                isDone -> "Concluída"
                isInProg -> "Em andamento"
                else -> "Prevista"
            }
            PmocPdfScheduleRow(
                numeroVisita = vNum,
                dataPrevista = plannedDate,
                dataRealizada = completed?.data.orEmpty(),
                periodicidades = periodicityLegend(vNum),
                status = statusStr,
                isConcluida = isDone,
                isEmAndamento = isInProg
            )
        }

        // Visitas Realizadas detalhadas
        val completedVisits = completedRaw.map { visita ->
            val visitEquips: List<PmocVisitaEquipamentoSnapshot> = if (visita.equipamentos.isNotEmpty()) {
                visita.equipamentos
            } else {
                orderedPmocEquips.map { pEq ->
                    val live = equipamentos.find { it.id == pEq.equipamentoId }
                    val amb = live?.let { eq -> ambientes.find { it.id == eq.ambienteId }?.nome }
                        ?.takeIf { it.isNotBlank() } ?: pEq.ambienteNome
                    val rots = PmocRotinasHelper.decodeRotinas(pEq.rotinasJson)
                        .filter { PmocRotinasHelper.appliesToVisit(it, visita.numeroVisita) }
                        .map { r ->
                            val done = r.datas.any { it.concluido && it.dataRealizacao == visita.data } ||
                                (r.datas.isEmpty() && r.concluido)
                            PmocVisitaRotinaSnapshot(
                                atividade = r.atividade,
                                periodicidade = r.periodicidade,
                                realizada = done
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
            PmocPdfCompletedVisit(visita = visita, equipamentos = visitEquips)
        }

        return PmocPdfCompiledData(
            pmoc = pmoc,
            cliente = cliente,
            tecnico = tecnico,
            companyName = companyName,
            companyCnpj = companyCnpj,
            companyPhone = companyPhone,
            companyEmail = companyEmail,
            companySlogan = companySlogan,
            primaryColor = primaryColor,
            artTrtDisplay = artTrtDisplay,
            artTrtLabel = artTrtLabel,
            totalEquipamentos = orderedPmocEquips.size,
            totalBtus = totalBtus,
            equivalenciaTr = equivalenciaTr,
            completedVisitsCount = completedByNum.size,
            cyclePct = cyclePct,
            lastVisitDate = lastVisitDate,
            nextVisitNumber = nextVisitNumber,
            nextScheduledDate = nextScheduledDate,
            ambientesRows = ambientesRows,
            equipamentosRows = equipamentosRows,
            scheduleRows = scheduleRows,
            completedVisits = completedVisits
        )
    }

    private fun renderStandard(
        context: Context,
        data: PmocPdfCompiledData,
        totalPages: Int?
    ): Pair<File?, Int> {
        val pmoc = data.pmoc
        val cliente = data.cliente
        val tecnico = data.tecnico
        val primaryColor = data.primaryColor
        val primaryDark = darkenColor(primaryColor, 0.72f)
        val emerald = Color.parseColor("#059669")
        val emeraldBg = Color.parseColor("#ECFDF5")
        val emeraldBorder = Color.parseColor("#6EE7B7")
        val amber = Color.parseColor("#B45309")
        val amberBg = Color.parseColor("#FFFBEB")
        val iceBlueBg = Color.parseColor("#EFF6FF")
        val iceBlueText = Color.parseColor("#0369A1")
        val slateDark = Color.parseColor("#0F172A")
        val slateBody = Color.parseColor("#334155")
        val slateMuted = Color.parseColor("#64748B")
        val slateLightBg = Color.parseColor("#F8FAFC")
        val slateTrack = Color.parseColor("#E2E8F0")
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
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.8f
            c.drawLine(MARGIN, 804f, PAGE_WIDTH - MARGIN, 804f, strokePaint)

            textPaint.color = slateMuted
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textAlign = Paint.Align.LEFT
            c.drawText(
                "${data.companyName}  •  Relatório Completo PMOC ${pmoc.numeroPmoc}  •  Emitido em ${PmocRotinasHelper.todayBr()}",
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

                fillPaint.shader = null
                fillPaint.color = primaryColor
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 4f, fillPaint)

                textPaint.color = slateMuted
                textPaint.textSize = 8f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    "RELATÓRIO COMPLETO DO PMOC • ${pmoc.numeroPmoc} • ${cliente?.nome ?: "Cliente"}",
                    MARGIN,
                    24f,
                    textPaint
                )
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText("Emitido: ${PmocRotinasHelper.todayBr()}", PAGE_WIDTH - MARGIN, 24f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = slateTrack
                strokePaint.strokeWidth = 0.8f
                canvas.drawLine(MARGIN, 32f, PAGE_WIDTH - MARGIN, 32f, strokePaint)
                y = 44f
            }
        }

        fun drawSectionTitle(title: String, subtitle: String? = null) {
            ensureSpace(34f)
            fillPaint.color = primaryColor
            canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 4f, y + 18f), 2f, 2f, fillPaint)

            textPaint.color = slateDark
            textPaint.textSize = 11.2f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(title, MARGIN + 10f, y + 13f, textPaint)

            if (!subtitle.isNullOrBlank()) {
                textPaint.color = slateMuted
                textPaint.textSize = 8.2f
                textPaint.typeface = Typeface.DEFAULT
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(subtitle, PAGE_WIDTH - MARGIN, y + 12.5f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
            }
            y += 24f
        }

        // ==================== 1. CABEÇALHO MODERNO (PÁGINA 1) ====================
        val headerHeight = 116f
        fillPaint.shader = LinearGradient(
            0f, 0f, PAGE_WIDTH.toFloat(), headerHeight,
            primaryDark, primaryColor, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, fillPaint)
        fillPaint.shader = null

        fillPaint.color = Color.argb(26, 255, 255, 255)
        canvas.drawCircle(PAGE_WIDTH - 45f, 16f, 68f, fillPaint)
        canvas.drawCircle(PAGE_WIDTH - 125f, 92f, 36f, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 15.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(data.companyName.take(36), MARGIN, 36f, textPaint)

        var headerLeftY = 52f
        if (data.companySlogan.isNotBlank()) {
            textPaint.color = Color.argb(215, 255, 255, 255)
            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(data.companySlogan.take(52), MARGIN, headerLeftY, textPaint)
            headerLeftY += 13f
        }
        val companyMeta = listOfNotNull(
            data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
            data.companyPhone.takeIf { it.isNotBlank() },
            data.companyEmail.takeIf { it.isNotBlank() }
        ).joinToString("  •  ")
        if (companyMeta.isNotBlank()) {
            textPaint.color = Color.argb(200, 255, 255, 255)
            textPaint.textSize = 7.8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(companyMeta.take(66), MARGIN, headerLeftY, textPaint)
        }

        val badgeRect = RectF(PAGE_WIDTH - MARGIN - 165f, 20f, PAGE_WIDTH - MARGIN, 38f)
        fillPaint.color = Color.argb(46, 255, 255, 255)
        canvas.drawRoundRect(badgeRect, 9f, 9f, fillPaint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("RELATÓRIO COMPLETO DO PMOC", badgeRect.centerX(), 31.8f, textPaint)

        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.textSize = 16f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(pmoc.numeroPmoc, PAGE_WIDTH - MARGIN, 62f, textPaint)

        textPaint.textSize = 8.8f
        textPaint.typeface = Typeface.DEFAULT
        textPaint.color = Color.argb(230, 255, 255, 255)
        canvas.drawText("Emissão: ${PmocRotinasHelper.todayBr()}", PAGE_WIDTH - MARGIN, 78f, textPaint)
        canvas.drawText("Referência: ${pmoc.mesRef.ifBlank { "-" }}", PAGE_WIDTH - MARGIN, 92f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        y = headerHeight + 16f

        // ==================== 2. KPI CARDS (4 RESUMOS) ====================
        val kpiGap = 8f
        val kpiW = (CONTENT_WIDTH - kpiGap * 3f) / 4f
        val kpiH = 54f
        val kpiSpecs = listOf(
            Triple("VISITAS REALIZADAS", "${data.completedVisitsCount}/12", emerald),
            Triple("PROGRESSO", "${data.cyclePct}%", primaryColor),
            Triple("EQUIPAMENTOS", "${data.totalEquipamentos}", slateDark),
            Triple("PRÓXIMA PREVISTA", data.nextScheduledDate, if (data.nextVisitNumber != null) iceBlueText else emerald)
        )
        kpiSpecs.forEachIndexed { idx, (label, value, color) ->
            val left = MARGIN + idx * (kpiW + kpiGap)
            val rect = RectF(left, y, left + kpiW, y + kpiH)
            fillPaint.color = slateLightBg
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            fillPaint.color = color
            canvas.drawRoundRect(RectF(left, y, left + kpiW, y + 3.5f), 2f, 2f, fillPaint)

            textPaint.color = slateMuted
            textPaint.textSize = 6.8f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(label, rect.centerX(), y + 18f, textPaint)

            textPaint.color = color
            textPaint.textSize = if (value.length > 10) 10.5f else 14f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(value, rect.centerX(), y + 40f, textPaint)
        }
        textPaint.textAlign = Paint.Align.LEFT
        y += kpiH + 14f

        // ==================== 3. DADOS DO CLIENTE & RESPONSÁVEL TÉCNICO ====================
        val infoCardH = 84f
        val infoRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + infoCardH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(infoRect, 10f, 10f, fillPaint)
        strokePaint.color = slateTrack
        strokePaint.strokeWidth = 1f
        canvas.drawRoundRect(infoRect, 10f, 10f, strokePaint)

        val midX = MARGIN + CONTENT_WIDTH / 2f
        strokePaint.color = slateTrack
        strokePaint.strokeWidth = 0.8f
        canvas.drawLine(midX, y + 10f, midX, y + infoCardH - 10f, strokePaint)

        fun drawInfoRow(x: Float, rowY: Float, label: String, value: String, maxColW: Float) {
            textPaint.color = slateMuted
            textPaint.textSize = 7.4f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            val prefix = "$label: "
            canvas.drawText(prefix, x, rowY, textPaint)
            val lw = textPaint.measureText(prefix)
            textPaint.color = slateDark
            textPaint.textSize = 8.2f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(clipText(value, (maxColW - lw).coerceAtLeast(40f), textPaint), x + lw, rowY, textPaint)
        }

        val colMaxW = CONTENT_WIDTH / 2f - 22f
        textPaint.color = primaryColor
        textPaint.textSize = 7.6f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("DADOS DO CLIENTE", MARGIN + 12f, y + 16f, textPaint)
        drawInfoRow(MARGIN + 12f, y + 31f, "Cliente", cliente?.nome ?: "Não identificado", colMaxW)
        drawInfoRow(MARGIN + 12f, y + 44f, "Documento", cliente?.documento?.ifBlank { "-" } ?: "-", colMaxW)
        drawInfoRow(MARGIN + 12f, y + 57f, "Endereço", cliente?.endereco?.ifBlank { "-" } ?: "-", colMaxW)
        drawInfoRow(MARGIN + 12f, y + 70f, "Telefone", cliente?.telefone?.ifBlank { "-" } ?: "-", colMaxW)

        textPaint.color = primaryColor
        textPaint.textSize = 7.6f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("RESPONSÁVEL TÉCNICO & PLANO", midX + 12f, y + 16f, textPaint)
        val rtDisplay = tecnico?.let {
            val reg = it.creaCft.takeIf { r -> r.isNotBlank() }?.let { r -> " ($r)" } ?: ""
            "${it.nome}$reg"
        } ?: "Não vinculado"
        drawInfoRow(midX + 12f, y + 31f, "Resp. Téc.", rtDisplay, colMaxW)
        drawInfoRow(midX + 12f, y + 44f, data.artTrtLabel, data.artTrtDisplay, colMaxW)
        val cargaStr = if (data.totalBtus > 0) {
            "${String.format(ptBr, "%,d", data.totalBtus)} BTU/h (${String.format(ptBr, "%.2f", data.equivalenciaTr)} TR)"
        } else "Não informada"
        drawInfoRow(midX + 12f, y + 57f, "Carga Térmica", cargaStr, colMaxW)
        drawInfoRow(midX + 12f, y + 70f, "Última Visita", data.lastVisitDate, colMaxW)

        y += infoCardH + 16f

        // ==================== 4. RELAÇÃO DE AMBIENTES ====================
        drawSectionTitle(
            title = "RELAÇÃO DE AMBIENTES",
            subtitle = "${data.ambientesRows.size} ${if (data.ambientesRows.size == 1) "ambiente climatizado" else "ambientes climatizados"}"
        )

        if (data.ambientesRows.isEmpty()) {
            ensureSpace(32f)
            textPaint.color = slateMuted
            textPaint.textSize = 8.4f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Nenhum ambiente vinculado a este PMOC.", MARGIN + 6f, y + 14f, textPaint)
            y += 24f
        } else {
            ensureSpace(44f)
            val tHeadH = 21f
            fillPaint.color = primaryColor
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + tHeadH), 6f, 6f, fillPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 7.5f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("AMBIENTE", MARGIN + 10f, y + 13.5f, textPaint)
            canvas.drawText("ÁREA (M²)", MARGIN + 230f, y + 13.5f, textPaint)
            canvas.drawText("OCUPANTES", MARGIN + 305f, y + 13.5f, textPaint)
            canvas.drawText("EQUIP.", MARGIN + 390f, y + 13.5f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("CARGA TÉRMICA", PAGE_WIDTH - MARGIN - 10f, y + 13.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += tHeadH

            data.ambientesRows.forEachIndexed { idx, amb ->
                val rowH = 21f
                ensureSpace(rowH + 4f)
                fillPaint.color = if (idx % 2 == 1) slateLightBg else Color.WHITE
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
                strokePaint.color = slateTrack
                strokePaint.strokeWidth = 0.6f
                canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

                val cy = y + 13.5f
                textPaint.color = slateDark
                textPaint.textSize = 8.2f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(clipText(amb.nome, 212f, textPaint), MARGIN + 10f, cy, textPaint)

                textPaint.color = slateBody
                textPaint.textSize = 8f
                textPaint.typeface = Typeface.DEFAULT
                val areaStr = if (amb.areaM2 > 0.0) "${String.format(ptBr, "%.1f", amb.areaM2)} m²" else "-"
                canvas.drawText(areaStr, MARGIN + 230f, cy, textPaint)

                val totalOcup = amb.ocupantesFixos + amb.ocupantesFlutuantes
                val ocupStr = if (totalOcup > 0) "${amb.ocupantesFixos}F / ${amb.ocupantesFlutuantes}Fl" else "-"
                canvas.drawText(ocupStr, MARGIN + 305f, cy, textPaint)

                textPaint.typeface = Typeface.DEFAULT_BOLD
                textPaint.color = primaryColor
                canvas.drawText("${amb.qtdEquipamentos}", MARGIN + 398f, cy, textPaint)

                val btuStr = if (amb.cargaTermicaBtu > 0) {
                    "${String.format(ptBr, "%,d", amb.cargaTermicaBtu)} BTU/h"
                } else "-"
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = slateDark
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(btuStr, PAGE_WIDTH - MARGIN - 10f, cy, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y += rowH
            }
            y += 14f
        }

        // ==================== 5. RELAÇÃO DE EQUIPAMENTOS ====================
        drawSectionTitle(
            title = "RELAÇÃO DE EQUIPAMENTOS",
            subtitle = "${data.equipamentosRows.size} ${if (data.equipamentosRows.size == 1) "equipamento" else "equipamentos"}"
        )

        if (data.equipamentosRows.isEmpty()) {
            ensureSpace(32f)
            textPaint.color = slateMuted
            textPaint.textSize = 8.4f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Nenhum equipamento cadastrado neste PMOC.", MARGIN + 6f, y + 14f, textPaint)
            y += 24f
        } else {
            ensureSpace(44f)
            val tHeadH = 21f
            fillPaint.color = primaryColor
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + tHeadH), 6f, 6f, fillPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 7.4f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("TAG", MARGIN + 10f, y + 13.5f, textPaint)
            canvas.drawText("EQUIPAMENTO / MODELO", MARGIN + 68f, y + 13.5f, textPaint)
            canvas.drawText("TIPO", MARGIN + 225f, y + 13.5f, textPaint)
            canvas.drawText("AMBIENTE", MARGIN + 288f, y + 13.5f, textPaint)
            canvas.drawText("CAPACIDADE", MARGIN + 402f, y + 13.5f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("FLUIDO", PAGE_WIDTH - MARGIN - 10f, y + 13.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += tHeadH

            data.equipamentosRows.forEachIndexed { idx, eq ->
                val rowH = 21f
                ensureSpace(rowH + 4f)
                fillPaint.color = if (idx % 2 == 1) slateLightBg else Color.WHITE
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
                strokePaint.color = slateTrack
                strokePaint.strokeWidth = 0.6f
                canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

                val cy = y + 13.5f
                textPaint.color = primaryColor
                textPaint.textSize = 8f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(clipText(eq.tag, 52f, textPaint), MARGIN + 10f, cy, textPaint)

                textPaint.color = slateDark
                textPaint.textSize = 8f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(clipText(eq.marcaModelo, 150f, textPaint), MARGIN + 68f, cy, textPaint)

                textPaint.color = slateBody
                textPaint.textSize = 7.8f
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(clipText(eq.tipo, 56f, textPaint), MARGIN + 225f, cy, textPaint)
                canvas.drawText(clipText(eq.ambiente, 108f, textPaint), MARGIN + 288f, cy, textPaint)

                val capStr = if (eq.capacidadeBtu > 0) "${String.format(ptBr, "%,d", eq.capacidadeBtu)} BTU" else "-"
                textPaint.color = slateDark
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(capStr, MARGIN + 402f, cy, textPaint)

                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = slateMuted
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(clipText(eq.fluido, 52f, textPaint), PAGE_WIDTH - MARGIN - 10f, cy, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y += rowH
            }
            y += 14f
        }

        // ==================== 6. CRONOGRAMA DE VISITAS (TODAS AS 12) ====================
        drawSectionTitle(
            title = "CRONOGRAMA DE VISITAS (CICLO DE 12 VISITAS)",
            subtitle = "${data.completedVisitsCount}/12 realizadas"
        )

        ensureSpace(44f)
        val schedHeadH = 22f
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + schedHeadH), 6f, 6f, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("VISITA", MARGIN + 10f, y + 14f, textPaint)
        canvas.drawText("PREVISTA", MARGIN + 98f, y + 14f, textPaint)
        canvas.drawText("REALIZADA", MARGIN + 178f, y + 14f, textPaint)
        canvas.drawText("PERIODICIDADES", MARGIN + 264f, y + 14f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("STATUS", PAGE_WIDTH - MARGIN - 10f, y + 14f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
        y += schedHeadH

        data.scheduleRows.forEachIndexed { idx, row ->
            val rowH = 21.5f
            ensureSpace(rowH + 4f)
            fillPaint.color = when {
                row.isConcluida -> emeraldBg.let { Color.argb(120, Color.red(it), Color.green(it), Color.blue(it)) }
                row.isEmAndamento -> amberBg
                idx % 2 == 1 -> slateLightBg
                else -> Color.WHITE
            }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.6f
            canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

            val cy = y + 13.8f
            textPaint.color = slateDark
            textPaint.textSize = 8.2f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("Visita ${row.numeroVisita} de 12", MARGIN + 10f, cy, textPaint)

            textPaint.color = slateBody
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(row.dataPrevista.ifBlank { "-" }, MARGIN + 98f, cy, textPaint)

            textPaint.color = if (row.isConcluida) emerald else slateMuted
            textPaint.typeface = if (row.isConcluida) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            canvas.drawText(row.dataRealizada.ifBlank { "-" }, MARGIN + 178f, cy, textPaint)

            textPaint.color = slateBody
            textPaint.textSize = 7.8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(clipText(row.periodicidades, 185f, textPaint), MARGIN + 264f, cy, textPaint)

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.textSize = 7.5f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            textPaint.color = when {
                row.isConcluida -> emerald
                row.isEmAndamento -> amber
                else -> slateMuted
            }
            canvas.drawText(row.status, PAGE_WIDTH - MARGIN - 10f, cy, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += rowH
        }
        y += 16f

        // ==================== 7. VISITAS REALIZADAS E ROTINAS EXECUTADAS ====================
        drawSectionTitle(
            title = "VISITAS REALIZADAS E ROTINAS EXECUTADAS",
            subtitle = "${data.completedVisits.size} ${if (data.completedVisits.size == 1) "visita concluída" else "visitas concluídas"}"
        )

        if (data.completedVisits.isEmpty()) {
            ensureSpace(40f)
            val emptyRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 34f)
            fillPaint.color = slateLightBg
            canvas.drawRoundRect(emptyRect, 8f, 8f, fillPaint)
            strokePaint.color = slateTrack
            strokePaint.strokeWidth = 0.8f
            canvas.drawRoundRect(emptyRect, 8f, 8f, strokePaint)

            textPaint.color = slateMuted
            textPaint.textSize = 8.8f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText(
                "Nenhuma visita foi concluída até a data de emissão deste relatório.",
                MARGIN + 12f,
                y + 20.5f,
                textPaint
            )
            y += 44f
        } else {
            data.completedVisits.forEach { block ->
                val visita = block.visita
                val visitEquips = block.equipamentos

                ensureSpace(44f)
                val bannerH = 30f
                val bannerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bannerH)
                fillPaint.color = emeraldBg
                canvas.drawRoundRect(bannerRect, 8f, 8f, fillPaint)
                strokePaint.color = emeraldBorder
                strokePaint.strokeWidth = 1f
                canvas.drawRoundRect(bannerRect, 8f, 8f, strokePaint)

                fillPaint.color = emerald
                canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 4.5f, y + bannerH), 2f, 2f, fillPaint)

                textPaint.color = emerald
                textPaint.textSize = 10f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(
                    "VISITA ${visita.numeroVisita} DE ${PmocRotinasHelper.TOTAL_VISITAS_CICLO}  •  CONCLUÍDA EM ${visita.data}",
                    MARGIN + 12f,
                    y + 13.5f,
                    textPaint
                )

                val totalRotsVisita = visitEquips.sumOf { it.rotinas.size }
                val doneRotsVisita = visitEquips.sumOf { eq -> eq.rotinas.count { it.realizada } }
                val subBanner = buildList {
                    add("${visita.equipamentosConcluidos.takeIf { it > 0 } ?: visitEquips.size}/${visita.totalEquipamentos.takeIf { it > 0 } ?: visitEquips.size} equipamentos")
                    if (totalRotsVisita > 0) add("$doneRotsVisita/$totalRotsVisita rotinas executadas")
                    if (visita.tecnicoNome.isNotBlank()) add("Téc.: ${visita.tecnicoNome}")
                }.joinToString("  •  ")

                textPaint.color = slateBody
                textPaint.textSize = 7.8f
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText(subBanner, MARGIN + 12f, y + 24.5f, textPaint)
                y += bannerH + 8f

                visitEquips.forEach { eqSnap ->
                    ensureSpace(50f)

                    val eqHeadH = 24f
                    val eqRect = RectF(MARGIN + 4f, y, PAGE_WIDTH - MARGIN, y + eqHeadH)
                    fillPaint.color = slateLightBg
                    canvas.drawRoundRect(eqRect, 6f, 6f, fillPaint)
                    strokePaint.color = slateTrack
                    strokePaint.strokeWidth = 0.8f
                    canvas.drawRoundRect(eqRect, 6f, 6f, strokePaint)

                    val tagText = eqSnap.tag.ifBlank { "EQ" }
                    textPaint.textSize = 7.8f
                    textPaint.typeface = Typeface.DEFAULT_BOLD
                    val tagW = (textPaint.measureText(tagText) + 12f).coerceAtLeast(36f)
                    val tagRect = RectF(MARGIN + 9f, y + 4.5f, MARGIN + 9f + tagW, y + eqHeadH - 4.5f)
                    fillPaint.color = primaryColor
                    canvas.drawRoundRect(tagRect, 4f, 4f, fillPaint)
                    textPaint.color = Color.WHITE
                    textPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText(tagText, tagRect.centerX(), y + 14.8f, textPaint)
                    textPaint.textAlign = Paint.Align.LEFT

                    val btuFormatted = if (eqSnap.capacidadeBtu > 0) {
                        "${String.format(ptBr, "%,d", eqSnap.capacidadeBtu)} BTU"
                    } else ""
                    val eqSummary = listOf(
                        listOf(eqSnap.nome, eqSnap.modelo).filter { it.isNotBlank() }.joinToString(" "),
                        btuFormatted,
                        eqSnap.ambiente
                    ).filter { it.isNotBlank() }.joinToString(" • ")

                    textPaint.color = slateDark
                    textPaint.textSize = 8.4f
                    textPaint.typeface = Typeface.DEFAULT_BOLD
                    val maxSummaryW = (PAGE_WIDTH - MARGIN - 96f) - (tagRect.right + 8f)
                    canvas.drawText(clipText(eqSummary, maxSummaryW.coerceAtLeast(100f), textPaint), tagRect.right + 7f, y + 14.8f, textPaint)

                    textPaint.color = emerald
                    textPaint.textSize = 7.6f
                    textPaint.typeface = Typeface.DEFAULT_BOLD
                    textPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText("Exec.: ${visita.data}", PAGE_WIDTH - MARGIN - 8f, y + 14.8f, textPaint)
                    textPaint.textAlign = Paint.Align.LEFT

                    y += eqHeadH + 3f

                    val rotinasToDisplay = eqSnap.rotinas
                    if (rotinasToDisplay.isEmpty()) {
                        ensureSpace(16f)
                        textPaint.color = slateMuted
                        textPaint.textSize = 7.8f
                        textPaint.typeface = Typeface.DEFAULT
                        canvas.drawText(
                            "Sem rotinas registradas para este equipamento nesta visita.",
                            MARGIN + 14f,
                            y + 10f,
                            textPaint
                        )
                        y += 15f
                    } else {
                        rotinasToDisplay.forEachIndexed { rIdx, rot ->
                            textPaint.textSize = 8f
                            textPaint.typeface = Typeface.DEFAULT
                            val activityLines = wrapText(rot.atividade, CONTENT_WIDTH - 190f, textPaint)
                            val rowH = maxOf(16f, activityLines.size * 10.5f + 5f)
                            ensureSpace(rowH + 3f)

                            if (rIdx % 2 == 1) {
                                fillPaint.color = Color.parseColor("#FAFCFF")
                                canvas.drawRect(MARGIN + 6f, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
                            }

                            val cy = y + rowH / 2f
                            fillPaint.color = if (rot.realizada) emerald else slateTrack
                            canvas.drawCircle(MARGIN + 14f, cy, 4f, fillPaint)
                            if (rot.realizada) {
                                textPaint.color = Color.WHITE
                                textPaint.textSize = 6.2f
                                textPaint.typeface = Typeface.DEFAULT_BOLD
                                textPaint.textAlign = Paint.Align.CENTER
                                canvas.drawText("✓", MARGIN + 14f, cy + 2.2f, textPaint)
                                textPaint.textAlign = Paint.Align.LEFT
                            }

                            textPaint.color = if (rot.realizada) slateDark else slateMuted
                            textPaint.textSize = 8f
                            textPaint.typeface = Typeface.DEFAULT
                            var ly = y + 10.5f
                            activityLines.forEach { line ->
                                canvas.drawText(line, MARGIN + 23f, ly, textPaint)
                                ly += 10.5f
                            }

                            val perLabel = rot.periodicidade.uppercase(Locale.ROOT)
                            textPaint.textSize = 6.5f
                            textPaint.typeface = Typeface.DEFAULT_BOLD
                            val perW = (textPaint.measureText(perLabel) + 10f).coerceAtLeast(44f)
                            val perRight = PAGE_WIDTH - MARGIN - 102f
                            val perRect = RectF(perRight - perW, cy - 6.5f, perRight, cy + 6.5f)
                            fillPaint.color = iceBlueBg
                            canvas.drawRoundRect(perRect, 3.5f, 3.5f, fillPaint)
                            textPaint.color = iceBlueText
                            textPaint.textAlign = Paint.Align.CENTER
                            canvas.drawText(perLabel, perRect.centerX(), cy + 2.3f, textPaint)

                            textPaint.textAlign = Paint.Align.RIGHT
                            textPaint.textSize = 7.4f
                            textPaint.typeface = Typeface.DEFAULT_BOLD
                            if (rot.realizada) {
                                textPaint.color = emerald
                                canvas.drawText("Realizada • ${visita.data}", PAGE_WIDTH - MARGIN - 6f, cy + 2.5f, textPaint)
                            } else {
                                textPaint.color = slateMuted
                                canvas.drawText("Não realizada", PAGE_WIDTH - MARGIN - 6f, cy + 2.5f, textPaint)
                            }
                            textPaint.textAlign = Paint.Align.LEFT

                            strokePaint.color = Color.parseColor("#F1F5F9")
                            strokePaint.strokeWidth = 0.6f
                            canvas.drawLine(MARGIN + 6f, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

                            y += rowH
                        }
                    }

                    if (eqSnap.observacoes.isNotBlank()) {
                        textPaint.textSize = 7.8f
                        textPaint.typeface = Typeface.DEFAULT
                        val obsLines = wrapText("Obs.: ${eqSnap.observacoes}", CONTENT_WIDTH - 24f, textPaint)
                        val obsH = obsLines.size * 10.5f + 8f
                        ensureSpace(obsH + 4f)
                        val obsRect = RectF(MARGIN + 6f, y + 2f, PAGE_WIDTH - MARGIN, y + 2f + obsH)
                        fillPaint.color = slateLightBg
                        canvas.drawRoundRect(obsRect, 5f, 5f, fillPaint)
                        textPaint.color = slateBody
                        var oy = y + 12f
                        obsLines.forEach { line ->
                            canvas.drawText(line, MARGIN + 12f, oy, textPaint)
                            oy += 10.5f
                        }
                        y += obsH + 4f
                    }

                    y += 8f
                }

                y += 6f
            }
        }

        // ==================== 8. BLOCO DE ASSINATURAS ====================
        ensureSpace(120f)
        y += 4f
        drawSectionTitle(title = "ASSINATURAS E VALIDAÇÃO")

        val sigBoxH = 86f
        val sigGap = 12f
        val sigW = (CONTENT_WIDTH - sigGap) / 2f

        val sigSpecs = listOf(
            Triple("RESPONSÁVEL TÉCNICO", tecnico?.nome ?: "Técnico Responsável", pmoc.assinaturaDigitalTecnico),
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
            val file = File(context.cacheDir, "Relatorio_Completo_PMOC_${safeNum}.pdf")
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
