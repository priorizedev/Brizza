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
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Base64
import android.util.Log
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Tecnico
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

enum class OrdemServicoPdfTemplate(
    val id: String,
    val title: String,
    val badge: String,
    val description: String
) {
    PADRAO_ORIGINAL(
        id = "os_padrao_original",
        title = "Padrão Brizza",
        badge = "Modelo Atual",
        description = "O modelo tradicional do aplicativo com cabeçalho executivo escuro e tabela completa."
    ),
    EXECUTIVO_EMPRESA(
        id = "os_executivo_empresa",
        title = "Executivo Clássico",
        badge = "Cor da Empresa",
        description = "Cabeçalho branco limpo com faixa e destaques na cor da sua empresa."
    ),
    GRAFITE_PRO(
        id = "os_grafite_pro",
        title = "Impacto Grafite",
        badge = "Azul Brizza",
        description = "Topo escuro em grafite com tipografia de alto contraste e detalhes em azul Brizza."
    ),
    ENGENHARIA_SLATE(
        id = "os_engenharia_slate",
        title = "Técnico Pro",
        badge = "Engenharia",
        description = "Faixa lateral técnica com foco em medições, diagnóstico e leitura de campo."
    ),
    MINIMALISTA(
        id = "os_minimalista",
        title = "Minimalista Clean",
        badge = "Ultra Leve",
        description = "Visual editorial leve, linhas finas e impressão super econômica e elegante."
    ),
    CLIMA_ESMERALDA(
        id = "os_clima_esmeralda",
        title = "Clima Esmeralda",
        badge = "Moderno",
        description = "Paleta moderna em verde esmeralda com cards modulares e destaque visual limpo."
    ),
    CORPORATIVO_FORMAL(
        id = "os_corporativo_formal",
        title = "Clássico Corporativo",
        badge = "Corporativo",
        description = "Cabeçalho em grade formal ideal para contratos empresariais e indústrias."
    );

    companion object {
        fun fromId(id: String?): OrdemServicoPdfTemplate =
            entries.firstOrNull { it.id == id } ?: PADRAO_ORIGINAL
    }
}

private object OsPdfTypography {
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

private data class OsParsedPart(
    val nome: String,
    val marca: String,
    val quantidade: Double,
    val unidade: String,
    val precoUnitario: Double
) {
    val subtotal: Double get() = quantidade * precoUnitario
}

private data class OsCompiledData(
    val os: OrdemServico,
    val cliente: Cliente,
    val tecnico: Tecnico?,
    val equipamento: Equipamento?,
    val ambiente: Ambiente?,
    val companyName: String,
    val companyCnpj: String,
    val companyPhone: String,
    val companyEmail: String,
    val companySlogan: String,
    val companyPrimaryColor: Int,
    val emissionDateStr: String,
    val osDisplayNumber: String,
    val statusNormalized: String,
    val tipoServicoLabel: String,
    val clientFields: List<Pair<String, String>>,
    val equipFields: List<Pair<String, String>>,
    val measurements: List<Triple<String, String, String>>,
    val parts: List<OsParsedPart>,
    val valorServico: Double,
    val valorPecas: Double,
    val valorTotal: Double,
    val photos: List<String>,
    val companyLogoBitmap: Bitmap?,
    val clientSignatureBitmap: Bitmap?,
    val technicianSignatureBitmap: Bitmap?
)

private data class OsTemplatePalette(
    val primary: Int,
    val primaryDark: Int,
    val accent: Int,
    val headerBg: Int,
    val headerText: Int,
    val headerMuted: Int,
    val isDarkHeader: Boolean,
    val surfaceSoft: Int,
    val surfaceAltRow: Int,
    val ink: Int,
    val body: Int,
    val muted: Int,
    val border: Int,
    val tableHeaderBg: Int,
    val tableHeaderText: Int,
    val totalBg: Int,
    val totalText: Int,
    val totalAmountColor: Int
)

object OrdemServicoPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val FOOTER_H = 34f

    fun buildOrdemServicoPdfFileName(clienteNome: String, numeroOrdem: String): String {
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
        val safeNum = numeroOrdem
            .trim()
            .replace(Regex("[^A-Za-z0-9-]"), "")
            .ifBlank { "0" }
        return "os_${normalizedFirstName}_${safeNum}.pdf"
    }

    fun generate(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        template: OrdemServicoPdfTemplate = OrdemServicoPdfTemplate.EXECUTIVO_EMPRESA,
        includeSignatures: Boolean = true,
        includeLogo: Boolean = true,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null,
        companyLogoUrlOverride: String? = null,
        companyLogoLocalPathOverride: String? = null
    ): File? = generateInternal(
        context = context,
        os = os,
        cliente = cliente,
        tecnico = tecnico,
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
        companyLogoLocalPathOverride = companyLogoLocalPathOverride
    )

