package com.priorizedev.brizza.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Orcamento
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

enum class OrcamentoPdfTemplate(
    val id: String,
    val title: String,
    val badge: String,
    val description: String
) {
    EXECUTIVO_AZUL(
        id = "executivo_azul",
        title = "Executivo Clássico",
        badge = "Cor da Empresa",
        description = "Cabeçalho branco elegante com faixa e destaques na cor da empresa."
    ),
    MINIMALISTA(
        id = "minimalista",
        title = "Minimalista",
        badge = "Minimalista",
        description = "Fundo branco limpo, tipografia direta e visual sofisticado sem excessos."
    ),
    EXECUTIVO_BRIZZA(
        id = "executivo_brizza",
        title = "Executivo Brizza",
        badge = "Azul Brizza",
        description = "Cabeçalho grafite escuro com detalhes e acabamento em azul Brizza."
    ),
    TIMBRADO_EMPRESA(
        id = "timbrado_empresa",
        title = "Clássico Timbrado",
        badge = "Cor da Empresa",
        description = "Layout tradicional com cards destacados e identidade na cor da empresa."
    ),
    CORPORATIVO_SPLIT(
        id = "corporativo_split",
        title = "Corporativo Split",
        badge = "Corporativo",
        description = "Cabeçalho em duas colunas assimétricas com painel formal da proposta."
    ),
    CARTAO_MODERNO(
        id = "cartao_moderno",
        title = "Cartão Moderno",
        badge = "Contemporâneo",
        description = "Topo roxo moderno com folha branca sobreposta e tabela minimalista."
    );

    companion object {
        fun fromId(id: String?): OrcamentoPdfTemplate = when (id) {
            "elegante_ouro" -> EXECUTIVO_BRIZZA
            "moderno_esmeralda" -> TIMBRADO_EMPRESA
            else -> entries.firstOrNull { it.id == id } ?: EXECUTIVO_AZUL
        }
    }
}

/**
 * Tipografia unificada para renderização vetorial em PdfDocument (72 DPI).
 * Usa pesos reais da família sans-serif (Roboto — idêntica à interface do Brizza)
 * com subpixel/linear text e hinting desligado para evitar letras grudadas ou espaços irregulares.
 */
private object PdfTypography {
    val regular: Typeface by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.SANS_SERIF, 400, false)
        } else {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }

    val medium: Typeface by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.SANS_SERIF, 500, false)
        } else {
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    }

    val semiBold: Typeface by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.SANS_SERIF, 600, false)
        } else {
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    }

    val bold: Typeface by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.SANS_SERIF, 700, false)
        } else {
            Typeface.create("sans-serif", Typeface.BOLD)
        }
    }

    fun createTextPaint(): Paint = Paint(
        Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG
    ).apply {
        isSubpixelText = true
        isLinearText = true
        isFakeBoldText = false
        hinting = Paint.HINTING_OFF
        letterSpacing = 0f
        fontFeatureSettings = "\"kern\" 1"
        typeface = regular
    }

    fun applyStyle(
        paint: Paint,
        size: Float,
        color: Int,
        weight: Typeface = regular,
        align: Paint.Align = Paint.Align.LEFT,
        letterSpacing: Float = 0f
    ) {
        paint.textSize = size
        paint.color = color
        paint.typeface = weight
        paint.isFakeBoldText = false
        paint.textAlign = align
        paint.letterSpacing = letterSpacing.coerceAtLeast(0f)
    }
}

private data class OrcamentoCompiledData(
    val orcamento: Orcamento,
    val cliente: Cliente,
    val equipamento: Equipamento?,
    val ambiente: Ambiente?,
    val companyName: String,
    val companyCnpj: String,
    val companyPhone: String,
    val companyEmail: String,
    val companySlogan: String,
    val companyPrimaryColor: Int,
    val emissionDateStr: String,
    val emissionDateLongStr: String,
    val validadeLabel: String,
    val clientFields: List<Pair<String, String>>,
    val equipFields: List<Pair<String, String>>,
    val servicos: List<Triple<String, Int, Double>>,
    val pecas: List<Triple<String, Int, Double>>,
    val outros: List<Triple<String, Int, Double>>,
    val subtotalServicos: Double,
    val subtotalPecas: Double,
    val subtotalOutros: Double,
    val subtotalBruto: Double,
    val observacoesVisiveis: String,
    val companyLogoBitmap: Bitmap? = null,
    val documentTitle: String = com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE
)

private data class TemplatePalette(
    val primary: Int,
    val primaryDark: Int,
    val accent: Int,
    val surfaceSoft: Int,
    val surfaceAltRow: Int,
    val ink: Int,
    val body: Int,
    val muted: Int,
    val subtle: Int,
    val border: Int,
    val tableHeaderBg: Int,
    val tableHeaderText: Int,
    val totalBg: Int,
    val totalText: Int,
    val totalAmountColor: Int
)

object OrcamentoPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun buildOrcamentoPdfFileName(clienteNome: String, numeroOrcamento: String): String {
        val rawFirstName = clienteNome
            .trim()
            .split(Regex("\\s+"))
            .firstOrNull()
            .orEmpty()
        val normalizedFirstName = Normalizer.normalize(rawFirstName, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]"), "")
            .ifBlank { "cliente" }
        val safeNum = numeroOrcamento
            .trim()
            .replace(Regex("[^A-Za-z0-9-]"), "")
            .ifBlank { "0" }
        return "orcamento_${normalizedFirstName}_${safeNum}.pdf"
    }

    fun generate(
        context: Context,
        orcamento: Orcamento,
        cliente: Cliente,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        template: OrcamentoPdfTemplate = OrcamentoPdfTemplate.EXECUTIVO_AZUL,
        includeSignatures: Boolean = true,
        includeLogo: Boolean = true,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null,
        companyLogoUrlOverride: String? = null,
        companyLogoLocalPathOverride: String? = null,
        documentTitleOverride: String? = null
    ): File? = generateInternal(
        context = context,
        orcamento = orcamento,
        cliente = cliente,
        equipamento = equipamento,
        ambiente = ambiente,
        template = template,
        includeSignatures = includeSignatures,
        includeLogo = includeLogo,
        isPreview = false,
        companyNameOverride = companyNameOverride,
        companyCnpjOverride = companyCnpjOverride,
        companyPhoneOverride = companyPhoneOverride,
        companyEmailOverride = companyEmailOverride,
        companySloganOverride = companySloganOverride,
        companyLogoUrlOverride = companyLogoUrlOverride,
        companyLogoLocalPathOverride = companyLogoLocalPathOverride,
        documentTitleOverride = documentTitleOverride
    )

    private fun generateInternal(
        context: Context,
        orcamento: Orcamento,
        cliente: Cliente,
        equipamento: Equipamento?,
        ambiente: Ambiente?,
        template: OrcamentoPdfTemplate,
        includeSignatures: Boolean,
        includeLogo: Boolean,
        isPreview: Boolean,
        companyNameOverride: String?,
        companyCnpjOverride: String?,
        companyPhoneOverride: String?,
        companyEmailOverride: String?,
        companySloganOverride: String?,
        companyLogoUrlOverride: String?,
        companyLogoLocalPathOverride: String?,
        documentTitleOverride: String?
    ): File? {
        var logoBitmap: Bitmap? = null
        return try {
            val data = compileData(
                context = context,
                orcamento = orcamento,
                cliente = cliente,
                equipamento = equipamento,
                ambiente = ambiente,
                includeLogo = includeLogo,
                companyNameOverride = companyNameOverride,
                companyCnpjOverride = companyCnpjOverride,
                companyPhoneOverride = companyPhoneOverride,
                companyEmailOverride = companyEmailOverride,
                companySloganOverride = companySloganOverride,
                companyLogoUrlOverride = companyLogoUrlOverride,
                companyLogoLocalPathOverride = companyLogoLocalPathOverride,
                documentTitleOverride = documentTitleOverride
            )
            logoBitmap = data.companyLogoBitmap
            val (_, totalPages) = render(context, data, template, includeSignatures, isPreview, totalPages = null)
            val (file, _) = render(context, data, template, includeSignatures, isPreview, totalPages = totalPages)
            file
        } catch (e: Exception) {
            Log.e("OrcamentoPdfGenerator", "Erro ao gerar PDF de proposta (${template.id})", e)
            null
        } finally {
            try {
                if (logoBitmap != null && !logoBitmap.isRecycled) {
                    logoBitmap.recycle()
                }
            } catch (_: Exception) {}
        }
    }

    /**
     * Renderiza a primeira página real do PDF gerado em Bitmap para pré-visualização fiel no seletor.
     */
    fun renderPreviewBitmap(
        context: Context,
        orcamento: Orcamento,
        cliente: Cliente,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        template: OrcamentoPdfTemplate,
        includeSignatures: Boolean = true,
        includeLogo: Boolean = true,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null,
        companyLogoUrlOverride: String? = null,
        companyLogoLocalPathOverride: String? = null,
        documentTitleOverride: String? = null,
        targetWidthPx: Int = 720
    ): Bitmap? {
        return try {
            val pdfFile = generateInternal(
                context = context,
                orcamento = orcamento,
                cliente = cliente,
                equipamento = equipamento,
                ambiente = ambiente,
                template = template,
                includeSignatures = includeSignatures,
                includeLogo = includeLogo,
                isPreview = true,
                companyNameOverride = companyNameOverride,
                companyCnpjOverride = companyCnpjOverride,
                companyPhoneOverride = companyPhoneOverride,
                companyEmailOverride = companyEmailOverride,
                companySloganOverride = companySloganOverride,
                companyLogoUrlOverride = companyLogoUrlOverride,
                companyLogoLocalPathOverride = companyLogoLocalPathOverride,
                documentTitleOverride = documentTitleOverride
            ) ?: return null

            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val width = targetWidthPx.coerceIn(360, 1400)
                        val height = (width * (page.height.toFloat() / page.width.toFloat())).toInt()
                            .coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("OrcamentoPdfGenerator", "Erro ao renderizar prévia do PDF (${template.id})", e)
            null
        }
    }

    private fun compileData(
        context: Context,
        orcamento: Orcamento,
        cliente: Cliente,
        equipamento: Equipamento?,
        ambiente: Ambiente?,
        includeLogo: Boolean,
        companyNameOverride: String?,
        companyCnpjOverride: String?,
        companyPhoneOverride: String?,
        companyEmailOverride: String?,
        companySloganOverride: String?,
        companyLogoUrlOverride: String?,
        companyLogoLocalPathOverride: String?,
        documentTitleOverride: String?
    ): OrcamentoCompiledData {
        val prefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = (companyNameOverride?.takeIf { it.isNotBlank() }
            ?: prefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() }
            ?: "Ar Control Climatização").trim()
        val companyCnpj = (companyCnpjOverride ?: prefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (companyPhoneOverride ?: prefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (companyEmailOverride ?: prefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (companySloganOverride ?: prefs.getString("company_slogan", "") ?: "").trim()
        val documentTitle = (documentTitleOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: prefs.getString("company_budget_title", "")?.trim()?.takeIf { it.isNotBlank() }
            ?: com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE)
        val companyPrimaryColor = ReportUtils.getCompanyPrimaryColor(context)

        val brLocale = Locale.forLanguageTag("pt-BR")
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", brLocale)
        val dateLongFmt = SimpleDateFormat("d 'de' MMMM 'de' yyyy", brLocale)
        val emissionDate = Date(orcamento.dataCriacao)
        val emissionDateStr = dateFmt.format(emissionDate)
        val emissionDateLongStr = dateLongFmt.format(emissionDate)

        val dias = orcamento.validadeDias.coerceAtLeast(1)
        val validadeLabel = if (dias == 1) "1 dia" else "$dias dias"

        // Apenas campos preenchidos do cliente (sem traços ou "Não informado")
        val clientFields = buildList {
            cliente.nome.trim().takeIf { it.isNotBlank() }?.let { add("Cliente" to it) }
            cliente.documento.trim().takeIf { it.isNotBlank() }?.let { add("CPF/CNPJ" to it) }
            cliente.telefone.trim().takeIf { it.isNotBlank() }?.let { add("Telefone" to it) }
            cliente.email.trim().takeIf { it.isNotBlank() }?.let { add("E-mail" to it) }
            cliente.endereco.trim().takeIf { it.isNotBlank() }?.let { add("Endereço" to it) }
        }

        // Apenas campos preenchidos de equipamento e ambiente
        val equipFields = buildList {
            equipamento?.tag?.trim()?.takeIf { it.isNotBlank() }?.let { add("TAG" to it) }
            val marcaMod = listOfNotNull(
                equipamento?.marca?.trim()?.takeIf { it.isNotBlank() },
                equipamento?.modelo?.trim()?.takeIf { it.isNotBlank() }
            ).joinToString(" / ")
            if (marcaMod.isNotBlank()) add("Marca/Modelo" to marcaMod)
            equipamento?.capacidadeBtu?.takeIf { it > 0 }?.let { add("Capacidade" to "$it BTU/h") }
            equipamento?.fluidoRefrigerante?.trim()?.takeIf { it.isNotBlank() }?.let { add("Fluido Refrigerante" to it) }
            ambiente?.nome?.trim()?.takeIf { it.isNotBlank() }?.let { add("Ambiente" to it) }
        }

        val itemsList = if (orcamento.itensSerialized.isBlank()) {
            emptyList()
        } else {
            orcamento.itensSerialized.split("|").mapNotNull { raw ->
                val parts = raw.split(";")
                if (parts.size == 3) {
                    val desc = parts[0].trim()
                    val qty = parts[1].toIntOrNull() ?: 1
                    val price = parts[2].toDoubleOrNull() ?: 0.0
                    Triple(desc, qty, price)
                } else null
            }
        }

        val servicos = itemsList.filter { it.first.contains("[Srv]") }
        val pecas = itemsList.filter { it.first.contains("[Pç]") }
        val outros = itemsList.filter { !it.first.contains("[Srv]") && !it.first.contains("[Pç]") }

        val subtotalServicos = servicos.sumOf { it.second * it.third }
        val subtotalPecas = pecas.sumOf { it.second * it.third }
        val subtotalOutros = outros.sumOf { it.second * it.third }
        val subtotalBruto = subtotalServicos + subtotalPecas + subtotalOutros

        val observacoesVisiveis = OrcamentoAvulsoHelper.getVisibleObservacoes(orcamento).trim()
        val companyLogoBitmap = if (includeLogo) {
            loadCompanyLogoBitmap(
                context = context,
                prefs = prefs,
                localPathOverride = companyLogoLocalPathOverride,
                urlOverride = companyLogoUrlOverride
            )
        } else null

        return OrcamentoCompiledData(
            orcamento = orcamento,
            cliente = cliente,
            equipamento = equipamento,
            ambiente = ambiente,
            companyName = companyName,
            companyCnpj = companyCnpj,
            companyPhone = companyPhone,
            companyEmail = companyEmail,
            companySlogan = companySlogan,
            companyPrimaryColor = companyPrimaryColor,
            emissionDateStr = emissionDateStr,
            emissionDateLongStr = emissionDateLongStr,
            validadeLabel = validadeLabel,
            clientFields = clientFields,
            equipFields = equipFields,
            servicos = servicos,
            pecas = pecas,
            outros = outros,
            subtotalServicos = subtotalServicos,
            subtotalPecas = subtotalPecas,
            subtotalOutros = subtotalOutros,
            subtotalBruto = subtotalBruto,
            observacoesVisiveis = observacoesVisiveis,
            companyLogoBitmap = companyLogoBitmap,
            documentTitle = documentTitle
        )
    }

    private fun loadCompanyLogoBitmap(
        context: Context,
        prefs: android.content.SharedPreferences,
        localPathOverride: String?,
        urlOverride: String?
    ): Bitmap? {
        return try {
            val localPath = (localPathOverride?.takeIf { it.isNotBlank() }
                ?: prefs.getString("company_logo_local_path", "") ?: "").trim()
            val logoUrl = (urlOverride?.takeIf { it.isNotBlank() }
                ?: prefs.getString("company_logo_url", "") ?: "").trim()

            var decoded: Bitmap? = if (localPath.isNotBlank()) {
                val f = File(localPath)
                if (f.exists() && f.length() > 0L) BitmapFactory.decodeFile(f.absolutePath) else null
            } else null

            if (decoded == null && logoUrl.isNotBlank()) {
                val dir = File(context.filesDir, "company_logos")
                if (!dir.exists()) dir.mkdirs()
                val cacheFile = File(dir, "pdf_logo_cache.png")
                val cachedUrl = prefs.getString("pdf_logo_cache_url", "") ?: ""
                if (cachedUrl != logoUrl || !cacheFile.exists() || cacheFile.length() == 0L) {
                    val conn = (URL(logoUrl).openConnection() as? HttpURLConnection)?.apply {
                        connectTimeout = 4000
                        readTimeout = 4000
                        instanceFollowRedirects = true
                    }
                    if (conn != null) {
                        try {
                            if (conn.responseCode in 200..299) {
                                conn.inputStream.use { input ->
                                    FileOutputStream(cacheFile).use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                prefs.edit().putString("pdf_logo_cache_url", logoUrl).apply()
                            }
                        } finally {
                            conn.disconnect()
                        }
                    }
                }
                if (cacheFile.exists() && cacheFile.length() > 0L) {
                    decoded = BitmapFactory.decodeFile(cacheFile.absolutePath)
                }
            }

            if (decoded == null) return null
            val longest = maxOf(decoded.width, decoded.height)
            if (longest > 512) {
                val sc = 512f / longest.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * sc).roundToInt().coerceAtLeast(1),
                    (decoded.height * sc).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== decoded && !decoded.isRecycled) decoded.recycle()
                scaled
            } else {
                decoded
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun analyzeLogoDarknessAndTransparency(bitmap: Bitmap): Pair<Boolean, Boolean> {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val stepX = (w / 24).coerceAtLeast(1)
        val stepY = (h / 24).coerceAtLeast(1)
        var hasTransparent = false
        var lumSum = 0f
        var opaqueCount = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val c = bitmap.getPixel(x, y)
                val a = (c ushr 24) and 0xFF
                if (a < 200) {
                    hasTransparent = true
                } else {
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    lumSum += lum
                    opaqueCount++
                }
                x += stepX
            }
            y += stepY
        }
        val avgLum = if (opaqueCount > 0) lumSum / opaqueCount else 0.5f
        return hasTransparent to (avgLum < 0.45f)
    }

    /**
     * Desenha a logomarca (quadrada ou retangular) mantendo a proporção exata dentro de maxW x maxH
     * e retorna a largura total ocupada no cabeçalho.
     */
    private fun drawCompanyLogoInHeader(
        canvas: Canvas,
        bitmap: Bitmap,
        left: Float,
        top: Float,
        maxW: Float,
        maxH: Float,
        isDarkHeaderBackground: Boolean,
        fillPaint: Paint
    ): Float {
        val (hasTransparent, isDarkLogo) = if (isDarkHeaderBackground) {
            analyzeLogoDarknessAndTransparency(bitmap)
        } else {
            false to false
        }
        val needsBackdrop = isDarkHeaderBackground && hasTransparent && isDarkLogo
        val pad = if (needsBackdrop) 4f else 0f

        val availW = (maxW - pad * 2f).coerceAtLeast(8f)
        val availH = (maxH - pad * 2f).coerceAtLeast(8f)
        val scale = min(availW / bitmap.width.toFloat().coerceAtLeast(1f), availH / bitmap.height.toFloat().coerceAtLeast(1f))
        val drawW = (bitmap.width * scale).coerceAtLeast(8f)
        val drawH = (bitmap.height * scale).coerceAtLeast(8f)

        val slotW = drawW + pad * 2f
        val slotH = drawH + pad * 2f
        val slotTop = top + (maxH - slotH) / 2f

        if (needsBackdrop) {
            val prevColor = fillPaint.color
            fillPaint.color = Color.argb(242, 255, 255, 255)
            canvas.drawRoundRect(RectF(left, slotTop, left + slotW, slotTop + slotH), 6f, 6f, fillPaint)
            fillPaint.color = prevColor
        }

        val dst = RectF(left + pad, slotTop + pad, left + pad + drawW, slotTop + pad + drawH)
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, null, dst, bmpPaint)
        return slotW
    }

    /**
     * Desenha 1 ou 2 linhas de texto centralizadas verticalmente em torno de [centerY]
     * para alinhamento óptico ao centro da logomarca no cabeçalho.
     */
    private fun drawVerticallyCenteredHeaderText(
        canvas: Canvas,
        textPaint: Paint,
        x: Float,
        centerY: Float,
        maxW: Float,
        primaryText: String,
        primarySize: Float,
        primaryColor: Int,
        primaryTypeface: Typeface,
        secondaryText: String? = null,
        secondarySize: Float = 8f,
        secondaryColor: Int = primaryColor,
        secondaryTypeface: Typeface = PdfTypography.regular,
        lineGap: Float = 2.5f
    ) {
        PdfTypography.applyStyle(textPaint, primarySize, primaryColor, primaryTypeface, Paint.Align.LEFT)
        val fm1 = textPaint.fontMetrics
        val cap1 = -fm1.ascent * 0.78f
        val bot1 = fm1.descent * 0.5f

        val cleanSecondary = secondaryText?.trim()?.takeIf { it.isNotBlank() }
        if (cleanSecondary == null) {
            val y1 = centerY + (cap1 - bot1) / 2f
            canvas.drawText(PmocCompletoPdfGenerator.clipText(primaryText, maxW, textPaint), x, y1, textPaint)
        } else {
            val clippedPrimary = PmocCompletoPdfGenerator.clipText(primaryText, maxW, textPaint)
            PdfTypography.applyStyle(textPaint, secondarySize, secondaryColor, secondaryTypeface, Paint.Align.LEFT)
            val fm2 = textPaint.fontMetrics
            val bot2 = fm2.descent * 0.5f
            val clippedSecondary = PmocCompletoPdfGenerator.clipText(cleanSecondary, maxW, textPaint)

            val baselineStep = fm1.descent + lineGap - fm2.ascent
            val y1 = centerY - (-cap1 + baselineStep + bot2) / 2f
            val y2 = y1 + baselineStep

            PdfTypography.applyStyle(textPaint, primarySize, primaryColor, primaryTypeface, Paint.Align.LEFT)
            canvas.drawText(clippedPrimary, x, y1, textPaint)

            PdfTypography.applyStyle(textPaint, secondarySize, secondaryColor, secondaryTypeface, Paint.Align.LEFT)
            canvas.drawText(clippedSecondary, x, y2, textPaint)
        }
    }

    private fun paletteFor(template: OrcamentoPdfTemplate, companyPrimary: Int): TemplatePalette {
        val companyDark = darken(companyPrimary, 0.74f)
        val companySoft = blendWithWhite(companyPrimary, 0.90f)
        val companyBorder = blendWithWhite(companyPrimary, 0.72f)
        return when (template) {
            OrcamentoPdfTemplate.EXECUTIVO_AZUL -> TemplatePalette(
                primary = companyPrimary,
                primaryDark = companyDark,
                accent = companyPrimary,
                surfaceSoft = companySoft,
                surfaceAltRow = Color.parseColor("#F8FAFC"),
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                subtle = Color.parseColor("#94A3B8"),
                border = Color.parseColor("#E2E8F0"),
                tableHeaderBg = companyPrimary,
                tableHeaderText = Color.WHITE,
                totalBg = companyPrimary,
                totalText = Color.WHITE,
                totalAmountColor = Color.WHITE
            )
            OrcamentoPdfTemplate.MINIMALISTA -> TemplatePalette(
                primary = Color.parseColor("#0F172A"),
                primaryDark = Color.parseColor("#0F172A"),
                accent = companyPrimary,
                surfaceSoft = Color.parseColor("#F8FAFC"),
                surfaceAltRow = Color.WHITE,
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                subtle = Color.parseColor("#94A3B8"),
                border = Color.parseColor("#E2E8F0"),
                tableHeaderBg = Color.parseColor("#F8FAFC"),
                tableHeaderText = Color.parseColor("#475569"),
                totalBg = Color.WHITE,
                totalText = Color.parseColor("#0F172A"),
                totalAmountColor = Color.parseColor("#0F172A")
            )
            OrcamentoPdfTemplate.EXECUTIVO_BRIZZA -> TemplatePalette(
                primary = Color.parseColor("#0F172A"),
                primaryDark = Color.parseColor("#0B1120"),
                accent = Color.parseColor("#0284C7"),
                surfaceSoft = Color.parseColor("#F0F9FF"),
                surfaceAltRow = Color.parseColor("#F8FAFC"),
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                subtle = Color.parseColor("#94A3B8"),
                border = Color.parseColor("#BAE6FD"),
                tableHeaderBg = Color.parseColor("#0F172A"),
                tableHeaderText = Color.WHITE,
                totalBg = Color.parseColor("#0F172A"),
                totalText = Color.parseColor("#E2E8F0"),
                totalAmountColor = Color.parseColor("#38BDF8")
            )
            OrcamentoPdfTemplate.TIMBRADO_EMPRESA -> TemplatePalette(
                primary = companyPrimary,
                primaryDark = companyDark,
                accent = companySoft,
                surfaceSoft = companySoft,
                surfaceAltRow = Color.parseColor("#F8FAFC"),
                ink = Color.parseColor("#1E293B"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                subtle = Color.parseColor("#94A3B8"),
                border = companyBorder,
                tableHeaderBg = companyPrimary,
                tableHeaderText = Color.WHITE,
                totalBg = companyPrimary,
                totalText = Color.WHITE,
                totalAmountColor = Color.WHITE
            )
            OrcamentoPdfTemplate.CORPORATIVO_SPLIT -> TemplatePalette(
                primary = Color.parseColor("#1E3A5F"),
                primaryDark = Color.parseColor("#152944"),
                accent = Color.parseColor("#3B82F6"),
                surfaceSoft = Color.parseColor("#F1F5F9"),
                surfaceAltRow = Color.parseColor("#F8FAFC"),
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                subtle = Color.parseColor("#94A3B8"),
                border = Color.parseColor("#CBD5E1"),
                tableHeaderBg = Color.parseColor("#1E3A5F"),
                tableHeaderText = Color.WHITE,
                totalBg = Color.parseColor("#1E3A5F"),
                totalText = Color.WHITE,
                totalAmountColor = Color.WHITE
            )
            OrcamentoPdfTemplate.CARTAO_MODERNO -> TemplatePalette(
                primary = Color.parseColor("#67449B"),
                primaryDark = Color.parseColor("#4F327A"),
                accent = Color.parseColor("#7C56B3"),
                surfaceSoft = Color.parseColor("#EAECEF"),
                surfaceAltRow = Color.WHITE,
                ink = Color.parseColor("#1F2937"),
                body = Color.parseColor("#4B5563"),
                muted = Color.parseColor("#6B7280"),
                subtle = Color.parseColor("#9CA3AF"),
                border = Color.parseColor("#E5E7EB"),
                tableHeaderBg = Color.WHITE,
                tableHeaderText = Color.parseColor("#4B5563"),
                totalBg = Color.parseColor("#67449B"),
                totalText = Color.WHITE,
                totalAmountColor = Color.parseColor("#67449B")
            )
        }
    }

    /**
     * Rodapé padronizado e idêntico para todos os 6 modelos:
     * Linha 1: Nome da empresa
     * Linha 2: Data da emissão: XX/XX/XXXX • Emitido com Brizza
     * Direita: Página X de Y
     */
    private fun drawUnifiedFooter(
        canvas: Canvas,
        textPaint: Paint,
        strokePaint: Paint,
        data: OrcamentoCompiledData,
        pal: TemplatePalette,
        leftX: Float,
        rightX: Float,
        currentPage: Int,
        totalPages: Int?,
        drawTopDivider: Boolean,
        doubleDividerColor: Int? = null,
        dividerColor: Int = pal.border
    ) {
        if (totalPages == null) return
        val lineY = 797f
        if (doubleDividerColor != null) {
            strokePaint.color = doubleDividerColor
            strokePaint.strokeWidth = 1.3f
            canvas.drawLine(leftX, lineY, rightX, lineY, strokePaint)
            strokePaint.color = darken(doubleDividerColor, 0.78f)
            strokePaint.strokeWidth = 0.7f
            canvas.drawLine(leftX, lineY + 3.2f, rightX, lineY + 3.2f, strokePaint)
        } else if (drawTopDivider) {
            strokePaint.color = dividerColor
            strokePaint.strokeWidth = 0.75f
            canvas.drawLine(leftX, lineY, rightX, lineY, strokePaint)
        }

        val maxLeftW = (rightX - leftX) - 96f
        PdfTypography.applyStyle(textPaint, 8.1f, pal.ink, PdfTypography.semiBold, Paint.Align.LEFT)
        canvas.drawText(
            PmocCompletoPdfGenerator.clipText(data.companyName, maxLeftW, textPaint),
            leftX,
            813f,
            textPaint
        )

        PdfTypography.applyStyle(textPaint, 7.5f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
        canvas.drawText(
            "Data da emissão: ${data.emissionDateStr} • Emitido com Brizza",
            leftX,
            825f,
            textPaint
        )

        PdfTypography.applyStyle(textPaint, 7.7f, pal.muted, PdfTypography.medium, Paint.Align.RIGHT)
        canvas.drawText("Página $currentPage de $totalPages", rightX, 819f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
    }

    private fun render(
        context: Context,
        data: OrcamentoCompiledData,
        template: OrcamentoPdfTemplate,
        includeSignatures: Boolean,
        isPreview: Boolean,
        totalPages: Int?
    ): Pair<File?, Int> {
        return when (template) {
            OrcamentoPdfTemplate.TIMBRADO_EMPRESA -> renderTimbradoImage1(context, data, includeSignatures, isPreview, totalPages)
            OrcamentoPdfTemplate.CARTAO_MODERNO -> renderCartaoModernoImage2(context, data, includeSignatures, isPreview, totalPages)
            else -> renderStandardModels(context, data, template, includeSignatures, isPreview, totalPages)
        }
    }

    // =========================================================================
    // MODELO 4: TIMBRADO EMPRESA (Design fiel da Imagem 1 na cor da empresa)
    // =========================================================================
    private fun renderTimbradoImage1(
        context: Context,
        data: OrcamentoCompiledData,
        includeSignatures: Boolean,
        isPreview: Boolean,
        totalPages: Int?
    ): Pair<File?, Int> {
        val pal = paletteFor(OrcamentoPdfTemplate.TIMBRADO_EMPRESA, data.companyPrimaryColor)
        val margin = 30f
        val contentW = PAGE_WIDTH - margin * 2f
        val brCurrency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
        fun fmtMoney(value: Double): String = brCurrency.format(value)

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val textPaint = PdfTypography.createTextPaint()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fun drawFooter(c: Canvas, currentPage: Int) {
            drawUnifiedFooter(
                canvas = c,
                textPaint = textPaint,
                strokePaint = strokePaint,
                data = data,
                pal = pal,
                leftX = margin,
                rightX = PAGE_WIDTH - margin,
                currentPage = currentPage,
                totalPages = totalPages,
                drawTopDivider = true,
                doubleDividerColor = pal.primary
            )
        }

        val docTitleUpper = data.documentTitle.uppercase(Locale.forLanguageTag("pt-BR"))
        var y = 0f

        fun ensureSpace(needed: Float) {
            if (y + needed > 784f) {
                drawFooter(canvas, pageNum)
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas

                fillPaint.color = pal.primary
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 5f, fillPaint)
                fillPaint.color = pal.primaryDark
                canvas.drawRect(0f, 5f, PAGE_WIDTH.toFloat(), 8f, fillPaint)

                PdfTypography.applyStyle(textPaint, 8f, pal.primaryDark, PdfTypography.semiBold, Paint.Align.LEFT)
                val contLeft = listOfNotNull(
                    "$docTitleUpper #${data.orcamento.numeroOrcamento}",
                    data.cliente.nome.trim().takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                canvas.drawText(PmocCompletoPdfGenerator.clipText(contLeft, 360f, textPaint), margin, 25f, textPaint)

                PdfTypography.applyStyle(textPaint, 7.8f, pal.muted, PdfTypography.regular, Paint.Align.RIGHT)
                canvas.drawText("Emissão: ${data.emissionDateStr} • Validade: ${data.validadeLabel}", PAGE_WIDTH - margin, 25f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = Color.parseColor("#E2E8F0")
                strokePaint.strokeWidth = 0.8f
                canvas.drawLine(margin, 33f, PAGE_WIDTH - margin, 33f, strokePaint)
                y = 46f
            }
        }

        // 1. Cabeçalho fiel à Imagem 1
        fillPaint.color = pal.primary
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, fillPaint)
        fillPaint.color = pal.primaryDark
        canvas.drawRect(0f, 6f, PAGE_WIDTH.toFloat(), 9.5f, fillPaint)

        val logoLeft = 34f
        val logoTop = 24f
        val logoSize = 40f
        val logoBmp = data.companyLogoBitmap
        val textX: Float = if (logoBmp != null) {
            val drawnW = drawCompanyLogoInHeader(
                canvas = canvas,
                bitmap = logoBmp,
                left = logoLeft,
                top = logoTop,
                maxW = 86f,
                maxH = 42f,
                isDarkHeaderBackground = false,
                fillPaint = fillPaint
            )
            logoLeft + drawnW + 12f
        } else {
            val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
            fillPaint.color = pal.primary
            canvas.drawRoundRect(logoRect, 9f, 9f, fillPaint)
            strokePaint.color = pal.primaryDark
            strokePaint.strokeWidth = 1.2f
            canvas.drawRoundRect(logoRect, 9f, 9f, strokePaint)

            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 2f
            strokePaint.strokeCap = Paint.Cap.ROUND
            val cx = logoRect.centerX()
            val cy = logoRect.centerY()
            canvas.drawLine(cx, logoTop + 8f, cx, logoTop + logoSize - 8f, strokePaint)
            canvas.drawLine(logoLeft + 8f, cy, logoLeft + logoSize - 8f, cy, strokePaint)
            canvas.drawLine(logoLeft + 11.5f, logoTop + 11.5f, logoLeft + logoSize - 11.5f, logoTop + logoSize - 11.5f, strokePaint)
            canvas.drawLine(logoLeft + logoSize - 11.5f, logoTop + 11.5f, logoLeft + 11.5f, logoTop + logoSize - 11.5f, strokePaint)
            strokePaint.strokeCap = Paint.Cap.BUTT
            logoRect.right + 12f
        }
        val rightColBoundX = PAGE_WIDTH - margin - 132f
        val leftHeaderMaxW = (rightColBoundX - textX).coerceAtLeast(160f)

        PdfTypography.applyStyle(textPaint, 14f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
        canvas.drawText(PmocCompletoPdfGenerator.clipText(data.companyName.uppercase(Locale.ROOT), leftHeaderMaxW, textPaint), textX, logoTop + 15f, textPaint)

        val fullContact = listOfNotNull(
            data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
            data.companyPhone.takeIf { it.isNotBlank() }?.let { "Contato: $it" },
            data.companyEmail.takeIf { it.isNotBlank() }?.let { "Email: $it" }
        ).joinToString(" • ")

        if (data.companySlogan.isNotBlank()) {
            PdfTypography.applyStyle(textPaint, 8.2f, pal.primaryDark, PdfTypography.semiBold, Paint.Align.LEFT)
            canvas.drawText(PmocCompletoPdfGenerator.clipText(data.companySlogan.uppercase(Locale.ROOT), leftHeaderMaxW, textPaint), textX, logoTop + 28f, textPaint)
            if (fullContact.isNotBlank()) {
                PdfTypography.applyStyle(textPaint, 7.4f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
                canvas.drawText(PmocCompletoPdfGenerator.clipText(fullContact, leftHeaderMaxW + 12f, textPaint), textX, logoTop + 40f, textPaint)
            }
        } else if (fullContact.isNotBlank()) {
            PdfTypography.applyStyle(textPaint, 7.6f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
            canvas.drawText(PmocCompletoPdfGenerator.clipText(fullContact, leftHeaderMaxW + 12f, textPaint), textX, logoTop + 30f, textPaint)
        }

        // Direita: Título do documento + #Número + Emissão + Validade
        PdfTypography.applyStyle(textPaint, 9.2f, pal.primary, PdfTypography.bold, Paint.Align.RIGHT)
        canvas.drawText(PmocCompletoPdfGenerator.clipText(docTitleUpper, 155f, textPaint), PAGE_WIDTH - margin, logoTop + 13f, textPaint)

        PdfTypography.applyStyle(textPaint, 13.5f, Color.parseColor("#0F172A"), PdfTypography.bold, Paint.Align.RIGHT)
        canvas.drawText("#${data.orcamento.numeroOrcamento}", PAGE_WIDTH - margin, logoTop + 29f, textPaint)

        PdfTypography.applyStyle(textPaint, 7.5f, pal.muted, PdfTypography.regular, Paint.Align.RIGHT)
        canvas.drawText("Emissão: ${data.emissionDateStr}", PAGE_WIDTH - margin, logoTop + 41f, textPaint)
        PdfTypography.applyStyle(textPaint, 7.5f, pal.primaryDark, PdfTypography.medium, Paint.Align.RIGHT)
        canvas.drawText("Validade: ${data.validadeLabel}", PAGE_WIDTH - margin, logoTop + 52f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        strokePaint.color = Color.parseColor("#E2E8F0")
        strokePaint.strokeWidth = 0.9f
        canvas.drawLine(margin, 88f, PAGE_WIDTH - margin, 88f, strokePaint)
        y = 102f

        // Helper para cards dinâmicos de 2 colunas (somente campos preenchidos)
        fun drawDynamicInfoCard(
            title: String,
            fields: List<Pair<String, String>>,
            bgColor: Int,
            borderColor: Int
        ) {
            if (fields.isEmpty()) return
            val fullWidthFields = fields.filter { it.first == "Endereço" }
            val gridFields = fields.filter { it.first != "Endereço" }
            val gridRows = (gridFields.size + 1) / 2
            val cardH = 28f + gridRows * 15f + fullWidthFields.size * 15f + 8f
            ensureSpace(cardH + 12f)

            val rect = RectF(margin, y, PAGE_WIDTH - margin, y + cardH)
            fillPaint.color = bgColor
            canvas.drawRect(rect, fillPaint)
            strokePaint.color = borderColor
            strokePaint.strokeWidth = 0.75f
            canvas.drawRect(rect, strokePaint)
            fillPaint.color = pal.primary
            canvas.drawRect(margin, y, margin + 4.5f, y + cardH, fillPaint)

            val col1X = margin + 14f
            val col2X = margin + contentW * 0.51f
            val col1MaxW = col2X - col1X - 10f
            val col2MaxW = PAGE_WIDTH - margin - col2X - 10f

            PdfTypography.applyStyle(textPaint, 8.5f, pal.primaryDark, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText(title, col1X, y + 17f, textPaint)

            fun drawKv(x: Float, rowY: Float, lbl: String, value: String, boldVal: Boolean, maxW: Float) {
                PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                val prefix = "$lbl: "
                val lblW = textPaint.measureText(prefix)
                canvas.drawText(prefix, x, rowY, textPaint)
                PdfTypography.applyStyle(
                    textPaint,
                    8.3f,
                    pal.ink,
                    if (boldVal) PdfTypography.semiBold else PdfTypography.regular,
                    Paint.Align.LEFT
                )
                canvas.drawText(
                    PmocCompletoPdfGenerator.clipText(value, (maxW - lblW).coerceAtLeast(40f), textPaint),
                    x + lblW,
                    rowY,
                    textPaint
                )
            }

            var rowY = y + 33f
            var i = 0
            while (i < gridFields.size) {
                val left = gridFields[i]
                drawKv(col1X, rowY, left.first, left.second, left.first in setOf("Cliente", "TAG", "Ambiente"), col1MaxW)
                if (i + 1 < gridFields.size) {
                    val right = gridFields[i + 1]
                    drawKv(col2X, rowY, right.first, right.second, right.first in setOf("Marca/Modelo", "Ambiente"), col2MaxW)
                }
                rowY += 15f
                i += 2
            }
            fullWidthFields.forEach { (lbl, value) ->
                drawKv(col1X, rowY, lbl, value, false, contentW - 24f)
                rowY += 15f
            }

            y += cardH + 12f
        }

        // 2. Card Destinatário (somente campos preenchidos)
        drawDynamicInfoCard(
            title = "DESTINATÁRIO (DADOS DO CLIENTE)",
            fields = data.clientFields,
            bgColor = Color.WHITE,
            borderColor = pal.primary
        )

        // 3. Card Equipamento e Ambiente (somente se houver algum campo preenchido)
        drawDynamicInfoCard(
            title = "EQUIPAMENTO E AMBIENTE",
            fields = data.equipFields,
            bgColor = Color.parseColor("#F8FAFC"),
            borderColor = Color.parseColor("#CBD5E1")
        )

        // 4. Tabelas por Categoria
        val qtyColX = PAGE_WIDTH - margin - 178f
        val unitColX = PAGE_WIDTH - margin - 92f
        val totalColX = PAGE_WIDTH - margin - 10f

        fun drawCategoryTable(title: String, items: List<Triple<String, Int, Double>>, subtotal: Double) {
            if (items.isEmpty()) return
            ensureSpace(64f)

            val catRect = RectF(margin, y, PAGE_WIDTH - margin, y + 20f)
            fillPaint.color = pal.surfaceSoft
            canvas.drawRoundRect(catRect, 5f, 5f, fillPaint)
            PdfTypography.applyStyle(textPaint, 8.5f, pal.primaryDark, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText(title.uppercase(Locale.ROOT), margin + 10f, y + 13.3f, textPaint)
            y += 24f

            val thH = 21f
            val thRect = RectF(margin, y, PAGE_WIDTH - margin, y + thH)
            fillPaint.color = pal.primary
            canvas.drawRoundRect(thRect, 5f, 5f, fillPaint)

            PdfTypography.applyStyle(textPaint, 8.1f, Color.WHITE, PdfTypography.semiBold, Paint.Align.LEFT)
            canvas.drawText("Descrição do Item", margin + 10f, y + 13.8f, textPaint)
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Qtd", qtyColX, y + 13.8f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Unitário", unitColX, y + 13.8f, textPaint)
            canvas.drawText("Total", totalColX, y + 13.8f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += thH + 2f

            val descMaxW = (qtyColX - 24f) - (margin + 10f)
            items.forEachIndexed { idx, item ->
                val cleanName = cleanItemLabel(item.first)
                PdfTypography.applyStyle(textPaint, 8.4f, pal.ink, PdfTypography.regular, Paint.Align.LEFT)
                val lines = PmocCompletoPdfGenerator.wrapText(cleanName, descMaxW, textPaint)
                val rowH = maxOf(22f, lines.size * 12f + 9f)
                ensureSpace(rowH + 4f)

                if (idx % 2 == 1) {
                    fillPaint.color = Color.parseColor("#FAFCFF")
                    canvas.drawRect(margin, y, PAGE_WIDTH - margin, y + rowH, fillPaint)
                }

                val centerY = y + rowH / 2f + 2.8f
                var ly = y + 13.8f
                lines.forEach { ln ->
                    canvas.drawText(ln, margin + 10f, ly, textPaint)
                    ly += 12f
                }

                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("${item.second}", qtyColX, centerY, textPaint)
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(fmtMoney(item.third), unitColX, centerY, textPaint)
                PdfTypography.applyStyle(textPaint, 8.4f, pal.ink, PdfTypography.medium, Paint.Align.RIGHT)
                canvas.drawText(fmtMoney(item.second * item.third), totalColX, centerY, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = Color.parseColor("#F1F5F9")
                strokePaint.strokeWidth = 0.6f
                canvas.drawLine(margin, y + rowH, PAGE_WIDTH - margin, y + rowH, strokePaint)
                y += rowH
            }

            ensureSpace(24f)
            y += 5f
            PdfTypography.applyStyle(textPaint, 8.4f, pal.primaryDark, PdfTypography.semiBold, Paint.Align.RIGHT)
            canvas.drawText("Subtotal da Categoria:", unitColX - 18f, y + 11f, textPaint)
            PdfTypography.applyStyle(textPaint, 8.5f, pal.primaryDark, PdfTypography.bold, Paint.Align.RIGHT)
            canvas.drawText(fmtMoney(subtotal), totalColX, y + 11f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += 22f
        }

        if (data.servicos.isEmpty() && data.pecas.isEmpty() && data.outros.isEmpty()) {
            ensureSpace(26f)
            PdfTypography.applyStyle(textPaint, 8.5f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
            canvas.drawText("Nenhum serviço ou peça adicionado a esta proposta.", margin + 6f, y + 12f, textPaint)
            y += 24f
        } else {
            drawCategoryTable("Serviços de Mão de Obra", data.servicos, data.subtotalServicos)
            drawCategoryTable("Peças e Materiais Aplicados", data.pecas, data.subtotalPecas)
            drawCategoryTable("Outros Serviços e Taxas", data.outros, data.subtotalOutros)
        }

        // 5. Card Resumo Financeiro da Proposta (somente linhas aplicáveis)
        val summaryItems = buildList {
            if (data.subtotalServicos > 0.0) add(Triple("Subtotal de Serviços:", fmtMoney(data.subtotalServicos), pal.ink))
            if (data.subtotalPecas > 0.0) add(Triple("Subtotal de Peças:", fmtMoney(data.subtotalPecas), pal.ink))
            if (data.subtotalOutros > 0.0) add(Triple("Outros Itens:", fmtMoney(data.subtotalOutros), pal.ink))
            if (data.orcamento.desconto > 0.0) add(Triple("Desconto Aplicado:", "- ${fmtMoney(data.orcamento.desconto)}", Color.parseColor("#DC2626")))
        }
        val summaryRows = (summaryItems.size + 1) / 2
        val summaryBodyH = if (summaryRows == 0) 26f else 28f + summaryRows * 15f + 6f
        val barH = 26f
        val summaryH = summaryBodyH + barH
        ensureSpace(summaryH + 16f)

        val sumRect = RectF(margin, y, PAGE_WIDTH - margin, y + summaryH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(sumRect, 8f, 8f, fillPaint)
        strokePaint.color = pal.primary
        strokePaint.strokeWidth = 1.15f
        canvas.drawRoundRect(sumRect, 8f, 8f, strokePaint)

        PdfTypography.applyStyle(textPaint, 8.5f, pal.primaryDark, PdfTypography.bold, Paint.Align.LEFT)
        canvas.drawText("RESUMO FINANCEIRO DA PROPOSTA", margin + 14f, y + 16f, textPaint)

        val leftValX = margin + 178f
        val rightLblX = margin + contentW * 0.49f
        val rightValX = margin + contentW * 0.84f

        var sy = y + 32f
        var si = 0
        while (si < summaryItems.size) {
            val (lLbl, lVal, lCol) = summaryItems[si]
            PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
            canvas.drawText(lLbl, margin + 14f, sy, textPaint)
            PdfTypography.applyStyle(textPaint, 8.3f, lCol, PdfTypography.semiBold, Paint.Align.RIGHT)
            canvas.drawText(lVal, leftValX, sy, textPaint)

            if (si + 1 < summaryItems.size) {
                val (rLbl, rVal, rCol) = summaryItems[si + 1]
                PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                canvas.drawText(rLbl, rightLblX, sy, textPaint)
                PdfTypography.applyStyle(textPaint, 8.3f, rCol, PdfTypography.semiBold, Paint.Align.RIGHT)
                canvas.drawText(rVal, rightValX, sy, textPaint)
            }
            textPaint.textAlign = Paint.Align.LEFT
            sy += 15f
            si += 2
        }

        val barTop = y + summaryBodyH
        val barRect = RectF(margin, barTop, PAGE_WIDTH - margin, y + summaryH)
        fillPaint.color = pal.primary
        canvas.drawRoundRect(barRect, 8f, 8f, fillPaint)
        canvas.drawRect(margin, barTop, PAGE_WIDTH - margin, barTop + 8f, fillPaint)

        PdfTypography.applyStyle(textPaint, 9.1f, Color.WHITE, PdfTypography.bold, Paint.Align.LEFT)
        canvas.drawText("VALOR TOTAL DA PROPOSTA:", margin + 14f, barTop + 16.8f, textPaint)

        PdfTypography.applyStyle(textPaint, 10.8f, Color.WHITE, PdfTypography.bold, Paint.Align.RIGHT)
        canvas.drawText(fmtMoney(data.orcamento.valorTotal), PAGE_WIDTH - margin - 14f, barTop + 17.2f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
        y += summaryH + 16f

        // 6. Observações (quando houver)
        if (data.observacoesVisiveis.isNotBlank()) {
            PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
            val obsLines = PmocCompletoPdfGenerator.wrapText(data.observacoesVisiveis, contentW - 22f, textPaint)
            val obsH = obsLines.size * 12f + 26f
            ensureSpace(obsH + 12f)

            val obsRect = RectF(margin, y, PAGE_WIDTH - margin, y + obsH)
            fillPaint.color = Color.parseColor("#F8FAFC")
            canvas.drawRoundRect(obsRect, 6f, 6f, fillPaint)
            strokePaint.color = Color.parseColor("#CBD5E1")
            strokePaint.strokeWidth = 0.75f
            canvas.drawRoundRect(obsRect, 6f, 6f, strokePaint)

            PdfTypography.applyStyle(textPaint, 8.2f, pal.primaryDark, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText("OBSERVAÇÕES E CONDIÇÕES", margin + 11f, y + 15f, textPaint)

            PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
            var oy = y + 29f
            obsLines.forEach { ln ->
                canvas.drawText(ln, margin + 11f, oy, textPaint)
                oy += 12f
            }
            y += obsH + 16f
        }

        // 7. Assinaturas
        if (includeSignatures) {
            ensureSpace(64f)
            y += 18f
            val sigGap = 62f
            val sigW = (contentW - sigGap - 24f) / 2f
            val startSigX = margin + 12f
            listOf("Assinatura do Técnico", "Assinatura do Cliente").forEachIndexed { idx, label ->
                val sx = startSigX + idx * (sigW + sigGap)
                strokePaint.color = Color.parseColor("#CBD5E1")
                strokePaint.strokeWidth = 0.85f
                canvas.drawLine(sx, y + 18f, sx + sigW, y + 18f, strokePaint)

                PdfTypography.applyStyle(textPaint, 8f, pal.body, PdfTypography.regular, Paint.Align.CENTER)
                canvas.drawText(label, sx + sigW / 2f, y + 31f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
            }
        }

        drawFooter(canvas, pageNum)
        pdfDocument.finishPage(page)

        return saveDocument(context, pdfDocument, data, OrcamentoPdfTemplate.TIMBRADO_EMPRESA, isPreview, totalPages, pageNum)
    }

    // =========================================================================
    // MODELO 6: CARTÃO MODERNO (Design fiel da Imagem 2 — topo roxo + folha branca)
    // =========================================================================
    private fun renderCartaoModernoImage2(
        context: Context,
        data: OrcamentoCompiledData,
        includeSignatures: Boolean,
        isPreview: Boolean,
        totalPages: Int?
    ): Pair<File?, Int> {
        val pal = paletteFor(OrcamentoPdfTemplate.CARTAO_MODERNO, data.companyPrimaryColor)
        val sheetLeft = 26f
        val sheetRight = PAGE_WIDTH - 26f
        val sheetBottom = 790f
        val innerMargin = 54f
        val innerRight = PAGE_WIDTH - 54f
        val innerW = innerRight - innerMargin
        val brCurrency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
        fun fmtMoney(value: Double): String = brCurrency.format(value)

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val textPaint = PdfTypography.createTextPaint()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fun drawPageChrome(c: Canvas, isFirstPage: Boolean) {
            fillPaint.color = pal.surfaceSoft
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)

            if (isFirstPage) {
                fillPaint.color = pal.primary
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 124f, fillPaint)

                val logoTop = 28f
                val logoMaxH = 38f
                val logoCenterY = logoTop + logoMaxH / 2f
                val logoBmp = data.companyLogoBitmap
                val leftTextX: Float = if (logoBmp != null) {
                    val drawnW = drawCompanyLogoInHeader(
                        canvas = c,
                        bitmap = logoBmp,
                        left = innerMargin,
                        top = logoTop,
                        maxW = 74f,
                        maxH = logoMaxH,
                        isDarkHeaderBackground = true,
                        fillPaint = fillPaint
                    )
                    innerMargin + drawnW + 12f
                } else {
                    innerMargin
                }
                val maxTitleW = (innerRight - 196f - leftTextX).coerceAtLeast(135f)
                val titleSize = if (logoBmp != null) 16.5f else 19.5f

                drawVerticallyCenteredHeaderText(
                    canvas = c,
                    textPaint = textPaint,
                    x = leftTextX,
                    centerY = logoCenterY,
                    maxW = maxTitleW,
                    primaryText = data.documentTitle,
                    primarySize = titleSize,
                    primaryColor = Color.WHITE,
                    primaryTypeface = PdfTypography.bold,
                    secondaryText = "nº ${data.orcamento.numeroOrcamento} • Validade: ${data.validadeLabel}",
                    secondarySize = 9.2f,
                    secondaryColor = Color.parseColor("#E9DDFB"),
                    secondaryTypeface = PdfTypography.regular,
                    lineGap = 2.5f
                )

                val rightItems = buildList {
                    if (data.companyPhone.isNotBlank()) add(data.companyPhone to "T")
                    if (data.companyEmail.isNotBlank()) add(data.companyEmail to "@")
                    val extra = data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ $it" }
                        ?: data.companySlogan.takeIf { it.isNotBlank() }
                    if (!extra.isNullOrBlank()) add(extra to "•")
                }

                PdfTypography.applyStyle(textPaint, 10f, Color.WHITE, PdfTypography.bold, Paint.Align.RIGHT)
                c.drawText(PmocCompletoPdfGenerator.clipText(data.companyName, 210f, textPaint), innerRight, 34f, textPaint)

                var contactY = 49f
                rightItems.take(3).forEach { (txt, sym) ->
                    val badgeCx = innerRight - 5.5f
                    val badgeCy = contactY - 3f
                    fillPaint.color = Color.WHITE
                    c.drawCircle(badgeCx, badgeCy, 5.2f, fillPaint)
                    PdfTypography.applyStyle(textPaint, 6.4f, pal.primary, PdfTypography.bold, Paint.Align.CENTER)
                    c.drawText(sym, badgeCx, badgeCy + 2.2f, textPaint)

                    PdfTypography.applyStyle(textPaint, 7.9f, Color.parseColor("#F3ECFC"), PdfTypography.regular, Paint.Align.RIGHT)
                    c.drawText(PmocCompletoPdfGenerator.clipText(txt, 195f, textPaint), innerRight - 15f, contactY, textPaint)
                    contactY += 13.5f
                }
                textPaint.textAlign = Paint.Align.LEFT

                val sheetRect = RectF(sheetLeft, 94f, sheetRight, sheetBottom)
                fillPaint.color = Color.WHITE
                c.drawRoundRect(sheetRect, 14f, 14f, fillPaint)
                strokePaint.color = Color.parseColor("#E0E3EA")
                strokePaint.strokeWidth = 0.7f
                c.drawRoundRect(sheetRect, 14f, 14f, strokePaint)
            } else {
                fillPaint.color = pal.primary
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 10f, fillPaint)

                val sheetRect = RectF(sheetLeft, 24f, sheetRight, sheetBottom)
                fillPaint.color = Color.WHITE
                c.drawRoundRect(sheetRect, 14f, 14f, fillPaint)
                strokePaint.color = Color.parseColor("#E0E3EA")
                strokePaint.strokeWidth = 0.7f
                c.drawRoundRect(sheetRect, 14f, 14f, strokePaint)

                PdfTypography.applyStyle(textPaint, 8.3f, pal.primary, PdfTypography.semiBold, Paint.Align.LEFT)
                val contLeft = listOfNotNull(
                    "${data.documentTitle} nº ${data.orcamento.numeroOrcamento}",
                    data.cliente.nome.trim().takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                c.drawText(PmocCompletoPdfGenerator.clipText(contLeft, 330f, textPaint), innerMargin, 48f, textPaint)

                PdfTypography.applyStyle(textPaint, 8f, pal.muted, PdfTypography.regular, Paint.Align.RIGHT)
                c.drawText("Emissão: ${data.emissionDateStr} • Validade: ${data.validadeLabel}", innerRight, 48f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = pal.border
                strokePaint.strokeWidth = 0.7f
                c.drawLine(innerMargin, 56f, innerRight, 56f, strokePaint)
            }
        }

        fun drawFooter(c: Canvas, currentPage: Int) {
            drawUnifiedFooter(
                canvas = c,
                textPaint = textPaint,
                strokePaint = strokePaint,
                data = data,
                pal = pal,
                leftX = sheetLeft + 4f,
                rightX = sheetRight - 4f,
                currentPage = currentPage,
                totalPages = totalPages,
                drawTopDivider = false
            )
        }

        drawPageChrome(canvas, isFirstPage = true)
        var y = 128f

        fun ensureSpace(needed: Float) {
            if (y + needed > sheetBottom - 18f) {
                drawFooter(canvas, pageNum)
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawPageChrome(canvas, isFirstPage = false)
                y = 72f
            }
        }

        // 1. Bloco "A/C:" (somente campos preenchidos) e Equipamento à direita (se preenchido)
        val hasEquip = data.equipFields.isNotEmpty()
        val leftMaxW = if (hasEquip) innerW * 0.52f else innerW

        var ly = y
        if (data.clientFields.isNotEmpty()) {
            PdfTypography.applyStyle(textPaint, 10.5f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText("A/C:", innerMargin, ly, textPaint)
            ly += 16f

            data.clientFields.forEach { (lbl, value) ->
                when (lbl) {
                    "Cliente" -> {
                        PdfTypography.applyStyle(textPaint, 9.6f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
                        canvas.drawText(PmocCompletoPdfGenerator.clipText(value, leftMaxW, textPaint), innerMargin, ly, textPaint)
                        ly += 14f
                    }
                    "Endereço" -> {
                        PdfTypography.applyStyle(textPaint, 8.5f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                        val addrLines = PmocCompletoPdfGenerator.wrapText(value, leftMaxW, textPaint).take(2)
                        addrLines.forEach { ln ->
                            canvas.drawText(ln, innerMargin, ly, textPaint)
                            ly += 12.5f
                        }
                    }
                    else -> {
                        PdfTypography.applyStyle(textPaint, 8.5f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                        val txt = if (lbl == "CPF/CNPJ") "CPF/CNPJ: $value" else value
                        canvas.drawText(PmocCompletoPdfGenerator.clipText(txt, leftMaxW, textPaint), innerMargin, ly, textPaint)
                        ly += 13f
                    }
                }
            }
        }

        var ry = y
        if (hasEquip) {
            val rx = innerMargin + innerW * 0.56f
            val rMaxW = innerRight - rx
            PdfTypography.applyStyle(textPaint, 9.8f, pal.primary, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText("Equipamento:", rx, ry, textPaint)
            ry += 16f

            data.equipFields.forEachIndexed { idx, (lbl, value) ->
                PdfTypography.applyStyle(
                    textPaint,
                    if (idx == 0) 9.1f else 8.4f,
                    if (idx == 0) pal.ink else pal.body,
                    if (idx == 0) PdfTypography.semiBold else PdfTypography.regular,
                    Paint.Align.LEFT
                )
                canvas.drawText(PmocCompletoPdfGenerator.clipText("$lbl: $value", rMaxW, textPaint), rx, ry, textPaint)
                ry += 13.5f
            }
        }

        y = maxOf(ly, ry) + 20f

        // 2. Tabela minimalista com linhas horizontais finas
        val qtyColX = innerRight - 175f
        val unitColX = innerRight - 90f
        val subColX = innerRight

        ensureSpace(36f)
        PdfTypography.applyStyle(textPaint, 8.4f, Color.parseColor("#525563"), PdfTypography.semiBold, Paint.Align.LEFT)
        canvas.drawText("Descrição", innerMargin, y, textPaint)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Qtd.", qtyColX, y, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Preço unid.", unitColX, y, textPaint)
        canvas.drawText("Subtotal", subColX, y, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        y += 8f
        strokePaint.color = Color.parseColor("#D4D7DF")
        strokePaint.strokeWidth = 0.9f
        canvas.drawLine(innerMargin, y, innerRight, y, strokePaint)

        val allGroups = listOf(
            "Serviços de Mão de Obra" to data.servicos,
            "Peças e Materiais" to data.pecas,
            "Outros Itens" to data.outros
        ).filter { it.second.isNotEmpty() }

        val descMaxW = (qtyColX - 24f) - innerMargin

        if (allGroups.isEmpty()) {
            y += 22f
            PdfTypography.applyStyle(textPaint, 8.5f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
            canvas.drawText("Nenhum item adicionado a esta proposta.", innerMargin, y, textPaint)
            y += 14f
        } else {
            val showGroupHeader = allGroups.size > 1
            allGroups.forEach { (groupTitle, items) ->
                if (showGroupHeader) {
                    ensureSpace(22f)
                    y += 15f
                    PdfTypography.applyStyle(textPaint, 7.6f, pal.primary, PdfTypography.bold, Paint.Align.LEFT)
                    canvas.drawText(groupTitle.uppercase(Locale.ROOT), innerMargin, y, textPaint)
                    y += 5f
                    strokePaint.color = Color.parseColor("#EDE9FE")
                    strokePaint.strokeWidth = 0.7f
                    canvas.drawLine(innerMargin, y, innerRight, y, strokePaint)
                }

                items.forEach { item ->
                    val cleanName = cleanItemLabel(item.first)
                    PdfTypography.applyStyle(textPaint, 8.6f, pal.ink, PdfTypography.regular, Paint.Align.LEFT)
                    val lines = PmocCompletoPdfGenerator.wrapText(cleanName, descMaxW, textPaint)
                    val rowH = maxOf(26f, lines.size * 12f + 12f)
                    ensureSpace(rowH + 4f)

                    val centerY = y + rowH / 2f + 3f
                    var textY = y + 16f
                    lines.forEach { ln ->
                        canvas.drawText(ln, innerMargin, textY, textPaint)
                        textY += 12f
                    }

                    PdfTypography.applyStyle(textPaint, 8.6f, pal.body, PdfTypography.regular, Paint.Align.CENTER)
                    canvas.drawText("${item.second}", qtyColX, centerY, textPaint)

                    textPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(fmtMoney(item.third), unitColX, centerY, textPaint)
                    PdfTypography.applyStyle(textPaint, 8.6f, pal.ink, PdfTypography.semiBold, Paint.Align.RIGHT)
                    canvas.drawText(fmtMoney(item.second * item.third), subColX, centerY, textPaint)
                    textPaint.textAlign = Paint.Align.LEFT

                    y += rowH
                    strokePaint.color = Color.parseColor("#E5E7EB")
                    strokePaint.strokeWidth = 0.65f
                    canvas.drawLine(innerMargin, y, innerRight, y, strokePaint)
                }
            }
        }

        // 3. Linha de Total alinhada à direita
        val totalStartX = innerRight - 210f
        ensureSpace(70f)
        if (data.orcamento.desconto > 0.0) {
            y += 18f
            PdfTypography.applyStyle(textPaint, 8.4f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
            canvas.drawText("Subtotal:", totalStartX, y, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(fmtMoney(data.subtotalBruto), innerRight, y, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += 15f
            PdfTypography.applyStyle(textPaint, 8.4f, Color.parseColor("#DC2626"), PdfTypography.medium, Paint.Align.LEFT)
            canvas.drawText("Desconto:", totalStartX, y, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("- ${fmtMoney(data.orcamento.desconto)}", innerRight, y, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }

        y += 22f
        PdfTypography.applyStyle(textPaint, 9.5f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
        canvas.drawText("Total:", totalStartX, y, textPaint)

        PdfTypography.applyStyle(textPaint, 12.5f, pal.primary, PdfTypography.bold, Paint.Align.RIGHT)
        canvas.drawText(fmtMoney(data.orcamento.valorTotal), innerRight, y + 1f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        y += 8f
        strokePaint.color = Color.parseColor("#D4D7DF")
        strokePaint.strokeWidth = 0.9f
        canvas.drawLine(totalStartX, y, innerRight, y, strokePaint)
        y += 28f

        // 4. Rodapé interno de condições e validade (omite observações se estiver em branco)
        val colGap = 24f
        val halfW = (innerW - colGap) / 2f
        val hasObs = data.observacoesVisiveis.isNotBlank()
        val rightInfo = "Este documento tem validade de ${data.validadeLabel} a partir da data de emissão."

        PdfTypography.applyStyle(textPaint, 8.4f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
        val leftLines = if (hasObs) PmocCompletoPdfGenerator.wrapText(data.observacoesVisiveis, halfW, textPaint) else emptyList()
        val rightLines = PmocCompletoPdfGenerator.wrapText(rightInfo, if (hasObs) halfW else innerW, textPaint)
        val blockH = maxOf(leftLines.size, rightLines.size) * 12.5f + 22f
        ensureSpace(blockH + if (includeSignatures) 92f else 36f)

        if (hasObs) {
            PdfTypography.applyStyle(textPaint, 9.5f, pal.primary, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText("Condições e Observações:", innerMargin, y, textPaint)
            canvas.drawText("Validade da Proposta", innerMargin + halfW + colGap, y, textPaint)

            PdfTypography.applyStyle(textPaint, 8.4f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
            var lInfoY = y + 16f
            leftLines.forEach { ln ->
                canvas.drawText(ln, innerMargin, lInfoY, textPaint)
                lInfoY += 12.5f
            }
            var rInfoY = y + 16f
            rightLines.forEach { ln ->
                canvas.drawText(ln, innerMargin + halfW + colGap, rInfoY, textPaint)
                rInfoY += 12.5f
            }
            y = maxOf(lInfoY, rInfoY) + 20f
        } else {
            PdfTypography.applyStyle(textPaint, 9.5f, pal.primary, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText("Validade da Proposta", innerMargin, y, textPaint)

            PdfTypography.applyStyle(textPaint, 8.4f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
            var rInfoY = y + 16f
            rightLines.forEach { ln ->
                canvas.drawText(ln, innerMargin, rInfoY, textPaint)
                rInfoY += 12.5f
            }
            y = rInfoY + 20f
        }

        // 5. Data por extenso
        PdfTypography.applyStyle(textPaint, 8.6f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
        canvas.drawText("Emitido em ${data.emissionDateLongStr}", innerMargin, y, textPaint)
        y += 38f

        // 6. Assinatura à esquerda no rodapé do cartão
        if (includeSignatures) {
            strokePaint.color = Color.parseColor("#CBD5E1")
            strokePaint.strokeWidth = 0.85f
            canvas.drawLine(innerMargin, y, innerMargin + 175f, y, strokePaint)

            PdfTypography.applyStyle(textPaint, 8.7f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText(PmocCompletoPdfGenerator.clipText(data.companyName, 200f, textPaint), innerMargin, y + 13f, textPaint)

            PdfTypography.applyStyle(textPaint, 8f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
            canvas.drawText("Comercial", innerMargin, y + 25f, textPaint)
        }

        drawFooter(canvas, pageNum)
        pdfDocument.finishPage(page)

        return saveDocument(context, pdfDocument, data, OrcamentoPdfTemplate.CARTAO_MODERNO, isPreview, totalPages, pageNum)
    }

    // =========================================================================
    // MODELOS 1, 2, 3 E 5 (Executivo Clássico, Minimalista, Executivo Brizza, Corporativo Split)
    // =========================================================================
    private fun renderStandardModels(
        context: Context,
        data: OrcamentoCompiledData,
        template: OrcamentoPdfTemplate,
        includeSignatures: Boolean,
        isPreview: Boolean,
        totalPages: Int?
    ): Pair<File?, Int> {
        val pal = paletteFor(template, data.companyPrimaryColor)
        val margin = if (template == OrcamentoPdfTemplate.MINIMALISTA) 34f else 28f
        val contentW = PAGE_WIDTH - margin * 2f
        val brCurrency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
        fun fmtMoney(value: Double): String = brCurrency.format(value)

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val textPaint = PdfTypography.createTextPaint()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fun drawFooter(c: Canvas, currentPage: Int) {
            drawUnifiedFooter(
                canvas = c,
                textPaint = textPaint,
                strokePaint = strokePaint,
                data = data,
                pal = pal,
                leftX = margin,
                rightX = PAGE_WIDTH - margin,
                currentPage = currentPage,
                totalPages = totalPages,
                drawTopDivider = true,
                dividerColor = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.border
            )
        }

        val docTitleUpper = data.documentTitle.uppercase(Locale.forLanguageTag("pt-BR"))
        var y = 0f

        fun ensureSpace(needed: Float) {
            if (y + needed > 784f) {
                drawFooter(canvas, pageNum)
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas

                fillPaint.shader = null
                fillPaint.color = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.primary
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 3f, fillPaint)

                PdfTypography.applyStyle(textPaint, 7.9f, pal.muted, PdfTypography.semiBold, Paint.Align.LEFT)
                val contLeft = listOfNotNull(
                    "$docTitleUpper #${data.orcamento.numeroOrcamento}",
                    data.cliente.nome.trim().takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                canvas.drawText(PmocCompletoPdfGenerator.clipText(contLeft, 340f, textPaint), margin, 24f, textPaint)

                PdfTypography.applyStyle(textPaint, 7.8f, pal.muted, PdfTypography.regular, Paint.Align.RIGHT)
                canvas.drawText("Emissão: ${data.emissionDateStr} • Validade: ${data.validadeLabel}", PAGE_WIDTH - margin, 24f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = pal.border
                strokePaint.strokeWidth = 0.7f
                canvas.drawLine(margin, 32f, PAGE_WIDTH - margin, 32f, strokePaint)
                y = 46f
            }
        }

        val contactLine = listOfNotNull(
            data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
            data.companyPhone.takeIf { it.isNotBlank() },
            data.companyEmail.takeIf { it.isNotBlank() }
        ).joinToString(" • ")

        // ==================== 1. CABEÇALHO EXCLUSIVO POR MODELO ====================
        when (template) {
            // MODELO 1: Cabeçalho branco + faixa na cor da empresa + validade (SEM container KPI)
            OrcamentoPdfTemplate.EXECUTIVO_AZUL -> {
                val headerH = 108f
                fillPaint.color = Color.WHITE
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerH, fillPaint)

                fillPaint.color = pal.primary
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 4f, fillPaint)
                canvas.drawRect(0f, headerH - 4f, PAGE_WIDTH.toFloat(), headerH, fillPaint)

                val logoTop = 20f
                val logoMaxH = 42f
                val logoCenterY = logoTop + logoMaxH / 2f
                val logoBmp = data.companyLogoBitmap
                val tx: Float = if (logoBmp != null) {
                    val drawnW = drawCompanyLogoInHeader(
                        canvas = canvas,
                        bitmap = logoBmp,
                        left = margin,
                        top = logoTop,
                        maxW = 84f,
                        maxH = logoMaxH,
                        isDarkHeaderBackground = false,
                        fillPaint = fillPaint
                    )
                    margin + drawnW + 12f
                } else {
                    val monoRect = RectF(margin, logoTop, margin + 42f, logoTop + logoMaxH)
                    fillPaint.color = pal.primary
                    canvas.drawRoundRect(monoRect, 11f, 11f, fillPaint)
                    PdfTypography.applyStyle(textPaint, 18f, Color.WHITE, PdfTypography.bold, Paint.Align.CENTER)
                    canvas.drawText(data.companyName.take(1).uppercase(Locale.ROOT), monoRect.centerX(), 47.5f, textPaint)
                    textPaint.textAlign = Paint.Align.LEFT
                    monoRect.right + 12f
                }
                val maxLeftW = (PAGE_WIDTH - margin - 168f - tx).coerceAtLeast(155f)

                drawVerticallyCenteredHeaderText(
                    canvas = canvas,
                    textPaint = textPaint,
                    x = tx,
                    centerY = logoCenterY,
                    maxW = maxLeftW,
                    primaryText = data.companyName,
                    primarySize = 15f,
                    primaryColor = pal.ink,
                    primaryTypeface = PdfTypography.bold,
                    secondaryText = data.companySlogan,
                    secondarySize = 8.2f,
                    secondaryColor = pal.muted,
                    secondaryTypeface = PdfTypography.regular,
                    lineGap = 2.5f
                )
                if (contactLine.isNotBlank()) {
                    PdfTypography.applyStyle(textPaint, 7.7f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
                    canvas.drawText(PmocCompletoPdfGenerator.clipText(contactLine, 355f, textPaint), margin, 86f, textPaint)
                }

                val box = RectF(PAGE_WIDTH - margin - 158f, 16f, PAGE_WIDTH - margin, 92f)
                fillPaint.color = pal.surfaceSoft
                canvas.drawRoundRect(box, 10f, 10f, fillPaint)
                strokePaint.color = blendWithWhite(pal.primary, 0.55f)
                strokePaint.strokeWidth = 0.9f
                canvas.drawRoundRect(box, 10f, 10f, strokePaint)

                PdfTypography.applyStyle(textPaint, 7.2f, pal.primary, PdfTypography.bold, Paint.Align.CENTER, 0.02f)
                canvas.drawText(PmocCompletoPdfGenerator.clipText(docTitleUpper, box.width() - 12f, textPaint), box.centerX(), 31f, textPaint)

                PdfTypography.applyStyle(textPaint, 15f, pal.ink, PdfTypography.bold, Paint.Align.CENTER)
                canvas.drawText("#${data.orcamento.numeroOrcamento}", box.centerX(), 50f, textPaint)

                PdfTypography.applyStyle(textPaint, 7.7f, pal.muted, PdfTypography.regular, Paint.Align.CENTER)
                canvas.drawText("Emissão: ${data.emissionDateStr}", box.centerX(), 66f, textPaint)
                PdfTypography.applyStyle(textPaint, 7.7f, pal.primaryDark, PdfTypography.medium, Paint.Align.CENTER)
                canvas.drawText("Validade: ${data.validadeLabel}", box.centerX(), 79f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y = headerH + 16f
            }

            // MODELO 2: Minimalista (título acima do número do orçamento à direita, removido de cima da logo)
            OrcamentoPdfTemplate.MINIMALISTA -> {
                fillPaint.color = pal.accent
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 3.5f, fillPaint)

                val logoTop = 20f
                val logoMaxH = 42f
                val logoCenterY = logoTop + logoMaxH / 2f
                val logoBmp = data.companyLogoBitmap
                val tx: Float = if (logoBmp != null) {
                    val drawnW = drawCompanyLogoInHeader(
                        canvas = canvas,
                        bitmap = logoBmp,
                        left = margin,
                        top = logoTop,
                        maxW = 80f,
                        maxH = logoMaxH,
                        isDarkHeaderBackground = false,
                        fillPaint = fillPaint
                    )
                    margin + drawnW + 12f
                } else {
                    margin
                }
                val maxLeftW = (PAGE_WIDTH - margin - 185f - tx).coerceAtLeast(155f)

                drawVerticallyCenteredHeaderText(
                    canvas = canvas,
                    textPaint = textPaint,
                    x = tx,
                    centerY = logoCenterY,
                    maxW = maxLeftW,
                    primaryText = data.companyName,
                    primarySize = 16f,
                    primaryColor = pal.ink,
                    primaryTypeface = PdfTypography.bold,
                    secondaryText = data.companySlogan,
                    secondarySize = 8.2f,
                    secondaryColor = pal.muted,
                    secondaryTypeface = PdfTypography.regular,
                    lineGap = 2.5f
                )

                // Direita: título escolhido acima do número do orçamento
                PdfTypography.applyStyle(textPaint, 7.5f, pal.accent, PdfTypography.bold, Paint.Align.RIGHT, 0.03f)
                canvas.drawText(
                    PmocCompletoPdfGenerator.clipText(docTitleUpper, 178f, textPaint),
                    PAGE_WIDTH - margin,
                    26f,
                    textPaint
                )

                PdfTypography.applyStyle(textPaint, 15.5f, pal.ink, PdfTypography.bold, Paint.Align.RIGHT)
                canvas.drawText("#${data.orcamento.numeroOrcamento}", PAGE_WIDTH - margin, 44f, textPaint)

                PdfTypography.applyStyle(textPaint, 7.8f, pal.muted, PdfTypography.regular, Paint.Align.RIGHT)
                canvas.drawText(
                    "Emissão: ${data.emissionDateStr} • Validade: ${data.validadeLabel}",
                    PAGE_WIDTH - margin,
                    58f,
                    textPaint
                )
                textPaint.textAlign = Paint.Align.LEFT

                if (contactLine.isNotBlank()) {
                    PdfTypography.applyStyle(textPaint, 7.7f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
                    canvas.drawText(PmocCompletoPdfGenerator.clipText(contactLine, contentW, textPaint), margin, 77f, textPaint)
                    y = 86f
                } else {
                    y = 74f
                }

                strokePaint.color = pal.ink
                strokePaint.strokeWidth = 1.2f
                canvas.drawLine(margin, y, PAGE_WIDTH - margin, y, strokePaint)
                y += 18f
            }

            // MODELO 3: Executivo Brizza (grafite escuro + azul Brizza + validade em dias)
            OrcamentoPdfTemplate.EXECUTIVO_BRIZZA -> {
                val headerH = 114f
                fillPaint.color = pal.primary
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerH, fillPaint)

                fillPaint.color = pal.accent
                canvas.drawRect(0f, headerH - 3.5f, PAGE_WIDTH.toFloat(), headerH, fillPaint)
                strokePaint.color = Color.argb(135, 56, 189, 248)
                strokePaint.strokeWidth = 0.7f
                canvas.drawLine(margin, headerH - 9f, PAGE_WIDTH - margin, headerH - 9f, strokePaint)

                val logoTop = 21f
                val logoMaxH = 42f
                val logoCenterY = logoTop + logoMaxH / 2f
                val logoBmp = data.companyLogoBitmap
                val tx: Float = if (logoBmp != null) {
                    val drawnW = drawCompanyLogoInHeader(
                        canvas = canvas,
                        bitmap = logoBmp,
                        left = margin,
                        top = logoTop,
                        maxW = 84f,
                        maxH = logoMaxH,
                        isDarkHeaderBackground = true,
                        fillPaint = fillPaint
                    )
                    margin + drawnW + 12f
                } else {
                    margin
                }
                val maxLeftW = (PAGE_WIDTH - margin - 168f - tx).coerceAtLeast(160f)

                drawVerticallyCenteredHeaderText(
                    canvas = canvas,
                    textPaint = textPaint,
                    x = tx,
                    centerY = logoCenterY,
                    maxW = maxLeftW,
                    primaryText = data.companyName,
                    primarySize = 16.5f,
                    primaryColor = Color.WHITE,
                    primaryTypeface = PdfTypography.bold,
                    secondaryText = data.companySlogan,
                    secondarySize = 8.2f,
                    secondaryColor = Color.parseColor("#CBD5E1"),
                    secondaryTypeface = PdfTypography.regular,
                    lineGap = 2.5f
                )
                if (contactLine.isNotBlank()) {
                    PdfTypography.applyStyle(textPaint, 7.8f, Color.parseColor("#94A3B8"), PdfTypography.regular, Paint.Align.LEFT)
                    canvas.drawText(PmocCompletoPdfGenerator.clipText(contactLine, 355f, textPaint), margin, 86f, textPaint)
                }

                val brizzaBox = RectF(PAGE_WIDTH - margin - 158f, 16f, PAGE_WIDTH - margin, 94f)
                strokePaint.color = Color.parseColor("#38BDF8")
                strokePaint.strokeWidth = 1.1f
                canvas.drawRoundRect(brizzaBox, 7f, 7f, strokePaint)

                PdfTypography.applyStyle(textPaint, 7.2f, Color.parseColor("#38BDF8"), PdfTypography.bold, Paint.Align.CENTER, 0.02f)
                canvas.drawText(PmocCompletoPdfGenerator.clipText(docTitleUpper, brizzaBox.width() - 12f, textPaint), brizzaBox.centerX(), 31f, textPaint)

                PdfTypography.applyStyle(textPaint, 15f, Color.WHITE, PdfTypography.bold, Paint.Align.CENTER)
                canvas.drawText("#${data.orcamento.numeroOrcamento}", brizzaBox.centerX(), 50f, textPaint)

                PdfTypography.applyStyle(textPaint, 7.7f, Color.parseColor("#CBD5E1"), PdfTypography.regular, Paint.Align.CENTER)
                canvas.drawText("Emissão: ${data.emissionDateStr}", brizzaBox.centerX(), 66f, textPaint)
                PdfTypography.applyStyle(textPaint, 7.7f, Color.parseColor("#38BDF8"), PdfTypography.medium, Paint.Align.CENTER)
                canvas.drawText("Validade: ${data.validadeLabel}", brizzaBox.centerX(), 80f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y = headerH + 16f
            }

            // MODELO 5: Corporativo Split (sem status, com Validade: X dias)
            OrcamentoPdfTemplate.CORPORATIVO_SPLIT -> {
                val headH = 104f
                val splitX = margin + contentW * 0.63f

                fillPaint.color = pal.primary
                canvas.drawRect(0f, 0f, splitX, headH, fillPaint)

                fillPaint.color = pal.surfaceSoft
                canvas.drawRect(splitX, 0f, PAGE_WIDTH.toFloat(), headH, fillPaint)

                fillPaint.color = pal.accent
                canvas.drawRect(splitX - 2f, 0f, splitX + 1.5f, headH, fillPaint)

                strokePaint.color = pal.border
                strokePaint.strokeWidth = 0.9f
                canvas.drawLine(0f, headH, PAGE_WIDTH.toFloat(), headH, strokePaint)

                val logoTop = 20f
                val logoMaxH = 38f
                val logoCenterY = logoTop + logoMaxH / 2f
                val logoBmp = data.companyLogoBitmap
                val tx: Float = if (logoBmp != null) {
                    val drawnW = drawCompanyLogoInHeader(
                        canvas = canvas,
                        bitmap = logoBmp,
                        left = margin,
                        top = logoTop,
                        maxW = 74f,
                        maxH = logoMaxH,
                        isDarkHeaderBackground = true,
                        fillPaint = fillPaint
                    )
                    margin + drawnW + 11f
                } else {
                    margin
                }
                val maxLeftW = (splitX - tx - 14f).coerceAtLeast(150f)

                drawVerticallyCenteredHeaderText(
                    canvas = canvas,
                    textPaint = textPaint,
                    x = tx,
                    centerY = logoCenterY,
                    maxW = maxLeftW,
                    primaryText = data.companyName,
                    primarySize = 15f,
                    primaryColor = Color.WHITE,
                    primaryTypeface = PdfTypography.bold,
                    secondaryText = data.companySlogan,
                    secondarySize = 8f,
                    secondaryColor = Color.parseColor("#CBD5E1"),
                    secondaryTypeface = PdfTypography.regular,
                    lineGap = 2.5f
                )
                if (contactLine.isNotBlank()) {
                    PdfTypography.applyStyle(textPaint, 7.6f, Color.parseColor("#E2E8F0"), PdfTypography.regular, Paint.Align.LEFT)
                    canvas.drawText(PmocCompletoPdfGenerator.clipText(contactLine, splitX - margin - 16f, textPaint), margin, 83f, textPaint)
                }

                val rx = splitX + 16f
                PdfTypography.applyStyle(textPaint, 7.2f, pal.muted, PdfTypography.bold, Paint.Align.LEFT, 0.02f)
                canvas.drawText(PmocCompletoPdfGenerator.clipText(docTitleUpper, (PAGE_WIDTH - margin - rx).coerceAtLeast(110f), textPaint), rx, 26f, textPaint)

                PdfTypography.applyStyle(textPaint, 15.5f, pal.primary, PdfTypography.bold, Paint.Align.LEFT)
                canvas.drawText("#${data.orcamento.numeroOrcamento}", rx, 47f, textPaint)

                PdfTypography.applyStyle(textPaint, 8.2f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                canvas.drawText("Emissão: ${data.emissionDateStr}", rx, 66f, textPaint)
                PdfTypography.applyStyle(textPaint, 8.2f, pal.primary, PdfTypography.medium, Paint.Align.LEFT)
                canvas.drawText("Validade: ${data.validadeLabel}", rx, 81f, textPaint)

                y = headH + 16f
            }

            else -> Unit
        }

        // Helper para títulos de seção distintos por template
        fun drawSectionHeader(title: String, rightMeta: String? = null) {
            ensureSpace(32f)
            when (template) {
                OrcamentoPdfTemplate.MINIMALISTA -> {
                    PdfTypography.applyStyle(textPaint, 9.8f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
                    canvas.drawText(title.uppercase(Locale.ROOT), margin, y + 10.5f, textPaint)

                    if (!rightMeta.isNullOrBlank()) {
                        PdfTypography.applyStyle(textPaint, 7.8f, pal.muted, PdfTypography.regular, Paint.Align.RIGHT)
                        canvas.drawText(rightMeta, PAGE_WIDTH - margin, y + 10f, textPaint)
                        textPaint.textAlign = Paint.Align.LEFT
                    }

                    strokePaint.color = pal.border
                    strokePaint.strokeWidth = 0.8f
                    canvas.drawLine(margin, y + 16f, PAGE_WIDTH - margin, y + 16f, strokePaint)
                    y += 24f
                }

                OrcamentoPdfTemplate.EXECUTIVO_BRIZZA -> {
                    fillPaint.color = pal.accent
                    canvas.drawRect(margin, y + 2f, margin + 3.5f, y + 14f, fillPaint)

                    PdfTypography.applyStyle(textPaint, 9.6f, pal.ink, PdfTypography.bold, Paint.Align.LEFT, 0.02f)
                    canvas.drawText(title.uppercase(Locale.ROOT), margin + 10f, y + 12f, textPaint)

                    if (!rightMeta.isNullOrBlank()) {
                        PdfTypography.applyStyle(textPaint, 8f, pal.accent, PdfTypography.semiBold, Paint.Align.RIGHT)
                        canvas.drawText(rightMeta, PAGE_WIDTH - margin, y + 12f, textPaint)
                        textPaint.textAlign = Paint.Align.LEFT
                    }

                    strokePaint.color = pal.border
                    strokePaint.strokeWidth = 0.8f
                    canvas.drawLine(margin, y + 18f, PAGE_WIDTH - margin, y + 18f, strokePaint)
                    y += 25f
                }

                else -> {
                    val band = RectF(margin, y, PAGE_WIDTH - margin, y + 22f)
                    fillPaint.color = pal.surfaceSoft
                    canvas.drawRoundRect(band, 5f, 5f, fillPaint)
                    fillPaint.color = pal.primary
                    canvas.drawRoundRect(RectF(margin, y, margin + 4f, y + 22f), 2f, 2f, fillPaint)

                    PdfTypography.applyStyle(textPaint, 9.2f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
                    canvas.drawText(title.uppercase(Locale.ROOT), margin + 12f, y + 14.3f, textPaint)

                    if (!rightMeta.isNullOrBlank()) {
                        PdfTypography.applyStyle(textPaint, 7.9f, pal.muted, PdfTypography.semiBold, Paint.Align.RIGHT)
                        canvas.drawText(rightMeta, PAGE_WIDTH - margin - 10f, y + 14.3f, textPaint)
                        textPaint.textAlign = Paint.Align.LEFT
                    }
                    y += 28f
                }
            }
        }

        // ==================== 2. CLIENTE & EQUIPAMENTO (SOMENTE CAMPOS PREENCHIDOS) ====================
        val hasClient = data.clientFields.isNotEmpty()
        val hasEquipOrAmb = data.equipFields.isNotEmpty()

        if (hasClient || hasEquipOrAmb) {
            if (template == OrcamentoPdfTemplate.MINIMALISTA) {
                drawSectionHeader(if (hasEquipOrAmb) "Identificação do Cliente e Equipamento" else "Dados do Cliente")
                val halfW = (contentW - 24f) / 2f
                val rx = margin + halfW + 24f

                fun drawMinimalKv(x: Float, rowY: Float, label: String, value: String, maxW: Float = halfW) {
                    PdfTypography.applyStyle(textPaint, 6.9f, pal.subtle, PdfTypography.semiBold, Paint.Align.LEFT)
                    canvas.drawText(label.uppercase(Locale.ROOT), x, rowY, textPaint)
                    PdfTypography.applyStyle(textPaint, 8.5f, pal.ink, PdfTypography.regular, Paint.Align.LEFT)
                    canvas.drawText(PmocCompletoPdfGenerator.clipText(value, maxW, textPaint), x, rowY + 11.5f, textPaint)
                }

                val startY = y
                if (hasEquipOrAmb) {
                    var ly = startY
                    data.clientFields.forEach { (lbl, value) ->
                        drawMinimalKv(margin, ly, lbl, value, halfW)
                        ly += 24f
                    }
                    var ry = startY
                    data.equipFields.forEach { (lbl, value) ->
                        drawMinimalKv(rx, ry, lbl, value, halfW)
                        ry += 24f
                    }
                    val blockBottom = maxOf(ly, ry)
                    strokePaint.color = pal.border
                    strokePaint.strokeWidth = 0.7f
                    canvas.drawLine(margin + halfW + 12f, startY - 4f, margin + halfW + 12f, blockBottom - 8f, strokePaint)
                    y = blockBottom + 6f
                } else {
                    val fullFields = data.clientFields.filter { it.first == "Endereço" }
                    val gridFields = data.clientFields.filter { it.first != "Endereço" }
                    var cy = startY
                    var idx = 0
                    while (idx < gridFields.size) {
                        drawMinimalKv(margin, cy, gridFields[idx].first, gridFields[idx].second, halfW)
                        if (idx + 1 < gridFields.size) {
                            drawMinimalKv(rx, cy, gridFields[idx + 1].first, gridFields[idx + 1].second, halfW)
                        }
                        cy += 24f
                        idx += 2
                    }
                    fullFields.forEach { (lbl, value) ->
                        drawMinimalKv(margin, cy, lbl, value, contentW)
                        cy += 24f
                    }
                    y = cy + 6f
                }
            } else {
                // Card combinado dinâmico (somente campos preenchidos)
                if (hasEquipOrAmb) {
                    val leftLinesCount = data.clientFields.size
                    val rightLinesCount = data.equipFields.size
                    val rowsCount = maxOf(leftLinesCount, rightLinesCount).coerceAtLeast(1)
                    val cardH = 28f + rowsCount * 15f + 8f
                    ensureSpace(cardH + 14f)

                    val cardRect = RectF(margin, y, PAGE_WIDTH - margin, y + cardH)
                    fillPaint.color = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.surfaceSoft else Color.WHITE
                    canvas.drawRoundRect(cardRect, 9f, 9f, fillPaint)
                    strokePaint.color = pal.border
                    strokePaint.strokeWidth = 0.9f
                    canvas.drawRoundRect(cardRect, 9f, 9f, strokePaint)

                    fillPaint.color = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.primary
                    canvas.drawRoundRect(RectF(margin, y, margin + 4f, y + cardH), 2f, 2f, fillPaint)

                    val midX = margin + contentW * 0.52f
                    strokePaint.color = pal.border
                    strokePaint.strokeWidth = 0.8f
                    canvas.drawLine(midX, y + 10f, midX, y + cardH - 10f, strokePaint)

                    val lx = margin + 14f
                    val maxLeftW = midX - lx - 10f
                    val headerAccent = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.primary
                    PdfTypography.applyStyle(textPaint, 7.4f, headerAccent, PdfTypography.bold, Paint.Align.LEFT)
                    canvas.drawText("DESTINATÁRIO / CLIENTE", lx, y + 17f, textPaint)

                    var ly = y + 32f
                    data.clientFields.forEach { (lbl, value) ->
                        if (lbl == "Cliente") {
                            PdfTypography.applyStyle(textPaint, 9.8f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
                            canvas.drawText(PmocCompletoPdfGenerator.clipText(value, maxLeftW, textPaint), lx, ly, textPaint)
                        } else {
                            PdfTypography.applyStyle(textPaint, 8.1f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                            canvas.drawText(PmocCompletoPdfGenerator.clipText("$lbl: $value", maxLeftW, textPaint), lx, ly, textPaint)
                        }
                        ly += 15f
                    }

                    val rx = midX + 12f
                    val maxRightW = PAGE_WIDTH - margin - rx - 8f
                    PdfTypography.applyStyle(textPaint, 7.4f, headerAccent, PdfTypography.bold, Paint.Align.LEFT)
                    canvas.drawText("EQUIPAMENTO E AMBIENTE", rx, y + 17f, textPaint)

                    var ry = y + 32f
                    data.equipFields.forEachIndexed { idx, (lbl, value) ->
                        if (idx == 0) {
                            PdfTypography.applyStyle(textPaint, 9.5f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
                            canvas.drawText(PmocCompletoPdfGenerator.clipText("$lbl: $value", maxRightW, textPaint), rx, ry, textPaint)
                        } else {
                            PdfTypography.applyStyle(textPaint, 8.1f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                            canvas.drawText(PmocCompletoPdfGenerator.clipText("$lbl: $value", maxRightW, textPaint), rx, ry, textPaint)
                        }
                        ry += 15f
                    }
                    y += cardH + 16f
                } else {
                    val fullFields = data.clientFields.filter { it.first == "Endereço" }
                    val gridFields = data.clientFields.filter { it.first != "Endereço" }
                    val gridRows = (gridFields.size + 1) / 2
                    val cardH = 28f + gridRows * 16f + fullFields.size * 15f + 8f
                    ensureSpace(cardH + 14f)

                    val cardRect = RectF(margin, y, PAGE_WIDTH - margin, y + cardH)
                    fillPaint.color = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.surfaceSoft else Color.WHITE
                    canvas.drawRoundRect(cardRect, 9f, 9f, fillPaint)
                    strokePaint.color = pal.border
                    strokePaint.strokeWidth = 0.9f
                    canvas.drawRoundRect(cardRect, 9f, 9f, strokePaint)

                    fillPaint.color = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.primary
                    canvas.drawRoundRect(RectF(margin, y, margin + 4f, y + cardH), 2f, 2f, fillPaint)

                    val lx = margin + 14f
                    val rx = margin + contentW * 0.54f
                    val maxLeftW = rx - lx - 12f
                    val maxRightW = PAGE_WIDTH - margin - rx - 10f
                    val headerAccent = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.primary

                    PdfTypography.applyStyle(textPaint, 7.5f, headerAccent, PdfTypography.bold, Paint.Align.LEFT)
                    canvas.drawText("DESTINATÁRIO / DADOS DO CLIENTE", lx, y + 17f, textPaint)

                    var cy = y + 34f
                    var i = 0
                    while (i < gridFields.size) {
                        val left = gridFields[i]
                        if (left.first == "Cliente") {
                            PdfTypography.applyStyle(textPaint, 10.2f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
                            canvas.drawText(PmocCompletoPdfGenerator.clipText(left.second, maxLeftW, textPaint), lx, cy, textPaint)
                        } else {
                            PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                            canvas.drawText(PmocCompletoPdfGenerator.clipText("${left.first}: ${left.second}", maxLeftW, textPaint), lx, cy, textPaint)
                        }
                        if (i + 1 < gridFields.size) {
                            val right = gridFields[i + 1]
                            PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                            canvas.drawText(PmocCompletoPdfGenerator.clipText("${right.first}: ${right.second}", maxRightW, textPaint), rx, cy, textPaint)
                        }
                        cy += 16f
                        i += 2
                    }
                    fullFields.forEach { (lbl, value) ->
                        PdfTypography.applyStyle(textPaint, 8.3f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
                        canvas.drawText(PmocCompletoPdfGenerator.clipText("$lbl: $value", contentW - 24f, textPaint), lx, cy, textPaint)
                        cy += 15f
                    }
                    y += cardH + 16f
                }
            }
        }

        // ==================== 3. TABELAS DE ITENS ====================
        fun drawItemsTable(title: String, items: List<Triple<String, Int, Double>>, subtotal: Double) {
            if (items.isEmpty()) return

            drawSectionHeader(title, "${items.size} ${if (items.size == 1) "item" else "itens"}")

            ensureSpace(32f)
            val thH = 21f
            val thRect = RectF(margin, y, PAGE_WIDTH - margin, y + thH)
            fillPaint.color = pal.tableHeaderBg
            if (template == OrcamentoPdfTemplate.MINIMALISTA) {
                canvas.drawRect(thRect, fillPaint)
                strokePaint.color = pal.border
                strokePaint.strokeWidth = 0.8f
                canvas.drawLine(margin, y + thH, PAGE_WIDTH - margin, y + thH, strokePaint)
            } else {
                canvas.drawRoundRect(thRect, 5f, 5f, fillPaint)
                if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) {
                    fillPaint.color = pal.accent
                    canvas.drawRect(margin, y + thH - 2f, PAGE_WIDTH - margin, y + thH, fillPaint)
                }
            }

            val qtyColX = PAGE_WIDTH - margin - 178f
            val unitColX = PAGE_WIDTH - margin - 92f
            val totalColX = PAGE_WIDTH - margin - 8f

            PdfTypography.applyStyle(textPaint, 7.6f, pal.tableHeaderText, PdfTypography.semiBold, Paint.Align.LEFT)
            canvas.drawText("DESCRIÇÃO", margin + 8f, y + 13.5f, textPaint)
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("QTD", qtyColX, y + 13.5f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("UNITÁRIO", unitColX, y + 13.5f, textPaint)
            canvas.drawText("TOTAL", totalColX, y + 13.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += thH + 2f

            val descMaxW = (qtyColX - 24f) - (margin + 8f)

            items.forEachIndexed { idx, item ->
                val cleanName = cleanItemLabel(item.first)
                PdfTypography.applyStyle(textPaint, 8.4f, pal.ink, PdfTypography.regular, Paint.Align.LEFT)
                val lines = PmocCompletoPdfGenerator.wrapText(cleanName, descMaxW, textPaint)
                val rowH = maxOf(21.5f, lines.size * 12f + 9f)
                ensureSpace(rowH + 4f)

                if (idx % 2 == 1 && template != OrcamentoPdfTemplate.MINIMALISTA) {
                    fillPaint.color = pal.surfaceAltRow
                    canvas.drawRect(margin, y, PAGE_WIDTH - margin, y + rowH, fillPaint)
                }

                val centerY = y + rowH / 2f + 2.8f
                var ly = y + 13.8f
                lines.forEach { ln ->
                    canvas.drawText(ln, margin + 8f, ly, textPaint)
                    ly += 12f
                }

                PdfTypography.applyStyle(textPaint, 8.4f, pal.body, PdfTypography.regular, Paint.Align.CENTER)
                canvas.drawText("${item.second}", qtyColX, centerY, textPaint)

                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(fmtMoney(item.third), unitColX, centerY, textPaint)

                PdfTypography.applyStyle(textPaint, 8.4f, pal.ink, PdfTypography.semiBold, Paint.Align.RIGHT)
                canvas.drawText(fmtMoney(item.second * item.third), totalColX, centerY, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                strokePaint.color = if (template == OrcamentoPdfTemplate.MINIMALISTA) Color.parseColor("#F1F5F9") else pal.border
                strokePaint.strokeWidth = 0.5f
                canvas.drawLine(margin, y + rowH, PAGE_WIDTH - margin, y + rowH, strokePaint)
                y += rowH
            }

            ensureSpace(24f)
            y += 4f
            PdfTypography.applyStyle(textPaint, 8.1f, pal.muted, PdfTypography.medium, Paint.Align.RIGHT)
            canvas.drawText("Subtotal ($title):", unitColX - 6f, y + 11f, textPaint)
            PdfTypography.applyStyle(
                textPaint,
                8.6f,
                if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.primary,
                PdfTypography.bold,
                Paint.Align.RIGHT
            )
            canvas.drawText(fmtMoney(subtotal), totalColX, y + 11f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += 22f
        }

        if (data.servicos.isEmpty() && data.pecas.isEmpty() && data.outros.isEmpty()) {
            drawSectionHeader("Itens da Proposta")
            ensureSpace(22f)
            PdfTypography.applyStyle(textPaint, 8.5f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
            canvas.drawText("Nenhum serviço ou peça adicionado a esta proposta.", margin + 6f, y + 10f, textPaint)
            y += 24f
        } else {
            drawItemsTable("Serviços de Mão de Obra", data.servicos, data.subtotalServicos)
            drawItemsTable("Peças e Materiais Aplicados", data.pecas, data.subtotalPecas)
            drawItemsTable("Outros Serviços e Taxas", data.outros, data.subtotalOutros)
        }

        // ==================== 4. RESUMO FINANCEIRO (SOMENTE CAMPOS PREENCHIDOS) ====================
        if (template == OrcamentoPdfTemplate.MINIMALISTA) {
            ensureSpace(100f)
            y += 4f
            val boxW = 248f
            val bx = PAGE_WIDTH - margin - boxW
            val rightX = PAGE_WIDTH - margin

            fun drawMinLine(label: String, value: String, valueColor: Int = pal.ink) {
                PdfTypography.applyStyle(textPaint, 8.4f, pal.muted, PdfTypography.regular, Paint.Align.LEFT)
                canvas.drawText(label, bx, y + 11f, textPaint)

                PdfTypography.applyStyle(textPaint, 8.4f, valueColor, PdfTypography.semiBold, Paint.Align.RIGHT)
                canvas.drawText(value, rightX, y + 11f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
                y += 17f
            }

            if (data.subtotalServicos > 0.0) drawMinLine("Subtotal de Serviços", fmtMoney(data.subtotalServicos))
            if (data.subtotalPecas > 0.0) drawMinLine("Subtotal de Peças", fmtMoney(data.subtotalPecas))
            if (data.subtotalOutros > 0.0) drawMinLine("Outros Itens", fmtMoney(data.subtotalOutros))
            if (data.orcamento.desconto > 0.0) {
                drawMinLine("Desconto Aplicado", "- ${fmtMoney(data.orcamento.desconto)}", Color.parseColor("#DC2626"))
            }

            y += 3f
            strokePaint.color = pal.ink
            strokePaint.strokeWidth = 1.2f
            canvas.drawLine(bx, y, rightX, y, strokePaint)
            y += 18f

            PdfTypography.applyStyle(textPaint, 9.6f, pal.ink, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText("TOTAL DA PROPOSTA", bx, y, textPaint)

            PdfTypography.applyStyle(textPaint, 14f, pal.ink, PdfTypography.bold, Paint.Align.RIGHT)
            canvas.drawText(fmtMoney(data.orcamento.valorTotal), rightX, y + 1f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += 10f
            strokePaint.color = pal.border
            strokePaint.strokeWidth = 0.7f
            canvas.drawLine(bx, y, rightX, y, strokePaint)
            y += 18f
        } else {
            val summaryPairs = buildList {
                if (data.subtotalServicos > 0.0) add(Triple("Serviços: ", fmtMoney(data.subtotalServicos), pal.body))
                if (data.subtotalPecas > 0.0) add(Triple("Peças/Materiais: ", fmtMoney(data.subtotalPecas), pal.body))
                if (data.subtotalOutros > 0.0) add(Triple("Outros: ", fmtMoney(data.subtotalOutros), pal.body))
                if (data.orcamento.desconto > 0.0) add(Triple("Desconto: ", "- ${fmtMoney(data.orcamento.desconto)}", Color.parseColor("#DC2626")))
            }
            val summaryRows = (summaryPairs.size + 1) / 2
            val topBodyH = if (summaryRows == 0) 26f else 28f + summaryRows * 15f + 8f
            val totalBarH = 32f
            val summaryH = topBodyH + totalBarH
            ensureSpace(summaryH + 14f)

            val sRect = RectF(margin, y, PAGE_WIDTH - margin, y + summaryH)
            fillPaint.color = pal.surfaceSoft
            canvas.drawRoundRect(sRect, 10f, 10f, fillPaint)
            strokePaint.color = pal.border
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(sRect, 10f, 10f, strokePaint)

            PdfTypography.applyStyle(
                textPaint,
                8f,
                if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else pal.primary,
                PdfTypography.bold,
                Paint.Align.LEFT
            )
            canvas.drawText("RESUMO FINANCEIRO", margin + 14f, y + 17f, textPaint)

            var sy = y + 34f
            var si = 0
            while (si < summaryPairs.size) {
                val (lLbl, lVal, lCol) = summaryPairs[si]
                PdfTypography.applyStyle(textPaint, 8.3f, lCol, PdfTypography.regular, Paint.Align.LEFT)
                canvas.drawText("$lLbl$lVal", margin + 14f, sy, textPaint)
                if (si + 1 < summaryPairs.size) {
                    val (rLbl, rVal, rCol) = summaryPairs[si + 1]
                    PdfTypography.applyStyle(textPaint, 8.3f, rCol, PdfTypography.regular, Paint.Align.LEFT)
                    canvas.drawText("$rLbl$rVal", margin + 205f, sy, textPaint)
                }
                sy += 15f
                si += 2
            }

            val barTop = y + topBodyH
            val barRect = RectF(margin, barTop, PAGE_WIDTH - margin, y + summaryH)
            fillPaint.color = pal.totalBg
            canvas.drawRoundRect(barRect, 10f, 10f, fillPaint)
            canvas.drawRect(margin, barTop, PAGE_WIDTH - margin, barTop + 10f, fillPaint)

            if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) {
                fillPaint.color = pal.accent
                canvas.drawRect(margin, barTop, PAGE_WIDTH - margin, barTop + 2f, fillPaint)
            }

            PdfTypography.applyStyle(textPaint, 9.3f, pal.totalText, PdfTypography.bold, Paint.Align.LEFT)
            canvas.drawText("VALOR TOTAL DA PROPOSTA", margin + 14f, barTop + 20f, textPaint)

            PdfTypography.applyStyle(textPaint, 13.2f, pal.totalAmountColor, PdfTypography.bold, Paint.Align.RIGHT)
            canvas.drawText(fmtMoney(data.orcamento.valorTotal), PAGE_WIDTH - margin - 14f, barTop + 21f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += summaryH + 16f
        }

        // ==================== 5. OBSERVAÇÕES E CONDIÇÕES ====================
        if (data.observacoesVisiveis.isNotBlank()) {
            drawSectionHeader("Observações e Condições")
            PdfTypography.applyStyle(textPaint, 8.4f, pal.body, PdfTypography.regular, Paint.Align.LEFT)
            val obsLines = PmocCompletoPdfGenerator.wrapText(data.observacoesVisiveis, contentW - 18f, textPaint)
            val obsH = obsLines.size * 12f + 14f
            ensureSpace(obsH + 10f)

            if (template != OrcamentoPdfTemplate.MINIMALISTA) {
                val obsRect = RectF(margin, y, PAGE_WIDTH - margin, y + obsH)
                fillPaint.color = pal.surfaceSoft
                canvas.drawRoundRect(obsRect, 8f, 8f, fillPaint)
                strokePaint.color = pal.border
                strokePaint.strokeWidth = 0.7f
                canvas.drawRoundRect(obsRect, 8f, 8f, strokePaint)
            }

            var oy = y + 13.5f
            obsLines.forEach { ln ->
                canvas.drawText(ln, margin + 10f, oy, textPaint)
                oy += 12f
            }
            y += obsH + 14f
        }

        // ==================== 6. ASSINATURAS E APROVAÇÃO ====================
        if (includeSignatures) {
            ensureSpace(78f)
            y += 14f
            val sigGap = 36f
            val sigW = (contentW - sigGap) / 2f

            val sigLabels = listOf(
                data.companyName to "RESPONSÁVEL PELA PROPOSTA",
                data.cliente.nome.trim() to "APROVAÇÃO DO CLIENTE"
            )
            sigLabels.forEachIndexed { idx, (name, role) ->
                val sx = margin + idx * (sigW + sigGap)
                val cx = sx + sigW / 2f

                strokePaint.color = if (template == OrcamentoPdfTemplate.EXECUTIVO_BRIZZA) pal.accent else Color.parseColor("#CBD5E1")
                strokePaint.strokeWidth = 0.9f
                canvas.drawLine(sx, y + 26f, sx + sigW, y + 26f, strokePaint)

                if (name.isNotBlank()) {
                    PdfTypography.applyStyle(textPaint, 8.4f, pal.ink, PdfTypography.semiBold, Paint.Align.CENTER)
                    canvas.drawText(PmocCompletoPdfGenerator.clipText(name, sigW, textPaint), cx, y + 39f, textPaint)
                }

                PdfTypography.applyStyle(textPaint, 6.9f, pal.subtle, PdfTypography.medium, Paint.Align.CENTER)
                canvas.drawText(role, cx, if (name.isNotBlank()) y + 50f else y + 39f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
            }
        }

        drawFooter(canvas, pageNum)
        pdfDocument.finishPage(page)

        return saveDocument(context, pdfDocument, data, template, isPreview, totalPages, pageNum)
    }

    private fun saveDocument(
        context: Context,
        pdfDocument: PdfDocument,
        data: OrcamentoCompiledData,
        template: OrcamentoPdfTemplate,
        isPreview: Boolean,
        totalPages: Int?,
        pageNum: Int
    ): Pair<File?, Int> {
        val outFile: File? = if (totalPages != null) {
            val fileName = if (isPreview) {
                "preview_orcamento_${template.id}.pdf"
            } else {
                buildOrcamentoPdfFileName(data.cliente.nome, data.orcamento.numeroOrcamento)
            }
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { pdfDocument.writeTo(it) }
            file
        } else {
            null
        }
        pdfDocument.close()
        return outFile to pageNum
    }

    private fun cleanItemLabel(raw: String): String = when {
        raw.contains("[Srv]") -> raw.substringAfter("[Srv]").trim()
        raw.contains("[Pç]") -> raw.substringAfter("[Pç]").trim()
        else -> raw.trim()
    }

    private fun darken(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun blendWithWhite(color: Int, whiteRatio: Float): Int {
        val ratio = whiteRatio.coerceIn(0f, 1f)
        val inv = 1f - ratio
        val r = (Color.red(color) * inv + 255f * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * inv + 255f * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * inv + 255f * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