    fun renderPreviewBitmap(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        template: OrdemServicoPdfTemplate,
        includeSignatures: Boolean = true,
        includeLogo: Boolean = true,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null,
        companyLogoUrlOverride: String? = null,
        companyLogoLocalPathOverride: String? = null,
        targetWidthPx: Int = 680
    ): Bitmap? {
        return try {
            val pdfFile = generateInternal(
                context = context,
                os = os,
                cliente = cliente,
                tecnico = tecnico,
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
                companyLogoLocalPathOverride = companyLogoLocalPathOverride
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
            Log.e("OrdemServicoPdfGen", "Erro ao renderizar prévia PDF OS (${template.id})", e)
            null
        }
    }

    private fun generateInternal(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente?,
        template: OrdemServicoPdfTemplate,
        includeSignatures: Boolean,
        includeLogo: Boolean,
        isPreview: Boolean,
        companyNameOverride: String?,
        companyCnpjOverride: String?,
        companyPhoneOverride: String?,
        companyEmailOverride: String?,
        companySloganOverride: String?,
        companyLogoUrlOverride: String?,
        companyLogoLocalPathOverride: String?
    ): File? {
        var logoBitmap: Bitmap? = null
        var clientSigBitmap: Bitmap? = null
        var techSigBitmap: Bitmap? = null
        return try {
            val data = compileData(
                context = context,
                os = os,
                cliente = cliente,
                tecnico = tecnico,
                equipamento = equipamento,
                ambiente = ambiente,
                includeLogo = includeLogo,
                includeSignatures = includeSignatures,
                companyNameOverride = companyNameOverride,
                companyCnpjOverride = companyCnpjOverride,
                companyPhoneOverride = companyPhoneOverride,
                companyEmailOverride = companyEmailOverride,
                companySloganOverride = companySloganOverride,
                companyLogoUrlOverride = companyLogoUrlOverride,
                companyLogoLocalPathOverride = companyLogoLocalPathOverride
            )
            logoBitmap = data.companyLogoBitmap
            clientSigBitmap = data.clientSignatureBitmap
            techSigBitmap = data.technicianSignatureBitmap

            if (template == OrdemServicoPdfTemplate.PADRAO_ORIGINAL) {
                val outFile = if (isPreview) {
                    File(
                        context.cacheDir,
                        "preview_os_${template.id}_${if (data.companyLogoBitmap != null) 1 else 0}_${if (includeSignatures) 1 else 0}.pdf"
                    )
                } else {
                    File(context.cacheDir, buildOrdemServicoPdfFileName(data.cliente.nome, data.osDisplayNumber))
                }
                return ReportUtils.generateOrdemServicoPdfTipoB(
                    context = context,
                    os = os,
                    cliente = cliente,
                    tecnico = tecnico,
                    equipamento = equipamento,
                    ambiente = ambiente,
                    includeSignatures = includeSignatures,
                    forceShowSignaturesWhenEnabled = true,
                    companyLogoBitmap = data.companyLogoBitmap,
                    companyNameOverride = data.companyName,
                    companyCnpjOverride = data.companyCnpj,
                    companyPhoneOverride = data.companyPhone,
                    companyEmailOverride = data.companyEmail,
                    companySloganOverride = data.companySlogan,
                    customOutputFile = outFile
                )
            }

            val (_, totalPages) = renderDocument(context, data, template, includeSignatures, isPreview, totalPages = null)
            val (file, _) = renderDocument(context, data, template, includeSignatures, isPreview, totalPages = totalPages)
            file
        } catch (e: Exception) {
            Log.e("OrdemServicoPdfGen", "Erro ao gerar PDF OS (${template.id})", e)
            null
        } finally {
            listOf(logoBitmap, clientSigBitmap, techSigBitmap).forEach { bmp ->
                try {
                    if (bmp != null && !bmp.isRecycled) bmp.recycle()
                } catch (_: Exception) {}
            }
        }
    }

    private fun compileData(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente?,
        includeLogo: Boolean,
        includeSignatures: Boolean,
        companyNameOverride: String?,
        companyCnpjOverride: String?,
        companyPhoneOverride: String?,
        companyEmailOverride: String?,
        companySloganOverride: String?,
        companyLogoUrlOverride: String?,
        companyLogoLocalPathOverride: String?
    ): OsCompiledData {
        val prefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = (companyNameOverride?.takeIf { it.isNotBlank() }
            ?: prefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() }
            ?: "Ar Control Climatização").trim()
        val companyCnpj = (companyCnpjOverride ?: prefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (companyPhoneOverride ?: prefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (companyEmailOverride ?: prefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (companySloganOverride ?: prefs.getString("company_slogan", "") ?: "").trim()
        val companyPrimaryColor = ReportUtils.getCompanyPrimaryColor(context)

        val brLocale = Locale.forLanguageTag("pt-BR")
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", brLocale)
        val emissionDateStr = dateFmt.format(Date(os.dataCriacao))
        val osDisplayNumber = os.numeroOrdem.ifBlank { os.id.take(6).uppercase(Locale.ROOT) }

        val statusNormalized = when (os.status.trim().lowercase(Locale.ROOT)) {
            "em andamento", "em_andamento", "pendente" -> "Pendente"
            "concluída", "concluida", "concluído", "concluido" -> "Concluída"
            "programada" -> "Programada"
            "cancelada", "cancelado" -> "Cancelada"
            else -> "Aberta"
        }
        val tipoServicoLabel = if (os.tipoServico.equals("PROGRAMADA", ignoreCase = true)) {
            "Programada"
        } else {
            os.tipoServico.ifBlank { "Manutenção" }
        }

        val clientFields = buildList {
            cliente.nome.trim().takeIf { it.isNotBlank() }?.let { add("Nome" to it) }
            cliente.documento.trim().takeIf { it.isNotBlank() }?.let { add("CPF/CNPJ" to it) }
            cliente.telefone.trim().takeIf { it.isNotBlank() }?.let { add("Telefone" to it) }
            cliente.endereco.trim().takeIf { it.isNotBlank() }?.let { add("Endereço" to it) }
        }

        val equipFields = buildList {
            val marcaMod = listOfNotNull(
                equipamento?.marca?.trim()?.takeIf { it.isNotBlank() },
                equipamento?.modelo?.trim()?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (marcaMod.isNotBlank()) add("Equipamento" to marcaMod)
            equipamento?.capacidadeBtu?.takeIf { it > 0 }?.let {
                add("Capacidade" to String.format(brLocale, "%,d BTU/h", it))
            }
            equipamento?.tag?.trim()?.takeIf { it.isNotBlank() }?.let { add("TAG" to it) }
            equipamento?.numeroSerie?.trim()?.takeIf { it.isNotBlank() }?.let { add("Nº Série" to it) }
            ambiente?.nome?.trim()?.takeIf { it.isNotBlank() }?.let { add("Ambiente" to it) }
            tecnico?.nome?.trim()?.takeIf { it.isNotBlank() }?.let {
                val cft = tecnico.creaCft.trim().takeIf { c -> c.isNotBlank() }?.let { c -> " ($c)" } ?: ""
                add("Técnico" to "$it$cft")
            }
        }

        val measurements = buildList {
            os.correnteEletrica.trim().takeIf { it.isNotBlank() }?.let { add(Triple("Corrente Elétrica", it, "A")) }
            os.temperatura.trim().takeIf { it.isNotBlank() }?.let { add(Triple("Temperatura", it, "°C")) }
            os.pressaoGasAlta.trim().takeIf { it.isNotBlank() }?.let { add(Triple("Pressão Alta", it, "PSI")) }
            os.pressaoGasBaixa.trim().takeIf { it.isNotBlank() }?.let { add(Triple("Pressão Baixa", it, "PSI")) }
        }

        val parts = parsePecasSerialized(os.pecasTrocadas)
        val valorPecas = parts.sumOf { it.subtotal }
        val valorServico = os.valorServico
        val valorTotal = valorServico + valorPecas

        val logoBitmap = if (includeLogo) {
            loadCompanyLogoBitmap(
                context = context,
                prefs = prefs,
                localPathOverride = companyLogoLocalPathOverride,
                urlOverride = companyLogoUrlOverride
            )
        } else null

        val clientSigBitmap = if (includeSignatures && os.assinaturaDigital.isNotBlank()) {
            decodeBase64Bitmap(os.assinaturaDigital)
        } else null

        val techSigBitmap = if (includeSignatures && !tecnico?.assinaturaDigital.isNullOrBlank()) {
            decodeBase64Bitmap(tecnico!!.assinaturaDigital)
        } else null

        return OsCompiledData(
            os = os,
            cliente = cliente,
            tecnico = tecnico,
            equipamento = equipamento,
            ambiente = ambiente,
            companyName = companyName,
            companyCnpj = companyCnpj,
            companyPhone = companyPhone,
            companyEmail = companyEmail,
            companySlogan = companySlogan,
            companyPrimaryColor = companyPrimaryColor,
            emissionDateStr = emissionDateStr,
            osDisplayNumber = osDisplayNumber,
            statusNormalized = statusNormalized,
            tipoServicoLabel = tipoServicoLabel,
            clientFields = clientFields,
            equipFields = equipFields,
            measurements = measurements,
            parts = parts,
            valorServico = valorServico,
            valorPecas = valorPecas,
            valorTotal = valorTotal,
            photos = os.getFotos(),
            companyLogoBitmap = logoBitmap,
            clientSignatureBitmap = clientSigBitmap,
            technicianSignatureBitmap = techSigBitmap
        )
    }

    private fun parsePecasSerialized(raw: String): List<OsParsedPart> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val trimmed = entry.trim()
            if (trimmed.isBlank()) return@mapNotNull null
            val fields = trimmed.split("|")
            if (fields.size >= 3) {
                val nome = fields[1].trim()
                val preco = fields[2].replace(",", ".").toDoubleOrNull() ?: 0.0
                val marca = fields.getOrNull(3)?.trim().orEmpty()
                val qtd = fields.getOrNull(4)?.replace(",", ".")?.toDoubleOrNull() ?: 1.0
                val un = fields.getOrNull(5)?.trim().takeUnless { it.isNullOrBlank() } ?: "UN"
                if (nome.isNotBlank()) {
                    OsParsedPart(nome = nome, marca = marca, quantidade = qtd, unidade = un, precoUnitario = preco)
                } else null
            } else {
                OsParsedPart(nome = trimmed, marca = "", quantidade = 1.0, unidade = "UN", precoUnitario = 0.0)
            }
        }
    }

    private fun resolvePalette(template: OrdemServicoPdfTemplate, companyPrimaryColor: Int): OsTemplatePalette {
        val companyDark = darkenColor(companyPrimaryColor, 0.72f)
        val companySoft = blendWithWhite(companyPrimaryColor, 0.92f)
        val companyBorder = blendWithWhite(companyPrimaryColor, 0.76f)
        return when (template) {
            OrdemServicoPdfTemplate.PADRAO_ORIGINAL,
            OrdemServicoPdfTemplate.EXECUTIVO_EMPRESA -> OsTemplatePalette(
                primary = companyPrimaryColor,
                primaryDark = companyDark,
                accent = companyPrimaryColor,
                headerBg = Color.WHITE,
                headerText = Color.parseColor("#0F172A"),
                headerMuted = Color.parseColor("#64748B"),
                isDarkHeader = false,
                surfaceSoft = companySoft,
                surfaceAltRow = Color.parseColor("#F8FAFC"),
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                border = Color.parseColor("#E2E8F0"),
                tableHeaderBg = companyPrimaryColor,
                tableHeaderText = Color.WHITE,
                totalBg = companySoft,
                totalText = companyDark,
                totalAmountColor = companyPrimaryColor
            )
            OrdemServicoPdfTemplate.GRAFITE_PRO -> OsTemplatePalette(
                primary = Color.parseColor("#0F172A"),
                primaryDark = Color.parseColor("#020617"),
                accent = Color.parseColor("#2563EB"),
                headerBg = Color.parseColor("#0F172A"),
                headerText = Color.WHITE,
                headerMuted = Color.parseColor("#94A3B8"),
                isDarkHeader = true,
                surfaceSoft = Color.parseColor("#F1F5F9"),
                surfaceAltRow = Color.parseColor("#F8FAFC"),
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                border = Color.parseColor("#E2E8F0"),
                tableHeaderBg = Color.parseColor("#0F172A"),
                tableHeaderText = Color.WHITE,
                totalBg = Color.parseColor("#0F172A"),
                totalText = Color.parseColor("#CBD5E1"),
                totalAmountColor = Color.parseColor("#60A5FA")
            )
            OrdemServicoPdfTemplate.ENGENHARIA_SLATE -> OsTemplatePalette(
                primary = Color.parseColor("#0284C7"),
                primaryDark = Color.parseColor("#0369A1"),
                accent = Color.parseColor("#0F766E"),
                headerBg = Color.parseColor("#F8FAFC"),
                headerText = Color.parseColor("#0F172A"),
                headerMuted = Color.parseColor("#475569"),
                isDarkHeader = false,
                surfaceSoft = Color.parseColor("#F0F9FF"),
                surfaceAltRow = Color.parseColor("#F8FAFC"),
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                border = Color.parseColor("#CBD5E1"),
                tableHeaderBg = Color.parseColor("#1E293B"),
                tableHeaderText = Color.WHITE,
                totalBg = Color.parseColor("#F0F9FF"),
                totalText = Color.parseColor("#0369A1"),
                totalAmountColor = Color.parseColor("#0284C7")
            )
            OrdemServicoPdfTemplate.MINIMALISTA -> OsTemplatePalette(
                primary = Color.parseColor("#111827"),
                primaryDark = Color.parseColor("#030712"),
                accent = Color.parseColor("#2563EB"),
                headerBg = Color.WHITE,
                headerText = Color.parseColor("#111827"),
                headerMuted = Color.parseColor("#6B7280"),
                isDarkHeader = false,
                surfaceSoft = Color.parseColor("#FAFAFA"),
                surfaceAltRow = Color.parseColor("#F9FAFB"),
                ink = Color.parseColor("#111827"),
                body = Color.parseColor("#374151"),
                muted = Color.parseColor("#6B7280"),
                border = Color.parseColor("#E5E7EB"),
                tableHeaderBg = Color.parseColor("#F3F4F6"),
                tableHeaderText = Color.parseColor("#111827"),
                totalBg = Color.parseColor("#F9FAFB"),
                totalText = Color.parseColor("#374151"),
                totalAmountColor = Color.parseColor("#111827")
            )
            OrdemServicoPdfTemplate.CLIMA_ESMERALDA -> OsTemplatePalette(
                primary = Color.parseColor("#059669"),
                primaryDark = Color.parseColor("#065F46"),
                accent = Color.parseColor("#0D9488"),
                headerBg = Color.parseColor("#065F46"),
                headerText = Color.WHITE,
                headerMuted = Color.parseColor("#A7F3D0"),
                isDarkHeader = true,
                surfaceSoft = Color.parseColor("#ECFDF5"),
                surfaceAltRow = Color.parseColor("#F0FDF4"),
                ink = Color.parseColor("#064E3B"),
                body = Color.parseColor("#1F2937"),
                muted = Color.parseColor("#4B5563"),
                border = Color.parseColor("#D1FAE5"),
                tableHeaderBg = Color.parseColor("#065F46"),
                tableHeaderText = Color.WHITE,
                totalBg = Color.parseColor("#ECFDF5"),
                totalText = Color.parseColor("#065F46"),
                totalAmountColor = Color.parseColor("#047857")
            )
            OrdemServicoPdfTemplate.CORPORATIVO_FORMAL -> OsTemplatePalette(
                primary = Color.parseColor("#1E3A8A"),
                primaryDark = Color.parseColor("#172554"),
                accent = companyPrimaryColor,
                headerBg = Color.WHITE,
                headerText = Color.parseColor("#1E3A8A"),
                headerMuted = Color.parseColor("#475569"),
                isDarkHeader = false,
                surfaceSoft = Color.parseColor("#F8FAFC"),
                surfaceAltRow = Color.parseColor("#F1F5F9"),
                ink = Color.parseColor("#0F172A"),
                body = Color.parseColor("#334155"),
                muted = Color.parseColor("#64748B"),
                border = companyBorder,
                tableHeaderBg = Color.parseColor("#1E3A8A"),
                tableHeaderText = Color.WHITE,
                totalBg = Color.parseColor("#EFF6FF"),
                totalText = Color.parseColor("#1E3A8A"),
                totalAmountColor = Color.parseColor("#1E3A8A")
            )
        }
    }

    private fun statusColorInt(status: String): Int = when (status.trim().lowercase(Locale.ROOT)) {
        "concluída", "concluida" -> Color.parseColor("#10B981")
        "pendente", "em andamento" -> Color.parseColor("#F59E0B")
        "programada" -> Color.parseColor("#8B5CF6")
        "cancelada" -> Color.parseColor("#EF4444")
        else -> Color.parseColor("#2563EB")
    }

    private fun renderDocument(
        context: Context,
        data: OsCompiledData,
        template: OrdemServicoPdfTemplate,
        includeSignatures: Boolean,
        isPreview: Boolean,
        totalPages: Int?
    ): Pair<File?, Int> {
        val palette = resolvePalette(template, data.companyPrimaryColor)
        val currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
        val document = PdfDocument()

        val leftRailOffset = if (template == OrdemServicoPdfTemplate.ENGENHARIA_SLATE) 12f else 0f
        val marginL = 34f + leftRailOffset
        val marginR = 34f
        val contentW = PAGE_WIDTH - marginL - marginR
        val maxY = 784f

        val textPaint = OsPdfTypography.createTextPaint()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        var pageNumber = 0
        var currentPage: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0f

        fun drawPageDecorations(c: Canvas, pageIdx: Int) {
            if (template == OrdemServicoPdfTemplate.ENGENHARIA_SLATE) {
                fillPaint.color = palette.primary
                c.drawRect(0f, 0f, 8f, PAGE_HEIGHT.toFloat(), fillPaint)
                fillPaint.color = palette.accent
                c.drawRect(0f, 0f, 8f, 118f, fillPaint)
            }
            if (template == OrdemServicoPdfTemplate.EXECUTIVO_EMPRESA) {
                fillPaint.color = palette.primary
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, fillPaint)
            }
            // Rodapé padronizado igual ao dos Orçamentos
            if (totalPages != null) {
                val leftX = marginL
                val rightX = PAGE_WIDTH - marginR
                val lineY = 797f
                strokePaint.color = palette.border
                strokePaint.strokeWidth = 0.75f
                c.drawLine(leftX, lineY, rightX, lineY, strokePaint)

                val maxLeftW = (rightX - leftX) - 96f
                OsPdfTypography.applyStyle(textPaint, 8.1f, palette.ink, OsPdfTypography.semiBold, Paint.Align.LEFT)
                c.drawText(truncateText(data.companyName, textPaint, maxLeftW), leftX, 813f, textPaint)

                OsPdfTypography.applyStyle(textPaint, 7.5f, palette.muted, OsPdfTypography.regular, Paint.Align.LEFT)
                c.drawText("Data da emissão: ${data.emissionDateStr} • Emitido com Brizza", leftX, 825f, textPaint)

                OsPdfTypography.applyStyle(textPaint, 7.7f, palette.muted, OsPdfTypography.medium, Paint.Align.RIGHT)
                c.drawText("Página $pageIdx de $totalPages", rightX, 819f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
            }
        }

        fun startNewPage(isContinuation: Boolean) {
            currentPage?.let { document.finishPage(it) }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(info)
            val c = currentPage!!.canvas
            canvas = c
            c.drawColor(Color.WHITE)
            drawPageDecorations(c, pageNumber)

            if (isContinuation) {
                // Compact continuation header
                fillPaint.color = palette.surfaceSoft
                c.drawRoundRect(RectF(marginL, 22f, PAGE_WIDTH - marginR, 48f), 6f, 6f, fillPaint)
                strokePaint.color = palette.border
                strokePaint.strokeWidth = 0.7f
                c.drawRoundRect(RectF(marginL, 22f, PAGE_WIDTH - marginR, 48f), 6f, 6f, strokePaint)

                OsPdfTypography.applyStyle(textPaint, 9f, palette.ink, OsPdfTypography.bold, Paint.Align.LEFT)
                c.drawText("ORDEM DE SERVIÇO #${data.osDisplayNumber}", marginL + 10f, 38f, textPaint)
                OsPdfTypography.applyStyle(textPaint, 8.5f, palette.muted, OsPdfTypography.medium, Paint.Align.RIGHT)
                c.drawText(data.cliente.nome, PAGE_WIDTH - marginR - 10f, 38f, textPaint)
                y = 62f
            } else {
                y = drawFirstPageHeader(
                    c = c,
                    data = data,
                    template = template,
                    palette = palette,
                    marginL = marginL,
                    marginR = marginR,
                    contentW = contentW,
                    textPaint = textPaint,
                    fillPaint = fillPaint,
                    strokePaint = strokePaint
                )
            }
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > maxY) {
                startNewPage(isContinuation = true)
            }
        }

        startNewPage(isContinuation = false)

        // 1. Metadata Strip (Service Type, Activity, Dates, Priority)
        run {
            val stripH = 44f
            ensureSpace(stripH + 10f)
            val c = canvas!!
            val stripRect = RectF(marginL, y, PAGE_WIDTH - marginR, y + stripH)
            fillPaint.color = palette.surfaceSoft
            val corner = if (template == OrdemServicoPdfTemplate.CORPORATIVO_FORMAL) 3f else 8f
            c.drawRoundRect(stripRect, corner, corner, fillPaint)
            strokePaint.color = palette.border
            strokePaint.strokeWidth = 0.8f
            c.drawRoundRect(stripRect, corner, corner, strokePaint)

            val dateRightLabel = if (data.statusNormalized == "Concluída") "CONCLUSÃO" else "AGENDAMENTO"
            val cols = listOf(
                "TIPO DE SERVIÇO" to data.tipoServicoLabel,
                "STATUS" to data.statusNormalized,
                "DATA DO CHAMADO" to data.os.dataChamado.ifBlank { data.emissionDateStr },
                dateRightLabel to data.os.dataAgendada.ifBlank { "A definir" }
            )
            val colW = contentW / cols.size
            cols.forEachIndexed { idx, (lbl, value) ->
                val cx = marginL + idx * colW + 10f
                if (idx > 0) {
                    strokePaint.color = palette.border
                    strokePaint.strokeWidth = 0.7f
                    c.drawLine(marginL + idx * colW, y + 8f, marginL + idx * colW, y + stripH - 8f, strokePaint)
                }
                OsPdfTypography.applyStyle(textPaint, 6.8f, palette.muted, OsPdfTypography.bold, Paint.Align.LEFT, 0.04f)
                c.drawText(lbl, cx, y + 16f, textPaint)
                val valColor = if (lbl == "STATUS") statusColorInt(data.statusNormalized) else palette.ink
                OsPdfTypography.applyStyle(textPaint, 9.2f, valColor, OsPdfTypography.bold, Paint.Align.LEFT)
                c.drawText(truncateText(value, textPaint, colW - 16f), cx, y + 32f, textPaint)
            }
            y += stripH + 12f
        }

        // Optional Specific Activity Banner if present
        if (data.os.atividadeEspecifica.isNotBlank()) {
            val actLines = wrapText(data.os.atividadeEspecifica, textPaint.apply {
                OsPdfTypography.applyStyle(this, 9.5f, palette.ink, OsPdfTypography.semiBold)
            }, contentW - 24f)
            val boxH = 22f + actLines.size * 13f
            ensureSpace(boxH + 10f)
            val c = canvas!!
            fillPaint.color = Color.WHITE
            val r = RectF(marginL, y, PAGE_WIDTH - marginR, y + boxH)
            c.drawRoundRect(r, 7f, 7f, fillPaint)
            strokePaint.color = palette.border
            strokePaint.strokeWidth = 0.8f
            c.drawRoundRect(r, 7f, 7f, strokePaint)
            fillPaint.color = palette.accent
            c.drawRoundRect(RectF(marginL, y, marginL + 3.5f, y + boxH), 2f, 2f, fillPaint)

            OsPdfTypography.applyStyle(textPaint, 7f, palette.accent, OsPdfTypography.bold, Paint.Align.LEFT, 0.04f)
            c.drawText("ATIVIDADE / OBJETO DO ATENDIMENTO", marginL + 12f, y + 14f, textPaint)
            OsPdfTypography.applyStyle(textPaint, 9.5f, palette.ink, OsPdfTypography.semiBold)
            var ty = y + 27f
            actLines.forEach { line ->
                c.drawText(line, marginL + 12f, ty, textPaint)
                ty += 13f
            }
            y += boxH + 12f
        }

        // 2. Stacked Full-Width Info Cards: Cliente (top) + Equipamento e Atendimento (below)
        run {
            val radius = if (template == OrdemServicoPdfTemplate.CORPORATIVO_FORMAL) 3f else 8f
            val lineH = 12.5f
            val colGap = 16f

            fun drawStackedInfoCard(title: String, fields: List<Pair<String, String>>) {
                val safeFields = if (fields.isEmpty()) listOf("Informação" to "Não informado") else fields
                val useTwoCols = safeFields.size >= 2
                val colW = if (useTwoCols) (contentW - 20f - colGap) / 2f else (contentW - 20f)
                val labelColW = 58f
                val valMaxW = (colW - labelColW).coerceAtLeast(60f)

                OsPdfTypography.applyStyle(textPaint, 8.5f, palette.ink, OsPdfTypography.semiBold)
                val prepared = safeFields.map { (k, v) ->
                    k to wrapText(v, textPaint, valMaxW).take(2)
                }

                // Pair fields into rows (1 or 2 columns per row)
                val rows = mutableListOf<List<Pair<String, List<String>>>>()
                if (!useTwoCols) {
                    prepared.forEach { rows.add(listOf(it)) }
                } else {
                    var i = 0
                    while (i < prepared.size) {
                        if (i + 1 < prepared.size) {
                            rows.add(listOf(prepared[i], prepared[i + 1]))
                            i += 2
                        } else {
                            // Last odd item spans full width cleanly
                            val (k, _) = prepared[i]
                            val fullValLines = wrapText(safeFields[i].second, textPaint, (contentW - 20f - labelColW)).take(2)
                            rows.add(listOf(k to fullValLines))
                            i += 1
                        }
                    }
                }

                val rowHeights = rows.map { rowItems ->
                    val maxLines = rowItems.maxOf { it.second.size.coerceAtLeast(1) }
                    maxLines * lineH + 4f
                }
                val cardH = 23f + rowHeights.sum() + 6f

                ensureSpace(cardH + 10f)
                val c = canvas!!
                val rect = RectF(marginL, y, PAGE_WIDTH - marginR, y + cardH)
                fillPaint.color = if (template == OrdemServicoPdfTemplate.MINIMALISTA) Color.WHITE else palette.surfaceSoft
                c.drawRoundRect(rect, radius, radius, fillPaint)
                strokePaint.color = palette.border
                strokePaint.strokeWidth = 0.8f
                c.drawRoundRect(rect, radius, radius, strokePaint)

                // Card Title (sem linha abaixo)
                OsPdfTypography.applyStyle(textPaint, 7.4f, palette.primary, OsPdfTypography.bold, Paint.Align.LEFT, 0.05f)
                c.drawText(title, marginL + 10f, y + 15f, textPaint)

                var ry = y + 29f
                rows.forEachIndexed { rIdx, rowItems ->
                    rowItems.forEachIndexed { cIdx, (k, lines) ->
                        val cellX = marginL + 10f + if (cIdx == 1) (colW + colGap) else 0f
                        OsPdfTypography.applyStyle(textPaint, 7.8f, palette.muted, OsPdfTypography.medium)
                        c.drawText("$k:", cellX, ry, textPaint)
                        OsPdfTypography.applyStyle(textPaint, 8.5f, palette.ink, OsPdfTypography.semiBold)
                        lines.forEachIndexed { li, lText ->
                            c.drawText(lText, cellX + labelColW, ry + li * lineH, textPaint)
                        }
                    }
                    ry += rowHeights[rIdx]
                }

                y += cardH + 10f
            }

            drawStackedInfoCard("DADOS DO CLIENTE", data.clientFields)
            drawStackedInfoCard("EQUIPAMENTO E ATENDIMENTO", data.equipFields)
            y += 2f
        }

        // 3. Ocorrência / Sintoma Relatado
        if (data.os.descricao.isNotBlank()) {
            drawTextSection(
                title = "OCORRÊNCIA / SINTOMA RELATADO",
                body = data.os.descricao,
                marginL = marginL,
                contentW = contentW,
                palette = palette,
                template = template,
                textPaint = textPaint,
                fillPaint = fillPaint,
                strokePaint = strokePaint,
                ensureSpace = ::ensureSpace,
                getCanvas = { canvas!! },
                getY = { y },
                setY = { y = it }
            )
        }

        // 4. Diagnóstico Técnico & Serviço Executado
        if (data.os.diagnosticoTecnico.isNotBlank()) {
            drawTextSection(
                title = "DIAGNÓSTICO TÉCNICO E SERVIÇO EXECUTADO",
                body = data.os.diagnosticoTecnico,
                marginL = marginL,
                contentW = contentW,
                palette = palette,
                template = template,
                textPaint = textPaint,
                fillPaint = fillPaint,
                strokePaint = strokePaint,
                ensureSpace = ::ensureSpace,
                getCanvas = { canvas!! },
                getY = { y },
                setY = { y = it }
            )
        }

        // 5. Medições Técnicas (4-column telemetry gauges when available)
        if (data.measurements.isNotEmpty()) {
            val blockH = 62f
            ensureSpace(blockH + 12f)
            val c = canvas!!
            drawSectionHeading(c, "MEDIÇÕES TÉCNICAS DE CAMPO", marginL, y, contentW, palette, template, textPaint, fillPaint, strokePaint)
            y += 18f

            val gap = 8f
            val count = data.measurements.size
            val tileW = (contentW - gap * (count - 1)) / count
            val tileH = 40f
            val radius = if (template == OrdemServicoPdfTemplate.CORPORATIVO_FORMAL) 3f else 7f

            data.measurements.forEachIndexed { idx, (label, rawVal, unit) ->
                val tx = marginL + idx * (tileW + gap)
                val rect = RectF(tx, y, tx + tileW, y + tileH)
                fillPaint.color = palette.surfaceSoft
                c.drawRoundRect(rect, radius, radius, fillPaint)
                strokePaint.color = palette.border
                strokePaint.strokeWidth = 0.8f
                c.drawRoundRect(rect, radius, radius, strokePaint)

                OsPdfTypography.applyStyle(textPaint, 7.2f, palette.muted, OsPdfTypography.bold, Paint.Align.CENTER)
                c.drawText(label.uppercase(Locale.ROOT), tx + tileW / 2f, y + 14f, textPaint)
                OsPdfTypography.applyStyle(textPaint, 11.5f, palette.primary, OsPdfTypography.bold, Paint.Align.CENTER)
                c.drawText("$rawVal $unit", tx + tileW / 2f, y + 31f, textPaint)
            }
            y += tileH + 14f
        }

        // 6. Peças Utilizadas (Structured Table)
        if (data.parts.isNotEmpty()) {
            val headerH = 22f
            ensureSpace(18f + headerH + 22f)
            drawSectionHeading(canvas!!, "PEÇAS E ACESSÓRIOS UTILIZADOS", marginL, y, contentW, palette, template, textPaint, fillPaint, strokePaint)
            y += 18f

            fun drawPartsTableHeader(c: Canvas) {
                val r = RectF(marginL, y, PAGE_WIDTH - marginR, y + headerH)
                fillPaint.color = palette.tableHeaderBg
                val rad = if (template == OrdemServicoPdfTemplate.CORPORATIVO_FORMAL) 2f else 5f
                c.drawRoundRect(r, rad, rad, fillPaint)

                OsPdfTypography.applyStyle(textPaint, 7.6f, palette.tableHeaderText, OsPdfTypography.bold, Paint.Align.LEFT)
                c.drawText("DESCRIÇÃO DA PEÇA", marginL + 8f, y + 14f, textPaint)
                OsPdfTypography.applyStyle(textPaint, 7.6f, palette.tableHeaderText, OsPdfTypography.bold, Paint.Align.CENTER)
                c.drawText("QTD", PAGE_WIDTH - marginR - 148f, y + 14f, textPaint)
                OsPdfTypography.applyStyle(textPaint, 7.6f, palette.tableHeaderText, OsPdfTypography.bold, Paint.Align.RIGHT)
                c.drawText("UNITÁRIO", PAGE_WIDTH - marginR - 72f, y + 14f, textPaint)
                c.drawText("SUBTOTAL", PAGE_WIDTH - marginR - 8f, y + 14f, textPaint)
                y += headerH
            }

            drawPartsTableHeader(canvas!!)

            data.parts.forEachIndexed { idx, part ->
                val rowH = 21f
                if (y + rowH > maxY) {
                    startNewPage(isContinuation = true)
                    drawPartsTableHeader(canvas!!)
                }
                val c = canvas!!
                if (idx % 2 == 1) {
                    fillPaint.color = palette.surfaceAltRow
                    c.drawRect(marginL, y, PAGE_WIDTH - marginR, y + rowH, fillPaint)
                }
                strokePaint.color = palette.border
                strokePaint.strokeWidth = 0.5f
                c.drawLine(marginL, y + rowH, PAGE_WIDTH - marginR, y + rowH, strokePaint)

                val desc = if (part.marca.isNotBlank()) "${part.nome} (${part.marca})" else part.nome
                OsPdfTypography.applyStyle(textPaint, 8.6f, palette.ink, OsPdfTypography.medium, Paint.Align.LEFT)
                c.drawText(truncateText(desc, textPaint, contentW - 185f), marginL + 8f, y + 14f, textPaint)

                val qtdStr = if (part.quantidade % 1.0 == 0.0) {
                    "${part.quantidade.toInt()} ${part.unidade}"
                } else {
                    String.format(Locale.forLanguageTag("pt-BR"), "%.1f %s", part.quantidade, part.unidade)
                }
                OsPdfTypography.applyStyle(textPaint, 8.4f, palette.body, OsPdfTypography.regular, Paint.Align.CENTER)
                c.drawText(qtdStr, PAGE_WIDTH - marginR - 148f, y + 14f, textPaint)

                OsPdfTypography.applyStyle(textPaint, 8.4f, palette.body, OsPdfTypography.regular, Paint.Align.RIGHT)
                c.drawText(currency.format(part.precoUnitario), PAGE_WIDTH - marginR - 72f, y + 14f, textPaint)

                OsPdfTypography.applyStyle(textPaint, 8.6f, palette.ink, OsPdfTypography.bold, Paint.Align.RIGHT)
                c.drawText(currency.format(part.subtotal), PAGE_WIDTH - marginR - 8f, y + 14f, textPaint)

                y += rowH
            }
            y += 12f
        }

        // 7. Full-Width Financial Summary Strip (clean, no redundant status block)
        run {
            val boxH = 48f
            ensureSpace(boxH + 14f)
            val c = canvas!!
            val rect = RectF(marginL, y, PAGE_WIDTH - marginR, y + boxH)
            val radius = if (template == OrdemServicoPdfTemplate.CORPORATIVO_FORMAL) 3f else 8f

            fillPaint.color = palette.totalBg
            c.drawRoundRect(rect, radius, radius, fillPaint)
            strokePaint.color = if (template == OrdemServicoPdfTemplate.GRAFITE_PRO) palette.accent else palette.border
            strokePaint.strokeWidth = 0.9f
            c.drawRoundRect(rect, radius, radius, strokePaint)

            val colW = contentW / 3f
            val divColor = if (template == OrdemServicoPdfTemplate.GRAFITE_PRO) Color.parseColor("#334155") else palette.border

            // Col 1: Mão de Obra / Serviço
            OsPdfTypography.applyStyle(textPaint, 7.2f, palette.totalText, OsPdfTypography.bold, Paint.Align.LEFT, 0.04f)
            c.drawText("MÃO DE OBRA / SERVIÇO", marginL + 12f, y + 17f, textPaint)
            OsPdfTypography.applyStyle(textPaint, 10.5f, palette.totalText, OsPdfTypography.semiBold, Paint.Align.LEFT)
            c.drawText(currency.format(data.valorServico), marginL + 12f, y + 35f, textPaint)

            // Divider 1
            strokePaint.color = divColor
            strokePaint.strokeWidth = 0.7f
            c.drawLine(marginL + colW, y + 10f, marginL + colW, y + boxH - 10f, strokePaint)

            // Col 2: Peças e Acessórios
            OsPdfTypography.applyStyle(textPaint, 7.2f, palette.totalText, OsPdfTypography.bold, Paint.Align.LEFT, 0.04f)
            c.drawText("PEÇAS E ACESSÓRIOS", marginL + colW + 12f, y + 17f, textPaint)
            OsPdfTypography.applyStyle(textPaint, 10.5f, palette.totalText, OsPdfTypography.semiBold, Paint.Align.LEFT)
            c.drawText(currency.format(data.valorPecas), marginL + colW + 12f, y + 35f, textPaint)

            // Divider 2
            c.drawLine(marginL + colW * 2f, y + 10f, marginL + colW * 2f, y + boxH - 10f, strokePaint)

            // Col 3: Total Geral
            OsPdfTypography.applyStyle(textPaint, 7.4f, palette.totalText, OsPdfTypography.bold, Paint.Align.RIGHT, 0.05f)
            c.drawText("TOTAL GERAL", PAGE_WIDTH - marginR - 12f, y + 17f, textPaint)
            OsPdfTypography.applyStyle(textPaint, 13f, palette.totalAmountColor, OsPdfTypography.bold, Paint.Align.RIGHT)
            c.drawText(currency.format(data.valorTotal), PAGE_WIDTH - marginR - 12f, y + 36f, textPaint)

            y += boxH + 16f
        }

        // 8. Conditional Signatures Section (completely omitted if includeSignatures == false)
        if (includeSignatures) {
            val sigBlockH = 92f
            ensureSpace(sigBlockH + 8f)
            val c = canvas!!

            drawSectionHeading(c, "ASSINATURAS", marginL, y, contentW, palette, template, textPaint, fillPaint, strokePaint)
            y += 16f

            val gap = 28f
            val sigW = (contentW - gap) / 2f
            val lineY = y + 48f

            // Left: Técnico Responsável
            val leftX = marginL
            data.technicianSignatureBitmap?.let { bmp ->
                drawBitmapFitted(c, bmp, RectF(leftX + 16f, y + 2f, leftX + sigW - 16f, lineY - 4f))
            }
            strokePaint.color = palette.muted
            strokePaint.strokeWidth = 0.8f
            c.drawLine(leftX, lineY, leftX + sigW, lineY, strokePaint)

            OsPdfTypography.applyStyle(textPaint, 8.5f, palette.ink, OsPdfTypography.bold, Paint.Align.CENTER)
            c.drawText(
                truncateText(data.tecnico?.nome?.ifBlank { data.companyName } ?: data.companyName, textPaint, sigW),
                leftX + sigW / 2f,
                lineY + 12f,
                textPaint
            )
            OsPdfTypography.applyStyle(textPaint, 7.4f, palette.muted, OsPdfTypography.regular, Paint.Align.CENTER)
            val techSub = data.tecnico?.creaCft?.takeIf { it.isNotBlank() }?.let { "Técnico Responsável • CFT/CREA $it" }
                ?: "Técnico Responsável"
            c.drawText(truncateText(techSub, textPaint, sigW), leftX + sigW / 2f, lineY + 23f, textPaint)

            // Right: Cliente / Responsável
            val rightX = marginL + sigW + gap
            data.clientSignatureBitmap?.let { bmp ->
                drawBitmapFitted(c, bmp, RectF(rightX + 16f, y + 2f, rightX + sigW - 16f, lineY - 4f))
            }
            strokePaint.color = palette.muted
            strokePaint.strokeWidth = 0.8f
            c.drawLine(rightX, lineY, rightX + sigW, lineY, strokePaint)

            val signerName = data.os.assinaturaClienteNome.ifBlank { data.cliente.nome }
            OsPdfTypography.applyStyle(textPaint, 8.5f, palette.ink, OsPdfTypography.bold, Paint.Align.CENTER)
            c.drawText(truncateText(signerName, textPaint, sigW), rightX + sigW / 2f, lineY + 12f, textPaint)
            OsPdfTypography.applyStyle(textPaint, 7.4f, palette.muted, OsPdfTypography.regular, Paint.Align.CENTER)
            c.drawText("Cliente / Responsável pelo Recebimento", rightX + sigW / 2f, lineY + 23f, textPaint)

            y = lineY + 34f
        }

        // 9. Photographic Evidence (rendered on real export; skipped in fast page-1 thumbnail preview)
        if (!isPreview && data.photos.isNotEmpty()) {
            val loadedPhotos = data.photos.take(6).mapIndexedNotNull { idx, uriStr ->
                loadPhotoBitmap(context, uriStr)?.let { bmp -> (idx + 1) to bmp }
            }
            try {
                if (loadedPhotos.isNotEmpty()) {
                    ensureSpace(165f)
                    drawSectionHeading(canvas!!, "REGISTRO FOTOGRÁFICO DO ATENDIMENTO", marginL, y, contentW, palette, template, textPaint, fillPaint, strokePaint)
                    y += 18f

                    val colGap = 12f
                    val imgW = (contentW - colGap) / 2f
                    val imgH = 132f
                    var i = 0
                    while (i < loadedPhotos.size) {
                        ensureSpace(imgH + 22f)
                        val c = canvas!!
                        for (col in 0..1) {
                            val itemIdx = i + col
                            if (itemIdx >= loadedPhotos.size) break
                            val (photoNum, bmp) = loadedPhotos[itemIdx]
                            val px = marginL + col * (imgW + colGap)
                            val frame = RectF(px, y, px + imgW, y + imgH)
                            fillPaint.color = palette.surfaceSoft
                            c.drawRoundRect(frame, 6f, 6f, fillPaint)
                            drawBitmapFitted(c, bmp, RectF(px + 4f, y + 4f, px + imgW - 4f, y + imgH - 18f))
                            strokePaint.color = palette.border
                            strokePaint.strokeWidth = 0.8f
                            c.drawRoundRect(frame, 6f, 6f, strokePaint)
                            OsPdfTypography.applyStyle(textPaint, 7.6f, palette.muted, OsPdfTypography.medium, Paint.Align.CENTER)
                            c.drawText("Foto $photoNum", px + imgW / 2f, y + imgH - 5f, textPaint)
                        }
                        y += imgH + 12f
                        i += 2
                    }
                }
            } finally {
                loadedPhotos.forEach { (_, bmp) ->
                    try {
                        if (!bmp.isRecycled) bmp.recycle()
                    } catch (_: Exception) {}
                }
            }
        }

        currentPage?.let { document.finishPage(it) }

        if (totalPages == null) {
            document.close()
            return null to pageNumber
        }

        val outFile = if (isPreview) {
            File(context.cacheDir, "preview_os_${template.id}_${if (data.companyLogoBitmap != null) 1 else 0}_${if (includeSignatures) 1 else 0}.pdf")
        } else {
            val fileName = buildOrdemServicoPdfFileName(data.cliente.nome, data.osDisplayNumber)
            File(context.cacheDir, fileName)
        }
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile to pageNumber
    }

    private fun drawFirstPageHeader(
        c: Canvas,
        data: OsCompiledData,
        template: OrdemServicoPdfTemplate,
        palette: OsTemplatePalette,
        marginL: Float,
        marginR: Float,
        contentW: Float,
        textPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint
    ): Float {
        return when (template) {
            OrdemServicoPdfTemplate.GRAFITE_PRO,
            OrdemServicoPdfTemplate.CLIMA_ESMERALDA -> {
                val bannerH = 98f
                fillPaint.color = palette.headerBg
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), bannerH, fillPaint)
                fillPaint.color = palette.accent
                c.drawRect(0f, bannerH - 3.5f, PAGE_WIDTH.toFloat(), bannerH, fillPaint)

                var textStartX = marginL
                data.companyLogoBitmap?.let { logo ->
                    val logoBox = RectF(marginL, 18f, marginL + 60f, 78f)
                    if (isLogoDarkAndTransparent(logo)) {
                        fillPaint.color = Color.WHITE
                        c.drawRoundRect(logoBox, 8f, 8f, fillPaint)
                        drawBitmapFitted(c, logo, RectF(logoBox.left + 4f, logoBox.top + 4f, logoBox.right - 4f, logoBox.bottom - 4f))
                    } else {
                        drawBitmapFitted(c, logo, logoBox)
                    }
                    textStartX = marginL + 72f
                }

                val leftMaxW = contentW - (textStartX - marginL) - 145f
                OsPdfTypography.applyStyle(textPaint, 14f, palette.headerText, OsPdfTypography.bold, Paint.Align.LEFT)
                c.drawText(truncateText(data.companyName, textPaint, leftMaxW), textStartX, 38f, textPaint)

                var infoY = 53f
                if (data.companySlogan.isNotBlank()) {
                    OsPdfTypography.applyStyle(textPaint, 8.2f, palette.headerMuted, OsPdfTypography.regular, Paint.Align.LEFT)
                    c.drawText(truncateText(data.companySlogan, textPaint, leftMaxW), textStartX, infoY, textPaint)
                    infoY += 12f
                }
                val contactLine = listOfNotNull(
                    data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
                    data.companyPhone.takeIf { it.isNotBlank() }
                ).joinToString("  •  ")
                if (contactLine.isNotBlank()) {
                    OsPdfTypography.applyStyle(textPaint, 7.8f, palette.headerMuted, OsPdfTypography.medium, Paint.Align.LEFT)
                    c.drawText(truncateText(contactLine, textPaint, leftMaxW), textStartX, infoY, textPaint)
                }

                // Right OS badge (sem status no cabeçalho)
                OsPdfTypography.applyStyle(textPaint, 7.8f, palette.headerMuted, OsPdfTypography.bold, Paint.Align.RIGHT, 0.06f)
                c.drawText("ORDEM DE SERVIÇO", PAGE_WIDTH - marginR, 42f, textPaint)
                OsPdfTypography.applyStyle(textPaint, 20f, Color.WHITE, OsPdfTypography.bold, Paint.Align.RIGHT)
                c.drawText("#${data.osDisplayNumber}", PAGE_WIDTH - marginR, 65f, textPaint)

                bannerH + 14f
            }

            OrdemServicoPdfTemplate.CORPORATIVO_FORMAL -> {
                val topY = 24f
                val boxH = 74f
                val rightBoxW = 165f
                val leftBoxW = contentW - rightBoxW

                val fullRect = RectF(marginL, topY, PAGE_WIDTH - marginR, topY + boxH)
                fillPaint.color = Color.WHITE
                c.drawRect(fullRect, fillPaint)
                strokePaint.color = palette.primary
                strokePaint.strokeWidth = 1.1f
                c.drawRect(fullRect, strokePaint)
                c.drawLine(marginL + leftBoxW, topY, marginL + leftBoxW, topY + boxH, strokePaint)

                var tx = marginL + 10f
                data.companyLogoBitmap?.let { logo ->
                    drawBitmapFitted(c, logo, RectF(tx, topY + 10f, tx + 54f, topY + boxH - 10f))
                    tx += 64f
                }
                val maxNameW = leftBoxW - (tx - marginL) - 10f
                OsPdfTypography.applyStyle(textPaint, 13f, palette.primary, OsPdfTypography.bold, Paint.Align.LEFT)
                c.drawText(truncateText(data.companyName, textPaint, maxNameW), tx, topY + 28f, textPaint)
                OsPdfTypography.applyStyle(textPaint, 8f, palette.body, OsPdfTypography.regular, Paint.Align.LEFT)
                val sub1 = listOfNotNull(
                    data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
                    data.companyPhone.takeIf { it.isNotBlank() }
                ).joinToString("  |  ")
                if (sub1.isNotBlank()) c.drawText(truncateText(sub1, textPaint, maxNameW), tx, topY + 43f, textPaint)
                if (data.companyEmail.isNotBlank()) {
                    c.drawText(truncateText(data.companyEmail, textPaint, maxNameW), tx, topY + 56f, textPaint)
                }

                // Right formal box
                fillPaint.color = palette.primary
                c.drawRect(marginL + leftBoxW, topY, PAGE_WIDTH - marginR, topY + 24f, fillPaint)
                OsPdfTypography.applyStyle(textPaint, 8.2f, Color.WHITE, OsPdfTypography.bold, Paint.Align.CENTER, 0.05f)
                c.drawText("ORDEM DE SERVIÇO", marginL + leftBoxW + rightBoxW / 2f, topY + 15f, textPaint)

                OsPdfTypography.applyStyle(textPaint, 17f, palette.ink, OsPdfTypography.bold, Paint.Align.CENTER)
                c.drawText("#${data.osDisplayNumber}", marginL + leftBoxW + rightBoxW / 2f, topY + 54f, textPaint)

                topY + boxH + 14f
            }

            else -> {
                // EXECUTIVO_EMPRESA, ENGENHARIA_SLATE, MINIMALISTA
                val topY = if (template == OrdemServicoPdfTemplate.EXECUTIVO_EMPRESA) 22f else 26f
                var tx = marginL
                data.companyLogoBitmap?.let { logo ->
                    drawBitmapFitted(c, logo, RectF(marginL, topY, marginL + 58f, topY + 58f))
                    tx = marginL + 68f
                }

                val leftMaxW = contentW - (tx - marginL) - 150f
                OsPdfTypography.applyStyle(textPaint, 14.5f, palette.ink, OsPdfTypography.bold, Paint.Align.LEFT)
                c.drawText(truncateText(data.companyName, textPaint, leftMaxW), tx, topY + 20f, textPaint)

                var iy = topY + 34f
                if (data.companySlogan.isNotBlank()) {
                    OsPdfTypography.applyStyle(textPaint, 8.2f, palette.muted, OsPdfTypography.regular, Paint.Align.LEFT)
                    c.drawText(truncateText(data.companySlogan, textPaint, leftMaxW), tx, iy, textPaint)
                    iy += 12f
                }
                val contact = listOfNotNull(
                    data.companyCnpj.takeIf { it.isNotBlank() }?.let { "CNPJ: $it" },
                    data.companyPhone.takeIf { it.isNotBlank() },
                    data.companyEmail.takeIf { it.isNotBlank() }
                ).joinToString("  •  ")
                if (contact.isNotBlank()) {
                    OsPdfTypography.applyStyle(textPaint, 7.7f, palette.muted, OsPdfTypography.medium, Paint.Align.LEFT)
                    c.drawText(truncateText(contact, textPaint, leftMaxW), tx, iy, textPaint)
                }

                // Right title block (sem status no cabeçalho)
                OsPdfTypography.applyStyle(textPaint, 7.8f, palette.primary, OsPdfTypography.bold, Paint.Align.RIGHT, 0.06f)
                c.drawText("ORDEM DE SERVIÇO", PAGE_WIDTH - marginR, topY + 22f, textPaint)
                OsPdfTypography.applyStyle(textPaint, 20f, palette.ink, OsPdfTypography.bold, Paint.Align.RIGHT)
                c.drawText("#${data.osDisplayNumber}", PAGE_WIDTH - marginR, topY + 45f, textPaint)

                val divY = topY + 69f
                strokePaint.color = if (template == OrdemServicoPdfTemplate.MINIMALISTA) palette.border else palette.primary
                strokePaint.strokeWidth = if (template == OrdemServicoPdfTemplate.MINIMALISTA) 0.8f else 1.4f
                c.drawLine(marginL, divY, PAGE_WIDTH - marginR, divY, strokePaint)

                divY + 12f
            }
        }
    }

    private fun drawSectionHeading(
        c: Canvas,
        title: String,
        marginL: Float,
        y: Float,
        contentW: Float,
        palette: OsTemplatePalette,
        template: OrdemServicoPdfTemplate,
        textPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        if (template == OrdemServicoPdfTemplate.MINIMALISTA) {
            OsPdfTypography.applyStyle(textPaint, 8.2f, palette.ink, OsPdfTypography.bold, Paint.Align.LEFT, 0.06f)
            c.drawText(title, marginL, y + 10f, textPaint)
        } else {
            fillPaint.color = palette.primary
            c.drawRoundRect(RectF(marginL, y + 1f, marginL + 3.5f, y + 12f), 1.5f, 1.5f, fillPaint)
            OsPdfTypography.applyStyle(textPaint, 8.2f, palette.primaryDark, OsPdfTypography.bold, Paint.Align.LEFT, 0.05f)
            c.drawText(title, marginL + 8f, y + 10.5f, textPaint)
        }
    }

    private fun drawTextSection(
        title: String,
        body: String,
        marginL: Float,
        contentW: Float,
        palette: OsTemplatePalette,
        template: OrdemServicoPdfTemplate,
        textPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint,
        ensureSpace: (Float) -> Unit,
        getCanvas: () -> Canvas,
        getY: () -> Float,
        setY: (Float) -> Unit
    ) {
        OsPdfTypography.applyStyle(textPaint, 8.9f, palette.body, OsPdfTypography.regular)
        val lines = wrapText(body, textPaint, contentW - 20f)
        val lineH = 13.5f
        val boxH = (lines.size * lineH + 16f).coerceAtLeast(30f)
        ensureSpace(18f + boxH + 12f)

        val c = getCanvas()
        var y = getY()
        drawSectionHeading(c, title, marginL, y, contentW, palette, template, textPaint, fillPaint, strokePaint)
        y += 18f

        val rect = RectF(marginL, y, marginL + contentW, y + boxH)
        val rad = if (template == OrdemServicoPdfTemplate.CORPORATIVO_FORMAL) 3f else 7f
        fillPaint.color = if (template == OrdemServicoPdfTemplate.MINIMALISTA) Color.WHITE else palette.surfaceSoft
        c.drawRoundRect(rect, rad, rad, fillPaint)
        strokePaint.color = palette.border
        strokePaint.strokeWidth = 0.75f
        c.drawRoundRect(rect, rad, rad, strokePaint)

        OsPdfTypography.applyStyle(textPaint, 8.9f, palette.body, OsPdfTypography.regular)
        var ty = y + 16f
        lines.forEach { line ->
            c.drawText(line, marginL + 10f, ty, textPaint)
            ty += lineH
        }
        setY(y + boxH + 12f)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.replace("\r\n", "\n").split("\n").forEach { paragraph ->
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                if (result.isNotEmpty()) result.add("")
                return@forEach
            }
            var current = words[0]
            for (i in 1 until words.size) {
                val candidate = "$current ${words[i]}"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    result.add(current)
                    current = words[i]
                }
            }
            result.add(current)
        }
        return result.ifEmpty { listOf("") }
    }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + "…"
    }

    private fun drawBitmapFitted(c: Canvas, bmp: Bitmap, target: RectF) {
        if (bmp.width <= 0 || bmp.height <= 0) return
        val scale = min(target.width() / bmp.width.toFloat(), target.height() / bmp.height.toFloat())
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val left = target.left + (target.width() - dw) / 2f
        val top = target.top + (target.height() - dh) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), paint)
    }

    private fun decodeBase64Bitmap(base64Str: String): Bitmap? {
        return try {
            val clean = base64Str.substringAfter("base64,", base64Str).trim()
            if (clean.isBlank()) return null
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadPhotoBitmap(context: Context, uriStr: String): Bitmap? {
        return try {
            val raw = uriStr.trim()
            if (raw.isBlank()) return null
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            when {
                raw.startsWith("http://") || raw.startsWith("https://") -> {
                    val conn = (URL(raw).openConnection() as? HttpURLConnection)?.apply {
                        connectTimeout = 4000
                        readTimeout = 4000
                    }
                    try {
                        if (conn != null && conn.responseCode in 200..299) {
                            conn.inputStream.use { BitmapFactory.decodeStream(it, null, opts) }
                        } else null
                    } finally {
                        conn?.disconnect()
                    }
                }
                raw.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(raw))?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                }
                else -> {
                    val f = File(raw.removePrefix("file://"))
                    if (f.exists() && f.length() > 0L) BitmapFactory.decodeFile(f.absolutePath, opts) else null
                }
            }
        } catch (_: Exception) {
            null
        }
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
                                    FileOutputStream(cacheFile).use { output -> input.copyTo(output) }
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
            } else decoded
        } catch (_: Exception) {
            null
        }
    }

    private fun isLogoDarkAndTransparent(bitmap: Bitmap): Boolean {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val stepX = (w / 20).coerceAtLeast(1)
        val stepY = (h / 20).coerceAtLeast(1)
        var hasTransparent = false
        var lumSum = 0f
        var opaqueCount = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bitmap.getPixel(x, y)
                val alpha = Color.alpha(px)
                if (alpha < 200) {
                    hasTransparent = true
                } else {
                    val lum = (0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px)) / 255f
                    lumSum += lum
                    opaqueCount++
                }
                x += stepX
            }
            y += stepY
        }
        val avgLum = if (opaqueCount > 0) lumSum / opaqueCount else 1f
        return hasTransparent && avgLum < 0.42f
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).roundToInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun blendWithWhite(color: Int, whiteRatio: Float): Int {
        val inv = 1f - whiteRatio
        val r = (Color.red(color) * inv + 255f * whiteRatio).roundToInt().coerceIn(0, 255)
        val g = (Color.green(color) * inv + 255f * whiteRatio).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(color) * inv + 255f * whiteRatio).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
