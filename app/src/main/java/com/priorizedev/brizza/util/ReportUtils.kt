package com.priorizedev.brizza.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.core.content.FileProvider
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.PmocEquipamento
import com.priorizedev.brizza.data.model.Laudo
import com.priorizedev.brizza.data.model.Orcamento
import com.priorizedev.brizza.ui.screens.deserializeSelectedPecas
import com.priorizedev.brizza.ui.screens.serializeSelectedPecas
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportUtils {

    fun base64ToBitmap(base64Str: String): Bitmap? {
        if (base64Str.isEmpty()) return null
        return try {
            val cleaned = base64Str.substringAfter(",") // bypass any data:image/png;base64 header
            val decodedBytes = Base64.decode(cleaned, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 85, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    private fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    private fun formatNumeroOrdem(numero: String): String {
        val digits = numero.filter { it.isDigit() }
        return if (digits.isNotEmpty()) {
            val value = digits.toLongOrNull() ?: 1L
            val formatted = String.format(Locale.getDefault(), "%05d", value % 100000)
            "${formatted.substring(0, 4)}-${formatted.substring(4)}"
        } else {
            "0000-0"
        }
    }

    fun getCompanyPrimaryHex(context: Context): String {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        return sharedPrefs.getString("company_color", "#0284C7") ?: "#0284C7"
    }

    fun getCompanyPrimaryColor(context: Context): Int {
        val hex = getCompanyPrimaryHex(context)
        val formatted = if (hex.trim().startsWith("#")) hex.trim() else "#${hex.trim()}"
        return try {
            Color.parseColor(formatted)
        } catch (e: Exception) {
            Color.parseColor("#0284C7")
        }
    }

    fun generateOrdemServicoPdfTipoA(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()
        val primaryColor = getCompanyPrimaryColor(context)

        val pdfDocument = PdfDocument()
        val paintText = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#263238")
            textSize = 10f
        }
        val paintLine = Paint().apply {
            color = Color.parseColor("#CFD8DC")
            strokeWidth = 1f
        }
        val paintAccent = Paint().apply {
            color = primaryColor
            isAntiAlias = true
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create() // A4 Size
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        fun drawHeader() {
            // Rounded header card with nice margin to avoid printer clipping
            val headerRect = RectF(30f, 25f, 565f, 95f)
            canvas.drawRoundRect(headerRect, 8f, 8f, paintAccent)

            paintText.color = Color.WHITE
            paintText.textSize = 16f
            paintText.isFakeBoldText = true
            val displayTitle = if (companyName.length > 30) companyName.take(28) + "..." else companyName
            val metaLineA = buildList {
                add("Ordem de Serviço Digital")
                if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
            }.joinToString(" | ")

            if (companySlogan.isNotBlank()) {
                canvas.drawText(displayTitle, 45f, 47f, paintText)

                paintText.textSize = 9f
                paintText.isFakeBoldText = true
                paintText.color = Color.parseColor("#E0F2FE")
                val displaySlogan = if (companySlogan.length > 48) companySlogan.take(45) + "..." else companySlogan
                canvas.drawText(displaySlogan, 45f, 63f, paintText)

                paintText.textSize = 9f
                paintText.isFakeBoldText = false
                paintText.color = Color.parseColor("#93C5FD")
                canvas.drawText(metaLineA, 45f, 80f, paintText)
            } else {
                canvas.drawText(displayTitle, 45f, 56f, paintText)

                paintText.textSize = 9.5f
                paintText.isFakeBoldText = false
                paintText.color = Color.parseColor("#93C5FD") // soft light blue
                canvas.drawText(metaLineA, 45f, 78f, paintText)
            }

            paintText.color = Color.WHITE
            paintText.textSize = 11f
            paintText.isFakeBoldText = true
            canvas.drawText("Nº OS: ${formatNumeroOrdem(os.numeroOrdem)}", 430f, 54f, paintText)

            paintText.textSize = 9.5f
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#93C5FD")
            canvas.drawText("Gerado em: ${formatDate(os.dataCriacao)}", 410f, 76f, paintText)

            // Reset Paint
            paintText.color = Color.parseColor("#263238")
            paintText.isFakeBoldText = false
            paintText.textSize = 10f
        }

        val dataEmissao = if (os.dataCriacao > 0L) formatDate(os.dataCriacao) else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

        fun drawFooterA() {
            canvas.drawLine(30f, 810f, 565f, 810f, paintLine)
            val footerPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#94A3B8")
                textSize = 8f
            }
            canvas.drawText("$companyName • Documento gerado por Brizza Pro • $dataEmissao", 30f, 824f, footerPaint)
            val pageStr = "Página $pageNum"
            val pageStrWidth = footerPaint.measureText(pageStr)
            canvas.drawText(pageStr, 565f - pageStrWidth, 824f, footerPaint)
        }

        drawHeader()
        drawFooterA()
        var y = 130f

        // Helper to check for space and dynamically spawn new pages
        fun checkAndCreateNewPage(neededHeight: Float) {
            if (y + neededHeight > 785f) {
                drawFooterA()
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawHeader()
                drawFooterA()
                y = 130f
            }
        }

        fun drawSectionTitle(title: String) {
            val titlePaint = Paint().apply {
                color = Color.parseColor("#1E3A8A")
                textSize = 10.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val titleBgPaint = Paint().apply {
                color = Color.parseColor("#F0F6FC")
            }
            val accentBarPaint = Paint().apply {
                color = Color.parseColor("#1E3A8A")
            }
            // Left margin = 30f, Right margin = 565f
            canvas.drawRoundRect(RectF(30f, y - 16f, 565f, y + 4f), 4f, 4f, titleBgPaint)
            canvas.drawRect(RectF(30f, y - 16f, 34f, y + 4f), accentBarPaint)
            canvas.drawText(title.uppercase(), 42f, y - 2f, titlePaint)
            y += 20f
        }

        // 2. Cliente Box
        checkAndCreateNewPage(120f)
        drawSectionTitle("Dados do Cliente")
        paintText.textSize = 10f

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Cliente:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(cliente.nome, 105f, y, paintText)

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("CPF/CNPJ:", 310f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(cliente.documento, 390f, y, paintText)

        y += 18f

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("E-mail:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(cliente.email, 105f, y, paintText)

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Telefone:", 310f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(cliente.telefone, 390f, y, paintText)

        y += 18f

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Endereço:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(cliente.endereco, 105f, y, paintText)
        y += 30f

        // 3. Técnico Box
        checkAndCreateNewPage(100f)
        drawSectionTitle("Responsável Técnico")
        paintText.textSize = 10f
        if (tecnico != null) {
            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Técnico:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(tecnico.nome, 105f, y, paintText)

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("CREA/CFT:", 310f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(tecnico.creaCft.ifBlank { "N/I" }, 390f, y, paintText)

            y += 18f

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("E-mail:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(tecnico.email.ifBlank { "Não informado" }, 105f, y, paintText)

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Telefone:", 310f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(tecnico.telefone.ifBlank { "Não informado" }, 390f, y, paintText)
        } else {
            paintText.color = Color.parseColor("#78909C")
            canvas.drawText("Nenhum técnico específico associado à esta O.S.", 40f, y, paintText)
        }
        y += 30f

        // Empresa Responsável Box
        checkAndCreateNewPage(100f)
        drawSectionTitle("Empresa Emissora / Credenciada")
        paintText.textSize = 10f

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Razão Social:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(companyName, 120f, y, paintText)

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("CNPJ:", 310f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(companyCnpj, 390f, y, paintText)

        y += 18f

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("E-mail:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(companyEmail, 120f, y, paintText)

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Telefone:", 310f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(companyPhone, 390f, y, paintText)

        y += 30f

        // 4. Equipamento Box
        checkAndCreateNewPage(120f)
        drawSectionTitle("Dados do Equipamento")
        paintText.textSize = 10f
        if (equipamento != null) {
            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("TAG / ID:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(equipamento.tag, 115f, y, paintText)

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Marca/Modelo:", 310f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText("${equipamento.marca} / ${equipamento.modelo}", 390f, y, paintText)

            y += 18f

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Nº Série:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(equipamento.numeroSerie.ifBlank { "N/I" }, 115f, y, paintText)

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Tipo:", 310f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(equipamento.tipo, 390f, y, paintText)

            y += 18f

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Capacidade:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText("${equipamento.capacidadeBtu} BTU/h", 115f, y, paintText)

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Gás Refrig.:", 310f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText(equipamento.fluidoRefrigerante, 390f, y, paintText)

            y += 18f

            if (ambiente != null) {
                paintText.isFakeBoldText = true
                paintText.color = Color.parseColor("#1E3A8A")
                canvas.drawText("Ambiente:", 40f, y, paintText)
                paintText.isFakeBoldText = false
                paintText.color = Color.parseColor("#263238")
                canvas.drawText(ambiente.nome, 115f, y, paintText)

                if (ambiente.endereco.isNotBlank()) {
                    paintText.isFakeBoldText = true
                    paintText.color = Color.parseColor("#1E3A8A")
                    canvas.drawText("Endereço:", 305f, y, paintText)
                    paintText.isFakeBoldText = false
                    paintText.color = Color.parseColor("#263238")
                    canvas.drawText(ambiente.endereco, 390f, y, paintText)
                }
                y += 18f
            }
        } else {
            paintText.color = Color.parseColor("#78909C")
            canvas.drawText("Nenhum equipamento específico associado à esta O.S.", 40f, y, paintText)
        }
        y += 18f

        // 5. Diagnóstico e Serviços
        checkAndCreateNewPage(200f)
        drawSectionTitle("Detalhes do Atendimento")
        paintText.textSize = 10f

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Serviço:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(os.tipoServico, 105f, y, paintText)

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Status O.S.:", 310f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(os.status, 390f, y, paintText)

        y += 18f

        if (os.atividadeEspecifica.isNotBlank()) {
            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Atividade:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            val displayAtiv = if (os.atividadeEspecifica.length > 70) os.atividadeEspecifica.take(67) + "..." else os.atividadeEspecifica
            canvas.drawText(displayAtiv, 105f, y, paintText)
            y += 18f
        }

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Chamado:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(os.dataChamado.ifBlank { "Não informado" }, 105f, y, paintText)

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Conclusão:", 310f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(os.dataAgendada.ifBlank { "Pendente" }, 390f, y, paintText)

        y += 18f

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Prioridade:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText(os.prioridade, 105f, y, paintText)

        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Valor Total:", 310f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        canvas.drawText("R$ ${String.format(Locale.getDefault(), "%.2f", os.valorServico)}", 390f, y, paintText)

        y += 24f

        paintText.isFakeBoldText = true
        paintText.textSize = 10f
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Ocorrência / Sintoma Relatado:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        y += 15f
        y = drawWrappedText(canvas, os.descricao, 40f, y, 510f, paintText)
        y += 12f

        paintText.isFakeBoldText = true
        paintText.textSize = 10f
        paintText.color = Color.parseColor("#1E3A8A")
        canvas.drawText("Diagnóstico Técnico Realizado:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#263238")
        y += 15f
        y = drawWrappedText(canvas, os.diagnosticoTecnico.ifBlank { "Nenhum diagnóstico técnico registrado." }, 40f, y, 510f, paintText)
        y += 25f

        // 5.1 Medições Técnicas se houver
        if (os.correnteEletrica.isNotEmpty() || os.temperatura.isNotEmpty() || os.pressaoGasAlta.isNotEmpty() || os.pressaoGasBaixa.isNotEmpty()) {
            checkAndCreateNewPage(110f)
            drawSectionTitle("Medições Técnicas Realizadas")
            paintText.textSize = 10f

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Corrente Elétrica:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText("${os.correnteEletrica.ifEmpty { "N/I" }} A", 150f, y, paintText)

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Temp. (ºC):", 300f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText("${os.temperatura.ifEmpty { "N/I" }} °C", 390f, y, paintText)

            y += 18f

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Pressão Alta:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText("${os.pressaoGasAlta.ifEmpty { "N/I" }} PSI", 150f, y, paintText)

            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Pressão Baixa:", 300f, y, paintText)
            paintText.isFakeBoldText = false
            paintText.color = Color.parseColor("#263238")
            canvas.drawText("${os.pressaoGasBaixa.ifEmpty { "N/I" }} PSI", 390f, y, paintText)
            y += 30f
        }

        // 5.2 Peças Utilizadas - Modern Table layout
        val listPecas = deserializeSelectedPecas(os.pecasTrocadas)
        if (listPecas.isNotEmpty()) {
            checkAndCreateNewPage(120f)
            drawSectionTitle("Peças e Acessórios Utilizados")

            val headerHeight = 22f
            val tableBgPaint = Paint().apply { color = Color.parseColor("#1E3A8A") }
            val headerTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = 9.5f
                isFakeBoldText = true
                isAntiAlias = true
            }

            canvas.drawRoundRect(RectF(30f, y, 565f, y + headerHeight), 4f, 4f, tableBgPaint)

            canvas.drawText("ITEM", 40f, y + 14f, headerTextPaint)
            canvas.drawText("DESCRIÇÃO DA PEÇA / ACESSÓRIO", 80f, y + 14f, headerTextPaint)
            canvas.drawText("MARCA", 360f, y + 14f, headerTextPaint)
            canvas.drawText("VALOR (R$)", 480f, y + 14f, headerTextPaint)

            y += headerHeight + 4f

            val rowHeight = 20f
            val cellTextPaint = Paint().apply {
                color = Color.parseColor("#263238")
                textSize = 9f
                isAntiAlias = true
            }
            val borderPaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 1f
                style = Paint.Style.STROKE
            }
            val rowBgPaintAlt = Paint().apply {
                color = Color.parseColor("#F8FAFC")
            }

            var index = 1
            var totalPecas = 0.0
            for (peca in listPecas) {
                checkAndCreateNewPage(rowHeight)

                if (index % 2 == 0) {
                    canvas.drawRect(RectF(30f, y, 565f, y + rowHeight), rowBgPaintAlt)
                }

                canvas.drawRect(RectF(30f, y, 565f, y + rowHeight), borderPaint)

                canvas.drawText(String.format(Locale.getDefault(), "%02d", index), 40f, y + 13f, cellTextPaint)

                val originalName = peca.nome
                val itemText = if (peca.quantidade > 1) "${originalName} (${peca.quantidade}x)" else originalName
                val displayName = if (itemText.length > 50) itemText.take(47) + "..." else itemText
                canvas.drawText(displayName, 80f, y + 13f, cellTextPaint)

                val brandName = peca.marca.ifBlank { "Genérica" }
                val displayBrand = if (brandName.length > 20) brandName.take(17) + "..." else brandName
                canvas.drawText(displayBrand, 360f, y + 13f, cellTextPaint)

                val itemTotal = peca.preco * peca.quantidade
                canvas.drawText(String.format(Locale.getDefault(), "%.2f", itemTotal), 480f, y + 13f, cellTextPaint)

                totalPecas += itemTotal
                y += rowHeight
                index++
            }

            checkAndCreateNewPage(rowHeight)
            val subtotalBgPaint = Paint().apply {
                color = Color.parseColor("#F1F5F9") // Slate-100 highlight
            }
            canvas.drawRect(RectF(30f, y, 565f, y + rowHeight), subtotalBgPaint)
            canvas.drawRect(RectF(30f, y, 565f, y + rowHeight), borderPaint)

            val totalTextPaint = Paint().apply {
                color = Color.parseColor("#1E3A8A") // Rich Navy
                textSize = 9f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText("SUBTOTAL PEÇAS / ACESSÓRIOS", 80f, y + 12f, totalTextPaint)
            canvas.drawText(String.format(Locale.getDefault(), "%.2f", totalPecas), 480f, y + 12f, totalTextPaint)
            y += rowHeight + 25f
        }

        // 6. Signatures (Drawn Base64 bitmaps)
        checkAndCreateNewPage(135f)
        val sigY = y + 10f
        canvas.drawLine(40f, sigY + 50f, 260f, sigY + 50f, paintLine)
        canvas.drawLine(330f, sigY + 50f, 550f, sigY + 50f, paintLine)

        paintText.textSize = 9f
        canvas.drawText("Assinatura do Técnico", 100f, sigY + 65f, paintText)
        canvas.drawText("Assinatura do Cliente (${os.assinaturaClienteNome.ifEmpty { "Cliente" }})", 360f, sigY + 65f, paintText)

        // Draw signatures
        if (os.assinaturaDigital.isNotEmpty()) {
            val sigBitmap = base64ToBitmap(os.assinaturaDigital)
            if (sigBitmap != null) {
                val destRect = RectF(340f, sigY, 540f, sigY + 48f)
                canvas.drawBitmap(sigBitmap, null, destRect, null)
            }
        }

        if (tecnico != null) {
            paintText.textSize = 10f
            paintText.isFakeBoldText = true
            canvas.drawText(tecnico.nome, 60f, sigY + 30f, paintText)
            paintText.textSize = 9f
            paintText.isFakeBoldText = false
            canvas.drawText("Registro: ${tecnico.creaCft}", 60f, sigY + 42f, paintText)
        }

        drawFooterA()
        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Ordem_Servico_${os.numeroOrdem.replace("/", "-")}_TipoA.pdf")
        try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }

    fun renderOrdemServicoPdfTipoBToDoc(
        pdfDocument: PdfDocument,
        startPageNum: Int,
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        includeSignatures: Boolean = true,
        forceShowSignaturesWhenEnabled: Boolean = false,
        companyLogoBitmap: Bitmap? = null,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null
    ): Int {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = (companyNameOverride?.takeIf { it.isNotBlank() }
            ?: sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() }
            ?: "Ar Control Climatização").trim()
        val companyCnpj = (companyCnpjOverride ?: sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (companyPhoneOverride ?: sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (companyEmailOverride ?: sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (companySloganOverride ?: sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val paintText = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0F172A")
            textSize = 10f
        }
        val paintLine = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val paintHeaderBg = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0F172A") // Modern Dark Slate 900
        }
        val companyPrimaryColor = getCompanyPrimaryColor(context)
        val paintAccentBar = Paint().apply {
            isAntiAlias = true
            color = companyPrimaryColor
        }
        val paintCardBg = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#F8FAFC") // Slate 50
        }
        val paintCardBorder = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#E2E8F0") // Slate 200
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var pageNum = startPageNum
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create() // A4 Size
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        fun drawHeaderB() {
            // Modern Executive Header Card (y: 24f to 106f)
            val headerRect = RectF(28f, 24f, 567f, 106f)
            canvas.drawRoundRect(headerRect, 10f, 10f, paintHeaderBg)

            // Vertical glow bar in company primary color
            val barRect = RectF(34f, 32f, 38f, 98f)
            canvas.drawRoundRect(barRect, 2f, 2f, paintAccentBar)

            var textStartX = 48f
            if (companyLogoBitmap != null && !companyLogoBitmap.isRecycled && companyLogoBitmap.width > 0 && companyLogoBitmap.height > 0) {
                val logoBox = RectF(46f, 35f, 102f, 95f)
                val logoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawRoundRect(logoBox, 8f, 8f, logoBgPaint)
                val pad = 4f
                val availW = logoBox.width() - pad * 2f
                val availH = logoBox.height() - pad * 2f
                val scale = minOf(availW / companyLogoBitmap.width.toFloat(), availH / companyLogoBitmap.height.toFloat())
                val dw = companyLogoBitmap.width * scale
                val dh = companyLogoBitmap.height * scale
                val dl = logoBox.left + (logoBox.width() - dw) / 2f
                val dt = logoBox.top + (logoBox.height() - dh) / 2f
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(companyLogoBitmap, null, RectF(dl, dt, dl + dw, dt + dh), bmpPaint)
                textStartX = 112f
            }

            val maxTitleChars = if (companyLogoBitmap != null) 24 else 30
            val maxSloganChars = if (companyLogoBitmap != null) 38 else 48
            val maxContactChars = if (companyLogoBitmap != null) 46 else 60
            val displayTitle = if (companyName.length > maxTitleChars) companyName.take(maxTitleChars - 2) + "..." else companyName
            val rawContactLineB = buildList {
                if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
                if (companyPhone.isNotBlank()) add("Tel: $companyPhone")
                if (companyEmail.isNotBlank()) add(companyEmail)
            }.joinToString("   •   ")
            val contactLineB = if (rawContactLineB.length > maxContactChars) {
                rawContactLineB.take(maxContactChars - 3) + "..."
            } else rawContactLineB

            if (companySlogan.isNotBlank()) {
                // Company Title
                paintText.color = Color.WHITE
                paintText.textSize = 15f
                paintText.isFakeBoldText = true
                canvas.drawText(displayTitle, textStartX, 52f, paintText)

                // Slogan
                paintText.textSize = 8f
                paintText.isFakeBoldText = true
                paintText.color = Color.parseColor("#94A3B8") // Slate 400
                val displaySlogan = if (companySlogan.length > maxSloganChars) companySlogan.take(maxSloganChars - 3) + "..." else companySlogan
                canvas.drawText(displaySlogan, textStartX, 68f, paintText)

                // Contact info
                if (contactLineB.isNotBlank()) {
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = false
                    paintText.color = Color.parseColor("#CBD5E1") // Slate 300
                    canvas.drawText(contactLineB, textStartX, 88f, paintText)
                }
            } else {
                paintText.color = Color.WHITE
                paintText.textSize = 15f
                paintText.isFakeBoldText = true
                canvas.drawText(displayTitle, textStartX, 58f, paintText)

                if (contactLineB.isNotBlank()) {
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = false
                    paintText.color = Color.parseColor("#CBD5E1")
                    canvas.drawText(contactLineB, textStartX, 80f, paintText)
                }
            }

            // Right side: Badge with OS number and issue date
            val badgeRect = RectF(415f, 32f, 559f, 98f)
            val badgeBgPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#1E293B") // Slate 800
            }
            val badgeBorderPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#334155")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRoundRect(badgeRect, 8f, 8f, badgeBgPaint)
            canvas.drawRoundRect(badgeRect, 8f, 8f, badgeBorderPaint)

            val badgeTagPaint = Paint().apply {
                isAntiAlias = true
                color = companyPrimaryColor
                textSize = 7.5f
                isFakeBoldText = true
            }
            canvas.drawText("ORDEM DE SERVIÇO", 427f, 48f, badgeTagPaint)

            val badgeNumPaint = Paint().apply {
                isAntiAlias = true
                color = Color.WHITE
                textSize = 13.5f
                isFakeBoldText = true
            }
            canvas.drawText("Nº ${formatNumeroOrdem(os.numeroOrdem)}", 427f, 69f, badgeNumPaint)

            val badgeDatePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#94A3B8")
                textSize = 8f
            }
            canvas.drawText("Emissão: ${formatDate(os.dataCriacao)}", 427f, 87f, badgeDatePaint)

            // Reset paintText
            paintText.color = Color.parseColor("#0F172A")
            paintText.isFakeBoldText = false
            paintText.textSize = 9.5f
        }

        fun drawFooterB() {
            // Footer separator
            canvas.drawLine(28f, 808f, 567f, 808f, paintLine)

            val footerPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#94A3B8")
                textSize = 8f
            }
            val dataEmissao = if (os.dataCriacao > 0L) formatDate(os.dataCriacao) else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("$companyName • Documento gerado por Brizza Pro • $dataEmissao", 28f, 822f, footerPaint)

            val pageStr = "Página $pageNum"
            val pageStrWidth = footerPaint.measureText(pageStr)
            canvas.drawText(pageStr, 567f - pageStrWidth, 822f, footerPaint)
        }

        drawHeaderB()
        drawFooterB()
        var y = 118f

        fun checkAndCreateNewPageB(neededHeight: Float) {
            if (y + neededHeight > 795f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                // Na 2ª página em diante NÃO mostra o cabeçalho principal da empresa
                val contPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.parseColor("#94A3B8")
                    textSize = 8f
                    isFakeBoldText = true
                }
                canvas.drawText("ORDEM DE SERVIÇO Nº ${formatNumeroOrdem(os.numeroOrdem)} — Continuação", 28f, 30f, contPaint)
                canvas.drawLine(28f, 36f, 567f, 36f, paintLine)
                drawFooterB()
                y = 48f
            }
        }

        fun drawSectionHeaderB(title: String, tag: String = "") {
            val pillHeight = 20f
            // Cabeçalho da seção em cinza moderno com letras pretas
            val headerBg = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#E2E8F0")
            }
            val pillRect = RectF(28f, y, 567f, y + pillHeight)
            canvas.drawRoundRect(pillRect, 5f, 5f, headerBg)

            // Accent bar on left of pill
            val leftBar = RectF(28f, y, 32f, y + pillHeight)
            val barPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#64748B")
            }
            canvas.drawRoundRect(leftBar, 2f, 2f, barPaint)

            // Texto em preto (#0F172A)
            val titlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#0F172A")
                textSize = 9f
                isFakeBoldText = true
            }
            canvas.drawText(title.uppercase(), 40f, y + 13.5f, titlePaint)

            if (tag.isNotEmpty()) {
                val tagPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.parseColor("#475569") // cinza Slate escuro
                    textSize = 8f
                    isFakeBoldText = true
                }
                val tagWidth = tagPaint.measureText(tag)
                canvas.drawText(tag, 555f - tagWidth, y + 13.5f, tagPaint)
            }
            y += pillHeight + 8f
        }

        // --- SUB-HEADER: 3 PILL BADGES (Status, Prioridade, Tipo) — Alinhados e Atividade Específica removida daqui ---
        val statusUpper = os.status.uppercase()
        val (statusBg, statusBorder, statusColor) = when {
            statusUpper.contains("CONCLU") || statusUpper.contains("FINALIZ") ->
                Triple("#DCFCE7", "#86EFAC", "#15803D") // Verde para concluída
            statusUpper.contains("PEND") || statusUpper.contains("AGUARD") || statusUpper.contains("ANDAMENTO") ->
                Triple("#FEF9C3", "#FDE047", "#A16207") // Amarelo para pendente
            statusUpper.contains("ABERT") ->
                Triple("#DBEAFE", "#93C5FD", "#1D4ED8") // Azul para aberta
            statusUpper.contains("CANCEL") ->
                Triple("#FEE2E2", "#FCA5A5", "#B91C1C") // Vermelho para cancelado
            else ->
                Triple("#F1F5F9", "#CBD5E1", "#475569")
        }

        val pillRowY = y
        val pillRowHeight = 24f
        val pillWidth = 173f
        val pillGap = 10f

        // Pill 1: Status (verde, amarelo, azul, vermelho)
        val p1Rect = RectF(28f, pillRowY, 28f + pillWidth, pillRowY + pillRowHeight)
        canvas.drawRoundRect(p1Rect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor(statusBg) })
        canvas.drawRoundRect(p1Rect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor(statusBorder); style = Paint.Style.STROKE; strokeWidth = 1f })
        val p1Paint = Paint().apply { isAntiAlias = true; color = Color.parseColor(statusColor); textSize = 8.5f; isFakeBoldText = true }
        val p1Text = "STATUS: ${os.status.uppercase()}"
        val p1TextX = 28f + (pillWidth - p1Paint.measureText(p1Text)) / 2f
        canvas.drawText(p1Text, p1TextX, pillRowY + 15.5f, p1Paint)

        // Pill 2: Prioridade (cinza)
        val p2X = 28f + pillWidth + pillGap
        val p2Rect = RectF(p2X, pillRowY, p2X + pillWidth, pillRowY + pillRowHeight)
        canvas.drawRoundRect(p2Rect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor("#F1F5F9") })
        canvas.drawRoundRect(p2Rect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0"); style = Paint.Style.STROKE; strokeWidth = 1f })
        val p2Paint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#475569"); textSize = 8.5f; isFakeBoldText = true }
        val p2Text = "PRIORIDADE: ${os.prioridade.uppercase()}"
        val p2TextX = p2X + (pillWidth - p2Paint.measureText(p2Text)) / 2f
        canvas.drawText(p2Text, p2TextX, pillRowY + 15.5f, p2Paint)

        // Pill 3: Tipo de Serviço (cinza igual à prioridade)
        val displayTipo = if (os.tipoServico.uppercase() == "PROGRAMADA") "Programada" else os.tipoServico
        val p3X = p2X + pillWidth + pillGap
        val p3Rect = RectF(p3X, pillRowY, 567f, pillRowY + pillRowHeight)
        canvas.drawRoundRect(p3Rect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor("#F1F5F9") })
        canvas.drawRoundRect(p3Rect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0"); style = Paint.Style.STROKE; strokeWidth = 1f })
        val p3Paint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#475569"); textSize = 8.5f; isFakeBoldText = true }
        val p3Text = "TIPO: ${displayTipo.uppercase()}"
        val p3TextX = p3X + (pillWidth - p3Paint.measureText(p3Text)) / 2f
        canvas.drawText(p3Text, p3TextX, pillRowY + 15.5f, p3Paint)

        y += pillRowHeight + 14f

        // --- 1. DADOS DO CLIENTE & LOCALIZAÇÃO ---
        checkAndCreateNewPageB(100f)
        drawSectionHeaderB("1. Dados do Cliente e Localização", "IDENTIFICAÇÃO")

        val clientCardHeight = 72f
        val clientCardRect = RectF(28f, y, 567f, y + clientCardHeight)
        canvas.drawRoundRect(clientCardRect, 8f, 8f, paintCardBg)
        canvas.drawRoundRect(clientCardRect, 8f, 8f, paintCardBorder)

        val cY = y + 16f
        val labelPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8.5f; isFakeBoldText = true }
        val valPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f; isFakeBoldText = false }
        val boldValPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f; isFakeBoldText = true }

        // Coluna 1: Alinhamento perfeito
        canvas.drawText("CLIENTE:", 40f, cY, labelPaint)
        canvas.drawText(cliente.nome, 105f, cY, boldValPaint)

        canvas.drawText("CPF/CNPJ:", 40f, cY + 18f, labelPaint)
        canvas.drawText(cliente.documento.ifBlank { "Não informado" }, 105f, cY + 18f, valPaint)

        canvas.drawText("TELEFONE:", 40f, cY + 36f, labelPaint)
        canvas.drawText(cliente.telefone.ifBlank { "Não informado" }, 105f, cY + 36f, valPaint)

        // Coluna 2: Alinhamento perfeito
        canvas.drawText("ENDEREÇO:", 300f, cY, labelPaint)
        val endFull = if (cliente.endereco.isNotBlank()) cliente.endereco else "Não informado"
        val endDisplay = if (endFull.length > 36) endFull.take(33) + "..." else endFull
        canvas.drawText(endDisplay, 375f, cY, valPaint)

        canvas.drawText("E-MAIL:", 300f, cY + 18f, labelPaint)
        val emailFull = if (cliente.email.isNotBlank()) cliente.email else "Não informado"
        val emailDisplay = if (emailFull.length > 36) emailFull.take(33) + "..." else emailFull
        canvas.drawText(emailDisplay, 375f, cY + 18f, valPaint)

        canvas.drawText("TIPO PESSOA:", 300f, cY + 36f, labelPaint)
        canvas.drawText(cliente.tipoPessoa.ifBlank { "Pessoa Física" }, 375f, cY + 36f, valPaint)

        y += clientCardHeight + 14f

        // --- 2. EQUIPAMENTOS E AMBIENTE VINCULADO ---
        checkAndCreateNewPageB(95f)
        drawSectionHeaderB("2. Equipamentos e Ambiente Vinculado", "ATIVO TÉCNICO")

        val eqCardHeight = 68f
        val eqCardRect = RectF(28f, y, 567f, y + eqCardHeight)
        canvas.drawRoundRect(eqCardRect, 8f, 8f, paintCardBg)
        canvas.drawRoundRect(eqCardRect, 8f, 8f, paintCardBorder)

        val eqY = y + 16f
        if (equipamento != null) {
            canvas.drawText("EQUIPAMENTO:", 40f, eqY, labelPaint)
            val eqNome = "${equipamento.marca} ${equipamento.modelo}".trim()
            canvas.drawText(if (eqNome.isNotBlank()) eqNome else "Equipamento Climatizador", 125f, eqY, boldValPaint)

            canvas.drawText("TAG / SÉRIE:", 40f, eqY + 18f, labelPaint)
            canvas.drawText("Tag: ${equipamento.tag.ifBlank { "S/N" }}  •  Série: ${equipamento.numeroSerie.ifBlank { "S/N" }}", 125f, eqY + 18f, valPaint)

            canvas.drawText("TIPO / TENSÃO:", 40f, eqY + 36f, labelPaint)
            canvas.drawText("${equipamento.tipo}  •  ${equipamento.sistema}  •  ${equipamento.tensao}V", 125f, eqY + 36f, valPaint)

            // Coluna 2
            canvas.drawText("CAPACIDADE:", 300f, eqY, labelPaint)
            val capBtu = if (equipamento.capacidadeBtu > 0) "${equipamento.capacidadeBtu} BTUs" else "N/I"
            canvas.drawText(capBtu, 395f, eqY, boldValPaint)

            canvas.drawText("FLUIDO REFRIG.:", 300f, eqY + 18f, labelPaint)
            canvas.drawText(equipamento.fluidoRefrigerante.ifBlank { "R-410A" }, 395f, eqY + 18f, valPaint)

            canvas.drawText("AMBIENTE/LOCAL:", 300f, eqY + 36f, labelPaint)
            val ambNome = ambiente?.nome ?: "Geral / Não informado"
            val ambDisplay = if (ambNome.length > 28) ambNome.take(25) + "..." else ambNome
            canvas.drawText(ambDisplay, 395f, eqY + 36f, valPaint)
        } else {
            canvas.drawText("INFORMAÇÃO:", 40f, eqY, labelPaint)
            canvas.drawText("Atendimento geral ou sem equipamento específico vinculado a esta ordem.", 125f, eqY, valPaint)
        }

        y += eqCardHeight + 14f

        // --- 3. DETALHES DO ATENDIMENTO ---
        checkAndCreateNewPageB(100f)
        drawSectionHeaderB("3. Detalhes do Atendimento", "EXECUÇÃO")

        val ativCardHeight = 62f
        val ativCardRect = RectF(28f, y, 567f, y + ativCardHeight)
        canvas.drawRoundRect(ativCardRect, 8f, 8f, paintCardBg)
        canvas.drawRoundRect(ativCardRect, 8f, 8f, paintCardBorder)

        val ativY = y + 16f
        canvas.drawText("TIPO DE SERVIÇO:", 40f, ativY, labelPaint)
        canvas.drawText(displayTipo, 130f, ativY, boldValPaint)

        // Alterado para "ATIVIDADE:" conforme solicitado
        canvas.drawText("ATIVIDADE:", 40f, ativY + 18f, labelPaint)
        val ativFinal = if (os.atividadeEspecifica.isNotBlank()) os.atividadeEspecifica else "Não especificada"
        val ativFinalPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f; isFakeBoldText = true }
        canvas.drawText(ativFinal, 130f, ativY + 18f, ativFinalPaint)

        canvas.drawText("TÉCNICO RESP.:", 40f, ativY + 36f, labelPaint)
        val tecNome = tecnico?.let { "${it.nome} (Registro: ${it.creaCft.ifBlank { "N/D" }})" } ?: "Não atribuído"
        canvas.drawText(tecNome, 130f, ativY + 36f, valPaint)

        // Coluna 2 datas e valor
        canvas.drawText("DATA CHAMADO:", 320f, ativY, labelPaint)
        canvas.drawText(os.dataChamado.ifBlank { formatDate(os.dataCriacao) }, 430f, ativY, valPaint)

        canvas.drawText("CONCLUSÃO/AGENDA:", 320f, ativY + 18f, labelPaint)
        canvas.drawText(os.dataAgendada.ifBlank { "Em andamento" }, 430f, ativY + 18f, valPaint)

        canvas.drawText("VALOR MÃO DE OBRA:", 320f, ativY + 36f, labelPaint)
        val valFmtPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f; isFakeBoldText = true }
        canvas.drawText("R$ ${String.format(Locale.getDefault(), "%.2f", os.valorServico)}", 430f, ativY + 36f, valFmtPaint)

        y += ativCardHeight + 10f

        // Callout de Sintoma Relatado (se houver)
        val descText = os.descricao.trim()
        if (descText.isNotBlank()) {
            checkAndCreateNewPageB(50f)
            val calloutPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#F1F5F9") }
            val calloutBorder = Paint().apply { isAntiAlias = true; color = Color.parseColor("#94A3B8"); strokeWidth = 2.5f }
            val titleOccPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#475569"); textSize = 8.5f; isFakeBoldText = true }

            val initialY = y
            val textPaintOcc = Paint().apply { isAntiAlias = true; color = Color.parseColor("#334155"); textSize = 9f }
            val endY = drawWrappedText(canvas, descText, 44f, initialY + 22f, 500f, textPaintOcc)
            val blockHeight = (endY - initialY) + 8f

            canvas.drawRoundRect(RectF(28f, initialY, 567f, initialY + blockHeight), 6f, 6f, calloutPaint)
            canvas.drawLine(28f, initialY, 28f, initialY + blockHeight, calloutBorder)
            canvas.drawText("SINTOMA / OCORRÊNCIA RELATADA:", 38f, initialY + 12f, titleOccPaint)
            drawWrappedText(canvas, descText, 38f, initialY + 24f, 515f, textPaintOcc)

            y = initialY + blockHeight + 10f
        }

        // Parecer e diagnóstico técnico REMOVIDO conforme solicitação do usuário.

        // Parâmetros Operacionais / Telemetria (se preenchidos)
        val hasMeasurements = os.correnteEletrica.isNotBlank() || os.temperatura.isNotBlank() || os.pressaoGasAlta.isNotBlank() || os.pressaoGasBaixa.isNotBlank()
        if (hasMeasurements) {
            checkAndCreateNewPageB(65f)
            val tileWidth = 127f
            val tileHeight = 44f
            val metrics = listOf(
                Pair("CORRENTE ELÉTRICA", "${os.correnteEletrica.ifBlank { "--" }} A"),
                Pair("TEMP. INSUFLAMENTO", "${os.temperatura.ifBlank { "--" }} °C"),
                Pair("PRESSÃO DE ALTA", "${os.pressaoGasAlta.ifBlank { "--" }} PSI"),
                Pair("PRESSÃO DE BAIXA", "${os.pressaoGasBaixa.ifBlank { "--" }} PSI")
            )

            var tX = 28f
            for ((label, value) in metrics) {
                val tRect = RectF(tX, y, tX + tileWidth, y + tileHeight)
                canvas.drawRoundRect(tRect, 6f, 6f, paintCardBg)
                canvas.drawRoundRect(tRect, 6f, 6f, paintCardBorder)

                val tLabelPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 7.5f; isFakeBoldText = true }
                val tValPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 11.5f; isFakeBoldText = true }

                canvas.drawText(label, tX + 10f, y + 15f, tLabelPaint)
                canvas.drawText(value, tX + 10f, y + 33f, tValPaint)

                tX += tileWidth + 10f
            }
            y += tileHeight + 14f
        }

        // --- 4. PEÇAS, MATERIAIS E SERVIÇOS (SEMPRE VISÍVEL) ---
        checkAndCreateNewPageB(100f)
        drawSectionHeaderB("4. Peças, Materiais e Serviços", "MATERIAIS E SERVIÇOS")

        val tableHeaderHeight = 20f
        val thBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0") }
        val thRect = RectF(28f, y, 567f, y + tableHeaderHeight)
        canvas.drawRoundRect(thRect, 4f, 4f, thBg)

        val thText = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }
        canvas.drawText("ITEM", 38f, y + 13.5f, thText)
        canvas.drawText("DESCRIÇÃO DA PEÇA / SERVIÇO", 78f, y + 13.5f, thText)
        canvas.drawText("MARCA / REF", 350f, y + 13.5f, thText)
        canvas.drawText("VALOR (R$)", 490f, y + 13.5f, thText)

        y += tableHeaderHeight + 2f

        val rowHeight = 18f
        val listPecas = deserializeSelectedPecas(os.pecasTrocadas)
        var totalPecas = 0.0

        val cellPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B"); textSize = 8.5f }
        val cellMuted = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8.5f }
        val whiteRowBg = Paint().apply { isAntiAlias = true; color = Color.WHITE }

        if (listPecas.isNotEmpty()) {
            var index = 1
            for (peca in listPecas) {
                checkAndCreateNewPageB(rowHeight)
                val rowRect = RectF(28f, y, 567f, y + rowHeight)
                canvas.drawRect(rowRect, whiteRowBg)
                canvas.drawRect(rowRect, paintCardBorder)

                canvas.drawText(String.format(Locale.getDefault(), "%02d", index), 38f, y + 12.5f, cellMuted)

                val originalName = peca.nome
                val itemText = if (peca.quantidade > 1) "${originalName} (${peca.quantidade}x)" else originalName
                val displayName = if (itemText.length > 48) itemText.take(45) + "..." else itemText
                canvas.drawText(displayName, 78f, y + 12.5f, cellPaint)

                val brandName = peca.marca.ifBlank { "Original / Genérica" }
                val displayBrand = if (brandName.length > 22) brandName.take(19) + "..." else brandName
                canvas.drawText(displayBrand, 350f, y + 12.5f, cellMuted)

                val itemTotal = peca.preco * peca.quantidade
                canvas.drawText(String.format(Locale.getDefault(), "%.2f", itemTotal), 490f, y + 12.5f, cellPaint)

                totalPecas += itemTotal
                y += rowHeight
                index++
            }
        } else {
            // Linha indicando que não houve peças aplicadas (sempre visível, fundo branco)
            checkAndCreateNewPageB(rowHeight)
            val rowRect = RectF(28f, y, 567f, y + rowHeight)
            canvas.drawRect(rowRect, whiteRowBg)
            canvas.drawRect(rowRect, paintCardBorder)

            canvas.drawText("--", 38f, y + 12.5f, cellMuted)
            canvas.drawText("Nenhuma peça ou material adicional utilizado nesta ordem", 78f, y + 12.5f, cellMuted)
            canvas.drawText("--", 350f, y + 12.5f, cellMuted)
            canvas.drawText("0,00", 490f, y + 12.5f, cellMuted)
            y += rowHeight
        }

        // Subtotal das peças (fundo cinza)
        checkAndCreateNewPageB(rowHeight)
        val subRect = RectF(28f, y, 567f, y + rowHeight)
        val subBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0") }
        canvas.drawRect(subRect, subBg)
        canvas.drawRect(subRect, paintCardBorder)

        val subTextPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }
        canvas.drawText("SUBTOTAL PEÇAS E MATERIAIS", 78f, y + 12.5f, subTextPaint)
        canvas.drawText(String.format(Locale.getDefault(), "%.2f", totalPecas), 490f, y + 12.5f, subTextPaint)
        y += rowHeight

        // Abaixo do subtotal das peças: Mão de obra e o valor (fundo cinza)
        checkAndCreateNewPageB(rowHeight)
        val maoRect = RectF(28f, y, 567f, y + rowHeight)
        val maoBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0") }
        canvas.drawRect(maoRect, maoBg)
        canvas.drawRect(maoRect, paintCardBorder)

        canvas.drawText("MÃO DE OBRA / SERVIÇOS EXECUTADOS", 78f, y + 12.5f, subTextPaint)
        canvas.drawText(String.format(Locale.getDefault(), "%.2f", os.valorServico), 490f, y + 12.5f, subTextPaint)
        y += rowHeight

        // --- VALOR TOTAL DENTRO DA TABELA (FONTE MAIOR, ESPAÇO MAIOR E EM DESTAQUE) ---
        val valorTotalGeral = totalPecas + os.valorServico
        val totalRowHeight = 28f
        checkAndCreateNewPageB(totalRowHeight)

        val totalRect = RectF(28f, y, 567f, y + totalRowHeight)
        val totalRowBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#CBD5E1") }
        canvas.drawRect(totalRect, totalRowBg)
        canvas.drawRect(totalRect, paintCardBorder)

        val totalTitlePaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            isFakeBoldText = true
        }
        val totalValuePaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0F172A")
            textSize = 12f
            isFakeBoldText = true
        }

        canvas.drawText("VALOR TOTAL (MÃO DE OBRA E PEÇAS)", 78f, y + 18f, totalTitlePaint)

        val valorFormatado = "R$ ${String.format(Locale.getDefault(), "%.2f", valorTotalGeral)}"
        // Alinhado com a coluna VALOR (R$) que inicia em 490f
        canvas.drawText(valorFormatado, 490f, y + 18.5f, totalValuePaint)

        y += totalRowHeight + 16f

        // --- 5. TERMO DE CONFORMIDADE E ASSINATURAS ---
        val temAssinaturaCliente = os.assinaturaDigital.isNotBlank()
        val mostrarAssinaturas = includeSignatures && (forceShowSignaturesWhenEnabled || temAssinaturaCliente)
        if (mostrarAssinaturas) {
            checkAndCreateNewPageB(120f)
            drawSectionHeaderB("5. Termo de Conformidade e Assinaturas", "VALIDAÇÃO")

            val termoPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f }
            canvas.drawText("Declaro que os serviços e testes descritos foram realizados e inspecionados em conformidade com as normas técnicas vigentes.", 28f, y + 4f, termoPaint)
            y += 18f

            val sigCardHeight = 74f
            val sigCardWidth = 260f

            // Fundo das assinaturas branco ao invés de cinza, mantendo a borda cinza claro
            val whiteSigBg = Paint().apply { isAntiAlias = true; color = Color.WHITE }

            // Box Técnico (Left)
            val tecBoxRect = RectF(28f, y, 28f + sigCardWidth, y + sigCardHeight)
            canvas.drawRoundRect(tecBoxRect, 6f, 6f, whiteSigBg)
            canvas.drawRoundRect(tecBoxRect, 6f, 6f, paintCardBorder)

            if (!tecnico?.assinaturaDigital.isNullOrBlank()) {
                val tecSigBitmap = base64ToBitmap(tecnico!!.assinaturaDigital)
                if (tecSigBitmap != null) {
                    val tecDestRect = RectF(48f, y + 4f, 28f + sigCardWidth - 20f, y + 42f)
                    canvas.drawBitmap(tecSigBitmap, null, tecDestRect, null)
                }
            }

            canvas.drawLine(40f, y + 44f, 28f + sigCardWidth - 12f, y + 44f, paintLine)
            val sigNamePaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9f; isFakeBoldText = true }
            val sigDocPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f }

            val tecDisplay = tecnico?.nome ?: "Técnico Responsável"
            canvas.drawText(tecDisplay, 40f, y + 56f, sigNamePaint)
            canvas.drawText("CREA/CFT: ${tecnico?.creaCft ?: "Não informado"}", 40f, y + 67f, sigDocPaint)

            // Box Cliente (Right)
            val cliBoxX = 567f - sigCardWidth
            val cliBoxRect = RectF(cliBoxX, y, 567f, y + sigCardHeight)
            canvas.drawRoundRect(cliBoxRect, 6f, 6f, whiteSigBg)
            canvas.drawRoundRect(cliBoxRect, 6f, 6f, paintCardBorder)

            // Draw Digital Signature Bitmap if available
            if (temAssinaturaCliente) {
                val sigBitmap = base64ToBitmap(os.assinaturaDigital)
                if (sigBitmap != null) {
                    val destRect = RectF(cliBoxX + 20f, y + 4f, 567f - 20f, y + 42f)
                    canvas.drawBitmap(sigBitmap, null, destRect, null)
                }
            }

            canvas.drawLine(cliBoxX + 12f, y + 44f, 567f - 12f, y + 44f, paintLine)
            val cliNomeAssin = os.assinaturaClienteNome.ifBlank { cliente.nome }
            canvas.drawText(cliNomeAssin, cliBoxX + 14f, y + 56f, sigNamePaint)
            canvas.drawText("Cliente / Responsável Legal", cliBoxX + 14f, y + 67f, sigDocPaint)

            y += sigCardHeight + 10f
        }

        pdfDocument.finishPage(page)
        return pageNum + 1
    }

    fun generateOrdemServicoPdfTipoB(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        includeSignatures: Boolean = true,
        forceShowSignaturesWhenEnabled: Boolean = false,
        companyLogoBitmap: Bitmap? = null,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null,
        customOutputFile: File? = null
    ): File? {
        val pdfDocument = PdfDocument()
        renderOrdemServicoPdfTipoBToDoc(
            pdfDocument = pdfDocument,
            startPageNum = 1,
            context = context,
            os = os,
            cliente = cliente,
            tecnico = tecnico,
            equipamento = equipamento,
            ambiente = ambiente,
            includeSignatures = includeSignatures,
            forceShowSignaturesWhenEnabled = forceShowSignaturesWhenEnabled,
            companyLogoBitmap = companyLogoBitmap,
            companyNameOverride = companyNameOverride,
            companyCnpjOverride = companyCnpjOverride,
            companyPhoneOverride = companyPhoneOverride,
            companyEmailOverride = companyEmailOverride,
            companySloganOverride = companySloganOverride
        )
        val file = customOutputFile ?: File(context.cacheDir, "Ordem_Servico_${os.numeroOrdem.replace("/", "-")}_TipoB.pdf")
        return try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }

    /**
     * RELATÓRIO CONSOLIDADO DE SERVIÇOS EXECUTADOS
     * - Página 1: Resumo gerencial executivo com números, quantidades, porcentagens, status, tipos e finanças.
     * - Página 2+: Lista completa de todas as ordens de serviço executadas com Nº OS, Data, Tipo, Atividade, Equipamento, Ambiente, Status e Valores.
     * - Anexo Completo: Opcionalmente anexa as fichas individuais completas de cada OS (Tipo B) em sequência.
     */
    fun generateRelatorioServicosExecutadosPdf(
        context: Context,
        cliente: Cliente,
        ordens: List<OrdemServico>,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        tecnicos: List<Tecnico>,
        dataInicioStr: String? = null,
        dataFimStr: String? = null,
        anexarOrdensIndividuais: Boolean = false
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val startMillis = try {
            if (!dataInicioStr.isNullOrBlank()) sdf.parse(dataInicioStr.trim())?.time else null
        } catch (e: Exception) { null }
        val endMillis = try {
            if (!dataFimStr.isNullOrBlank()) {
                val d = sdf.parse(dataFimStr.trim())
                if (d != null) d.time + 86399999L else null
            } else null
        } catch (e: Exception) { null }

        val ordensDoCliente = ordens.filter { it.clienteId == cliente.id }
        val ordensFiltradas = ordensDoCliente.filter { os ->
            var pass = true
            val osDateMillis = try {
                if (os.dataChamado.isNotBlank()) sdf.parse(os.dataChamado.trim())?.time ?: os.dataCriacao else os.dataCriacao
            } catch (e: Exception) {
                os.dataCriacao
            }
            if (startMillis != null && osDateMillis < startMillis) pass = false
            if (endMillis != null && osDateMillis > endMillis) pass = false
            pass
        }.sortedByDescending { os ->
            try {
                if (os.dataChamado.isNotBlank()) sdf.parse(os.dataChamado.trim())?.time ?: os.dataCriacao else os.dataCriacao
            } catch (e: Exception) {
                os.dataCriacao
            }
        }

        val totalOrdens = ordensFiltradas.size
        val concluidas = ordensFiltradas.count { it.status.equals("concluída", true) || it.status.equals("concluida", true) }
        val pendentes = ordensFiltradas.count { it.status.equals("aberta", true) || it.status.equals("em andamento", true) || it.status.equals("pendente", true) }
        val canceladas = ordensFiltradas.count { it.status.equals("cancelada", true) }

        val pctConcluidas = if (totalOrdens > 0) (concluidas * 100.0 / totalOrdens) else 0.0
        val pctPendentes = if (totalOrdens > 0) (pendentes * 100.0 / totalOrdens) else 0.0
        val pctCanceladas = if (totalOrdens > 0) (canceladas * 100.0 / totalOrdens) else 0.0

        val totalMaoObra = ordensFiltradas.sumOf { it.valorServico }
        val totalPecas = ordensFiltradas.sumOf { os ->
            deserializeSelectedPecas(os.pecasTrocadas).sumOf { it.preco * it.quantidade }
        }
        val totalGeral = totalMaoObra + totalPecas

        val periodoTexto = if (!dataInicioStr.isNullOrBlank() && !dataFimStr.isNullOrBlank()) {
            "$dataInicioStr a $dataFimStr"
        } else if (!dataInicioStr.isNullOrBlank()) {
            "A partir de $dataInicioStr"
        } else if (!dataFimStr.isNullOrBlank()) {
            "Até $dataFimStr"
        } else {
            "Histórico Completo"
        }

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val paintText = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f }
        val paintLine = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }
        val paintHeaderBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A") }
        val paintAccentBar = Paint().apply { isAntiAlias = true; color = getCompanyPrimaryColor(context) }
        val paintCardBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#F8FAFC") }
        val paintCardBorder = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0"); style = Paint.Style.STROKE; strokeWidth = 1f }

        fun drawFooter(curPage: Int, title: String = "Relatório de Serviços") {
            canvas.drawLine(28f, 808f, 567f, 808f, paintLine)
            val footerPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#94A3B8"); textSize = 8f }
            val dataEmissao = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("$companyName • Documento gerado por Brizza Pro • $dataEmissao", 28f, 822f, footerPaint)
            val pStr = "Página $curPage"
            val w = footerPaint.measureText(pStr)
            canvas.drawText(pStr, 567f - w, 822f, footerPaint)
        }

        // ==========================================
        // PÁGINA 1: DASHBOARD EXECUTIVO / INDICADORES
        // ==========================================
        val headerRect = RectF(28f, 24f, 567f, 110f)
        canvas.drawRoundRect(headerRect, 10f, 10f, paintHeaderBg)
        val barRect = RectF(34f, 32f, 38f, 102f)
        canvas.drawRoundRect(barRect, 2f, 2f, paintAccentBar)

        paintText.color = Color.WHITE
        paintText.textSize = 15f
        paintText.isFakeBoldText = true
        canvas.drawText(if (companyName.length > 28) companyName.take(26) + "..." else companyName, 48f, 48f, paintText)

        paintText.textSize = 8f
        paintText.isFakeBoldText = true
        paintText.color = Color.parseColor("#94A3B8")
        val subHeader = if (companySlogan.isNotBlank()) {
            if (companySlogan.length > 45) companySlogan.take(42) + "..." else companySlogan
        } else {
            "RELATÓRIO DE SERVIÇOS  •  PAINEL GERENCIAL"
        }
        canvas.drawText(subHeader, 48f, 63f, paintText)

        paintText.textSize = 8.5f
        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#CBD5E1")
        val contactRelLine = buildList {
            if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
            if (companyPhone.isNotBlank()) add("Tel: $companyPhone")
        }.joinToString("   •   ")
        if (contactRelLine.isNotBlank()) {
            canvas.drawText(contactRelLine, 48f, 80f, paintText)
        }
        if (companyEmail.isNotBlank()) {
            val emailY = if (contactRelLine.isNotBlank()) 95f else 80f
            canvas.drawText(companyEmail, 48f, emailY, paintText)
        }

        val badgeRect = RectF(390f, 32f, 559f, 102f)
        val badgeBgPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B") }
        val badgeBorderPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#334155"); style = Paint.Style.STROKE; strokeWidth = 1f }
        canvas.drawRoundRect(badgeRect, 8f, 8f, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, 8f, 8f, badgeBorderPaint)

        val bTagPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#38BDF8"); textSize = 7.5f; isFakeBoldText = true }
        canvas.drawText("PERÍODO DE ATENDIMENTO", 402f, 48f, bTagPaint)

        val bDatePaint = Paint().apply { isAntiAlias = true; color = Color.WHITE; textSize = 9.5f; isFakeBoldText = true }
        canvas.drawText(if (periodoTexto.length > 24) periodoTexto.take(22) + ".." else periodoTexto, 402f, 66f, bDatePaint)

        val bGenPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#94A3B8"); textSize = 7.5f }
        val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Emissão: $nowStr", 402f, 84f, bGenPaint)

        var y = 122f
        val cliCardRect = RectF(28f, y, 567f, y + 54f)
        canvas.drawRoundRect(cliCardRect, 8f, 8f, paintCardBg)
        canvas.drawRoundRect(cliCardRect, 8f, 8f, paintCardBorder)

        val secHeaderSmall = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 7.5f; isFakeBoldText = true }
        canvas.drawText("DADOS DO CLIENTE", 40f, y + 16f, secHeaderSmall)

        val cliNomePaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 11f; isFakeBoldText = true }
        canvas.drawText(cliente.nome, 40f, y + 31f, cliNomePaint)

        val cliSubPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#475569"); textSize = 8.5f }
        val docTel = "CPF/CNPJ: ${cliente.documento.ifBlank { "N/I" }}   •   Tel: ${cliente.telefone.ifBlank { "N/I" }}   •   E-mail: ${cliente.email.ifBlank { "N/I" }}"
        canvas.drawText(docTel, 40f, y + 45f, cliSubPaint)
        y += 64f

        fun drawSectionHeader(title: String, tag: String = "") {
            val pillHeight = 20f
            val pillRect = RectF(28f, y, 567f, y + pillHeight)
            val headerBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0") }
            canvas.drawRoundRect(pillRect, 5f, 5f, headerBg)
            canvas.drawRoundRect(pillRect, 5f, 5f, paintCardBorder)

            val pillTitlePaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f; isFakeBoldText = true }
            canvas.drawText(title, 38f, y + 14f, pillTitlePaint)

            if (tag.isNotBlank()) {
                val tagPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f; isFakeBoldText = true }
                val tagWidth = tagPaint.measureText(tag)
                canvas.drawText(tag, 555f - tagWidth, y + 14f, tagPaint)
            }
            y += pillHeight + 10f
        }

        // 1. Indicadores Gerais
        drawSectionHeader("1. Indicadores Gerais e Status das Ordens", "QUANTITATIVO")

        val kpiW = (539f - 30f) / 4f
        val kpiH = 50f
        val kpiConfigs = listOf(
            Triple("TOTAL ORDENS", "$totalOrdens", Pair("#0F172A", "100% registros")),
            Triple("CONCLUÍDAS", "$concluidas", Pair("#16A34A", "${String.format(Locale.getDefault(), "%.1f", pctConcluidas)}% eficácia")),
            Triple("PENDENTES", "$pendentes", Pair("#D97706", "${String.format(Locale.getDefault(), "%.1f", pctPendentes)}% abertas")),
            Triple("CANCELADAS", "$canceladas", Pair("#DC2626", "${String.format(Locale.getDefault(), "%.1f", pctCanceladas)}% canceladas"))
        )

        for (i in 0..3) {
            val kX = 28f + i * (kpiW + 10f)
            val kRect = RectF(kX, y, kX + kpiW, y + kpiH)
            val kBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#F8FAFC") }
            canvas.drawRoundRect(kRect, 6f, 6f, kBg)
            canvas.drawRoundRect(kRect, 6f, 6f, paintCardBorder)

            val cfg = kpiConfigs[i]
            val lblP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 7.5f; isFakeBoldText = true }
            canvas.drawText(cfg.first, kX + 10f, y + 15f, lblP)

            val numP = Paint().apply { isAntiAlias = true; color = Color.parseColor(cfg.third.first); textSize = 16f; isFakeBoldText = true }
            canvas.drawText(cfg.second, kX + 10f, y + 34f, numP)

            val subP = Paint().apply { isAntiAlias = true; color = Color.parseColor(cfg.third.first); textSize = 7.5f }
            canvas.drawText(cfg.third.second, kX + 10f, y + 45f, subP)
        }
        y += kpiH + 8f

        // Barra visual proporcional de status
        val barBg = RectF(28f, y, 567f, y + 7f)
        val barBgP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0") }
        canvas.drawRoundRect(barBg, 3.5f, 3.5f, barBgP)

        if (totalOrdens > 0) {
            val wTotal = 539f
            val wConc = (concluidas.toFloat() / totalOrdens.toFloat()) * wTotal
            val wPend = (pendentes.toFloat() / totalOrdens.toFloat()) * wTotal
            val wCanc = (canceladas.toFloat() / totalOrdens.toFloat()) * wTotal

            var curX = 28f
            if (wConc > 0) {
                val rConc = RectF(curX, y, curX + wConc, y + 7f)
                val pConc = Paint().apply { isAntiAlias = true; color = Color.parseColor("#16A34A") }
                canvas.drawRect(rConc, pConc)
                curX += wConc
            }
            if (wPend > 0) {
                val rPend = RectF(curX, y, curX + wPend, y + 7f)
                val pPend = Paint().apply { isAntiAlias = true; color = Color.parseColor("#D97706") }
                canvas.drawRect(rPend, pPend)
                curX += wPend
            }
            if (wCanc > 0) {
                val rCanc = RectF(curX, y, curX + wCanc, y + 7f)
                val pCanc = Paint().apply { isAntiAlias = true; color = Color.parseColor("#DC2626") }
                canvas.drawRect(rCanc, pCanc)
            }
        }
        y += 18f

        // 2. Resumo Financeiro
        drawSectionHeader("2. Resumo Financeiro Consolidado", "INVESTIMENTO")

        fun formatValorOuTraco(valor: Double, comPrefixoMoeda: Boolean = true): String {
            return if (valor <= 0.0001) {
                "—"
            } else if (comPrefixoMoeda) {
                "R$ ${String.format(Locale.getDefault(), "%.2f", valor)}"
            } else {
                String.format(Locale.getDefault(), "%.2f", valor)
            }
        }

        val finCardW = (539f - 20f) / 3f
        val finCardH = 46f
        val finConfigs = listOf(
            Triple("VALOR TOTAL (MÃO DE OBRA + PEÇAS)", formatValorOuTraco(totalGeral, true), "#0F172A"),
            Triple("SUBTOTAL MÃO DE OBRA", formatValorOuTraco(totalMaoObra, true), "#2563EB"),
            Triple("SUBTOTAL PEÇAS / MATERIAIS", formatValorOuTraco(totalPecas, true), "#0D9488")
        )

        for (i in 0..2) {
            val fX = 28f + i * (finCardW + 10f)
            val fRect = RectF(fX, y, fX + finCardW, y + finCardH)
            val fBg = Paint().apply { isAntiAlias = true; color = Color.parseColor(if (i == 0) "#F1F5F9" else "#F8FAFC") }
            canvas.drawRoundRect(fRect, 6f, 6f, fBg)
            canvas.drawRoundRect(fRect, 6f, 6f, paintCardBorder)

            val cfg = finConfigs[i]
            val lblP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#475569"); textSize = 7.5f; isFakeBoldText = true }
            canvas.drawText(cfg.first, fX + 10f, y + 15f, lblP)

            val valP = Paint().apply { isAntiAlias = true; color = Color.parseColor(cfg.third); textSize = if (i == 0) 13f else 11.5f; isFakeBoldText = true }
            canvas.drawText(cfg.second, fX + 10f, y + 36f, valP)
        }
        y += finCardH + 14f

        // 3. Distribuição por Tipo de Serviço
        drawSectionHeader("3. Distribuição por Tipo de Serviço Executado", "ESPECIFICAÇÃO")

        val tiposPadrao = listOf("Preventiva", "Corretiva", "Instalação", "Orçamento")
        val tiposExtras = ordensFiltradas
            .map { os ->
                if (os.tipoServico.trim().equals("PROGRAMADA", ignoreCase = true)) "Programada"
                else os.tipoServico.trim()
            }
            .filter { t -> t.isNotBlank() && tiposPadrao.none { it.equals(t, true) } }
            .distinctBy { it.lowercase() }
        val tiposComRegistros = (tiposPadrao + tiposExtras).mapNotNull { tipo ->
            val ordensDoTipo = ordensFiltradas.filter { it.tipoServico.trim().equals(tipo, true) }
            if (ordensDoTipo.isNotEmpty()) tipo to ordensDoTipo else null
        }

        if (tiposComRegistros.isEmpty()) {
            val emptyCardRect = RectF(28f, y, 567f, y + 36f)
            canvas.drawRoundRect(emptyCardRect, 8f, 8f, paintCardBg)
            canvas.drawRoundRect(emptyCardRect, 8f, 8f, paintCardBorder)
            val emptyP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8.5f }
            canvas.drawText("Nenhum serviço executado registrado no período selecionado.", 40f, y + 21f, emptyP)
        } else {
            val cardHeight = 16f + tiposComRegistros.size * 23f
            val tiposCardRect = RectF(28f, y, 567f, y + cardHeight)
            canvas.drawRoundRect(tiposCardRect, 8f, 8f, paintCardBg)
            canvas.drawRoundRect(tiposCardRect, 8f, 8f, paintCardBorder)

            var tY = y + 18f
            for ((tipo, ordensDoTipo) in tiposComRegistros) {
                val countTipo = ordensDoTipo.size
                val pctTipo = if (totalOrdens > 0) (countTipo * 100.0 / totalOrdens) else 0.0
                val valTipo = ordensDoTipo.sumOf { os ->
                    os.valorServico + deserializeSelectedPecas(os.pecasTrocadas).sumOf { it.preco * it.quantidade }
                }

                val tLabelP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }
                canvas.drawText(tipo.uppercase(), 40f, tY, tLabelP)

                val countP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#475569"); textSize = 8.5f }
                canvas.drawText("$countTipo OS (${String.format(Locale.getDefault(), "%.1f", pctTipo)}%)", 140f, tY, countP)

                val barW = 160f
                val barFilled = (pctTipo.toFloat() / 100f) * barW
                val barR = RectF(240f, tY - 7f, 240f + barW, tY)
                val barBgPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0") }
                canvas.drawRoundRect(barR, 2.5f, 2.5f, barBgPaint)
                if (barFilled > 0) {
                    val barFillR = RectF(240f, tY - 7f, 240f + barFilled, tY)
                    val barFillP = Paint().apply {
                        isAntiAlias = true
                        color = when (tipo.lowercase()) {
                            "preventiva" -> Color.parseColor("#16A34A")
                            "corretiva" -> Color.parseColor("#EA580C")
                            "instalação" -> Color.parseColor("#2563EB")
                            "programada" -> Color.parseColor("#8B5CF6")
                            else -> Color.parseColor("#64748B")
                        }
                    }
                    canvas.drawRoundRect(barFillR, 2.5f, 2.5f, barFillP)
                }

                val valP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }
                val valStr = formatValorOuTraco(valTipo, true)
                val valW = valP.measureText(valStr)
                canvas.drawText(valStr, 555f - valW, tY, valP)

                tY += 23f
            }
        }

        drawFooter(1)
        pdfDocument.finishPage(page)

        // ==========================================
        // PÁGINA 2+: LISTAGEM COMPLETA DAS ORDENS
        // ==========================================
        pageNum++
        pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas

        fun drawPage2Header() {
            val p2HeadRect = RectF(28f, 24f, 567f, 68f)
            canvas.drawRoundRect(p2HeadRect, 8f, 8f, paintHeaderBg)

            val headTitleP = Paint().apply { isAntiAlias = true; color = Color.WHITE; textSize = 11.5f; isFakeBoldText = true }
            canvas.drawText("LISTA DE ORDENS DE SERVIÇO EXECUTADAS", 42f, 44f, headTitleP)

            val headSubP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#94A3B8"); textSize = 8f }
            canvas.drawText("Cliente: ${cliente.nome.take(30)}   •   Período: $periodoTexto   •   Total: $totalOrdens ordens", 42f, 58f, headSubP)

            val tagBox = RectF(460f, 32f, 555f, 60f)
            val tagBoxP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B") }
            canvas.drawRoundRect(tagBox, 5f, 5f, tagBoxP)
            val tagTxtP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#38BDF8"); textSize = 8f; isFakeBoldText = true }
            canvas.drawText("REGISTROS", 480f, 48f, tagTxtP)
        }

        fun drawTableHeader(curY: Float): Float {
            val thH = 20f
            val thRect = RectF(28f, curY, 567f, curY + thH)
            val thBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#E2E8F0") }
            canvas.drawRect(thRect, thBg)
            canvas.drawRect(thRect, paintCardBorder)

            val thP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 7.5f; isFakeBoldText = true }
            canvas.drawText("Nº ORDEM", 34f, curY + 13.5f, thP)
            canvas.drawText("DATA", 90f, curY + 13.5f, thP)
            canvas.drawText("TIPO", 142f, curY + 13.5f, thP)
            canvas.drawText("ATIVIDADE", 198f, curY + 13.5f, thP)
            canvas.drawText("MÁQUINA / LOCAL", 345f, curY + 13.5f, thP)
            canvas.drawText("STATUS", 465f, curY + 13.5f, thP)
            canvas.drawText("TOTAL (R$)", 518f, curY + 13.5f, thP)

            return curY + thH
        }

        drawPage2Header()
        drawFooter(pageNum)
        y = 78f
        y = drawTableHeader(y)

        val rowH = 22f
        val cellP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B"); textSize = 7.5f }
        val cellBold = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 7.5f; isFakeBoldText = true }
        val cellMuted = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 7f }

        if (ordensFiltradas.isEmpty()) {
            val emptyRect = RectF(28f, y, 567f, y + 40f)
            val emptyBg = Paint().apply { isAntiAlias = true; color = Color.WHITE }
            canvas.drawRect(emptyRect, emptyBg)
            canvas.drawRect(emptyRect, paintCardBorder)
            val emptyP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 9f }
            canvas.drawText("Nenhuma ordem de serviço localizada para o período e filtros selecionados.", 40f, y + 24f, emptyP)
            y += 40f
        } else {
            for ((idx, os) in ordensFiltradas.withIndex()) {
                if (y + rowH > 795f) {
                    drawFooter(pageNum)
                    pdfDocument.finishPage(page)

                    pageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas

                    val contP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f; isFakeBoldText = true }
                    canvas.drawText("LISTA DE ORDENS DE SERVIÇO EXECUTADAS — Continuação", 28f, 30f, contP)
                    canvas.drawLine(28f, 36f, 567f, 36f, paintLine)
                    y = drawTableHeader(44f)
                }

                val rowRect = RectF(28f, y, 567f, y + rowH)
                val bgPaint = Paint().apply {
                    isAntiAlias = true
                    color = if (idx % 2 == 0) Color.WHITE else Color.parseColor("#F8FAFC")
                }
                canvas.drawRect(rowRect, bgPaint)
                canvas.drawRect(rowRect, paintCardBorder)

                val numOrdem = formatNumeroOrdem(os.numeroOrdem)
                canvas.drawText(numOrdem.take(10), 34f, y + 14.5f, cellBold)

                val dataStr = os.dataChamado.ifBlank { formatDate(os.dataCriacao) }
                canvas.drawText(dataStr.take(10), 90f, y + 14.5f, cellP)

                val tipoStr = os.tipoServico.ifBlank { "Preventiva" }
                canvas.drawText(tipoStr.take(10), 142f, y + 14.5f, cellP)

                val ativStr = if (os.atividadeEspecifica.isNotBlank()) os.atividadeEspecifica else os.descricao.take(24)
                canvas.drawText(if (ativStr.length > 25) ativStr.take(24) + ".." else ativStr, 198f, y + 14.5f, cellP)

                val eq = equipamentos.find { it.id == os.equipamentoId }
                val amb = ambientes.find { it.id == eq?.ambienteId }
                val ambNome = amb?.nome?.trim().orEmpty()
                val maqAmbStr = when {
                    eq != null && ambNome.isNotBlank() -> {
                        val ambDisplay = if (ambNome.length > 18) ambNome.take(17) + ".." else ambNome
                        "${eq.tag} ($ambDisplay)"
                    }
                    eq != null -> eq.tag
                    ambNome.isNotBlank() -> if (ambNome.length > 24) ambNome.take(23) + ".." else ambNome
                    else -> "N/D"
                }
                canvas.drawText(if (maqAmbStr.length > 26) maqAmbStr.take(25) + ".." else maqAmbStr, 345f, y + 14.5f, cellMuted)

                val statusColor = when (os.status.lowercase()) {
                    "concluída", "concluida" -> Color.parseColor("#16A34A")
                    "em andamento", "aberta", "pendente" -> Color.parseColor("#D97706")
                    "cancelada" -> Color.parseColor("#DC2626")
                    else -> Color.parseColor("#475569")
                }
                val statusPaint = Paint().apply { isAntiAlias = true; color = statusColor; textSize = 7.5f; isFakeBoldText = true }
                canvas.drawText(os.status.take(10), 465f, y + 14.5f, statusPaint)

                val totalOsPecas = deserializeSelectedPecas(os.pecasTrocadas).sumOf { it.preco * it.quantidade }
                val totalOs = os.valorServico + totalOsPecas
                val valOsStr = formatValorOuTraco(totalOs, false)
                canvas.drawText(valOsStr, 520f, y + 14.5f, cellBold)

                y += rowH
            }

            if (y + 24f > 795f) {
                drawFooter(pageNum)
                pdfDocument.finishPage(page)

                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawFooter(pageNum)
                y = 44f
            }

            val totRowRect = RectF(28f, y, 567f, y + 24f)
            val totRowBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#CBD5E1") }
            canvas.drawRect(totRowRect, totRowBg)
            canvas.drawRect(totRowRect, paintCardBorder)

            val totTitleP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }
            canvas.drawText("VALOR TOTAL GERAL DAS ORDENS LISTADAS (${ordensFiltradas.size} OS)", 34f, y + 16f, totTitleP)

            val totValStr = formatValorOuTraco(totalGeral, true)
            val totValP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 10.5f; isFakeBoldText = true }
            val totValW = totValP.measureText(totValStr)
            canvas.drawText(totValStr, 555f - totValW, y + 16f, totValP)
            y += 36f
        }

        drawFooter(pageNum)
        pdfDocument.finishPage(page)

        // ==========================================
        // ANEXOS: ORDENS INDIVIDUAIS (Se selecionado)
        // ==========================================
        if (anexarOrdensIndividuais && ordensFiltradas.isNotEmpty()) {
            for (os in ordensFiltradas) {
                val eq = equipamentos.find { it.id == os.equipamentoId }
                val amb = ambientes.find { it.id == eq?.ambienteId }
                val tec = tecnicos.find { it.id == os.tecnicoId }
                pageNum = renderOrdemServicoPdfTipoBToDoc(
                    pdfDocument = pdfDocument,
                    startPageNum = pageNum,
                    context = context,
                    os = os,
                    cliente = cliente,
                    tecnico = tec,
                    equipamento = eq,
                    ambiente = amb
                )
            }
        }

        val safeName = cliente.nome.replace(Regex("[^a-zA-Z0-9]"), "_")
        val file = File(context.cacheDir, "Relatorio_Servicos_${safeName}_${System.currentTimeMillis()}.pdf")
        return try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }

    /**
     * MODELO TIPO C — Ultra Clean, Editorial & Alta Legibilidade
     * Design contemporâneo minimalista estilo relatório executivo corporativo:
     * - Topo limpo e arejado com detalhes em Emerald/Teal (#0D9488) e Slate (#0F172A)
     * - Tipografia nítida, fontes com excelente contraste e espaçamento para leitura rápida e sem cansaço
     * - Seções com títulos destacados, linhas de grade elegantes e divisores discretos
     * - Destaque no Tipo de Serviço e Atividade Específica em caixas limpas e legíveis
     * - Tabela de telemetria e peças refinada com estilo minimalista
     * - Resumo de valores em caixa de destaque com cantos arredondados
     */
    fun generateOrdemServicoPdfTipoC(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val pdfDocument = PdfDocument()

        val paintText = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val paintLine = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val paintCardBg = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#F8FAFC") // Slate 50
        }
        val paintCardBorder = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val paintPrimaryTeal = Paint().apply {
            isAntiAlias = true
            color = getCompanyPrimaryColor(context)
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        fun drawHeaderC() {
            // Top Accent Bar (Teal)
            val topBarRect = RectF(28f, 22f, 567f, 26f)
            canvas.drawRoundRect(topBarRect, 2f, 2f, paintPrimaryTeal)

            // Header Container (y: 30f to 96f)
            val logoTitlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#0F172A")
                textSize = 17f
                isFakeBoldText = true
            }
            val displayTitle = if (companyName.length > 32) companyName.take(30) + "..." else companyName
            val contactLineC = buildList {
                if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
                if (companyPhone.isNotBlank()) add("Fone: $companyPhone")
                if (companyEmail.isNotBlank()) add(companyEmail)
            }.joinToString("   •   ")

            val logoMetaPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#64748B")
                textSize = 8.5f
            }

            if (companySlogan.isNotBlank()) {
                canvas.drawText(displayTitle, 28f, 48f, logoTitlePaint)

                val logoSubPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.parseColor("#0D9488")
                    textSize = 8.5f
                    isFakeBoldText = true
                }
                val displaySlogan = if (companySlogan.length > 52) companySlogan.take(49) + "..." else companySlogan
                canvas.drawText(displaySlogan, 28f, 62f, logoSubPaint)

                if (contactLineC.isNotBlank()) {
                    canvas.drawText(contactLineC, 28f, 78f, logoMetaPaint)
                }
            } else {
                canvas.drawText(displayTitle, 28f, 52f, logoTitlePaint)
                if (contactLineC.isNotBlank()) {
                    canvas.drawText(contactLineC, 28f, 72f, logoMetaPaint)
                }
            }

            // Right block: Big Elegant Document Title & OS Number
            val rightTitlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#64748B")
                textSize = 8f
                isFakeBoldText = true
            }
            val rtLabel = "ORDEM DE SERVIÇO"
            val rtWidth = rightTitlePaint.measureText(rtLabel)
            canvas.drawText(rtLabel, 567f - rtWidth, 42f, rightTitlePaint)

            val rightNumPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#0D9488")
                textSize = 17f
                isFakeBoldText = true
            }
            val rnLabel = "#${formatNumeroOrdem(os.numeroOrdem)}"
            val rnWidth = rightNumPaint.measureText(rnLabel)
            canvas.drawText(rnLabel, 567f - rnWidth, 62f, rightNumPaint)

            val rightDatePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#475569")
                textSize = 8.5f
            }
            val rdLabel = "Emissão: ${formatDate(os.dataCriacao)}"
            val rdWidth = rightDatePaint.measureText(rdLabel)
            canvas.drawText(rdLabel, 567f - rdWidth, 78f, rightDatePaint)

            // Subtle divider line
            canvas.drawLine(28f, 92f, 567f, 92f, paintLine)
        }

        fun drawFooterC() {
            canvas.drawLine(28f, 810f, 567f, 810f, paintLine)

            val footPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#94A3B8")
                textSize = 8f
            }
            val dataEmissao = if (os.dataCriacao > 0L) formatDate(os.dataCriacao) else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("$companyName • Documento gerado por Brizza Pro • $dataEmissao", 28f, 824f, footPaint)

            val pStr = "Pág. $pageNum"
            val pWidth = footPaint.measureText(pStr)
            canvas.drawText(pStr, 567f - pWidth, 824f, footPaint)
        }

        drawHeaderC()
        drawFooterC()
        var y = 104f

        fun checkAndCreateNewPageC(neededHeight: Float) {
            if (y + neededHeight > 795f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawHeaderC()
                drawFooterC()
                y = 104f
            }
        }

        fun drawSectionHeaderC(title: String, badge: String = "") {
            // Elegant Editorial Section Header
            val headerTitlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#0F172A")
                textSize = 10.5f
                isFakeBoldText = true
            }
            canvas.drawText(title, 28f, y + 12f, headerTitlePaint)

            if (badge.isNotEmpty()) {
                val badgePaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.parseColor("#0D9488")
                    textSize = 8.5f
                    isFakeBoldText = true
                }
                val bWidth = badgePaint.measureText(badge)
                canvas.drawText(badge, 567f - bWidth, y + 12f, badgePaint)
            }

            // Thin underline under header
            canvas.drawLine(28f, y + 18f, 567f, y + 18f, Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f })
            y += 26f
        }

        // --- STATUS & QUICK SUMMARY BAR (Modern pill bar) ---
        val statusUpper = os.status.uppercase()
        val (stBg, stBorder, stColor) = when {
            statusUpper.contains("CONCLU") -> Triple("#F0FDF4", "#BBF7D0", "#16A34A")
            statusUpper.contains("CANCEL") -> Triple("#FEF2F2", "#FECACA", "#DC2626")
            statusUpper.contains("ANDAMENTO") -> Triple("#F0FDFA", "#99F6E4", "#0D9488")
            else -> Triple("#FFFBEB", "#FDE68A", "#D97706")
        }

        val statBarRect = RectF(28f, y, 567f, y + 26f)
        canvas.drawRoundRect(statBarRect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor(stBg) })
        canvas.drawRoundRect(statBarRect, 6f, 6f, Paint().apply { isAntiAlias = true; color = Color.parseColor(stBorder); style = Paint.Style.STROKE; strokeWidth = 1f })

        val statTextPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor(stColor); textSize = 9f; isFakeBoldText = true }
        canvas.drawText("STATUS: ${os.status.uppercase()}", 40f, y + 17f, statTextPaint)

        val prioTextPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#475569"); textSize = 9f; isFakeBoldText = true }
        canvas.drawText("PRIORIDADE: ${os.prioridade.uppercase()}", 180f, y + 17f, prioTextPaint)

        val tipoSummary = if (os.tipoServico.uppercase() == "PROGRAMADA") "Programada" else os.tipoServico
        val tipoTextPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9f; isFakeBoldText = true }
        canvas.drawText("TIPO: ${tipoSummary.uppercase()}", 320f, y + 17f, tipoTextPaint)

        val ativSummary = if (os.atividadeEspecifica.isNotBlank()) {
            if (os.atividadeEspecifica.length > 22) os.atividadeEspecifica.take(20) + "..." else os.atividadeEspecifica
        } else {
            "PADRÃO"
        }
        val ativTextPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0D9488"); textSize = 9f; isFakeBoldText = true }
        canvas.drawText("ATIVIDADE: ${ativSummary.uppercase()}", 445f, y + 17f, ativTextPaint)

        y += 26f + 14f

        // --- 1. IDENTIFICAÇÃO DO CLIENTE & LOCALIZAÇÃO ---
        checkAndCreateNewPageC(105f)
        drawSectionHeaderC("1. Identificação do Cliente e Local", "DADOS CADASTRAIS")

        val clientBox = RectF(28f, y, 567f, y + 74f)
        canvas.drawRoundRect(clientBox, 6f, 6f, paintCardBg)
        canvas.drawRoundRect(clientBox, 6f, 6f, paintCardBorder)

        val lblP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8.5f; isFakeBoldText = true }
        val valP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f }
        val bValP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f; isFakeBoldText = true }

        val cy = y + 17f
        canvas.drawText("CLIENTE / RAZÃO:", 40f, cy, lblP)
        canvas.drawText(cliente.nome, 135f, cy, bValP)

        canvas.drawText("CPF / CNPJ:", 40f, cy + 18f, lblP)
        canvas.drawText(cliente.documento.ifBlank { "Não informado" }, 135f, cy + 18f, valP)

        canvas.drawText("TELEFONE / WHATSAPP:", 40f, cy + 36f, lblP)
        canvas.drawText(cliente.telefone.ifBlank { "Não informado" }, 135f, cy + 36f, valP)

        // Coluna Direita
        canvas.drawText("ENDEREÇO:", 320f, cy, lblP)
        val endFull = cliente.endereco.ifBlank { "Não informado" }
        val endDisplay = if (endFull.length > 36) endFull.take(33) + "..." else endFull
        canvas.drawText(endDisplay, 385f, cy, valP)

        canvas.drawText("E-MAIL:", 320f, cy + 18f, lblP)
        val emailFull = cliente.email.ifBlank { "Não informado" }
        val emailDisplay = if (emailFull.length > 34) emailFull.take(31) + "..." else emailFull
        canvas.drawText(emailDisplay, 385f, cy + 18f, valP)

        canvas.drawText("TIPO PESSOA:", 320f, cy + 36f, lblP)
        canvas.drawText(cliente.tipoPessoa.ifBlank { "Pessoa Física" }, 385f, cy + 36f, valP)

        y += 74f + 14f

        // --- 2. EQUIPAMENTO E AMBIENTE CLIMATIZADO ---
        checkAndCreateNewPageC(100f)
        drawSectionHeaderC("2. Equipamento e Ambiente Atendido", "INFRAESTRUTURA")

        val eqBox = RectF(28f, y, 567f, y + 70f)
        canvas.drawRoundRect(eqBox, 6f, 6f, paintCardBg)
        canvas.drawRoundRect(eqBox, 6f, 6f, paintCardBorder)

        val eqY = y + 17f
        if (equipamento != null) {
            canvas.drawText("EQUIPAMENTO:", 40f, eqY, lblP)
            val eqFull = "${equipamento.marca} ${equipamento.modelo}".trim().ifBlank { "Condicionador de Ar" }
            canvas.drawText(eqFull, 125f, eqY, bValP)

            canvas.drawText("TAG / SÉRIE:", 40f, eqY + 18f, lblP)
            canvas.drawText("Tag: ${equipamento.tag.ifBlank { "S/N" }}  •  Série: ${equipamento.numeroSerie.ifBlank { "S/N" }}", 125f, eqY + 18f, valP)

            canvas.drawText("SISTEMA / TENSÃO:", 40f, eqY + 36f, lblP)
            canvas.drawText("${equipamento.tipo}  •  ${equipamento.sistema}  •  ${equipamento.tensao}V", 125f, eqY + 36f, valP)

            // Coluna Direita
            canvas.drawText("CAPACIDADE:", 320f, eqY, lblP)
            val capStr = if (equipamento.capacidadeBtu > 0) "${equipamento.capacidadeBtu} BTUs" else "Não informada"
            canvas.drawText(capStr, 400f, eqY, bValP)

            canvas.drawText("GÁS REFRIGERANTE:", 320f, eqY + 18f, lblP)
            canvas.drawText(equipamento.fluidoRefrigerante.ifBlank { "R-410A" }, 425f, eqY + 18f, valP)

            canvas.drawText("AMBIENTE / LOCAL:", 320f, eqY + 36f, lblP)
            val ambTxt = ambiente?.nome ?: "Geral / Não informado"
            val ambDisp = if (ambTxt.length > 26) ambTxt.take(23) + "..." else ambTxt
            canvas.drawText(ambDisp, 425f, eqY + 36f, valP)
        } else {
            canvas.drawText("INFORMAÇÃO:", 40f, eqY, lblP)
            canvas.drawText("Atendimento geral ou sem equipamento cadastrado vinculado à O.S.", 125f, eqY, valP)
        }

        y += 70f + 14f

        // --- 3. ESCOPO DO SERVIÇO & ATIVIDADE TÉCNICA (DESTAQUE MÁXIMO) ---
        checkAndCreateNewPageC(130f)
        drawSectionHeaderC("3. Escopo do Atendimento e Atividades", "EXECUÇÃO TÉCNICA")

        // Bloco de destaque para Tipo de Serviço & Atividade Específica (Estilo Cartão Duplo Limpo)
        val escopoBox = RectF(28f, y, 567f, y + 68f)
        canvas.drawRoundRect(escopoBox, 6f, 6f, paintCardBg)
        canvas.drawRoundRect(escopoBox, 6f, 6f, paintCardBorder)

        // Coluna Esquerda: Tipo e Atividade (empilhados com clareza cristalina)
        val scY = y + 16f
        canvas.drawText("TIPO DE SERVIÇO:", 40f, scY, lblP)
        val tipoFormatado = if (os.tipoServico.uppercase() == "PROGRAMADA") "Programada" else os.tipoServico
        canvas.drawText(tipoFormatado, 145f, scY, bValP)

        canvas.drawText("ATIVIDADE ESPECÍFICA:", 40f, scY + 19f, lblP)
        val ativVal = if (os.atividadeEspecifica.isNotBlank()) os.atividadeEspecifica else "Atendimento Padrão de Manutenção/Instalação"
        val ativHighlightPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0D9488") // Teal destacado
            textSize = 10f
            isFakeBoldText = true
        }
        val ativValDisp = if (ativVal.length > 42) ativVal.take(39) + "..." else ativVal
        canvas.drawText(ativValDisp, 155f, scY + 19f, ativHighlightPaint)

        canvas.drawText("TÉCNICO EXECUTOR:", 40f, scY + 38f, lblP)
        val tecNomeDisplay = tecnico?.let { "${it.nome}  (Reg: ${it.creaCft.ifBlank { "N/D" }})" } ?: "Técnico Geral da Equipe"
        canvas.drawText(tecNomeDisplay, 155f, scY + 38f, valP)

        // Coluna Direita: Datas e Agendamento
        canvas.drawText("DATA CHAMADO:", 355f, scY, lblP)
        canvas.drawText(os.dataChamado.ifBlank { formatDate(os.dataCriacao) }, 445f, scY, valP)

        canvas.drawText("CONCLUSÃO / DATA:", 355f, scY + 19f, lblP)
        canvas.drawText(os.dataAgendada.ifBlank { "Em andamento" }, 455f, scY + 19f, valP)

        canvas.drawText("VALOR SERVIÇO:", 355f, scY + 38f, lblP)
        canvas.drawText("R$ ${String.format(Locale.getDefault(), "%.2f", os.valorServico)}", 445f, scY + 38f, bValP)

        y += 68f + 12f

        // Sintoma / Descrição da Ocorrência
        val descStr = os.descricao.trim()
        if (descStr.isNotBlank()) {
            checkAndCreateNewPageC(55f)
            val calloutDescBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#F1F5F9") }
            val borderLeft = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); strokeWidth = 3f }
            val textPaintDesc = Paint().apply { isAntiAlias = true; color = Color.parseColor("#334155"); textSize = 9f }

            val initialY = y
            val endY = drawWrappedText(canvas, descStr, 40f, initialY + 22f, 505f, textPaintDesc)
            val bHeight = (endY - initialY) + 8f

            canvas.drawRoundRect(RectF(28f, initialY, 567f, initialY + bHeight), 4f, 4f, calloutDescBg)
            canvas.drawLine(28f, initialY, 28f, initialY + bHeight, borderLeft)

            val headDesc = Paint().apply { isAntiAlias = true; color = Color.parseColor("#334155"); textSize = 8.5f; isFakeBoldText = true }
            canvas.drawText("RELATO DO CLIENTE / SOLICITAÇÃO INICIAL:", 38f, initialY + 12f, headDesc)
            drawWrappedText(canvas, descStr, 38f, initialY + 24f, 515f, textPaintDesc)

            y = initialY + bHeight + 10f
        }

        // Diagnóstico Técnico Executado
        val diagStr = if (os.diagnosticoTecnico.isNotBlank()) os.diagnosticoTecnico.trim() else "Serviço realizado de acordo com as especificações técnicas do fabricante e normas ABNT aplicáveis."
        checkAndCreateNewPageC(60f)
        val diagBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#F0FDFA") } // Teal ultra light
        val diagBorderLeft = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0D9488"); strokeWidth = 3.5f }
        val diagTextPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#134E4A"); textSize = 9f }

        val initDiagY = y
        val endDiagY = drawWrappedText(canvas, diagStr, 40f, initDiagY + 22f, 505f, diagTextPaint)
        val bDiagHeight = (endDiagY - initDiagY) + 8f

        canvas.drawRoundRect(RectF(28f, initDiagY, 567f, initDiagY + bDiagHeight), 4f, 4f, diagBg)
        canvas.drawLine(28f, initDiagY, 28f, initDiagY + bDiagHeight, diagBorderLeft)

        val headDiag = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0D9488"); textSize = 8.5f; isFakeBoldText = true }
        canvas.drawText("DIAGNÓSTICO TÉCNICO & PROCEDIMENTOS REALIZADOS:", 38f, initDiagY + 12f, headDiag)
        drawWrappedText(canvas, diagStr, 38f, initDiagY + 24f, 515f, diagTextPaint)

        y = initDiagY + bDiagHeight + 14f

        // --- 4. PARÂMETROS OPERACIONAIS E LEITURAS TÉCNICAS ---
        val hasMedicoes = os.correnteEletrica.isNotBlank() || os.temperatura.isNotBlank() || os.pressaoGasAlta.isNotBlank() || os.pressaoGasBaixa.isNotBlank()
        if (hasMedicoes) {
            checkAndCreateNewPageC(70f)
            drawSectionHeaderC("4. Parâmetros e Leituras Operacionais", "TELEMETRIA TÉCNICA")

            val cardW = 127f
            val cardH = 42f
            val params = listOf(
                Pair("CORRENTE ELÉTRICA", "${os.correnteEletrica.ifBlank { "--" }} A"),
                Pair("TEMP. INSUFLAMENTO", "${os.temperatura.ifBlank { "--" }} °C"),
                Pair("PRESSÃO DE ALTA", "${os.pressaoGasAlta.ifBlank { "--" }} PSI"),
                Pair("PRESSÃO DE BAIXA", "${os.pressaoGasBaixa.ifBlank { "--" }} PSI")
            )

            var px = 28f
            for ((lbl, vVal) in params) {
                val pRect = RectF(px, y, px + cardW, y + cardH)
                canvas.drawRoundRect(pRect, 6f, 6f, paintCardBg)
                canvas.drawRoundRect(pRect, 6f, 6f, paintCardBorder)

                val paramLblPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 7.5f; isFakeBoldText = true }
                val paramValPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 11.5f; isFakeBoldText = true }

                canvas.drawText(lbl, px + 10f, y + 14f, paramLblPaint)
                canvas.drawText(vVal, px + 10f, y + 32f, paramValPaint)

                px += cardW + 10f
            }
            y += cardH + 14f
        }

        // --- 5. PEÇAS E MATERIAIS UTILIZADOS ---
        val listPecas = deserializeSelectedPecas(os.pecasTrocadas)
        if (listPecas.isNotEmpty()) {
            checkAndCreateNewPageC(90f)
            drawSectionHeaderC("5. Peças, Componentes e Materiais Aplicados", "SUPRIMENTOS")

            val thHeight = 20f
            val thBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A") }
            val thRect = RectF(28f, y, 567f, y + thHeight)
            canvas.drawRoundRect(thRect, 4f, 4f, thBg)

            val thPaint = Paint().apply { isAntiAlias = true; color = Color.WHITE; textSize = 8.5f; isFakeBoldText = true }
            canvas.drawText("ITEM", 38f, y + 13.5f, thPaint)
            canvas.drawText("DESCRIÇÃO DO ITEM", 75f, y + 13.5f, thPaint)
            canvas.drawText("MARCA / FABRICANTE", 345f, y + 13.5f, thPaint)
            canvas.drawText("TOTAL (R$)", 495f, y + 13.5f, thPaint)

            y += thHeight + 2f

            val rH = 18f
            var pIndex = 1
            var totalPecas = 0.0

            val cellText = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B"); textSize = 8.5f }
            val cellMuted = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8.5f }
            val altBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#F8FAFC") }

            for (peca in listPecas) {
                checkAndCreateNewPageC(rH)
                val rowR = RectF(28f, y, 567f, y + rH)
                if (pIndex % 2 == 0) {
                    canvas.drawRect(rowR, altBg)
                }
                canvas.drawRect(rowR, paintCardBorder)

                canvas.drawText(String.format(Locale.getDefault(), "%02d", pIndex), 38f, y + 12.5f, cellMuted)

                val originalName = peca.nome
                val itemText = if (peca.quantidade > 1) "${originalName} (${peca.quantidade}x)" else originalName
                val displayName = if (itemText.length > 50) itemText.take(47) + "..." else itemText
                canvas.drawText(displayName, 75f, y + 12.5f, cellText)

                val brandName = peca.marca.ifBlank { "Original" }
                val displayBrand = if (brandName.length > 22) brandName.take(19) + "..." else brandName
                canvas.drawText(displayBrand, 345f, y + 12.5f, cellMuted)

                val itemTotal = peca.preco * peca.quantidade
                canvas.drawText(String.format(Locale.getDefault(), "%.2f", itemTotal), 495f, y + 12.5f, cellText)

                totalPecas += itemTotal
                y += rH
                pIndex++
            }

            // Subtotal
            checkAndCreateNewPageC(rH)
            val subRect = RectF(28f, y, 567f, y + rH)
            val subBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#F1F5F9") }
            canvas.drawRect(subRect, subBg)
            canvas.drawRect(subRect, paintCardBorder)

            val subPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }
            canvas.drawText("SUBTOTAL PEÇAS E MATERIAIS", 75f, y + 12.5f, subPaint)
            canvas.drawText(String.format(Locale.getDefault(), "%.2f", totalPecas), 495f, y + 12.5f, subPaint)

            y += rH + 14f
        }

        // --- 6. RESUMO FINANCEIRO TOTAL ---
        checkAndCreateNewPageC(42f)
        val totRect = RectF(28f, y, 567f, y + 36f)
        val totBg = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0D9488") } // Teal elegante
        canvas.drawRoundRect(totRect, 6f, 6f, totBg)

        val totLblPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#CCFBF1"); textSize = 9.5f; isFakeBoldText = true }
        canvas.drawText("VALOR TOTAL DO ATENDIMENTO:", 42f, y + 22.5f, totLblPaint)

        val totValPaint = Paint().apply { isAntiAlias = true; color = Color.WHITE; textSize = 14f; isFakeBoldText = true }
        val valFormatado = "R$ ${String.format(Locale.getDefault(), "%.2f", os.valorServico)}"
        val valW = totValPaint.measureText(valFormatado)
        canvas.drawText(valFormatado, 550f - valW, y + 23.5f, totValPaint)

        y += 36f + 18f

        // --- 7. TERMO DE CONFORMIDADE E ASSINATURAS ---
        checkAndCreateNewPageC(120f)
        drawSectionHeaderC("6. Validação do Atendimento e Assinaturas", "CONFORMIDADE")

        val conformText = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f }
        canvas.drawText("O cliente e o técnico responsável atestam que os serviços listados foram prestados com sucesso e o equipamento foi testado.", 28f, y + 4f, conformText)
        y += 18f

        val sCardH = 74f
        val sCardW = 260f

        // Assinatura Técnico (Esquerda)
        val tecBox = RectF(28f, y, 28f + sCardW, y + sCardH)
        canvas.drawRoundRect(tecBox, 6f, 6f, paintCardBg)
        canvas.drawRoundRect(tecBox, 6f, 6f, paintCardBorder)

        canvas.drawLine(40f, y + 44f, 28f + sCardW - 12f, y + 44f, paintLine)
        val signNameP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9f; isFakeBoldText = true }
        val signDocP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f }

        val tecNomeFinal = tecnico?.nome ?: "Técnico Responsável"
        canvas.drawText(tecNomeFinal, 40f, y + 56f, signNameP)
        canvas.drawText("CREA/CFT: ${tecnico?.creaCft ?: "Não informado"}", 40f, y + 67f, signDocP)

        // Assinatura Cliente (Direita)
        val cliX = 567f - sCardW
        val cliBox = RectF(cliX, y, 567f, y + sCardH)
        canvas.drawRoundRect(cliBox, 6f, 6f, paintCardBg)
        canvas.drawRoundRect(cliBox, 6f, 6f, paintCardBorder)

        if (os.assinaturaDigital.isNotEmpty()) {
            val sigBitmap = base64ToBitmap(os.assinaturaDigital)
            if (sigBitmap != null) {
                val destR = RectF(cliX + 20f, y + 4f, 567f - 20f, y + 42f)
                canvas.drawBitmap(sigBitmap, null, destR, null)
            }
        }

        canvas.drawLine(cliX + 12f, y + 44f, 567f - 12f, y + 44f, paintLine)
        val cliNomeAssin = os.assinaturaClienteNome.ifBlank { cliente.nome }
        canvas.drawText(cliNomeAssin, cliX + 14f, y + 56f, signNameP)
        canvas.drawText("Cliente / Responsável Autorizado", cliX + 14f, y + 67f, signDocP)

        y += sCardH + 10f

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Ordem_Servico_${os.numeroOrdem.replace("/", "-")}_TipoC.pdf")
        try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }

    /**
     * MODELO TIPO D — Estilo Ficha do Cliente (Vibrant Blue & Banner Sólido)
     * Inspirado exatamente no layout da "Ficha Completa do Cliente":
     * - Topo com banner em azul royal vibrante (#0189FB) de ponta a ponta
     * - Faixas de seção com fundo suave (#EBF5FF) e títulos destacados (#0189FB)
     * - Linhas divisoras elegantes em LTGRAY
     * - Apresentação estruturada e tabular por seções:
     *   1. Dados do Cliente / Local
     *   2. Empresa Responsável / Credenciada
     *   3. Equipamento e Ambiente Atendido
     *   4. Escopo do Atendimento & Atividade Específica
     *   5. Diagnóstico Técnico & Ocorrência
     *   6. Parâmetros e Telemetria
     *   7. Peças e Materiais
     *   8. Valor Total e Assinaturas
     */
    fun generateOrdemServicoPdfTipoD(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val paintText = Paint()
        val paintLine = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }
        val paintAccent = Paint().apply {
            color = getCompanyPrimaryColor(context)
        }

        var y = 125f

        fun drawHeaderD() {
            // Banner superior completo (estilo Ficha do Cliente)
            val headerRect = RectF(0f, 0f, 595f, 95f)
            canvas.drawRect(headerRect, paintAccent)

            val dataStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            if (companySlogan.isNotBlank()) {
                paintText.color = Color.WHITE
                paintText.textSize = 18.5f
                paintText.isFakeBoldText = true
                canvas.drawText("ORDEM DE SERVIÇO Nº ${formatNumeroOrdem(os.numeroOrdem)}", 30f, 32f, paintText)

                paintText.textSize = 12.5f
                paintText.isFakeBoldText = false
                canvas.drawText("Empresa Responsável: $companyName", 30f, 51f, paintText)

                paintText.textSize = 9.5f
                paintText.isFakeBoldText = true
                paintText.color = Color.parseColor("#E0F2FE")
                val displaySlogan = if (companySlogan.length > 70) companySlogan.take(67) + "..." else companySlogan
                canvas.drawText(displaySlogan, 30f, 66f, paintText)

                paintText.color = Color.WHITE
                paintText.textSize = 9.5f
                paintText.isFakeBoldText = false
                canvas.drawText("Emissão: ${formatDate(os.dataCriacao)}  •  Gerado em: $dataStr  •  Status: ${os.status.uppercase()}", 30f, 83f, paintText)
            } else {
                paintText.color = Color.WHITE
                paintText.textSize = 20f
                paintText.isFakeBoldText = true
                canvas.drawText("ORDEM DE SERVIÇO Nº ${formatNumeroOrdem(os.numeroOrdem)}", 30f, 38f, paintText)

                paintText.textSize = 13.5f
                paintText.isFakeBoldText = false
                canvas.drawText("Empresa Responsável: $companyName", 30f, 60f, paintText)

                paintText.textSize = 10.5f
                canvas.drawText("Emissão: ${formatDate(os.dataCriacao)}  •  Gerado em: $dataStr  •  Status: ${os.status.uppercase()}", 30f, 80f, paintText)
            }

            paintText.color = Color.BLACK
            paintText.textSize = 10f
        }

        fun drawFooterD() {
            canvas.drawLine(30f, 810f, 565f, 810f, paintLine)

            val footPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#64748B")
                textSize = 8.5f
            }
            val dataEmissao = if (os.dataCriacao > 0L) formatDate(os.dataCriacao) else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("$companyName • Documento gerado por Brizza Pro • $dataEmissao", 30f, 824f, footPaint)

            val pStr = "Página $pageNum"
            val pWidth = footPaint.measureText(pStr)
            canvas.drawText(pStr, 565f - pWidth, 824f, footPaint)
        }

        drawHeaderD()
        drawFooterD()

        fun checkAndCreateNewPageD(neededHeight: Float) {
            if (y + neededHeight > 785f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawHeaderD()
                drawFooterD()
                y = 125f
                paintLine.apply {
                    color = Color.LTGRAY
                    strokeWidth = 1f
                }
            }
        }

        fun drawSectionTitleD(title: String) {
            checkAndCreateNewPageD(42f)
            val titlePaint = Paint().apply {
                color = Color.parseColor("#0189FB")
                textSize = 11.5f
                isFakeBoldText = true
            }
            val titleBgPaint = Paint().apply {
                color = Color.parseColor("#EBF5FF")
            }
            canvas.drawRect(RectF(30f, y - 18f, 565f, y + 4f), titleBgPaint)
            canvas.drawText(title.uppercase(), 40f, y - 2f, titlePaint)
            y += 20f
        }

        // --- 1. DADOS DE CADASTRO DO CLIENTE ---
        drawSectionTitleD("Dados de Cadastro do Cliente")
        paintText.isFakeBoldText = true
        canvas.drawText("Nome / Razão Social:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(cliente.nome, 160f, y, paintText)

        paintText.isFakeBoldText = true
        canvas.drawText("CPF / CNPJ:", 350f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(cliente.documento.ifBlank { "Não informado" }, 425f, y, paintText)
        y += 18f

        paintText.isFakeBoldText = true
        canvas.drawText("Telefone / Contato:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(cliente.telefone.ifBlank { "Não informado" }, 160f, y, paintText)

        paintText.isFakeBoldText = true
        canvas.drawText("E-mail:", 350f, y, paintText)
        paintText.isFakeBoldText = false
        val emailShow = cliente.email.ifBlank { "Não informado" }
        val emailCut = if (emailShow.length > 30) emailShow.take(27) + "..." else emailShow
        canvas.drawText(emailCut, 425f, y, paintText)
        y += 18f

        paintText.isFakeBoldText = true
        canvas.drawText("Endereço Completo:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        val endShow = cliente.endereco.ifBlank { "Não informado" }
        val endCut = if (endShow.length > 60) endShow.take(57) + "..." else endShow
        canvas.drawText(endCut, 160f, y, paintText)
        y += 28f

        // --- 2. EMPRESA RESPONSÁVEL / CREDENCIADA ---
        drawSectionTitleD("Empresa Responsável / Credenciada")
        paintText.isFakeBoldText = true
        canvas.drawText("Razão Social:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(companyName, 130f, y, paintText)

        paintText.isFakeBoldText = true
        canvas.drawText("CNPJ:", 350f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(companyCnpj.ifBlank { "Não informado" }, 400f, y, paintText)
        y += 18f

        paintText.isFakeBoldText = true
        canvas.drawText("Telefone Comercial:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(companyPhone.ifBlank { "Não informado" }, 155f, y, paintText)

        paintText.isFakeBoldText = true
        canvas.drawText("E-mail Comercial:", 350f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(companyEmail.ifBlank { "Não informado" }, 450f, y, paintText)
        y += 28f

        // --- 3. EQUIPAMENTO E AMBIENTE ATENDIDO ---
        drawSectionTitleD("Equipamento e Ambiente Atendido")
        if (equipamento != null) {
            paintText.isFakeBoldText = true
            canvas.drawText("Equipamento:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            val eqFull = "${equipamento.marca} ${equipamento.modelo}".trim()
            canvas.drawText(if (eqFull.isNotBlank()) eqFull else "Climatizador", 125f, y, paintText)

            paintText.isFakeBoldText = true
            canvas.drawText("Tag / Série:", 350f, y, paintText)
            paintText.isFakeBoldText = false
            canvas.drawText("Tag: ${equipamento.tag.ifBlank { "S/N" }}  •  ${equipamento.numeroSerie.ifBlank { "S/N" }}", 425f, y, paintText)
            y += 18f

            paintText.isFakeBoldText = true
            canvas.drawText("Tipo / Tensão:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            canvas.drawText("${equipamento.tipo}  •  ${equipamento.tensao}V", 125f, y, paintText)

            paintText.isFakeBoldText = true
            canvas.drawText("Capacidade:", 350f, y, paintText)
            paintText.isFakeBoldText = false
            val capStr = if (equipamento.capacidadeBtu > 0) "${equipamento.capacidadeBtu} BTU/h" else "N/I"
            canvas.drawText(capStr, 425f, y, paintText)
            y += 18f

            paintText.isFakeBoldText = true
            canvas.drawText("Gás Refrigerante:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            canvas.drawText(equipamento.fluidoRefrigerante.ifBlank { "R-410A" }, 145f, y, paintText)

            paintText.isFakeBoldText = true
            canvas.drawText("Ambiente Local:", 350f, y, paintText)
            paintText.isFakeBoldText = false
            val ambNome = ambiente?.nome ?: "Geral"
            canvas.drawText(ambNome, 445f, y, paintText)
            y += 28f
        } else {
            canvas.drawText("Atendimento geral ou sem equipamento específico vinculado.", 40f, y, paintText)
            y += 28f
        }

        // --- 4. ESCOPO DO ATENDIMENTO & ATIVIDADE ESPECÍFICA ---
        drawSectionTitleD("Escopo do Atendimento e Atividades")
        val displayTipo = if (os.tipoServico.uppercase() == "PROGRAMADA") "Programada" else os.tipoServico

        paintText.isFakeBoldText = true
        canvas.drawText("Tipo de Serviço:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(displayTipo, 135f, y, paintText)

        paintText.isFakeBoldText = true
        canvas.drawText("Data do Chamado:", 350f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(os.dataChamado.ifBlank { formatDate(os.dataCriacao) }, 455f, y, paintText)
        y += 18f

        paintText.isFakeBoldText = true
        canvas.drawText("Atividade Específica:", 40f, y, paintText)
        val ativFinal = if (os.atividadeEspecifica.isNotBlank()) os.atividadeEspecifica else "Atendimento Padrão"
        val ativPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0189FB")
            textSize = 10f
            isFakeBoldText = true
        }
        val ativCut = if (ativFinal.length > 40) ativFinal.take(37) + "..." else ativFinal
        canvas.drawText(ativCut, 155f, y, ativPaint)

        paintText.isFakeBoldText = true
        canvas.drawText("Conclusão/Agenda:", 350f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(os.dataAgendada.ifBlank { "Em andamento" }, 465f, y, paintText)
        y += 18f

        paintText.isFakeBoldText = true
        canvas.drawText("Técnico Executor:", 40f, y, paintText)
        paintText.isFakeBoldText = false
        val tecNome = tecnico?.let { "${it.nome} (${it.creaCft.ifBlank { "CREA/CFT N/D" }})" } ?: "Não informado"
        canvas.drawText(tecNome, 145f, y, paintText)

        paintText.isFakeBoldText = true
        canvas.drawText("Prioridade:", 350f, y, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(os.prioridade.uppercase(), 420f, y, paintText)
        y += 28f

        // --- 5. OCORRÊNCIA E DIAGNÓSTICO TÉCNICO ---
        val descStr = os.descricao.trim()
        if (descStr.isNotBlank()) {
            drawSectionTitleD("Ocorrência / Relato do Cliente")
            checkAndCreateNewPageD(40f)
            val descPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#334155"); textSize = 9.5f }
            y = drawWrappedText(canvas, descStr, 40f, y, 510f, descPaint) + 12f
        }

        drawSectionTitleD("Laudo e Diagnóstico Técnico Executado")
        val diagStr = if (os.diagnosticoTecnico.isNotBlank()) os.diagnosticoTecnico.trim() else "Serviço realizado conforme procedimentos técnicos operacionais padrão."
        checkAndCreateNewPageD(40f)
        val diagPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B"); textSize = 9.5f }
        y = drawWrappedText(canvas, diagStr, 40f, y, 510f, diagPaint) + 16f

        // --- 6. PARÂMETROS OPERACIONAIS / TESTES ---
        val hasMedicoes = os.correnteEletrica.isNotBlank() || os.temperatura.isNotBlank() || os.pressaoGasAlta.isNotBlank() || os.pressaoGasBaixa.isNotBlank()
        if (hasMedicoes) {
            drawSectionTitleD("Parâmetros e Leituras Técnicas")
            checkAndCreateNewPageD(30f)

            paintText.isFakeBoldText = true
            canvas.drawText("Corrente Elétrica:", 40f, y, paintText)
            paintText.isFakeBoldText = false
            canvas.drawText("${os.correnteEletrica.ifBlank { "--" }} A", 140f, y, paintText)

            paintText.isFakeBoldText = true
            canvas.drawText("Temp. Insuflamento:", 300f, y, paintText)
            paintText.isFakeBoldText = false
            canvas.drawText("${os.temperatura.ifBlank { "--" }} °C", 420f, y, paintText)
            y += 18f

            paintText.isFakeBoldText = true
            canvas.drawText("Pressão Alta (PSI):", 40f, y, paintText)
            paintText.isFakeBoldText = false
            canvas.drawText("${os.pressaoGasAlta.ifBlank { "--" }} PSI", 150f, y, paintText)

            paintText.isFakeBoldText = true
            canvas.drawText("Pressão Baixa (PSI):", 300f, y, paintText)
            paintText.isFakeBoldText = false
            canvas.drawText("${os.pressaoGasBaixa.ifBlank { "--" }} PSI", 420f, y, paintText)
            y += 28f
        }

        // --- 7. PEÇAS E MATERIAIS UTILIZADOS ---
        val listPecas = deserializeSelectedPecas(os.pecasTrocadas)
        if (listPecas.isNotEmpty()) {
            drawSectionTitleD("Peças e Materiais Utilizados")
            checkAndCreateNewPageD(30f)

            paintText.isFakeBoldText = true
            canvas.drawText("Item / Descrição", 40f, y, paintText)
            canvas.drawText("Qtd", 280f, y, paintText)
            canvas.drawText("Marca", 340f, y, paintText)
            canvas.drawText("Valor Total (R$)", 470f, y, paintText)
            paintText.isFakeBoldText = false
            y += 6f
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 16f

            var totalPecas = 0.0
            for (peca in listPecas) {
                checkAndCreateNewPageD(18f)
                val nomeCut = if (peca.nome.length > 32) peca.nome.take(29) + "..." else peca.nome
                canvas.drawText(nomeCut, 40f, y, paintText)
                canvas.drawText("${peca.quantidade}", 280f, y, paintText)
                val marcaCut = if (peca.marca.length > 18) peca.marca.take(15) + "..." else peca.marca.ifBlank { "Original" }
                canvas.drawText(marcaCut, 340f, y, paintText)
                val itemTot = peca.preco * peca.quantidade
                canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", itemTot), 470f, y, paintText)
                totalPecas += itemTot
                y += 16f
            }

            // Subtotal
            checkAndCreateNewPageD(20f)
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 14f
            paintText.isFakeBoldText = true
            canvas.drawText("Subtotal Peças:", 340f, y, paintText)
            canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", totalPecas), 470f, y, paintText)
            paintText.isFakeBoldText = false
            y += 24f
        }

        // --- 8. VALOR TOTAL / INVESTIMENTO ---
        drawSectionTitleD("Resumo Financeiro da Ordem de Serviço")
        checkAndCreateNewPageD(35f)
        val totBgRect = RectF(30f, y - 10f, 565f, y + 26f)
        val totBgPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0189FB") }
        canvas.drawRect(totBgRect, totBgPaint)

        val totLbl = Paint().apply { isAntiAlias = true; color = Color.WHITE; textSize = 11f; isFakeBoldText = true }
        canvas.drawText("VALOR TOTAL DOS SERVIÇOS:", 45f, y + 13f, totLbl)

        val totVal = Paint().apply { isAntiAlias = true; color = Color.WHITE; textSize = 14f; isFakeBoldText = true }
        val valStr = "R$ ${String.format(Locale.getDefault(), "%.2f", os.valorServico)}"
        val valWidth = totVal.measureText(valStr)
        canvas.drawText(valStr, 550f - valWidth, y + 14f, totVal)
        y += 44f

        // --- 9. TERMO E ASSINATURAS ---
        drawSectionTitleD("Termo de Encerramento e Assinaturas")
        checkAndCreateNewPageD(90f)

        val descTermo = "Certifico que os serviços descritos nesta ordem foram executados e vistoriados de acordo com as normas vigentes."
        paintText.textSize = 8.5f
        paintText.color = Color.parseColor("#64748B")
        canvas.drawText(descTermo, 40f, y, paintText)
        y += 25f

        // Linha Assinatura Técnico (Esquerda)
        if (!tecnico?.assinaturaDigital.isNullOrBlank()) {
            val sigTecBitmap = base64ToBitmap(tecnico!!.assinaturaDigital)
            if (sigTecBitmap != null) {
                val destRectTec = RectF(40f, y - 5f, 240f, y + 28f)
                canvas.drawBitmap(sigTecBitmap, null, destRectTec, null)
            }
        }
        canvas.drawLine(40f, y + 30f, 250f, y + 30f, paintLine)
        paintText.color = Color.BLACK
        paintText.textSize = 9.5f
        paintText.isFakeBoldText = true
        val tecAssinNome = tecnico?.nome ?: "Técnico Responsável"
        canvas.drawText(tecAssinNome, 40f, y + 44f, paintText)
        paintText.isFakeBoldText = false
        paintText.textSize = 8f
        paintText.color = Color.parseColor("#64748B")
        canvas.drawText("CREA/CFT: ${tecnico?.creaCft ?: "Não informado"}", 40f, y + 55f, paintText)

        // Assinatura Digital do Cliente (Direita)
        val cliX = 340f
        if (os.assinaturaDigital.isNotEmpty()) {
            val sigBitmap = base64ToBitmap(os.assinaturaDigital)
            if (sigBitmap != null) {
                val destRect = RectF(cliX, y - 5f, 540f, y + 28f)
                canvas.drawBitmap(sigBitmap, null, destRect, null)
            }
        }
        canvas.drawLine(cliX, y + 30f, 550f, y + 30f, paintLine)
        paintText.color = Color.BLACK
        paintText.textSize = 9.5f
        paintText.isFakeBoldText = true
        val cliAssinNome = os.assinaturaClienteNome.ifBlank { cliente.nome }
        canvas.drawText(cliAssinNome, cliX, y + 44f, paintText)
        paintText.isFakeBoldText = false
        paintText.textSize = 8f
        paintText.color = Color.parseColor("#64748B")
        canvas.drawText("Cliente / Responsável Autorizado", cliX, y + 55f, paintText)

        y += 70f

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Ordem_Servico_${os.numeroOrdem.replace("/", "-")}_TipoD.pdf")
        try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }

    /**
     * MODELO TIPO E — Minimalista, Leve, Clean e Elegante
     * Design de inspiração arquitetônica / editorial nórdico:
     * - Paleta limpa em Branco Puro, Warm Gray / Slate discreto (#475569) e acentos refinados em Charcoal (#1E293B)
     * - Linhas ultrafinas (hairlines #E2E8F0), sem caixas pesadas ou cores saturadas
     * - Tipografia equilibrada com proporções generosas, espaçamento arejado e respiração visual
     * - Cabeçalho minimalista com logotipo textual sutil e badge vazado
     * - Seções com títulos em caixa alta delicada e traço minimalista
     * - Tabela de itens leve com linhas divisórias finas e subtotal sutil
     * - Resumo de valor leve e elegante com destaque sofisticado
     * - Linhas de assinatura puras e refinadas
     */
    fun generateOrdemServicoPdfTipoE(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val pdfDocument = PdfDocument()

        val paintText = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val paintHairline = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.8f
        }
        val paintSubtleBg = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#F8FAFC")
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        fun drawHeaderE() {
            // Minimalist top bar using company primary color
            val companyPrimaryColor = getCompanyPrimaryColor(context)
            canvas.drawLine(34f, 26f, 561f, 26f, Paint().apply { color = companyPrimaryColor; strokeWidth = 2.5f })

            // Company Title - Refined, Clean & Balanced
            val brandPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#0F172A")
                textSize = 15f
                isFakeBoldText = true
            }
            val displayTitle = if (companyName.length > 34) companyName.take(32) + "..." else companyName
            val contactLineE = buildList {
                if (companyCnpj.isNotBlank()) add("CNPJ $companyCnpj")
                if (companyPhone.isNotBlank()) add(companyPhone)
                if (companyEmail.isNotBlank()) add(companyEmail)
            }.joinToString("   •   ")

            val contactPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#94A3B8")
                textSize = 8f
            }

            if (companySlogan.isNotBlank()) {
                canvas.drawText(displayTitle, 34f, 48f, brandPaint)

                val tagPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.parseColor("#64748B")
                    textSize = 7.5f
                    letterSpacing = 0.08f
                }
                val displaySlogan = if (companySlogan.length > 52) companySlogan.take(49) + "..." else companySlogan
                canvas.drawText(displaySlogan, 34f, 62f, tagPaint)

                if (contactLineE.isNotBlank()) {
                    canvas.drawText(contactLineE, 34f, 76f, contactPaint)
                }
            } else {
                canvas.drawText(displayTitle, 34f, 52f, brandPaint)
                if (contactLineE.isNotBlank()) {
                    canvas.drawText(contactLineE, 34f, 72f, contactPaint)
                }
            }

            // Right Block: Pure Minimalist OS Identifier
            val osTitlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#64748B")
                textSize = 7.5f
                letterSpacing = 0.1f
                isFakeBoldText = true
            }
            val osTitle = "ORDEM DE SERVIÇO"
            val osTitleWidth = osTitlePaint.measureText(osTitle)
            canvas.drawText(osTitle, 561f - osTitleWidth, 44f, osTitlePaint)

            val osNumPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#0F172A")
                textSize = 15f
                isFakeBoldText = true
            }
            val osNum = "#${formatNumeroOrdem(os.numeroOrdem)}"
            val osNumWidth = osNumPaint.measureText(osNum)
            canvas.drawText(osNum, 561f - osNumWidth, 62f, osNumPaint)

            val datePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#64748B")
                textSize = 8f
            }
            val dateText = "Data: ${formatDate(os.dataCriacao)}"
            val dateWidth = datePaint.measureText(dateText)
            canvas.drawText(dateText, 561f - dateWidth, 76f, datePaint)

            // Subtle divider line
            canvas.drawLine(34f, 88f, 561f, 88f, paintHairline)
        }

        fun drawFooterE() {
            canvas.drawLine(34f, 808f, 561f, 808f, paintHairline)

            val footPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#94A3B8")
                textSize = 7.5f
                letterSpacing = 0.04f
            }
            val dataEmissao = if (os.dataCriacao > 0L) formatDate(os.dataCriacao) else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("$companyName • Documento gerado por Brizza Pro • $dataEmissao", 34f, 822f, footPaint)

            val pStr = "$pageNum"
            val pWidth = footPaint.measureText(pStr)
            canvas.drawText(pStr, 561f - pWidth, 822f, footPaint)
        }

        drawHeaderE()
        drawFooterE()
        var y = 104f

        fun checkAndCreateNewPageE(neededHeight: Float) {
            if (y + neededHeight > 795f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawHeaderE()
                drawFooterE()
                y = 104f
            }
        }

        fun drawSectionHeaderE(title: String, subtitle: String = "") {
            val titlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#0F172A")
                textSize = 9f
                isFakeBoldText = true
                letterSpacing = 0.06f
            }
            canvas.drawText(title.uppercase(), 34f, y + 10f, titlePaint)

            if (subtitle.isNotEmpty()) {
                val subPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.parseColor("#94A3B8")
                    textSize = 8f
                }
                val subWidth = subPaint.measureText(subtitle)
                canvas.drawText(subtitle, 561f - subWidth, y + 10f, subPaint)
            }

            canvas.drawLine(34f, y + 16f, 561f, y + 16f, paintHairline)
            y += 24f
        }

        // --- SUB-HEADER: STATUS & TIPO SUMMARY (Ultra Clean Minimalist Bar) ---
        val statusUpper = os.status.uppercase()
        val displayTipo = if (os.tipoServico.uppercase() == "PROGRAMADA") "Programada" else os.tipoServico
        val ativFinal = if (os.atividadeEspecifica.isNotBlank()) os.atividadeEspecifica else "Atendimento Padrão"

        val summaryRect = RectF(34f, y, 561f, y + 26f)
        canvas.drawRoundRect(summaryRect, 4f, 4f, paintSubtleBg)
        canvas.drawRoundRect(summaryRect, 4f, 4f, Paint().apply { color = Color.parseColor("#E2E8F0"); style = Paint.Style.STROKE; strokeWidth = 0.8f })

        val sumLabelPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f; isFakeBoldText = true }
        val sumValPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f }
        val sumValBold = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }

        canvas.drawText("STATUS:", 44f, y + 16.5f, sumLabelPaint)
        canvas.drawText(statusUpper, 84f, y + 16.5f, sumValBold)

        canvas.drawText("TIPO:", 185f, y + 16.5f, sumLabelPaint)
        canvas.drawText(displayTipo, 215f, y + 16.5f, sumValPaint)

        canvas.drawText("ATIVIDADE:", 330f, y + 16.5f, sumLabelPaint)
        val ativCut = if (ativFinal.length > 28) ativFinal.take(25) + "..." else ativFinal
        canvas.drawText(ativCut, 385f, y + 16.5f, sumValBold)

        y += 26f + 16f

        // --- 1. CLIENTE & LOCALIZAÇÃO ---
        checkAndCreateNewPageE(75f)
        drawSectionHeaderE("1. Cliente & Local")

        val lblP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f }
        val valP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9f }
        val bValP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9f; isFakeBoldText = true }

        canvas.drawText("Cliente:", 34f, y, lblP)
        canvas.drawText(cliente.nome, 100f, y, bValP)

        canvas.drawText("Endereço:", 320f, y, lblP)
        val endFull = cliente.endereco.ifBlank { "Não informado" }
        val endCut = if (endFull.length > 38) endFull.take(35) + "..." else endFull
        canvas.drawText(endCut, 380f, y, valP)
        y += 16f

        canvas.drawText("CPF/CNPJ:", 34f, y, lblP)
        canvas.drawText(cliente.documento.ifBlank { "Não informado" }, 100f, y, valP)

        canvas.drawText("Telefone:", 320f, y, lblP)
        canvas.drawText(cliente.telefone.ifBlank { "Não informado" }, 380f, y, valP)
        y += 16f

        canvas.drawText("E-mail:", 34f, y, lblP)
        val emailFull = cliente.email.ifBlank { "Não informado" }
        val emailCut = if (emailFull.length > 30) emailFull.take(27) + "..." else emailFull
        canvas.drawText(emailCut, 100f, y, valP)

        canvas.drawText("Tipo:", 320f, y, lblP)
        canvas.drawText(cliente.tipoPessoa.ifBlank { "Pessoa Física" }, 380f, y, valP)
        y += 22f

        // --- 2. EQUIPAMENTO E AMBIENTE ---
        checkAndCreateNewPageE(75f)
        drawSectionHeaderE("2. Equipamento & Ambiente")

        if (equipamento != null) {
            canvas.drawText("Equipamento:", 34f, y, lblP)
            val eqFull = "${equipamento.marca} ${equipamento.modelo}".trim().ifBlank { "Condicionador de Ar" }
            canvas.drawText(eqFull, 100f, y, bValP)

            canvas.drawText("Capacidade:", 320f, y, lblP)
            val capStr = if (equipamento.capacidadeBtu > 0) "${equipamento.capacidadeBtu} BTU/h" else "N/I"
            canvas.drawText(capStr, 380f, y, valP)
            y += 16f

            canvas.drawText("Tag / Série:", 34f, y, lblP)
            canvas.drawText("Tag: ${equipamento.tag.ifBlank { "S/N" }}  •  Série: ${equipamento.numeroSerie.ifBlank { "S/N" }}", 100f, y, valP)

            canvas.drawText("Ambiente:", 320f, y, lblP)
            val ambTxt = ambiente?.nome ?: "Geral"
            val ambCut = if (ambTxt.length > 25) ambTxt.take(22) + "..." else ambTxt
            canvas.drawText(ambCut, 380f, y, valP)
            y += 16f

            canvas.drawText("Sistema / Volts:", 34f, y, lblP)
            canvas.drawText("${equipamento.tipo}  •  ${equipamento.sistema}  •  ${equipamento.tensao}V", 100f, y, valP)

            canvas.drawText("Fluido:", 320f, y, lblP)
            canvas.drawText(equipamento.fluidoRefrigerante.ifBlank { "R-410A" }, 380f, y, valP)
            y += 22f
        } else {
            canvas.drawText("Equipamento:", 34f, y, lblP)
            canvas.drawText("Atendimento geral ou sem equipamento específico cadastrado.", 100f, y, valP)
            y += 22f
        }

        // --- 3. ATENDIMENTO & ESCOPO ---
        checkAndCreateNewPageE(80f)
        drawSectionHeaderE("3. Escopo do Serviço")

        canvas.drawText("Tipo de Serviço:", 34f, y, lblP)
        canvas.drawText(displayTipo, 115f, y, valP)

        canvas.drawText("Data Chamado:", 320f, y, lblP)
        canvas.drawText(os.dataChamado.ifBlank { formatDate(os.dataCriacao) }, 405f, y, valP)
        y += 16f

        canvas.drawText("Atividade:", 34f, y, lblP)
        canvas.drawText(ativFinal, 115f, y, bValP)

        canvas.drawText("Conclusão/Data:", 320f, y, lblP)
        canvas.drawText(os.dataAgendada.ifBlank { "Em andamento" }, 405f, y, valP)
        y += 16f

        canvas.drawText("Técnico:", 34f, y, lblP)
        val tecNomeDisp = tecnico?.let { "${it.nome} (${it.creaCft.ifBlank { "N/D" }})" } ?: "Não informado"
        canvas.drawText(tecNomeDisp, 115f, y, valP)

        canvas.drawText("Prioridade:", 320f, y, lblP)
        canvas.drawText(os.prioridade.uppercase(), 405f, y, valP)
        y += 22f

        // Sintoma / Descrição
        val descStr = os.descricao.trim()
        if (descStr.isNotBlank()) {
            checkAndCreateNewPageE(45f)
            val descLabel = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8f; isFakeBoldText = true }
            canvas.drawText("RELATO / SOLICITAÇÃO DO CLIENTE:", 34f, y, descLabel)
            y += 12f

            val descPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#334155"); textSize = 9f }
            y = drawWrappedText(canvas, descStr, 34f, y, 527f, descPaint) + 12f
        }

        // Diagnóstico Técnico
        val diagStr = if (os.diagnosticoTecnico.isNotBlank()) os.diagnosticoTecnico.trim() else "Procedimentos técnicos realizados em conformidade com as recomendações do fabricante e boas práticas de climatização."
        checkAndCreateNewPageE(45f)
        val diagLabel = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8f; isFakeBoldText = true }
        canvas.drawText("LAUDO & PARECER TÉCNICO EXECUTADO:", 34f, y, diagLabel)
        y += 12f

        val diagPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B"); textSize = 9f }
        y = drawWrappedText(canvas, diagStr, 34f, y, 527f, diagPaint) + 16f

        // --- 4. PARÂMETROS / TESTES (Se houver) ---
        val hasMedicoes = os.correnteEletrica.isNotBlank() || os.temperatura.isNotBlank() || os.pressaoGasAlta.isNotBlank() || os.pressaoGasBaixa.isNotBlank()
        if (hasMedicoes) {
            checkAndCreateNewPageE(50f)
            drawSectionHeaderE("4. Leituras Técnicas / Parâmetros")

            val pW = 125f
            val params = listOf(
                Pair("Corrente Elétrica", "${os.correnteEletrica.ifBlank { "--" }} A"),
                Pair("Temp. Insuflamento", "${os.temperatura.ifBlank { "--" }} °C"),
                Pair("Pressão de Alta", "${os.pressaoGasAlta.ifBlank { "--" }} PSI"),
                Pair("Pressão de Baixa", "${os.pressaoGasBaixa.ifBlank { "--" }} PSI")
            )

            var px = 34f
            for ((lbl, vVal) in params) {
                canvas.drawText(lbl, px, y, lblP)
                canvas.drawText(vVal, px, y + 14f, bValP)
                px += pW + 10f
            }
            y += 24f
        }

        // --- 5. PEÇAS E MATERIAIS (Se houver) ---
        val listPecas = deserializeSelectedPecas(os.pecasTrocadas)
        if (listPecas.isNotEmpty()) {
            checkAndCreateNewPageE(70f)
            drawSectionHeaderE("5. Peças & Componentes Aplicados")

            // Minimalist table header
            val thP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 7.5f; isFakeBoldText = true }
            canvas.drawText("ITEM", 34f, y, thP)
            canvas.drawText("DESCRIÇÃO", 70f, y, thP)
            canvas.drawText("QTD", 320f, y, thP)
            canvas.drawText("MARCA", 370f, y, thP)
            canvas.drawText("VALOR (R$)", 490f, y, thP)
            y += 6f
            canvas.drawLine(34f, y, 561f, y, paintHairline)
            y += 14f

            val rCell = Paint().apply { isAntiAlias = true; color = Color.parseColor("#1E293B"); textSize = 8.5f }
            val rMuted = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 8.5f }
            var idx = 1
            var totPecas = 0.0

            for (peca in listPecas) {
                checkAndCreateNewPageE(16f)
                canvas.drawText(String.format(Locale.getDefault(), "%02d", idx), 34f, y, rMuted)
                val nomeCut = if (peca.nome.length > 36) peca.nome.take(33) + "..." else peca.nome
                canvas.drawText(nomeCut, 70f, y, rCell)
                canvas.drawText("${peca.quantidade}", 320f, y, rCell)
                val marcaCut = if (peca.marca.length > 18) peca.marca.take(15) + "..." else peca.marca.ifBlank { "Original" }
                canvas.drawText(marcaCut, 370f, y, rMuted)

                val valItem = peca.preco * peca.quantidade
                canvas.drawText(String.format(Locale.getDefault(), "%.2f", valItem), 490f, y, rCell)

                totPecas += valItem
                y += 14f
                idx++
            }

            canvas.drawLine(34f, y, 561f, y, paintHairline)
            y += 12f
            canvas.drawText("Subtotal Peças:", 370f, y, rMuted)
            val subTotStr = String.format(Locale.getDefault(), "R$ %.2f", totPecas)
            canvas.drawText(subTotStr, 490f, y, bValP)
            y += 20f
        }

        // --- 6. VALOR TOTAL (Minimalist Clean Highlight) ---
        checkAndCreateNewPageE(36f)
        canvas.drawLine(34f, y, 561f, y, paintHairline)
        y += 18f

        val totLabelPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 9.5f; isFakeBoldText = true }
        canvas.drawText("VALOR TOTAL DOS SERVIÇOS", 34f, y, totLabelPaint)

        val totValuePaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 13f; isFakeBoldText = true }
        val valTotalStr = "R$ ${String.format(Locale.getDefault(), "%.2f", os.valorServico)}"
        val valW = totValuePaint.measureText(valTotalStr)
        canvas.drawText(valTotalStr, 561f - valW, y, totValuePaint)

        y += 8f
        canvas.drawLine(34f, y, 561f, y, Paint().apply { color = Color.parseColor("#0F172A"); strokeWidth = 1f })
        y += 24f

        // --- 7. ASSINATURAS (Linhas minimalistas puras) ---
        checkAndCreateNewPageE(80f)
        val termoPaint = Paint().apply { isAntiAlias = true; color = Color.parseColor("#94A3B8"); textSize = 7.5f }
        canvas.drawText("Serviços vistoriados e aceitos em conformidade com as especificações contratadas.", 34f, y, termoPaint)
        y += 26f

        // Linha Técnico (Esquerda)
        if (!tecnico?.assinaturaDigital.isNullOrBlank()) {
            val sigTecE = base64ToBitmap(tecnico!!.assinaturaDigital)
            if (sigTecE != null) {
                val destR = RectF(34f, y - 6f, 235f, y + 24f)
                canvas.drawBitmap(sigTecE, null, destR, null)
            }
        }
        canvas.drawLine(34f, y + 26f, 250f, y + 26f, paintHairline)
        val sigP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#0F172A"); textSize = 8.5f; isFakeBoldText = true }
        val docP = Paint().apply { isAntiAlias = true; color = Color.parseColor("#64748B"); textSize = 7.5f }
        val tecNomeFinal = tecnico?.nome ?: "Técnico Responsável"
        canvas.drawText(tecNomeFinal, 34f, y + 38f, sigP)
        canvas.drawText("CREA/CFT: ${tecnico?.creaCft ?: "Não informado"}", 34f, y + 48f, docP)

        // Linha Cliente (Direita)
        val cliX = 345f
        if (os.assinaturaDigital.isNotEmpty()) {
            val sigBitmap = base64ToBitmap(os.assinaturaDigital)
            if (sigBitmap != null) {
                val destR = RectF(cliX, y - 6f, 545f, y + 24f)
                canvas.drawBitmap(sigBitmap, null, destR, null)
            }
        }
        canvas.drawLine(cliX, y + 26f, 561f, y + 26f, paintHairline)
        val cliNomeAssin = os.assinaturaClienteNome.ifBlank { cliente.nome }
        canvas.drawText(cliNomeAssin, cliX, y + 38f, sigP)
        canvas.drawText("Cliente / Responsável", cliX, y + 48f, docP)

        y += 60f

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Ordem_Servico_${os.numeroOrdem.replace("/", "-")}_TipoE.pdf")
        try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }

    fun generateOrdemServicoPdf(
        context: Context,
        os: OrdemServico,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        modelo: String = "B"
    ): File? {
        return when (modelo.uppercase()) {
            "A" -> generateOrdemServicoPdfTipoA(context, os, cliente, tecnico, equipamento, ambiente)
            "C" -> generateOrdemServicoPdfTipoC(context, os, cliente, tecnico, equipamento, ambiente)
            "D" -> generateOrdemServicoPdfTipoD(context, os, cliente, tecnico, equipamento, ambiente)
            "E" -> generateOrdemServicoPdfTipoE(context, os, cliente, tecnico, equipamento, ambiente)
            else -> generateOrdemServicoPdfTipoB(context, os, cliente, tecnico, equipamento, ambiente)
        }
    }

    // Helper to draw wrapped text in a coordinate block
    private fun drawWrappedText(canvas: Canvas, text: String, x: Float, yStart: Float, maxWidth: Float, paint: Paint): Float {
        var curY = yStart
        val lines = text.split("\n")
        for (rawLine in lines) {
            val words = rawLine.split(" ")
            var line = StringBuilder()
            for (word in words) {
                if (word.isEmpty()) continue
                val testLine = if (line.isEmpty()) word else "${line} $word"
                val width = paint.measureText(testLine)
                if (width > maxWidth) {
                    canvas.drawText(line.toString(), x, curY, paint)
                    curY += paint.textSize + 4f
                    line = StringBuilder(word)
                } else {
                    line = StringBuilder(testLine)
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line.toString(), x, curY, paint)
                curY += paint.textSize + 4f
            }
        }
        return curY
    }

    // Helper function for PMOC PDF Generation with 2-pass page numbering
    private fun generatePmocPdfInternal(
        context: Context,
        pmoc: PmocReport,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        pmocEquipamentos: List<PmocEquipamento> = emptyList(),
        totalPages: Int? = null
    ): Pair<File?, Int> {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val pdfDocument = PdfDocument()
        val paintText = Paint()
        val paintLine = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }
        val paintAccent = Paint().apply {
            color = getCompanyPrimaryColor(context)
        }
        val paintSecondaryBg = Paint().apply {
            color = Color.parseColor("#F5F5F5") // Soft background card
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        // Footer Drawing Helper
        val paintFooter = Paint().apply {
            color = Color.GRAY
            textSize = 9f
            isAntiAlias = true
        }
        val paintFooterLine = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.5f
        }

        fun drawFooter(c: Canvas, currentPage: Int) {
            // Only draw footers if totalPages is available (non-null)
            if (totalPages != null) {
                c.drawLine(30f, 800f, 565f, 800f, paintFooterLine)
                val totalStr = totalPages.toString()
                val pageText = "Página $currentPage de $totalStr"
                paintFooter.textAlign = Paint.Align.RIGHT
                c.drawText(pageText, 565f, 815f, paintFooter)
                paintFooter.textAlign = Paint.Align.LEFT
                c.drawText("Plano de Manutenção, Operação e Controle (PMOC)", 30f, 815f, paintFooter)
            }
        }

        // Header Background for Page 1
        canvas.drawRect(RectF(0f, 0f, 595f, 95f), paintAccent)

        if (companySlogan.isNotBlank()) {
            paintText.color = Color.WHITE
            paintText.textSize = 16.5f
            paintText.isFakeBoldText = true
            canvas.drawText("PLANO DE MANUTENÇÃO, OPERAÇÃO E CONTROLE", 30f, 30f, paintText)

            paintText.textSize = 12f
            paintText.isFakeBoldText = false
            canvas.drawText("$companyName - Relatório PMOC Oficial (Lei 13.589/18)", 30f, 49f, paintText)

            paintText.textSize = 9.5f
            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#E0F2FE")
            val displaySlogan = if (companySlogan.length > 68) companySlogan.take(65) + "..." else companySlogan
            canvas.drawText(displaySlogan, 30f, 64f, paintText)

            paintText.color = Color.WHITE
            paintText.textSize = 10.5f
            paintText.isFakeBoldText = false
            canvas.drawText("Mês de Referência: ${pmoc.mesRef}", 30f, 82f, paintText)

            paintText.textAlign = Paint.Align.RIGHT
            canvas.drawText("PMOC Nº: ${pmoc.numeroPmoc}", 565f, 82f, paintText)
            paintText.textAlign = Paint.Align.LEFT
        } else {
            // Title
            paintText.color = Color.WHITE
            paintText.textSize = 18f
            paintText.isFakeBoldText = true
            canvas.drawText("PLANO DE MANUTENÇÃO, OPERAÇÃO E CONTROLE", 30f, 38f, paintText)

            paintText.textSize = 13f
            paintText.isFakeBoldText = false
            canvas.drawText("$companyName - Relatório PMOC Oficial (Lei 13.589/18)", 30f, 58f, paintText)

            paintText.textSize = 11f
            canvas.drawText("Mês de Referência: ${pmoc.mesRef}", 30f, 78f, paintText)
            
            paintText.textAlign = Paint.Align.RIGHT
            canvas.drawText("PMOC Nº: ${pmoc.numeroPmoc}", 565f, 78f, paintText)
            paintText.textAlign = Paint.Align.LEFT
        }

        paintText.color = Color.BLACK
        paintText.textSize = 10f

        var y = 130f

        // Helper to check for space and dynamically spawn new pages
        fun checkAndCreateNewPage(neededHeight: Float) {
            if (y + neededHeight > 780f) {
                drawFooter(canvas, pageNum)

                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                
                // Draw header on new page
                canvas.drawRect(RectF(0f, 0f, 595f, 65f), paintAccent)
                paintText.color = Color.WHITE
                paintText.textSize = 10f
                paintText.isFakeBoldText = true
                canvas.drawText("PLANO DE MANUTENÇÃO, OPERAÇÃO E CONTROLE (PMOC)", 30f, 28f, paintText)
                
                // Line 2: reference on left, number on right
                paintText.textSize = 9.5f
                paintText.isFakeBoldText = false
                canvas.drawText("Mês de Referência: ${pmoc.mesRef}", 30f, 48f, paintText)
                
                paintText.textAlign = Paint.Align.RIGHT
                canvas.drawText("PMOC Nº: ${pmoc.numeroPmoc}", 565f, 48f, paintText)
                paintText.textAlign = Paint.Align.LEFT
                
                paintText.color = Color.BLACK
                
                y = 95f
            }
        }

        fun drawSectionTitle(title: String) {
            checkAndCreateNewPage(35f)
            val titlePaint = Paint().apply {
                color = Color.parseColor("#01579B")
                textSize = 11f
                isFakeBoldText = true
            }
            val titleBgPaint = Paint().apply {
                color = Color.parseColor("#E1F5FE")
            }
            canvas.drawRect(RectF(30f, y - 18f, 565f, y + 4f), titleBgPaint)
            canvas.drawText(title.uppercase(), 40f, y - 2f, titlePaint)
            y += 20f
        }

        // 1. Cliente Box
        drawSectionTitle("Identificação do Estabelecimento / Cliente")
        canvas.drawText("Razão Social/Nome: ${cliente.nome}", 40f, y, paintText)
        canvas.drawText("CPF/CNPJ: ${cliente.documento}", 340f, y, paintText)
        y += 18f
        canvas.drawText("E-mail: ${cliente.email}", 40f, y, paintText)
        canvas.drawText("Telefone: ${cliente.telefone}", 340f, y, paintText)
        y += 18f
        canvas.drawText("Endereço: ${cliente.endereco}", 40f, y, paintText)
        y += 30f

        // 2. Técnico Box
        drawSectionTitle("Responsável Técnico PMOC")
        if (tecnico != null) {
            canvas.drawText("Nome Técnico: ${tecnico.nome}", 40f, y, paintText)
            canvas.drawText("Registro CREA/CFT: ${tecnico.creaCft}", 340f, y, paintText)
            y += 18f
            canvas.drawText("E-mail: ${tecnico.email}", 40f, y, paintText)
            canvas.drawText("Telefone: ${tecnico.telefone}", 340f, y, paintText)
            y += 18f
            val respInfo = PmocRotinasHelper.decodeResponsabilidadeTecnica(
                json = pmoc.responsabilidadeTecnicaJson,
                fallbackTipo = pmoc.tipoResponsabilidade,
                fallbackArtTrt = pmoc.artTrt
            )
            val respDisplay = PmocRotinasHelper.formatResponsabilidadeDisplay(respInfo, pmoc.artTrt)
            if (respDisplay.isNotBlank()) {
                canvas.drawText("Responsabilidade Técnica: $respDisplay", 40f, y, paintText)
                val extraResp = listOfNotNull(
                    respInfo.dataEmissao.trim().takeIf { it.isNotBlank() }?.let { "Emissão: $it" },
                    respInfo.validade.trim().takeIf { it.isNotBlank() }?.let { "Validade: $it" }
                ).joinToString(" • ")
                if (extraResp.isNotBlank()) {
                    y += 16f
                    canvas.drawText(extraResp, 40f, y, paintText)
                }
            } else {
                canvas.drawText("Responsabilidade Técnica (ART / TRT): Nenhum", 40f, y, paintText)
            }
        } else {
            canvas.drawText("Não há técnico de campo cadastrado para este PMOC.", 40f, y, paintText)
        }
        y += 30f

        // Empresa Responsável / Credenciada Box
        drawSectionTitle("Empresa Emissora / Credenciada")
        canvas.drawText("Razão Social: $companyName", 40f, y, paintText)
        canvas.drawText("CNPJ: ${companyCnpj.ifBlank { "Não informado" }}", 340f, y, paintText)
        y += 18f
        canvas.drawText("E-mail Comercial: ${companyEmail.ifBlank { "Não informado" }}", 40f, y, paintText)
        canvas.drawText("Telefone Comercial: ${companyPhone.ifBlank { "Não informado" }}", 340f, y, paintText)
        y += 30f

        val selectedIds = pmoc.equipamentosSelecionadosIds.split(",")
            .filter { it.isNotEmpty() }
        
        val filteredEquips = if (selectedIds.isNotEmpty()) {
            equipamentos.filter { it.id in selectedIds }
        } else {
            equipamentos
        }

        // 3b. Relação de Ambientes sob controle do PMOC Table (SWAPPED BEFORE EQUIPMENTS! - 6º alteração)
        drawSectionTitle("Relação de Ambientes sob controle do PMOC")
        val ambientesSobControle = ambientes.filter { amb ->
            filteredEquips.any { eq -> eq.ambienteId == amb.id }
        }

        if (ambientesSobControle.isNotEmpty()) {
            paintText.isFakeBoldText = true
            canvas.drawText("Nome do Ambiente", 40f, y, paintText)
            canvas.drawText("Área", 160f, y, paintText)
            canvas.drawText("Ocupação", 210f, y, paintText)
            canvas.drawText("Qtd Equip.", 290f, y, paintText)
            canvas.drawText("Carga (BTU)", 370f, y, paintText)
            canvas.drawText("Carga (TR)", 470f, y, paintText)
            paintText.isFakeBoldText = false
            y += 6f
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 15f
            
            for (amb in ambientesSobControle) {
                checkAndCreateNewPage(18f)
                val eqsInAmb = filteredEquips.filter { it.ambienteId == amb.id }
                val qtdEquips = eqsInAmb.size
                val cargaBtu = eqsInAmb.sumOf { it.capacidadeBtu }
                val cargaTR = cargaBtu / 12000.0
                
                var displayAmbName = amb.nome
                if (displayAmbName.length > 20) {
                    displayAmbName = displayAmbName.substring(0, 17) + "..."
                }
                canvas.drawText(displayAmbName, 40f, y, paintText)
                canvas.drawText(String.format("%.1f m²", amb.areaM2), 160f, y, paintText)
                canvas.drawText("${amb.fixos + amb.flutuantes} pes.", 210f, y, paintText)
                canvas.drawText("$qtdEquips und.", 290f, y, paintText)
                canvas.drawText(String.format("%,d BTU", cargaBtu), 370f, y, paintText)
                canvas.drawText(String.format("%.2f TR", cargaTR), 470f, y, paintText)
                y += 16f
            }

            // Destaque - Total Geral (Ultima linha em destaque - 5º alteração)
            checkAndCreateNewPage(24f)
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 14f

            paintText.isFakeBoldText = true
            canvas.drawText("TOTAL GERAL", 40f, y, paintText)
            val totalArea = ambientesSobControle.sumOf { it.areaM2 }
            val totalOcupantes = ambientesSobControle.sumOf { it.fixos + it.flutuantes }
            val totalQtdEquips = filteredEquips.size
            val totalCargaBtu = filteredEquips.sumOf { it.capacidadeBtu }
            val totalCargaTr = totalCargaBtu / 12000.0

            canvas.drawText(String.format("%.1f m²", totalArea), 160f, y, paintText)
            canvas.drawText("$totalOcupantes pes.", 210f, y, paintText)
            canvas.drawText("$totalQtdEquips und.", 290f, y, paintText)
            canvas.drawText(String.format("%,d BTU", totalCargaBtu), 370f, y, paintText)
            canvas.drawText(String.format("%.2f TR", totalCargaTr), 470f, y, paintText)
            paintText.isFakeBoldText = false
            y += 16f
            canvas.drawLine(30f, y, 565f, y, paintLine)
        } else {
            canvas.drawText("Nenhum ambiente associado aos equipamentos sob controle.", 40f, y, paintText)
            y += 16f
        }
        y += 20f

        // 3. Equipamentos Selecionados Box (SWAPPED AFTER ENVIRONMENTS! - 6º alteração)
        drawSectionTitle("Relação de Equipamentos Sob Controle do PMOC")

        if (filteredEquips.isNotEmpty()) {
            paintText.isFakeBoldText = true
            canvas.drawText("TAG", 40f, y, paintText)
            canvas.drawText("Marca/Modelo/Tipo", 110f, y, paintText)
            canvas.drawText("Capacidade", 310f, y, paintText)
            canvas.drawText("Fluido", 390f, y, paintText)
            canvas.drawText("Ambiente", 460f, y, paintText) // Added Ambiente, removed Status column (4º alteração)
            paintText.isFakeBoldText = false
            y += 6f
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 15f
            
            for (eq in filteredEquips) {
                checkAndCreateNewPage(18f)
                val ambName = ambientes.find { it.id == eq.ambienteId }?.nome ?: "N/A"
                canvas.drawText(eq.tag, 40f, y, paintText)
                
                var displayBrandModel = "${eq.marca} ${eq.modelo} (${eq.tipo})"
                if (displayBrandModel.length > 32) {
                    displayBrandModel = displayBrandModel.substring(0, 29) + "..."
                }
                canvas.drawText(displayBrandModel, 110f, y, paintText)
                canvas.drawText("${eq.capacidadeBtu} BTU", 310f, y, paintText)
                canvas.drawText(eq.fluidoRefrigerante, 390f, y, paintText)
                
                var displayAmb = ambName
                if (displayAmb.length > 18) {
                    displayAmb = displayAmb.substring(0, 15) + "..."
                }
                canvas.drawText(displayAmb, 460f, y, paintText)
                y += 16f
            }
        } else {
            canvas.drawText("Nenhum equipamento foi associado ou selecionado para este PMOC.", 40f, y, paintText)
            y += 16f
        }
        y += 20f

        // 3c. CAPACIDADE TOTAL INSTALADA Box
        drawSectionTitle("Capacidade Total Instalada")
        val totalEquipamentosCount = filteredEquips.size
        val somaTotalBtus = filteredEquips.sumOf { it.capacidadeBtu }
        val equivalenciaTR = somaTotalBtus / 12000.0
        
        checkAndCreateNewPage(100f)
        val rectBox = RectF(30f, y, 565f, y + 85f)
        canvas.drawRect(rectBox, paintSecondaryBg)
        
        val borderPaint = Paint().apply {
            color = Color.parseColor("#01579B")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(rectBox, borderPaint)
        
        paintText.isFakeBoldText = true
        canvas.drawText("Total de Equipamentos:", 45f, y + 20f, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText("$totalEquipamentosCount equipamentos", 200f, y + 20f, paintText)
        
        paintText.isFakeBoldText = true
        canvas.drawText("Capacidade Total:", 45f, y + 38f, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(String.format("%,d BTU/h", somaTotalBtus), 200f, y + 38f, paintText)
        
        paintText.isFakeBoldText = true
        canvas.drawText("Equivalência (TR):", 45f, y + 56f, paintText)
        paintText.isFakeBoldText = false
        canvas.drawText(String.format("%.2f TR (tonelada de refrigeração)", equivalenciaTR), 200f, y + 56f, paintText)
        
        y += 105f
        checkAndCreateNewPage(40f)
        
        val warningPaint = Paint().apply {
            textSize = 9.5f
            isAntiAlias = true
        }

        if (somaTotalBtus > 60000) {
            warningPaint.color = Color.parseColor("#C62828")
            warningPaint.isFakeBoldText = true
            canvas.drawText("Sistema acima de 60.000 BTU/h — PMOC obrigatório conforme Lei 13.589/2018.", 35f, y, warningPaint)
        } else {
            warningPaint.color = Color.parseColor("#2E7D32")
            warningPaint.isFakeBoldText = true
            canvas.drawText("Sistema abaixo do limite federal obrigatório de 60.000 BTU/h,", 35f, y, warningPaint)
            y += 14f
            canvas.drawText("porém recomenda-se manutenção preventiva conforme boas práticas.", 35f, y, warningPaint)
        }
        y += 30f

        // 4. Rotinas individuais por equipamento lidas da tabela pmoc_equipamentos (JSON com datas previstas e executadas)
        val pmocEquipMap = pmocEquipamentos.associateBy { it.equipamentoId }
        val defaultRotinas = PmocRotinasHelper.buildRotinasList(
            pairs = PmocRotinasHelper.defaultRoutinesPairs(),
            mesRef = pmoc.mesRef,
            baseTimestamp = pmoc.dataGeracao
        )

        if (filteredEquips.isNotEmpty()) {
            for (eq in filteredEquips) {
                val eqRow = pmocEquipMap[eq.id]
                val eqRotinas = if (eqRow != null && eqRow.rotinasJson.isNotBlank()) {
                    PmocRotinasHelper.decodeRotinas(eqRow.rotinasJson)
                } else {
                    defaultRotinas
                }
                if (eqRotinas.isEmpty()) continue

                // Section Title for this equipment's maintenance activities
                checkAndCreateNewPage(50f)
                val eqTitlePaint = Paint().apply {
                    color = Color.parseColor("#1B5E20") // Green accent for equipments
                    textSize = 10.5f
                    isFakeBoldText = true
                }
                val eqBgPaint = Paint().apply {
                    color = Color.parseColor("#E8F5E9")
                }
                canvas.drawRect(RectF(30f, y - 18f, 565f, y + 4f), eqBgPaint)
                canvas.drawText("ATIVIDADES DA ROTINA - EQUIPAMENTO TAG: ${eq.tag} (${eq.marca})", 40f, y - 2f, eqTitlePaint)
                y += 20f

                // Table Header
                paintText.isFakeBoldText = true
                canvas.drawText("Atividade / Procedimento", 40f, y, paintText)
                canvas.drawText("Frequência", 340f, y, paintText)
                canvas.drawText("Prevista", 412f, y, paintText)
                canvas.drawText("Execução", 482f, y, paintText)
                paintText.isFakeBoldText = false
                y += 6f
                canvas.drawLine(30f, y, 565f, y, paintLine)
                y += 15f

                for ((index, rt) in eqRotinas.withIndex()) {
                    checkAndCreateNewPage(18f)
                    if (index % 2 == 0) {
                        canvas.drawRect(RectF(30f, y - 11f, 565f, y + 5f), paintSecondaryBg)
                    }
                    val trimmedActivity = if (rt.atividade.length > 56) rt.atividade.take(53) + "..." else rt.atividade
                    canvas.drawText(trimmedActivity, 40f, y, paintText)
                    canvas.drawText(rt.periodicidade, 340f, y, paintText)

                    val previstaText = rt.proximaData.ifBlank {
                        rt.datas.firstOrNull()?.dataPrevista ?: "Sob dem."
                    }
                    canvas.drawText(previstaText, 412f, y, paintText)

                    val execText = if (rt.concluido && rt.dataRealizacao.isNotBlank()) {
                        rt.dataRealizacao
                    } else {
                        "[  /  /    ]"
                    }
                    canvas.drawText(execText, 482f, y, paintText)
                    y += 16f
                }
                y += 15f // Space after equipment block
            }
        }

        // 5. Procedimentos Operacionais (Full width sequential layout)
        val decodedOps = PmocRotinasHelper.decodeProcedimentos(pmoc.procedimentosOperacionaisJson)
        val ops = if (decodedOps.isNotEmpty()) {
            decodedOps
        } else {
            listOf(
                Pair("1. Acionamento e desligamento", "Acionar com antecedência máx de 30 minutos antes da ocupação. Desligar ao final ou se desocupado por mais de 2 horas. Aguardar 3 minutos entre acionamentos."),
                Pair("2. Setpoint e faixas de operação", "Temperatura entre 23°C e 26°C (verão) ou 21°C e 23°C (inverno). Umidade entre 40% e 65%. Vedado ajuste abaixo de 20°C."),
                Pair("3. Ventilação e renovação de ar", "Manter portas e janelas fechadas. Não obstruir grelhas de insuflamento ou tomadas de ar externo. Manter renovação desobstruída."),
                Pair("4. Responsabilidades de operação", "Operador(es) habilitado(s): [Nome]. Qualquer anormalidade - ruídos, odores, vazamentos - deve ser relatada ao RT: [RT], CREA/CFT."),
                Pair("5. Programação de horários", "Dias úteis: [Horário] às [Horário]. Sábados: [Horário]. Domingos: Não opera. Utilizar temporizador automático."),
                Pair("6. Registro de funcionamento", "Registrar mensalmente no logbook: temperatura, ocorrências, alarmes, data e nome. Manter disponível para fiscalizações.")
            )
        }

        if (ops.isNotEmpty()) {
            checkAndCreateNewPage(45f)
            val titlePaintOps = Paint().apply {
                color = Color.parseColor("#01579B")
                textSize = 11f
                isFakeBoldText = true
            }
            val bgPaintOps = Paint().apply {
                color = Color.parseColor("#E1F5FE")
            }
            canvas.drawRect(RectF(30f, y - 18f, 565f, y + 4f), bgPaintOps)
            canvas.drawText("PROCEDIMENTOS OPERACIONAIS DE MANUTENÇÃO E OPERAÇÃO", 40f, y - 2f, titlePaintOps)
            y += 20f

            val contentWidth = 515f
            for (op in ops) {
                checkAndCreateNewPage(40f)
                
                // Draw title
                paintText.isFakeBoldText = true
                paintText.textSize = 10f
                paintText.color = Color.parseColor("#01579B")
                y = drawWrappedText(canvas, op.first, 40f, y, contentWidth, paintText)
                
                // Draw description
                paintText.isFakeBoldText = false
                paintText.textSize = 9f
                paintText.color = Color.BLACK
                y = drawWrappedText(canvas, op.second, 40f, y, contentWidth, paintText)
                y += 8f
            }
            y += 15f
        }

        // 6. Procedimentos Emergenciais (Full width sequential layout)
        val decodedEms = PmocRotinasHelper.decodeProcedimentos(pmoc.procedimentosEmergenciaisJson)
        val ems = if (decodedEms.isNotEmpty()) {
            decodedEms
        } else {
            listOf(
                Pair("E1. Vazamento de água (condensado)", "Desligar pelo disjuntor. Proteger computadores. Acionar imediatamente o RT. Não ligar até o reparo."),
                Pair("E2. Odor, fumaça ou superaquecimento", "Desligar pelo disjuntor. Chamar Bombeiros (193) se risco de fogo. Nunca use água. Chamar RT."),
                Pair("E3. Falha elétrica ou desligamento", "Anotar erro. Aguardar 3 minutos para religar. Se persistir, chamar RT. Não forçar funcionamento."),
                Pair("E4. Suspeita de vazamento de gás", "Desligar pelo disjuntor. Abrir portas/janelas. Evacuar. Não acionar tomadas. Chamar RT."),
                Pair("E5. Qualidade do ar comprometida", "Parar sistema. Ventilar e evacuar. Chamar SAMU (192) se mal-estar. RT faz avaliação microbiológica."),
                Pair("E6. Contatos de emergência", "R. Técnico: [RT/Telefone]\nEmpresa: [Nome]\nSAMU: 192 / Bombeiros: 193 / Civil: 199")
            )
        }

        if (ems.isNotEmpty()) {
            checkAndCreateNewPage(45f)
            val titlePaintEms = Paint().apply {
                color = Color.parseColor("#C62828") // Red tint for Emergenicais
                textSize = 11f
                isFakeBoldText = true
            }
            val bgPaintEms = Paint().apply {
                color = Color.parseColor("#FFEBEE")
            }
            canvas.drawRect(RectF(30f, y - 18f, 565f, y + 4f), bgPaintEms)
            canvas.drawText("PROCEDIMENTOS DE EMERGÊNCIA", 40f, y - 2f, titlePaintEms)
            y += 20f

            val contentWidth = 515f
            for (em in ems) {
                checkAndCreateNewPage(40f)
                
                // Draw title
                paintText.isFakeBoldText = true
                paintText.textSize = 10f
                paintText.color = Color.parseColor("#C62828")
                y = drawWrappedText(canvas, em.first, 40f, y, contentWidth, paintText)
                
                // Draw description
                paintText.isFakeBoldText = false
                paintText.textSize = 9f
                paintText.color = Color.BLACK
                y = drawWrappedText(canvas, em.second, 40f, y, contentWidth, paintText)
                y += 8f
            }
            y += 15f
        }

        // 7. Assinaturas
        checkAndCreateNewPage(110f)
        
        val sigY = y + 25f
        paintText.color = Color.BLACK
        paintText.textSize = 9f
        canvas.drawLine(30f, sigY + 50f, 260f, sigY + 50f, paintLine)
        canvas.drawLine(330f, sigY + 50f, 550f, sigY + 50f, paintLine)

        paintText.textSize = 9f
        canvas.drawText("Responsável Técnico (CFT/CREA)", 90f, sigY + 65f, paintText)
        canvas.drawText("Contratante / Cliente Autorizado", 365f, sigY + 65f, paintText)

        // Draw Signatures bitmaps if base64 present
        if (pmoc.assinaturaDigitalTecnico.isNotEmpty()) {
            val sigTec = base64ToBitmap(pmoc.assinaturaDigitalTecnico)
            if (sigTec != null) {
                canvas.drawBitmap(sigTec, null, RectF(55f, sigY, 235f, sigY + 45f), null)
            }
        }
        if (pmoc.assinaturaDigitalCliente.isNotEmpty()) {
            val sigCli = base64ToBitmap(pmoc.assinaturaDigitalCliente)
            if (sigCli != null) {
                canvas.drawBitmap(sigCli, null, RectF(345f, sigY, 525f, sigY + 45f), null)
            }
        }

        drawFooter(canvas, pageNum)
        pdfDocument.finishPage(page)

        if (totalPages == null) {
            pdfDocument.close()
            return Pair(null, pageNum)
        }

        // Save PDF file
        val file = File(context.cacheDir, "Relatorio_PMOC_${pmoc.id}.pdf")
        try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return Pair(file, pageNum)
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return Pair(null, pageNum)
        }
    }

    // Generates PMOC PDF Report with multiple pages (using a robust 2-pass page numbering approach)
    fun generatePmocPdf(
        context: Context,
        pmoc: PmocReport,
        cliente: Cliente,
        tecnico: Tecnico?,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>,
        pmocEquipamentos: List<PmocEquipamento> = emptyList()
    ): File? {
        val totalPages = generatePmocPdfInternal(
            context, pmoc, cliente, tecnico, equipamentos, ambientes, pmocEquipamentos, null
        ).second

        return generatePmocPdfInternal(
            context, pmoc, cliente, tecnico, equipamentos, ambientes, pmocEquipamentos, totalPages
        ).first
    }

    // Share PDF file using FileProvider and implicit Android Intent
    fun sharePdf(context: Context, file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "com.priorizedev.brizza.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Compartilhar Relatório PDF"))
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao compartilhar arquivo: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Generates Complete Customer Profile, Environments, Equipments and Maintenance history PDF
    fun generateClientFullReportPdf(
        context: Context,
        cliente: Cliente,
        ambientes: List<com.priorizedev.brizza.data.model.Ambiente>,
        equipamentos: List<Equipamento>,
        ordens: List<OrdemServico>
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val paintText = Paint()
        val paintLine = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }
        val paintAccent = Paint().apply {
            color = getCompanyPrimaryColor(context)
        }

        var y = 130f

        fun drawHeader() {
            val headerRect = RectF(0f, 0f, 595f, 95f)
            canvas.drawRect(headerRect, paintAccent)

            if (companySlogan.isNotBlank()) {
                paintText.color = Color.WHITE
                paintText.textSize = 18.5f
                paintText.isFakeBoldText = true
                canvas.drawText("FICHA COMPLETA DO CLIENTE", 30f, 32f, paintText)

                paintText.textSize = 13f
                paintText.isFakeBoldText = false
                canvas.drawText("Empresa Responsável: $companyName", 30f, 51f, paintText)

                paintText.textSize = 9.5f
                paintText.isFakeBoldText = true
                paintText.color = Color.parseColor("#E0F2FE")
                val displaySlogan = if (companySlogan.length > 68) companySlogan.take(65) + "..." else companySlogan
                canvas.drawText(displaySlogan, 30f, 66f, paintText)

                paintText.color = Color.WHITE
                paintText.textSize = 10f
                paintText.isFakeBoldText = false
                canvas.drawText("Gerado em: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}", 30f, 83f, paintText)
            } else {
                paintText.color = Color.WHITE
                paintText.textSize = 20f
                paintText.isFakeBoldText = true
                canvas.drawText("FICHA COMPLETA DO CLIENTE", 30f, 38f, paintText)

                paintText.textSize = 14f
                paintText.isFakeBoldText = false
                canvas.drawText("Empresa Responsável: $companyName", 30f, 60f, paintText)

                paintText.textSize = 11f
                canvas.drawText("Gerado em: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}", 30f, 80f, paintText)
            }

            paintText.color = Color.BLACK
            paintText.textSize = 10f
        }

        fun checkAndCreateNewPage(neededHeight: Float) {
            if (y + neededHeight > 780f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawHeader()
                y = 130f
                paintLine.apply {
                    color = Color.LTGRAY
                    strokeWidth = 1f
                }
            }
        }

        // Header
        drawHeader()

        fun drawSectionTitle(title: String) {
            checkAndCreateNewPage(45f)
            val titlePaint = Paint().apply {
                color = Color.parseColor("#0189FB")
                textSize = 12f
                isFakeBoldText = true
            }
            val titleBgPaint = Paint().apply {
                color = Color.parseColor("#EBF5FF")
            }
            canvas.drawRect(RectF(30f, y - 18f, 565f, y + 4f), titleBgPaint)
            canvas.drawText(title.uppercase(), 40f, y - 2f, titlePaint)
            y += 20f
        }

        // 1. Cliente Box
        drawSectionTitle("Dados de Cadastro")
        canvas.drawText("Nome / Razão Social: ${cliente.nome}", 40f, y, paintText)
        canvas.drawText("Doc: ${cliente.documento}", 340f, y, paintText)
        y += 18f
        canvas.drawText("Telefone: ${cliente.telefone}", 40f, y, paintText)
        canvas.drawText("E-mail: ${cliente.email.ifEmpty { "Não Atribuído" }}", 340f, y, paintText)
        y += 18f
        canvas.drawText("Endereço: ${cliente.endereco}", 40f, y, paintText)
        y += 30f

        // 1b. Empresa Responsável Box
        drawSectionTitle("Empresa Responsável / Credenciada")
        canvas.drawText("Razão Social: $companyName", 40f, y, paintText)
        canvas.drawText("CNPJ: ${companyCnpj.ifBlank { "Não informado" }}", 340f, y, paintText)
        y += 18f
        canvas.drawText("E-mail Comercial: ${companyEmail.ifBlank { "Não informado" }}", 40f, y, paintText)
        canvas.drawText("Telefone Comercial: ${companyPhone.ifBlank { "Não informado" }}", 340f, y, paintText)
        y += 30f

        // 2. Ambientes
        drawSectionTitle("Ambientes Atendidos")
        if (ambientes.isNotEmpty()) {
            paintText.isFakeBoldText = true
            canvas.drawText("Ambiente", 40f, y, paintText)
            canvas.drawText("Área (m²)", 250f, y, paintText)
            canvas.drawText("Carga Térmica (BTU/h)", 400f, y, paintText)
            paintText.isFakeBoldText = false
            y += 6f
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 16f
            for (amb in ambientes) {
                checkAndCreateNewPage(18f)
                canvas.drawText(amb.nome, 40f, y, paintText)
                canvas.drawText("${amb.areaM2}", 250f, y, paintText)
                canvas.drawText("${amb.cargaTermicaBtu} BTU/h", 400f, y, paintText)
                y += 16f
            }
        } else {
            canvas.drawText("Nenhum ambiente cadastrado.", 40f, y, paintText)
            y += 16f
        }
        y += 20f

        // 3. Equipamentos
        drawSectionTitle("Equipamentos / Máquinas")
        if (equipamentos.isNotEmpty()) {
            paintText.isFakeBoldText = true
            canvas.drawText("TAG", 40f, y, paintText)
            canvas.drawText("Marca / Tipo", 100f, y, paintText)
            canvas.drawText("Ambiente", 250f, y, paintText)
            canvas.drawText("Capacidade", 380f, y, paintText)
            canvas.drawText("Status", 480f, y, paintText)
            paintText.isFakeBoldText = false
            y += 6f
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 16f
            for (eq in equipamentos) {
                checkAndCreateNewPage(18f)
                canvas.drawText(eq.tag, 40f, y, paintText)
                canvas.drawText("${eq.marca} (${eq.tipo})", 100f, y, paintText)
                
                val amb = ambientes.find { it.id == eq.ambienteId }
                val ambienteNome = amb?.nome ?: "Geral"
                val ambCut = if (ambienteNome.length > 20) ambienteNome.take(17) + "..." else ambienteNome
                canvas.drawText(ambCut, 250f, y, paintText)
                
                canvas.drawText("${eq.capacidadeBtu} BTU/h", 380f, y, paintText)
                
                // Color status text
                val statusPaint = Paint().apply {
                    color = when (eq.status.lowercase()) {
                        "ativo" -> Color.parseColor("#059669")
                        "manutenção", "manutencao" -> Color.parseColor("#D97706")
                        else -> Color.parseColor("#64748B")
                    }
                    textSize = 10f
                    isFakeBoldText = true
                }
                canvas.drawText(eq.status.uppercase(), 480f, y, statusPaint)
                y += 16f
            }
        } else {
            canvas.drawText("Nenhum equipamento cadastrado.", 40f, y, paintText)
            y += 16f
        }
        y += 20f

        // 4. Ultimas Manutenções
        drawSectionTitle("Histórico de Manutenções (Últimas OS)")
        val osFiltradas = ordens.filter { it.clienteId == cliente.id }
        if (osFiltradas.isNotEmpty()) {
            paintText.isFakeBoldText = true
            canvas.drawText("Nº OS / Data", 40f, y, paintText)
            canvas.drawText("Tipo de Serviço", 170f, y, paintText)
            canvas.drawText("Equipamento (Ambiente)", 310f, y, paintText)
            canvas.drawText("Status", 490f, y, paintText)
            paintText.isFakeBoldText = false
            y += 6f
            canvas.drawLine(30f, y, 565f, y, paintLine)
            y += 16f
            for (o in osFiltradas.take(20)) {
                checkAndCreateNewPage(18f)
                val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(o.dataCriacao))
                val formattedOS = formatNumeroOrdem(o.numeroOrdem)
                
                val eqItem = equipamentos.find { it.id == o.equipamentoId }
                val ambItem = eqItem?.let { eq -> ambientes.find { it.id == eq.ambienteId } }
                val equipmentDisplayName = if (eqItem != null) {
                    val brand = eqItem.marca
                    val ambName = ambItem?.nome ?: "Geral"
                    "$brand ($ambName)"
                } else {
                    "Sem Equipamento"
                }
                val equipCut = if (equipmentDisplayName.length > 25) equipmentDisplayName.take(22) + "..." else equipmentDisplayName
                
                canvas.drawText("$formattedOS - $dateStr", 40f, y, paintText)
                canvas.drawText(o.tipoServico, 170f, y, paintText)
                canvas.drawText(equipCut, 310f, y, paintText)
                canvas.drawText(o.status, 490f, y, paintText)
                y += 16f
            }
            if (osFiltradas.size > 20) {
                checkAndCreateNewPage(18f)
                canvas.drawText("+ ${osFiltradas.size - 20} ordens no histórico...", 40f, y, paintText)
                y += 16f
            }
        } else {
            canvas.drawText("Nenhuma ordem de serviço cadastrada para este cliente.", 40f, y, paintText)
            y += 16f
        }

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Ficha_Cliente_${cliente.id}.pdf")
        try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }

    // Generates PDF of a preventive maintenance program
    fun generateProgramaPreventivoPdf(
        context: Context,
        prog: com.priorizedev.brizza.data.model.ProgramaPreventivo,
        cliente: Cliente?,
        tecnico: com.priorizedev.brizza.data.model.Tecnico?,
        equipamentos: List<com.priorizedev.brizza.data.model.Equipamento>,
        ambientes: List<com.priorizedev.brizza.data.model.Ambiente>
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() } ?: "Ar Control Climatização"
        val companyCnpj = (sharedPrefs.getString("company_cnpj", "") ?: "").trim()
        val companyPhone = (sharedPrefs.getString("company_phone", "") ?: "").trim()
        val companyEmail = (sharedPrefs.getString("company_email", "") ?: "").trim()
        val companySlogan = (sharedPrefs.getString("company_slogan", "") ?: "").trim()

        val pdfDocument = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val paintText = Paint()
        val paintTitle = Paint()

        // Colors
        val primaryColor = getCompanyPrimaryColor(context)
        val textColor = 0xFF0F172A.toInt() // Gray 800
        val secondaryTextColor = 0xFF475569.toInt() // Gray 600
        val lightGray = 0xFFF8FAFC.toInt() // Gray 100

        var y = 40f

        fun drawHeader() {
            // Draw teal banner
            val paintBanner = Paint()
            paintBanner.color = primaryColor
            canvas.drawRect(30f, y, 565f, y + 60f, paintBanner)

            paintTitle.color = Color.WHITE
            paintTitle.textSize = 16f
            paintTitle.isFakeBoldText = true
            paintTitle.textAlign = Paint.Align.CENTER
            canvas.drawText("PROGRAMA DE MANUTENÇÃO PREVENTIVA", 297.5f, y + 26f, paintTitle)

            paintTitle.textSize = 10f
            paintTitle.isFakeBoldText = false
            canvas.drawText("Plano de Atendimento Periódico e Higienização", 297.5f, y + 44f, paintTitle)

            y += 75f

            // Company info block
            paintText.color = textColor
            paintText.textSize = 10f
            paintText.isFakeBoldText = true
            canvas.drawText(companyName, 35f, y, paintText)

            var offset = 14f
            if (companySlogan.isNotBlank()) {
                paintText.isFakeBoldText = true
                paintText.color = primaryColor
                paintText.textSize = 8.5f
                val displaySlogan = if (companySlogan.length > 72) companySlogan.take(69) + "..." else companySlogan
                canvas.drawText(displaySlogan, 35f, y + offset, paintText)
                offset += 13f
            }

            paintText.isFakeBoldText = false
            paintText.color = secondaryTextColor
            paintText.textSize = 9f
            if (companyCnpj.isNotBlank()) {
                canvas.drawText("CNPJ: $companyCnpj", 35f, y + offset, paintText)
                offset += 12f
            }
            val contactProg = buildList {
                if (companyPhone.isNotBlank()) add(companyPhone)
                if (companyEmail.isNotBlank()) add(companyEmail)
            }.joinToString(" | ")
            if (contactProg.isNotBlank()) {
                canvas.drawText("Contato: $contactProg", 35f, y + offset, paintText)
                offset += 14f
            }

            y += offset + 6f
        }

        fun checkAndCreateNewPage(neededHeight: Float) {
            if (y + neededHeight > 800f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                y = 40f
                drawHeader()
            }
        }

        fun drawSectionTitle(title: String) {
            checkAndCreateNewPage(30f)
            val paintRect = Paint()
            paintRect.color = primaryColor
            canvas.drawRect(30f, y, 35f, y + 15f, paintRect)

            paintText.color = textColor
            paintText.textSize = 11f
            paintText.isFakeBoldText = true
            canvas.drawText(title, 42f, y + 12f, paintText)
            y += 24f
        }

        drawHeader()

        // 1. Client & Program details
        drawSectionTitle("INFORMAÇÕES GERAIS")
        paintText.textSize = 10f
        paintText.isFakeBoldText = false
        paintText.color = textColor

        canvas.drawText("Cliente:", 35f, y, paintText)
        paintText.isFakeBoldText = true
        canvas.drawText(cliente?.nome ?: "Não atribuído", 110f, y, paintText)

        paintText.isFakeBoldText = false
        canvas.drawText("Endereço:", 35f, y + 15f, paintText)
        canvas.drawText(cliente?.endereco ?: "Não informado", 110f, y + 15f, paintText)

        canvas.drawText("Técnico Resp.:", 290f, y, paintText)
        paintText.isFakeBoldText = true
        canvas.drawText(tecnico?.nome ?: "Não atribuído", 370f, y, paintText)

        paintText.isFakeBoldText = false
        canvas.drawText("Periodicidade:", 290f, y + 15f, paintText)
        paintText.isFakeBoldText = true
        canvas.drawText(prog.periodo.uppercase(Locale.getDefault()), 370f, y + 15f, paintText)

        paintText.isFakeBoldText = false
        canvas.drawText("Próxima Data:", 290f, y + 30f, paintText)
        paintText.isFakeBoldText = true
        canvas.drawText(prog.dataAgendada, 370f, y + 30f, paintText)

        y += 48f

        // 2. Equipment listing
        drawSectionTitle("CRONOGRAMA DE EQUIPAMENTOS")
        
        // Header of table
        val paintTableBg = Paint()
        paintTableBg.color = lightGray
        canvas.drawRect(30f, y, 565f, y + 20f, paintTableBg)

        paintText.textSize = 9f
        paintText.isFakeBoldText = true
        paintText.color = textColor
        canvas.drawText("Equipamento", 35f, y + 14f, paintText)
        canvas.drawText("Setor/Ambiente", 250f, y + 14f, paintText)
        canvas.drawText("Status", 420f, y + 14f, paintText)
        canvas.drawText("Responsável / Data", 495f, y + 14f, paintText)

        y += 36f

        val parsed = parseEquipamentosList(prog.equipamentosSerialized)
        parsed.forEach { triple ->
            val eqId = triple.first
            val eqStatus = triple.second
            val eqDate = triple.third

            val eqItem = equipamentos.find { it.id == eqId }
            val eqAmb = eqItem?.let { item -> ambientes.find { it.id == item.ambienteId } }

            checkAndCreateNewPage(22f)

            val eqName = eqItem?.let { "${it.marca} ${it.capacidadeBtu} BTU/h" } ?: "Equipamento Removido"
            val eqNameCut = if (eqName.length > 30) eqName.take(27) + "..." else eqName
            val ambName = eqAmb?.nome ?: "Geral"
            val ambNameCut = if (ambName.length > 25) ambName.take(22) + "..." else ambName

            paintText.isFakeBoldText = false
            paintText.textSize = 9f
            paintText.color = textColor
            canvas.drawText(eqNameCut, 35f, y, paintText)
            canvas.drawText(ambNameCut, 250f, y, paintText)

            val statusPaint = Paint()
            statusPaint.textSize = 8f
            statusPaint.isFakeBoldText = true
            if (eqStatus == "Concluído") {
                statusPaint.color = 0xFF10B981.toInt() // Green
                canvas.drawText("CONCLUÍDO", 420f, y, statusPaint)
                canvas.drawText(eqDate, 495f, y, paintText)
            } else {
                statusPaint.color = 0xFFF59E0B.toInt() // Orange
                canvas.drawText("PENDENTE", 420f, y, statusPaint)
                canvas.drawText("-", 495f, y, paintText)
            }

            // Divider line
            val paintDivider = Paint()
            paintDivider.color = 0xFFE2E8F0.toInt() // Gray 200
            canvas.drawLine(30f, y + 6f, 565f, y + 6f, paintDivider)

            y += 18f
        }

        pdfDocument.finishPage(page)

        val outputFile = File(context.cacheDir, "Programa_Preventivo_${prog.id}.pdf")
        try {
            val fos = FileOutputStream(outputFile)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }

    private fun parseEquipamentosList(serialized: String): List<Triple<String, String, String>> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(";").filter { it.isNotBlank() }.map { part ->
            val fields = part.split("|")
            val id = fields.getOrNull(0) ?: ""
            val status = fields.getOrNull(1) ?: "Pendente"
            val date = fields.getOrNull(2) ?: ""
            Triple(id, status, date)
        }
    }

    fun generateLaudoHigienizacaoPdf(
        context: Context,
        laudo: Laudo,
        clienteFallback: Cliente? = null,
        tecnicoFallback: com.priorizedev.brizza.data.model.Tecnico? = null,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null,
        useOfficialTemplate: Boolean = false,
        showOrdensExecutadas: Boolean = true,
        showRegistroProfissional: Boolean = true,
        showCamposAssinatura: Boolean = true
    ): File? {
        if (useOfficialTemplate) {
            return LaudoOficialPdfGenerator.generate(
                context = context,
                laudo = laudo,
                clienteFallback = clienteFallback,
                tecnicoFallback = tecnicoFallback,
                companyNameOverride = companyNameOverride,
                companyCnpjOverride = companyCnpjOverride,
                companyPhoneOverride = companyPhoneOverride,
                companyEmailOverride = companyEmailOverride,
                companySloganOverride = companySloganOverride,
                showOrdensExecutadas = showOrdensExecutadas,
                showRegistroProfissional = showRegistroProfissional,
                showCamposAssinatura = showCamposAssinatura
            )
        }
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = (companyNameOverride?.takeIf { it.isNotBlank() }
            ?: sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() }
            ?: "Ar Control Climatização").trim()
        val companyCnpj = (companyCnpjOverride
            ?: sharedPrefs.getString("company_cnpj", "")
            ?: "").trim()
        val companyPhone = (companyPhoneOverride
            ?: sharedPrefs.getString("company_phone", "")
            ?: "").trim()
        val companyEmail = (companyEmailOverride
            ?: sharedPrefs.getString("company_email", "")
            ?: "").trim()
        val companySlogan = (companySloganOverride
            ?: sharedPrefs.getString("company_slogan", "")
            ?: "").trim()

        val primaryColorHex = getCompanyPrimaryHex(context)
        val accentColorHex = sharedPrefs.getString("custom_pdf_accent", "#E0F2FE") ?: "#E0F2FE"
        val secondaryColorHex = sharedPrefs.getString("custom_pdf_secondary", "#0369A1") ?: "#0369A1"

        val primaryColor = Color.parseColor(primaryColorHex)
        val accentColor = Color.parseColor(accentColorHex)
        val secondaryColor = Color.parseColor(secondaryColorHex)

        val designModel = sharedPrefs.getString("pdf_design", "Timbrado") ?: "Timbrado"
        val isPremiumTimbrado = designModel == "Premium Timbrado" || designModel == "Timbrado"
        val letterheadModel = sharedPrefs.getString("pdf_letterhead_model", "Modelo 1") ?: "Modelo 1"

        // Decode immutable JSON snapshots captured at emission time
        val clienteSnap = LaudoSnapshotHelper.decodeCliente(laudo, clienteFallback)
        val tecnicoSnap = LaudoSnapshotHelper.decodeTecnico(laudo, tecnicoFallback)
        val ordensSnap = LaudoSnapshotHelper.decodeOrdens(laudo.ordensJson)
        val equipamentosSnap = LaudoSnapshotHelper.decodeEquipamentos(laudo.equipamentosJson)
        val produtosSnap = LaudoSnapshotHelper.decodeProdutos(laudo.produtosJson)

        val numeroDoc = laudo.numeroLaudo.ifBlank { laudo.id.take(6).uppercase() }
        val tipoDoc = laudo.tipo.ifBlank { "Higienização" }
        val dataEmissaoLabel = laudo.dataEmissao.ifBlank {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(laudo.dataCriacao))
        }
        val periodoLabel = LaudoSnapshotHelper.formatPeriodoLabel(laudo.periodoInicio, laudo.periodoFim)

        val pdfDocument = PdfDocument()
        val paintText = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val paintMuted = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#475569")
            textSize = 8.5f
        }
        val paintLine = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val paintPrimary = Paint().apply {
            color = primaryColor
            isAntiAlias = true
        }
        val paintAccent = Paint().apply {
            color = accentColor
            isAntiAlias = true
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        fun clipText(text: String, maxLen: Int): String =
            if (text.length > maxLen) text.take((maxLen - 3).coerceAtLeast(1)) + "..." else text

        val cnpjFoneText = buildList {
            if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
            if (companyPhone.isNotBlank()) add("Fone: $companyPhone")
        }.joinToString(" • ")

        val fullContactLine = buildList {
            if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
            if (companyPhone.isNotBlank()) add("Contato: $companyPhone")
            if (companyEmail.isNotBlank()) add("Email: $companyEmail")
        }.joinToString(" • ")

        fun drawHeader() {
            if (isPremiumTimbrado) {
                when (letterheadModel) {
                    "Modelo 2" -> {
                        val paintCurveAccent = Paint().apply {
                            color = accentColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val paintCurvePrimary = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val pathAccent = Path().apply {
                            moveTo(130f, 0f)
                            cubicTo(280f, 0f, 400f, 80f, 595f, 80f)
                            lineTo(595f, 0f)
                            close()
                        }
                        canvas.drawPath(pathAccent, paintCurveAccent)
                        val pathPrimary = Path().apply {
                            moveTo(210f, 0f)
                            cubicTo(340f, 0f, 440f, 65f, 595f, 65f)
                            lineTo(595f, 0f)
                            close()
                        }
                        canvas.drawPath(pathPrimary, paintCurvePrimary)

                        val logoLeft = 35f
                        val logoTop = 18f
                        val logoSize = 36f
                        val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
                        paintPrimary.style = Paint.Style.FILL
                        canvas.drawRoundRect(logoRect, 18f, 18f, paintPrimary)

                        val paintLogoInner = Paint().apply {
                            color = Color.WHITE
                            textSize = 18f
                            isFakeBoldText = true
                            isAntiAlias = true
                            textAlign = Paint.Align.CENTER
                        }
                        val initials = if (companyName.isNotBlank()) companyName.take(1).uppercase() else "B"
                        canvas.drawText(initials, logoLeft + logoSize / 2f, logoTop + 24f, paintLogoInner)

                        val textStartX = logoLeft + logoSize + 10f
                        paintText.color = Color.parseColor("#1E293B")
                        paintText.textSize = 13.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText(clipText(companyName.uppercase(), 30), textStartX, logoTop + 14f, paintText)

                        if (companySlogan.isNotBlank()) {
                            paintText.color = secondaryColor
                            paintText.textSize = 8.5f
                            paintText.isFakeBoldText = true
                            canvas.drawText(clipText(companySlogan, 48), textStartX, logoTop + 26f, paintText)

                            paintText.color = Color.parseColor("#475569")
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (cnpjFoneText.isNotBlank()) {
                                canvas.drawText(clipText(cnpjFoneText, 54), textStartX, logoTop + 38f, paintText)
                            }
                            if (companyEmail.isNotBlank()) {
                                canvas.drawText(clipText("Email: $companyEmail", 54), textStartX, logoTop + 49f, paintText)
                            }
                        } else {
                            paintText.color = Color.parseColor("#475569")
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (cnpjFoneText.isNotBlank()) {
                                canvas.drawText(clipText(cnpjFoneText, 54), textStartX, logoTop + 27f, paintText)
                            }
                            if (companyEmail.isNotBlank()) {
                                canvas.drawText(clipText("Email: $companyEmail", 54), textStartX, logoTop + 38f, paintText)
                            }
                        }

                        paintText.textAlign = Paint.Align.RIGHT
                        paintText.color = Color.WHITE
                        paintText.textSize = 9.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText("LAUDO DE HIGIENIZAÇÃO", 560f, 26f, paintText)
                        paintText.color = Color.parseColor("#E6FFFFFF")
                        paintText.textSize = 11.5f
                        canvas.drawText("#$numeroDoc", 560f, 40f, paintText)
                        paintText.textAlign = Paint.Align.LEFT

                        paintLine.color = Color.parseColor("#E2E8F0")
                        paintLine.strokeWidth = 1f
                        canvas.drawLine(30f, 85f, 565f, 85f, paintLine)
                    }
                    "Modelo 3" -> {
                        val paintDiagSec = Paint().apply {
                            color = secondaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val paintDiagPrim = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val pathLeft = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(395f, 0f)
                            lineTo(355f, 72f)
                            lineTo(0f, 72f)
                            close()
                        }
                        canvas.drawPath(pathLeft, paintDiagSec)
                        val pathRight = Path().apply {
                            moveTo(395f, 0f)
                            lineTo(595f, 0f)
                            lineTo(595f, 72f)
                            lineTo(355f, 72f)
                            close()
                        }
                        canvas.drawPath(pathRight, paintDiagPrim)

                        paintText.color = Color.WHITE
                        paintText.textSize = 13.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText(clipText(companyName.uppercase(), 30), 35f, 20f, paintText)

                        if (companySlogan.isNotBlank()) {
                            paintText.color = Color.parseColor("#E2E8F0")
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = true
                            canvas.drawText(clipText(companySlogan, 52), 35f, 32f, paintText)

                            paintText.color = Color.WHITE
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (cnpjFoneText.isNotBlank()) {
                                canvas.drawText(clipText(cnpjFoneText, 56), 35f, 45f, paintText)
                            }
                            if (companyEmail.isNotBlank()) {
                                canvas.drawText(clipText("Email: $companyEmail", 56), 35f, 57f, paintText)
                            }
                        } else {
                            paintText.color = Color.WHITE
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (companyCnpj.isNotBlank()) canvas.drawText("CNPJ: $companyCnpj", 35f, 34f, paintText)
                            if (companyPhone.isNotBlank()) canvas.drawText("Fone: $companyPhone", 35f, 46f, paintText)
                            if (companyEmail.isNotBlank()) canvas.drawText("Email: $companyEmail", 35f, 58f, paintText)
                        }

                        paintText.textAlign = Paint.Align.RIGHT
                        paintText.color = Color.WHITE
                        paintText.textSize = 9.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText("LAUDO TÉCNICO", 565f, 28f, paintText)
                        paintText.textSize = 12.5f
                        canvas.drawText("#$numeroDoc", 565f, 47f, paintText)
                        paintText.textAlign = Paint.Align.LEFT

                        val pathRibbon = Path().apply {
                            moveTo(30f, 79f)
                            lineTo(565f, 79f)
                            lineTo(550f, 92f)
                            lineTo(30f, 92f)
                            close()
                        }
                        canvas.drawPath(pathRibbon, paintDiagSec)
                        paintText.color = Color.WHITE
                        paintText.textSize = 8f
                        paintText.isFakeBoldText = true
                        canvas.drawText("LAUDO DE ${tipoDoc.uppercase()}", 40f, 88f, paintText)
                    }
                    else -> {
                        val paintSecLine = Paint().apply {
                            color = secondaryColor
                            isAntiAlias = true
                        }
                        canvas.drawRect(0f, 0f, 595f, 6f, paintPrimary)
                        canvas.drawRect(0f, 6f, 595f, 10f, paintSecLine)

                        val logoLeft = 35f
                        val logoTop = 25f
                        val logoSize = 40f
                        val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
                        paintPrimary.style = Paint.Style.FILL
                        canvas.drawRoundRect(logoRect, 8f, 8f, paintPrimary)
                        paintSecLine.style = Paint.Style.STROKE
                        paintSecLine.strokeWidth = 1.5f
                        canvas.drawRoundRect(logoRect, 8f, 8f, paintSecLine)

                        val paintLogoInner = Paint().apply {
                            color = Color.WHITE
                            strokeWidth = 2f
                            isAntiAlias = true
                        }
                        canvas.drawLine(logoLeft + logoSize / 2f, logoTop + 8f, logoLeft + logoSize / 2f, logoTop + logoSize - 8f, paintLogoInner)
                        canvas.drawLine(logoLeft + 8f, logoTop + logoSize / 2f, logoLeft + logoSize - 8f, logoTop + logoSize / 2f, paintLogoInner)
                        canvas.drawLine(logoLeft + 12f, logoTop + 12f, logoLeft + logoSize - 12f, logoTop + logoSize - 12f, paintLogoInner)
                        canvas.drawLine(logoLeft + logoSize - 12f, logoTop + 12f, logoLeft + 12f, logoTop + logoSize - 12f, paintLogoInner)

                        val textStartX = logoLeft + logoSize + 12f
                        paintText.color = Color.parseColor("#1E293B")
                        paintText.textSize = 14.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText(clipText(companyName.uppercase(), 28), textStartX, logoTop + 16f, paintText)

                        if (companySlogan.isNotBlank()) {
                            paintText.color = secondaryColor
                            paintText.textSize = 8.5f
                            paintText.isFakeBoldText = true
                            canvas.drawText(clipText(companySlogan, 50), textStartX, logoTop + 29f, paintText)

                            paintText.color = Color.parseColor("#64748B")
                            paintText.textSize = 7.5f
                            paintText.isFakeBoldText = false
                            if (fullContactLine.isNotBlank()) {
                                canvas.drawText(clipText(fullContactLine, 68), textStartX, logoTop + 42f, paintText)
                            }
                        } else {
                            paintText.color = Color.parseColor("#64748B")
                            paintText.textSize = 7.5f
                            paintText.isFakeBoldText = false
                            if (fullContactLine.isNotBlank()) {
                                canvas.drawText(clipText(fullContactLine, 68), textStartX, logoTop + 31f, paintText)
                            }
                        }

                        paintText.textAlign = Paint.Align.RIGHT
                        paintText.color = primaryColor
                        paintText.textSize = 10f
                        paintText.isFakeBoldText = true
                        canvas.drawText("LAUDO DE HIGIENIZAÇÃO", 565f, logoTop + 16f, paintText)
                        paintText.color = Color.parseColor("#0F172A")
                        paintText.textSize = 13f
                        canvas.drawText("#$numeroDoc", 565f, logoTop + 34f, paintText)
                        paintText.textAlign = Paint.Align.LEFT

                        paintLine.color = Color.parseColor("#E2E8F0")
                        paintLine.strokeWidth = 1f
                        canvas.drawLine(30f, 85f, 565f, 85f, paintLine)
                    }
                }
            } else {
                canvas.drawRect(0f, 0f, 595f, 15f, paintPrimary)
                val headerRect = RectF(30f, 22f, 565f, 102f)
                canvas.drawRoundRect(headerRect, 8f, 8f, paintPrimary)

                paintText.color = Color.WHITE
                paintText.textSize = 13.5f
                paintText.isFakeBoldText = true
                canvas.drawText(clipText(companyName.uppercase(), 30), 45f, 44f, paintText)

                paintText.textAlign = Paint.Align.RIGHT
                paintText.textSize = 10.5f
                canvas.drawText("LAUDO HIGIENIZAÇÃO #$numeroDoc", 550f, 44f, paintText)
                paintText.textAlign = Paint.Align.LEFT

                if (companySlogan.isNotBlank()) {
                    paintText.color = Color.parseColor("#E0F2FE")
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = true
                    canvas.drawText(clipText(companySlogan, 64), 45f, 58f, paintText)

                    paintText.color = Color.WHITE
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = false
                    if (cnpjFoneText.isNotBlank()) {
                        canvas.drawText(clipText(cnpjFoneText, 68), 45f, 75f, paintText)
                    }
                    if (companyEmail.isNotBlank()) {
                        canvas.drawText(clipText("Email: $companyEmail", 68), 45f, 89f, paintText)
                    }
                } else {
                    paintText.color = Color.WHITE
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = false
                    if (cnpjFoneText.isNotBlank()) {
                        canvas.drawText(clipText(cnpjFoneText, 68), 45f, 65f, paintText)
                    }
                    if (companyEmail.isNotBlank()) {
                        canvas.drawText(clipText("Email: $companyEmail", 68), 45f, 80f, paintText)
                    }
                }
            }

            paintText.color = Color.parseColor("#1E293B")
            paintText.textSize = 9.5f
            paintText.isFakeBoldText = false
        }

        fun drawFooter() {
            if (isPremiumTimbrado) {
                when (letterheadModel) {
                    "Modelo 2" -> {
                        val paintCurveAccent = Paint().apply {
                            color = accentColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val paintCurvePrimary = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val pathAccent = Path().apply {
                            moveTo(0f, 842f)
                            lineTo(0f, 810f)
                            cubicTo(100f, 825f, 250f, 800f, 350f, 825f)
                            cubicTo(450f, 835f, 520f, 815f, 595f, 830f)
                            lineTo(595f, 842f)
                            close()
                        }
                        canvas.drawPath(pathAccent, paintCurveAccent)
                        val pathPrimary = Path().apply {
                            moveTo(0f, 842f)
                            lineTo(0f, 820f)
                            cubicTo(120f, 835f, 240f, 815f, 350f, 835f)
                            lineTo(595f, 842f)
                            close()
                        }
                        canvas.drawPath(pathPrimary, paintCurvePrimary)
                        paintLine.color = Color.parseColor("#CBD5E1")
                        paintLine.strokeWidth = 0.8f
                        canvas.drawLine(30f, 788f, 565f, 788f, paintLine)
                    }
                    "Modelo 3" -> {
                        val paintDiagSec = Paint().apply {
                            color = secondaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val pathFooter = Path().apply {
                            moveTo(0f, 842f)
                            lineTo(0f, 825f)
                            lineTo(120f, 825f)
                            lineTo(145f, 842f)
                            close()
                        }
                        canvas.drawPath(pathFooter, paintDiagSec)
                        val paintDiagPrim = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val pathFooterRight = Path().apply {
                            moveTo(595f, 842f)
                            lineTo(595f, 825f)
                            lineTo(475f, 825f)
                            lineTo(450f, 842f)
                            close()
                        }
                        canvas.drawPath(pathFooterRight, paintDiagPrim)
                        paintLine.color = Color.parseColor("#E2E8F0")
                        paintLine.strokeWidth = 1f
                        canvas.drawLine(30f, 795f, 565f, 795f, paintLine)
                    }
                    else -> {
                        val paintGold = Paint().apply {
                            color = secondaryColor
                            strokeWidth = 0.8f
                            isAntiAlias = true
                        }
                        paintLine.color = primaryColor
                        paintLine.strokeWidth = 1.2f
                        canvas.drawLine(30f, 788f, 565f, 788f, paintLine)
                        canvas.drawLine(30f, 791f, 565f, 791f, paintGold)
                    }
                }
            } else {
                paintLine.color = primaryColor
                paintLine.strokeWidth = 1f
                canvas.drawLine(30f, 790f, 565f, 790f, paintLine)
            }
            paintLine.color = Color.parseColor("#E2E8F0")

            paintText.textSize = 8f
            paintText.color = Color.parseColor("#71717A")
            paintText.isFakeBoldText = false
            canvas.drawText("Brizza Climatização • Laudo Técnico #$numeroDoc ($tipoDoc)", 30f, 805f, paintText)
            canvas.drawText("Emissão: $dataEmissaoLabel • Período: $periodoLabel", 30f, 818f, paintText)
            canvas.drawText("Página $pageNum", 520f, 805f, paintText)

            paintText.color = Color.parseColor("#1E293B")
            paintText.textSize = 9.5f
        }

        drawHeader()
        drawFooter()

        var y = if (isPremiumTimbrado) 108f else 118f

        fun checkAndCreateNewPage(neededHeight: Float) {
            if (y + neededHeight > 772f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawHeader()
                drawFooter()
                y = if (isPremiumTimbrado) 108f else 118f
            }
        }

        fun drawSectionTitle(title: String) {
            checkAndCreateNewPage(34f)
            val rect = RectF(30f, y, 565f, y + 20f)
            canvas.drawRoundRect(rect, 4f, 4f, paintAccent)

            paintText.color = secondaryColor
            paintText.isFakeBoldText = true
            paintText.textSize = 9.5f
            canvas.drawText(title.uppercase(), 40f, y + 13.5f, paintText)

            paintText.color = Color.parseColor("#1E293B")
            paintText.isFakeBoldText = false
            y += 28f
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
                    } else {
                        current = StringBuilder(candidate)
                    }
                }
                if (current.isNotEmpty()) result.add(current.toString())
            }
            return result
        }

        fun drawPaginatedParagraph(text: String, x: Float, maxWidth: Float, paint: Paint) {
            val lines = wrapLines(text, maxWidth, paint)
            val lineHeight = paint.textSize + 4.5f
            for (line in lines) {
                checkAndCreateNewPage(lineHeight + 6f)
                if (line.isNotEmpty()) {
                    canvas.drawText(line, x, y, paint)
                }
                y += lineHeight
            }
        }

        // Metadata Summary Banner (Tipo, Número, Status, Emissão, Período)
        checkAndCreateNewPage(62f)
        val metaRect = RectF(30f, y, 565f, y + 48f)
        val metaBgPaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            isAntiAlias = true
        }
        val metaBorderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            isAntiAlias = true
        }
        canvas.drawRoundRect(metaRect, 6f, 6f, metaBgPaint)
        canvas.drawRoundRect(metaRect, 6f, 6f, metaBorderPaint)
        canvas.drawRect(RectF(30f, y, 35f, y + 48f), paintPrimary)

        paintText.color = Color.parseColor("#64748B")
        paintText.textSize = 8f
        paintText.isFakeBoldText = true
        canvas.drawText("DOCUMENTO", 44f, y + 15f, paintText)
        canvas.drawText("PERÍODO DE SERVIÇO", 210f, y + 15f, paintText)
        canvas.drawText("DATA DE EMISSÃO", 390f, y + 15f, paintText)
        canvas.drawText("EQUIP.", 495f, y + 15f, paintText)

        paintText.color = Color.parseColor("#0F172A")
        paintText.textSize = 9.5f
        paintText.isFakeBoldText = true
        canvas.drawText(clipText("Laudo $tipoDoc #$numeroDoc", 26), 44f, y + 32f, paintText)
        canvas.drawText(clipText(periodoLabel, 28), 210f, y + 32f, paintText)
        canvas.drawText(clipText(dataEmissaoLabel, 14), 390f, y + 32f, paintText)
        val eqCount = equipamentosSnap.size.coerceAtLeast(laudo.quantidadeEquipamentos)
        canvas.drawText("$eqCount unid.", 495f, y + 32f, paintText)
        paintText.isFakeBoldText = false
        y += 58f

        var secNum = 1
        // 1. Identificação do Cliente e Técnico Responsável
        drawSectionTitle("${secNum++}. Identificação do Cliente e Responsável Técnico")
        checkAndCreateNewPage(95f)
        val idCardRect = RectF(30f, y, 565f, y + 84f)
        canvas.drawRoundRect(idCardRect, 6f, 6f, metaBgPaint)
        canvas.drawRoundRect(idCardRect, 6f, 6f, metaBorderPaint)

        paintText.textSize = 9f
        paintText.color = secondaryColor
        paintText.isFakeBoldText = true
        canvas.drawText("CLIENTE / CONTRATANTE", 42f, y + 16f, paintText)
        canvas.drawText("TÉCNICO RESPONSÁVEL", 320f, y + 16f, paintText)

        paintText.color = Color.parseColor("#0F172A")
        paintText.textSize = 9.5f
        canvas.drawText(clipText(clienteSnap.nomeCompleto.ifBlank { clienteSnap.nome }.ifBlank { "Não informado" }, 36), 42f, y + 32f, paintText)
        canvas.drawText(clipText(tecnicoSnap.nomeCompleto.ifBlank { tecnicoSnap.nome }.ifBlank { "Não informado" }, 34), 320f, y + 32f, paintText)

        paintText.isFakeBoldText = false
        paintText.color = Color.parseColor("#475569")
        paintText.textSize = 8.5f
        val cliDocFone = buildList {
            if (clienteSnap.documento.isNotBlank()) add("Doc: ${clienteSnap.documento}")
            if (clienteSnap.telefone.isNotBlank()) add("Tel: ${clienteSnap.telefone}")
        }.joinToString(" • ").ifBlank { "Documento/Telefone não informados" }
        canvas.drawText(clipText(cliDocFone, 42), 42f, y + 47f, paintText)

        val tecRegFone = buildList {
            if (showRegistroProfissional && tecnicoSnap.creaCft.isNotBlank()) add("CREA/CFT: ${tecnicoSnap.creaCft}")
            if (tecnicoSnap.telefone.isNotBlank()) add("Tel: ${tecnicoSnap.telefone}")
        }.joinToString(" • ").ifBlank { if (showRegistroProfissional) "Registro não informado" else "Telefone não informado" }
        canvas.drawText(clipText(tecRegFone, 40), 320f, y + 47f, paintText)

        val cliEmailEnd = buildList {
            if (clienteSnap.email.isNotBlank()) add(clienteSnap.email)
            if (clienteSnap.endereco.isNotBlank()) add(clienteSnap.endereco)
        }.joinToString(" • ").ifBlank { "Endereço não informado" }
        canvas.drawText(clipText(cliEmailEnd, 46), 42f, y + 61f, paintText)

        val tecDocEmail = buildList {
            if (tecnicoSnap.cpf.isNotBlank()) add("CPF: ${tecnicoSnap.cpf}")
            if (tecnicoSnap.email.isNotBlank()) add(tecnicoSnap.email)
        }.joinToString(" • ").ifBlank { "Status: ${laudo.status.ifBlank { "Emitido" }}" }
        canvas.drawText(clipText(tecDocEmail, 40), 320f, y + 61f, paintText)

        canvas.drawText("Status do Documento: ${laudo.status.ifBlank { "Emitido" }}", 42f, y + 75f, paintText)
        y += 96f

        // Ordens de Serviço Concluídas (opcional via toggle)
        if (showOrdensExecutadas) {
            drawSectionTitle("${secNum++}. Ordens de Serviço Concluídas (${ordensSnap.size})")
            if (ordensSnap.isEmpty()) {
                checkAndCreateNewPage(22f)
                paintText.color = Color.parseColor("#64748B")
                paintText.textSize = 9f
                canvas.drawText("Nenhuma ordem de serviço vinculada a este laudo.", 40f, y, paintText)
                y += 22f
            } else {
                val statusColCenter = 536f
                checkAndCreateNewPage(28f)
                val thBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
                canvas.drawRect(RectF(30f, y - 4f, 565f, y + 16f), thBg)
                paintText.color = Color.parseColor("#334155")
                paintText.textSize = 8f
                paintText.isFakeBoldText = true
                canvas.drawText("OS", 36f, y + 9f, paintText)
                canvas.drawText("DATA", 92f, y + 9f, paintText)
                canvas.drawText("SERVIÇO / ATIVIDADE", 156f, y + 9f, paintText)
                canvas.drawText("EQUIPAMENTO", 322f, y + 9f, paintText)
                canvas.drawText("AMBIENTE", 424f, y + 9f, paintText)
                paintText.textAlign = Paint.Align.CENTER
                canvas.drawText("STATUS", statusColCenter, y + 9f, paintText)
                paintText.textAlign = Paint.Align.LEFT
                paintText.isFakeBoldText = false
                y += 22f

                ordensSnap.forEach { ord ->
                    checkAndCreateNewPage(22f)
                    paintText.color = Color.parseColor("#0F172A")
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = true
                    canvas.drawText(clipText("#${ord.numeroOrdem}", 10), 36f, y, paintText)
                    paintText.isFakeBoldText = false
                    canvas.drawText(clipText(LaudoSnapshotHelper.resolveOrdemSnapshotDateDisplay(ord), 11), 92f, y, paintText)
                    val servText = listOf(ord.tipoServico, ord.atividadeEspecifica).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "-" }
                    canvas.drawText(clipText(servText, 27), 156f, y, paintText)
                    canvas.drawText(clipText(ord.equipamentoTag.ifBlank { "-" }, 16), 322f, y, paintText)
                    canvas.drawText(clipText(ord.ambienteNome.ifBlank { "-" }, 15), 424f, y, paintText)

                    val statusPaint = Paint().apply {
                        isAntiAlias = true
                        textSize = 8f
                        isFakeBoldText = true
                        color = Color.parseColor("#047857")
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(clipText(ord.status.ifBlank { "Concluída" }, 10), statusColCenter, y, statusPaint)
                    canvas.drawLine(30f, y + 6f, 565f, y + 6f, paintLine)
                    y += 18f
                }
                y += 10f
            }
        }

        // Equipamentos Higienizados
        drawSectionTitle("${secNum++}. Equipamentos Higienizados (${equipamentosSnap.size})")
        if (equipamentosSnap.isEmpty()) {
            checkAndCreateNewPage(22f)
            paintText.color = Color.parseColor("#64748B")
            paintText.textSize = 9f
            canvas.drawText("Nenhum equipamento registrado no snapshot deste laudo.", 40f, y, paintText)
            y += 22f
        } else {
            checkAndCreateNewPage(28f)
            val thBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
            canvas.drawRect(RectF(30f, y - 4f, 565f, y + 16f), thBg)
            paintText.color = Color.parseColor("#334155")
            paintText.textSize = 8f
            paintText.isFakeBoldText = true
            canvas.drawText("TAG", 36f, y + 9f, paintText)
            canvas.drawText("MARCA / MODELO", 110f, y + 9f, paintText)
            canvas.drawText("CAPACIDADE", 268f, y + 9f, paintText)
            canvas.drawText("Nº DE SÉRIE", 354f, y + 9f, paintText)
            canvas.drawText("AMBIENTE", 448f, y + 9f, paintText)
            paintText.isFakeBoldText = false
            y += 22f

            equipamentosSnap.forEach { eq ->
                checkAndCreateNewPage(22f)
                paintText.color = Color.parseColor("#0F172A")
                paintText.textSize = 8.5f
                paintText.isFakeBoldText = true
                canvas.drawText(clipText(eq.tag.ifBlank { "-" }, 12), 36f, y, paintText)
                paintText.isFakeBoldText = false
                val marcaMod = listOf(eq.marca, eq.modelo).filter { it.isNotBlank() }.joinToString(" ").ifBlank { eq.tipo.ifBlank { "-" } }
                canvas.drawText(clipText(marcaMod, 26), 110f, y, paintText)
                val capStr = if (eq.capacidadeBtu > 0) "${eq.capacidadeBtu} BTU/h" else "-"
                canvas.drawText(capStr, 268f, y, paintText)
                canvas.drawText(clipText(eq.numeroSerie.ifBlank { "-" }, 15), 354f, y, paintText)
                canvas.drawText(clipText(eq.ambienteNome.ifBlank { "-" }, 20), 448f, y, paintText)
                canvas.drawLine(30f, y + 6f, 565f, y + 6f, paintLine)
                y += 18f
            }
            y += 10f
        }

        // Produtos Utilizados
        drawSectionTitle("${secNum++}. Produtos Utilizados (${produtosSnap.size})")
        if (produtosSnap.isEmpty()) {
            checkAndCreateNewPage(22f)
            paintText.color = Color.parseColor("#64748B")
            paintText.textSize = 9f
            canvas.drawText("Nenhum produto informado.", 40f, y, paintText)
            y += 22f
        } else {
            produtosSnap.forEachIndexed { idx, prod ->
                val obsLines = if (prod.observacoes.isNotBlank()) wrapLines("Obs.: ${prod.observacoes}", 495f, paintMuted) else emptyList()
                val boxHeight = 42f + (obsLines.size * 12f)
                checkAndCreateNewPage(boxHeight + 10f)

                val pRect = RectF(30f, y, 565f, y + boxHeight)
                canvas.drawRoundRect(pRect, 6f, 6f, metaBgPaint)
                canvas.drawRoundRect(pRect, 6f, 6f, metaBorderPaint)

                paintText.color = primaryColor
                paintText.textSize = 9.5f
                paintText.isFakeBoldText = true
                canvas.drawText(clipText("${idx + 1}. ${prod.nomeComercial.ifBlank { "Produto" }}", 55), 42f, y + 16f, paintText)

                paintText.color = Color.parseColor("#334155")
                paintText.textSize = 8.5f
                paintText.isFakeBoldText = false
                val fabFin = buildList {
                    if (prod.fabricante.isNotBlank()) add("Fabricante: ${prod.fabricante}")
                    if (prod.finalidade.isNotBlank()) add("Finalidade: ${prod.finalidade}")
                }.joinToString("  •  ").ifBlank { "Especificações não detalhadas" }
                canvas.drawText(clipText(fabFin, 78), 42f, y + 31f, paintText)

                var obsY = y + 45f
                obsLines.forEach { line ->
                    canvas.drawText(line, 42f, obsY, paintMuted)
                    obsY += 12f
                }
                y += boxHeight + 8f
            }
            y += 6f
        }

        // Procedimentos e Métodos
        drawSectionTitle("${secNum++}. Procedimentos e Métodos de Higienização")
        paintText.color = Color.parseColor("#1E293B")
        paintText.textSize = 9.5f
        paintText.isFakeBoldText = false
        drawPaginatedParagraph(
            laudo.metodos.ifBlank { "Higienização completa de evaporadora, turbina, bandeja de dreno, filtros e serpentina conforme protocolo técnico." },
            40f,
            515f,
            paintText
        )
        y += 10f

        // Observações e Recomendações
        if (laudo.observacoes.isNotBlank() || laudo.recomendacoes.isNotBlank()) {
            drawSectionTitle("${secNum++}. Observações e Recomendações Técnicas")
            if (laudo.observacoes.isNotBlank()) {
                checkAndCreateNewPage(20f)
                paintText.color = secondaryColor
                paintText.textSize = 9f
                paintText.isFakeBoldText = true
                canvas.drawText("Observações:", 40f, y, paintText)
                y += 14f
                paintText.color = Color.parseColor("#1E293B")
                paintText.textSize = 9.5f
                paintText.isFakeBoldText = false
                drawPaginatedParagraph(laudo.observacoes, 40f, 515f, paintText)
                y += 8f
            }
            if (laudo.recomendacoes.isNotBlank()) {
                checkAndCreateNewPage(20f)
                paintText.color = secondaryColor
                paintText.textSize = 9f
                paintText.isFakeBoldText = true
                canvas.drawText("Recomendações:", 40f, y, paintText)
                y += 14f
                paintText.color = Color.parseColor("#1E293B")
                paintText.textSize = 9.5f
                paintText.isFakeBoldText = false
                drawPaginatedParagraph(laudo.recomendacoes, 40f, 515f, paintText)
                y += 8f
            }
        }

        // Signatures
        if (showCamposAssinatura) {
            val hasSigBitmaps = laudo.assinaturaDigitalTecnico.isNotBlank() || laudo.assinaturaDigitalCliente.isNotBlank()
            val sigSpace = if (hasSigBitmaps) 125f else 95f
            checkAndCreateNewPage(sigSpace)
            y += if (hasSigBitmaps) 55f else 28f
            if (laudo.assinaturaDigitalTecnico.isNotBlank()) {
                base64ToBitmap(laudo.assinaturaDigitalTecnico)?.let { bmp ->
                    canvas.drawBitmap(bmp, null, RectF(60f, y - 46f, 230f, y - 2f), null)
                }
            }
            if (laudo.assinaturaDigitalCliente.isNotBlank()) {
                base64ToBitmap(laudo.assinaturaDigitalCliente)?.let { bmp ->
                    canvas.drawBitmap(bmp, null, RectF(355f, y - 46f, 525f, y - 2f), null)
                }
            }
            paintLine.color = Color.parseColor("#94A3B8")
            canvas.drawLine(45f, y, 245f, y, paintLine)
            canvas.drawLine(340f, y, 540f, y, paintLine)
            y += 14f
            paintText.textSize = 8.5f
            paintText.isFakeBoldText = true
            paintText.color = Color.parseColor("#0F172A")
            val tecSign = tecnicoSnap.nome.ifBlank { "Responsável Técnico" }
            val cliSign = clienteSnap.nome.ifBlank { "Cliente / Responsável" }
            canvas.drawText(clipText(tecSign, 30), 45f, y, paintText)
            canvas.drawText(clipText(cliSign, 30), 340f, y, paintText)
            y += 12f
            paintText.isFakeBoldText = false
            paintText.textSize = 7.5f
            paintText.color = Color.parseColor("#64748B")
            val tecSub = if (showRegistroProfissional && tecnicoSnap.creaCft.isNotBlank()) {
                "Técnico • ${tecnicoSnap.creaCft}"
            } else {
                "Responsável Técnico"
            }
            canvas.drawText(tecSub, 45f, y, paintText)
            canvas.drawText("Assinatura do Cliente", 340f, y, paintText)
        }

        pdfDocument.finishPage(page)

        val safeNumero = numeroDoc.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outputFile = File(context.cacheDir, "Laudo_Higienizacao_${safeNumero}_${laudo.id}.pdf")
        try {
            FileOutputStream(outputFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
            pdfDocument.close()
            return outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }

    fun generateOrcamentoPdf(
        context: Context,
        orcamento: Orcamento,
        cliente: Cliente,
        equipamento: Equipamento?,
        ambiente: Ambiente? = null,
        companyNameOverride: String? = null,
        companyCnpjOverride: String? = null,
        companyPhoneOverride: String? = null,
        companyEmailOverride: String? = null,
        companySloganOverride: String? = null
    ): File? {
        val sharedPrefs = context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
        val companyName = (companyNameOverride?.takeIf { it.isNotBlank() }
            ?: sharedPrefs.getString("company_name", "Ar Control Climatização")?.takeIf { it.isNotBlank() }
            ?: "Ar Control Climatização").trim()
        val companyCnpj = (companyCnpjOverride
            ?: sharedPrefs.getString("company_cnpj", "")
            ?: "").trim()
        val companyPhone = (companyPhoneOverride
            ?: sharedPrefs.getString("company_phone", "")
            ?: "").trim()
        val companyEmail = (companyEmailOverride
            ?: sharedPrefs.getString("company_email", "")
            ?: "").trim()
        val companySlogan = (companySloganOverride
            ?: sharedPrefs.getString("company_slogan", "")
            ?: "").trim()

        // Set design-specific colors dynamically from company settings
        val primaryColorHex = getCompanyPrimaryHex(context)
        val accentColorHex = sharedPrefs.getString("custom_pdf_accent", "#E0F2FE") ?: "#E0F2FE"
        val secondaryColorHex = sharedPrefs.getString("custom_pdf_secondary", "#0369A1") ?: "#0369A1"

        val primaryColor = Color.parseColor(primaryColorHex)
        val accentColor = Color.parseColor(accentColorHex)
        val secondaryColor = Color.parseColor(secondaryColorHex)

        val pdfDocument = PdfDocument()
        val paintText = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#263238")
            textSize = 10f
        }
        val paintLine = Paint().apply {
            color = Color.parseColor("#E4E4E7")
            strokeWidth = 1f
        }
        val paintPrimary = Paint().apply {
            color = primaryColor
            isAntiAlias = true
        }
        val paintAccent = Paint().apply {
            color = accentColor
            isAntiAlias = true
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas
        
        val designModel = sharedPrefs.getString("pdf_design", "Premium Timbrado") ?: "Premium Timbrado"
        val isPremiumTimbrado = designModel == "Premium Timbrado" || designModel == "Timbrado"
        val letterheadModel = sharedPrefs.getString("pdf_letterhead_model", "Modelo 1") ?: "Modelo 1"
        val printLetterhead = true // Always forced to true as requested

        fun clipText(text: String, maxLen: Int): String =
            if (text.length > maxLen) text.take(maxLen - 3) + "..." else text

        val cnpjFoneText = buildList {
            if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
            if (companyPhone.isNotBlank()) add("Fone: $companyPhone")
        }.joinToString(" • ")

        val fullContactLine = buildList {
            if (companyCnpj.isNotBlank()) add("CNPJ: $companyCnpj")
            if (companyPhone.isNotBlank()) add("Contato: $companyPhone")
            if (companyEmail.isNotBlank()) add("Email: $companyEmail")
        }.joinToString(" • ")

        fun drawHeader() {
            if (isPremiumTimbrado) {
                when (letterheadModel) {
                    "Modelo 2" -> {
                        // MODELO 2: ARCO ELEGANTE HEADER
                        val paintCurveAccent = Paint().apply {
                            color = accentColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val paintCurvePrimary = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }

                        // Background arc
                        val pathAccent = Path().apply {
                            moveTo(130f, 0f)
                            cubicTo(280f, 0f, 400f, 80f, 595f, 80f)
                            lineTo(595f, 0f)
                            close()
                        }
                        canvas.drawPath(pathAccent, paintCurveAccent)

                        // Foreground arc
                        val pathPrimary = Path().apply {
                            moveTo(210f, 0f)
                            cubicTo(340f, 0f, 440f, 65f, 595f, 65f)
                            lineTo(595f, 0f)
                            close()
                        }
                        canvas.drawPath(pathPrimary, paintCurvePrimary)

                        // Logo Badge
                        val logoLeft = 35f
                        val logoTop = 18f
                        val logoSize = 36f
                        val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)

                        paintPrimary.style = Paint.Style.FILL
                        canvas.drawRoundRect(logoRect, 18f, 18f, paintPrimary)

                        val paintLogoInner = Paint().apply {
                            color = Color.WHITE
                            textSize = 18f
                            isFakeBoldText = true
                            isAntiAlias = true
                            textAlign = Paint.Align.CENTER
                        }
                        val initials = if (companyName.isNotBlank()) companyName.take(1).uppercase() else "B"
                        canvas.drawText(initials, logoLeft + logoSize/2f, logoTop + 24f, paintLogoInner)

                        val textStartX = logoLeft + logoSize + 10f
                        // Company info
                        paintText.color = Color.parseColor("#1E293B")
                        paintText.textSize = 13.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText(clipText(companyName.uppercase(), 30), textStartX, logoTop + 14f, paintText)

                        if (companySlogan.isNotBlank()) {
                            paintText.color = secondaryColor
                            paintText.textSize = 8.5f
                            paintText.isFakeBoldText = true
                            canvas.drawText(clipText(companySlogan, 48), textStartX, logoTop + 26f, paintText)

                            paintText.color = Color.parseColor("#475569")
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (cnpjFoneText.isNotBlank()) {
                                canvas.drawText(clipText(cnpjFoneText, 54), textStartX, logoTop + 38f, paintText)
                            }
                            if (companyEmail.isNotBlank()) {
                                canvas.drawText(clipText("Email: $companyEmail", 54), textStartX, logoTop + 49f, paintText)
                            }
                        } else {
                            paintText.color = Color.parseColor("#475569")
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (cnpjFoneText.isNotBlank()) {
                                canvas.drawText(clipText(cnpjFoneText, 54), textStartX, logoTop + 27f, paintText)
                            }
                            if (companyEmail.isNotBlank()) {
                                canvas.drawText(clipText("Email: $companyEmail", 54), textStartX, logoTop + 38f, paintText)
                            }
                        }

                        // Document ID on the right of the curves (aligned to right)
                        paintText.textAlign = Paint.Align.RIGHT
                        paintText.color = Color.WHITE
                        paintText.textSize = 10f
                        paintText.isFakeBoldText = true
                        canvas.drawText("ORÇAMENTO", 550f, 26f, paintText)
                        
                        paintText.color = Color.parseColor("#E6FFFFFF")
                        paintText.textSize = 12f
                        paintText.isFakeBoldText = true
                        canvas.drawText("#${orcamento.numeroOrcamento}", 550f, 39f, paintText)
                        paintText.textAlign = Paint.Align.LEFT

                        paintLine.color = Color.parseColor("#E2E8F0")
                        paintLine.strokeWidth = 1f
                        canvas.drawLine(30f, 85f, 565f, 85f, paintLine)
                    }
                    "Modelo 3" -> {
                        // MODELO 3: CORPORATIVO DIAGONAL HEADER
                        val paintDiagSec = Paint().apply {
                            color = secondaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val paintDiagPrim = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }

                        // Left polygon (secondary / darker color crossing middle of page horizontally)
                        val pathLeft = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(395f, 0f)
                            lineTo(355f, 72f)
                            lineTo(0f, 72f)
                            close()
                        }
                        canvas.drawPath(pathLeft, paintDiagSec)

                        // Right polygon (primary)
                        val pathRight = Path().apply {
                            moveTo(395f, 0f)
                            lineTo(595f, 0f)
                            lineTo(595f, 72f)
                            lineTo(355f, 72f)
                            close()
                        }
                        canvas.drawPath(pathRight, paintDiagPrim)

                        // Company details
                        paintText.color = Color.WHITE
                        paintText.textSize = 13.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText(clipText(companyName.uppercase(), 30), 35f, 20f, paintText)

                        if (companySlogan.isNotBlank()) {
                            paintText.color = Color.parseColor("#E2E8F0")
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = true
                            canvas.drawText(clipText(companySlogan, 52), 35f, 32f, paintText)

                            paintText.color = Color.WHITE
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (cnpjFoneText.isNotBlank()) {
                                canvas.drawText(clipText(cnpjFoneText, 56), 35f, 45f, paintText)
                            }
                            if (companyEmail.isNotBlank()) {
                                canvas.drawText(clipText("Email: $companyEmail", 56), 35f, 57f, paintText)
                            }
                        } else {
                            paintText.color = Color.WHITE
                            paintText.textSize = 8f
                            paintText.isFakeBoldText = false
                            if (companyCnpj.isNotBlank()) canvas.drawText("CNPJ: $companyCnpj", 35f, 34f, paintText)
                            if (companyPhone.isNotBlank()) canvas.drawText("Fone: $companyPhone", 35f, 46f, paintText)
                            if (companyEmail.isNotBlank()) canvas.drawText("Email: $companyEmail", 35f, 58f, paintText)
                        }

                        // Document metadata aligned to the right
                        paintText.textAlign = Paint.Align.RIGHT
                        paintText.color = Color.WHITE
                        paintText.textSize = 10f
                        paintText.isFakeBoldText = true
                        canvas.drawText("ORÇAMENTO DE SERVIÇOS", 565f, 28f, paintText)
                        paintText.textSize = 13f
                        canvas.drawText("#${orcamento.numeroOrcamento}", 565f, 47f, paintText)
                        paintText.textAlign = Paint.Align.LEFT

                        // Ribbon bar
                        val pathRibbon = Path().apply {
                            moveTo(30f, 79f)
                            lineTo(565f, 79f)
                            lineTo(550f, 92f)
                            lineTo(30f, 92f)
                            close()
                        }
                        canvas.drawPath(pathRibbon, paintDiagSec)

                        paintText.color = Color.WHITE
                        paintText.textSize = 8f
                        paintText.isFakeBoldText = true
                        canvas.drawText("ORÇAMENTO DE SERVIÇOS", 40f, 88f, paintText)
                    }
                    else -> {
                        // MODELO 1: ONDAS MODERNAS HEADER (No orange, uses secondaryColor instead of gold/orange)
                        val paintSecLine = Paint().apply {
                            color = secondaryColor
                            isAntiAlias = true
                        }
                        canvas.drawRect(0f, 0f, 595f, 6f, paintPrimary)
                        canvas.drawRect(0f, 6f, 595f, 10f, paintSecLine)

                        val logoLeft = 35f
                        val logoTop = 25f
                        val logoSize = 40f
                        val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
                        
                        paintPrimary.style = Paint.Style.FILL
                        canvas.drawRoundRect(logoRect, 8f, 8f, paintPrimary)
                        
                        paintSecLine.style = Paint.Style.STROKE
                        paintSecLine.strokeWidth = 1.5f
                        canvas.drawRoundRect(logoRect, 8f, 8f, paintSecLine)
                        
                        val paintLogoInner = Paint().apply {
                            color = Color.WHITE
                            strokeWidth = 2f
                            isAntiAlias = true
                        }
                        canvas.drawLine(logoLeft + logoSize/2f, logoTop + 8f, logoLeft + logoSize/2f, logoTop + logoSize - 8f, paintLogoInner)
                        canvas.drawLine(logoLeft + 8f, logoTop + logoSize/2f, logoLeft + logoSize - 8f, logoTop + logoSize/2f, paintLogoInner)
                        canvas.drawLine(logoLeft + 12f, logoTop + 12f, logoLeft + logoSize - 12f, logoTop + logoSize - 12f, paintLogoInner)
                        canvas.drawLine(logoLeft + logoSize - 12f, logoTop + 12f, logoLeft + 12f, logoTop + logoSize - 12f, paintLogoInner)

                        val textStartX = logoLeft + logoSize + 12f
                        paintText.color = Color.parseColor("#1E293B")
                        paintText.textSize = 14.5f
                        paintText.isFakeBoldText = true
                        canvas.drawText(clipText(companyName.uppercase(), 30), textStartX, logoTop + 16f, paintText)
                        
                        if (companySlogan.isNotBlank()) {
                            paintText.color = secondaryColor
                            paintText.textSize = 8.5f
                            paintText.isFakeBoldText = true
                            canvas.drawText(clipText(companySlogan, 52), textStartX, logoTop + 29f, paintText)

                            paintText.color = Color.parseColor("#64748B")
                            paintText.textSize = 7.5f
                            paintText.isFakeBoldText = false
                            if (fullContactLine.isNotBlank()) {
                                canvas.drawText(clipText(fullContactLine, 70), textStartX, logoTop + 42f, paintText)
                            }
                        } else {
                            paintText.color = Color.parseColor("#64748B")
                            paintText.textSize = 7.5f
                            paintText.isFakeBoldText = false
                            if (fullContactLine.isNotBlank()) {
                                canvas.drawText(clipText(fullContactLine, 70), textStartX, logoTop + 31f, paintText)
                            }
                        }

                        paintText.textAlign = Paint.Align.RIGHT
                        paintText.color = primaryColor
                        paintText.textSize = 11f
                        paintText.isFakeBoldText = true
                        canvas.drawText("ORÇAMENTO", 565f, logoTop + 18f, paintText)
                        
                        paintText.color = Color.parseColor("#0F172A")
                        paintText.textSize = 13f
                        paintText.isFakeBoldText = true
                        canvas.drawText("#${orcamento.numeroOrcamento}", 565f, logoTop + 35f, paintText)
                        paintText.textAlign = Paint.Align.LEFT

                        paintLine.color = Color.parseColor("#E2E8F0")
                        paintLine.strokeWidth = 1f
                        canvas.drawLine(30f, 85f, 565f, 85f, paintLine)
                    }
                }
            } else {
                // TRADITIONAL HEADER
                canvas.drawRect(0f, 0f, 595f, 15f, paintPrimary)

                val headerRect = RectF(30f, 22f, 565f, 102f)
                canvas.drawRoundRect(headerRect, 8f, 8f, paintPrimary)

                paintText.color = Color.WHITE
                paintText.textSize = 13.5f
                paintText.isFakeBoldText = true
                canvas.drawText(clipText(companyName.uppercase(), 32), 45f, 44f, paintText)

                paintText.textAlign = Paint.Align.RIGHT
                paintText.textSize = 11f
                canvas.drawText("ORÇAMENTO #${orcamento.numeroOrcamento}", 550f, 44f, paintText)
                paintText.textAlign = Paint.Align.LEFT

                if (companySlogan.isNotBlank()) {
                    paintText.color = Color.parseColor("#E0F2FE")
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = true
                    canvas.drawText(clipText(companySlogan, 64), 45f, 58f, paintText)

                    paintText.color = Color.WHITE
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = false
                    if (cnpjFoneText.isNotBlank()) {
                        canvas.drawText(clipText(cnpjFoneText, 68), 45f, 75f, paintText)
                    }
                    if (companyEmail.isNotBlank()) {
                        canvas.drawText(clipText("Email: $companyEmail", 68), 45f, 89f, paintText)
                    }
                } else {
                    paintText.color = Color.WHITE
                    paintText.textSize = 8.5f
                    paintText.isFakeBoldText = false
                    if (cnpjFoneText.isNotBlank()) {
                        canvas.drawText(clipText(cnpjFoneText, 68), 45f, 65f, paintText)
                    }
                    if (companyEmail.isNotBlank()) {
                        canvas.drawText(clipText("Email: $companyEmail", 68), 45f, 80f, paintText)
                    }
                }
            }

            paintText.color = Color.parseColor("#263238")
            paintText.textSize = 10f
            paintText.isFakeBoldText = false
        }

        fun drawFooter() {
            if (isPremiumTimbrado) {
                when (letterheadModel) {
                    "Modelo 2" -> {
                        // MODELO 2: ARCO ELEGANTE FOOTER
                        val paintCurveAccent = Paint().apply {
                            color = accentColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val paintCurvePrimary = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }

                        val pathAccent = Path().apply {
                            moveTo(0f, 842f)
                            lineTo(0f, 810f)
                            cubicTo(100f, 825f, 250f, 800f, 350f, 825f)
                            cubicTo(450f, 835f, 520f, 815f, 595f, 830f)
                            lineTo(595f, 842f)
                            close()
                        }
                        canvas.drawPath(pathAccent, paintCurveAccent)

                        val pathPrimary = Path().apply {
                            moveTo(0f, 842f)
                            lineTo(0f, 820f)
                            cubicTo(120f, 835f, 240f, 815f, 350f, 835f)
                            lineTo(595f, 842f)
                            close()
                        }
                        canvas.drawPath(pathPrimary, paintCurvePrimary)

                        paintLine.color = Color.parseColor("#CBD5E1")
                        paintLine.strokeWidth = 0.8f
                        canvas.drawLine(30f, 788f, 565f, 788f, paintLine)
                    }
                    "Modelo 3" -> {
                        // MODELO 3: CORPORATIVO DIAGONAL FOOTER
                        val paintDiagSec = Paint().apply {
                            color = secondaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val pathFooter = Path().apply {
                            moveTo(0f, 842f)
                            lineTo(0f, 825f)
                            lineTo(120f, 825f)
                            lineTo(145f, 842f)
                            close()
                        }
                        canvas.drawPath(pathFooter, paintDiagSec)

                        val paintDiagPrim = Paint().apply {
                            color = primaryColor
                            isAntiAlias = true
                            style = Paint.Style.FILL
                        }
                        val pathFooterRight = Path().apply {
                            moveTo(595f, 842f)
                            lineTo(595f, 825f)
                            lineTo(475f, 825f)
                            lineTo(450f, 842f)
                            close()
                        }
                        canvas.drawPath(pathFooterRight, paintDiagPrim)

                        paintLine.color = Color.parseColor("#E2E8F0")
                        paintLine.strokeWidth = 1f
                        canvas.drawLine(30f, 795f, 565f, 795f, paintLine)
                    }
                    else -> {
                        // MODELO 1: ONDAS MODERNAS FOOTER
                        val paintGold = Paint().apply {
                            color = secondaryColor
                            strokeWidth = 0.8f
                            isAntiAlias = true
                        }
                        paintLine.color = primaryColor
                        paintLine.strokeWidth = 1.2f
                        canvas.drawLine(30f, 788f, 565f, 788f, paintLine)
                        canvas.drawLine(30f, 791f, 565f, 791f, paintGold)
                    }
                }
            } else {
                paintLine.color = primaryColor
                paintLine.strokeWidth = 1f
                canvas.drawLine(30f, 790f, 565f, 790f, paintLine)
            }
            paintLine.color = Color.parseColor("#E4E4E7")

            paintText.textSize = 8f
            paintText.color = Color.parseColor("#71717A")
            canvas.drawText("Gerado automaticamente pelo aplicativo Brizza", 30f, 805f, paintText)
            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(orcamento.dataCriacao))
            canvas.drawText("Data de Emissão: $dateStr • Validade: ${orcamento.validadeDias} dias", 30f, 818f, paintText)
            canvas.drawText("Página $pageNum", 520f, 805f, paintText)
            
            paintText.color = Color.parseColor("#263238")
            paintText.textSize = 10f
            paintText.isFakeBoldText = false
        }

        drawHeader()
        drawFooter()

        var y = 120f

        fun checkAndCreateNewPage(neededHeight: Float) {
            if (y + neededHeight > 770f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawHeader()
                drawFooter()
                y = 120f
            }
        }

        fun drawSectionTitle(title: String) {
            checkAndCreateNewPage(35f)
            val rect = RectF(30f, y, 565f, y + 20f)
            canvas.drawRoundRect(rect, 4f, 4f, paintAccent)

            paintText.color = secondaryColor
            paintText.isFakeBoldText = true
            paintText.textSize = 10f
            canvas.drawText(title.uppercase(), 40f, y + 14f, paintText)

            paintText.color = Color.parseColor("#263238")
            paintText.isFakeBoldText = false
            y += 28f
        }

        // Parse items beforehand
        val itemsList = if (orcamento.itensSerialized.isBlank()) {
            emptyList()
        } else {
            orcamento.itensSerialized.split("|").mapNotNull {
                val parts = it.split(";")
                if (parts.size == 3) {
                    val desc = parts[0]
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

        // Draw elegant Client details Card
        fun drawClientCard() {
            checkAndCreateNewPage(110f)
            val rect = RectF(30f, y, 565f, y + 80f)
            
            if (isPremiumTimbrado) {
                val cardPaint = Paint().apply {
                    color = Color.parseColor("#F8FAFC")
                    isAntiAlias = true
                }
                canvas.drawRect(rect, cardPaint)
                
                // Left thick accent bar
                val accentBar = RectF(30f, y, 35f, y + 80f)
                canvas.drawRect(accentBar, paintPrimary)
                
                // Thin golden boundary
                val paintGold = Paint().apply {
                    color = secondaryColor
                    style = Paint.Style.STROKE
                    strokeWidth = 0.5f
                    isAntiAlias = true
                }
                canvas.drawRect(rect, paintGold)

                paintText.color = Color.parseColor("#1E3A8A")
                paintText.isFakeBoldText = true
                paintText.textSize = 10f
                canvas.drawText("DESTINATÁRIO (DADOS DO CLIENTE)", 45f, y + 20f, paintText)
            } else {
                val cardPaint = Paint().apply {
                    color = Color.parseColor("#F8FAFC")
                    isAntiAlias = true
                }
                val borderPaint = Paint().apply {
                    color = Color.parseColor("#E2E8F0")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                    isAntiAlias = true
                }
                canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

                paintText.color = secondaryColor
                paintText.isFakeBoldText = true
                paintText.textSize = 10f
                canvas.drawText("DADOS DO CLIENTE", 45f, y + 20f, paintText)
            }

            paintText.color = Color.parseColor("#1E293B")
            paintText.isFakeBoldText = false
            paintText.textSize = 9.5f
            
            // Draw "Cliente: " in normal, and "cliente.nome" in bold!
            canvas.drawText("Cliente: ", 45f, y + 38f, paintText)
            val labelWidth = paintText.measureText("Cliente: ")
            paintText.isFakeBoldText = true
            canvas.drawText(cliente.nome, 45f + labelWidth, y + 38f, paintText)
            paintText.isFakeBoldText = false
            
            val docStr = if (cliente.documento.isBlank()) "Não Informado" else cliente.documento
            canvas.drawText("CPF/CNPJ: $docStr", 300f, y + 38f, paintText)
            
            canvas.drawText("Telefone: ${cliente.telefone.ifBlank { "-" }}", 45f, y + 54f, paintText)
            canvas.drawText("E-mail: ${cliente.email.ifBlank { "-" }}", 300f, y + 54f, paintText)
            
            canvas.drawText("Endereço: ${cliente.endereco.ifBlank { "-" }}", 45f, y + 70f, paintText)
            
            y += 95f
        }

        // Draw elegant Equipment details Card
        fun drawEquipmentCard() {
            if (equipamento == null && ambiente == null) return
            checkAndCreateNewPage(100f)
            val rect = RectF(30f, y, 565f, y + 75f)
            
            if (isPremiumTimbrado) {
                val cardPaint = Paint().apply {
                    color = Color.parseColor("#F8FAFC")
                    isAntiAlias = true
                }
                canvas.drawRect(rect, cardPaint)
                
                // Left thick accent bar
                val accentBar = RectF(30f, y, 35f, y + 75f)
                val paintGold = Paint().apply {
                    color = secondaryColor
                    isAntiAlias = true
                }
                canvas.drawRect(accentBar, paintGold)
                
                // Thin Slate boundary
                val paintSlate = Paint().apply {
                    color = Color.parseColor("#E2E8F0")
                    style = Paint.Style.STROKE
                    strokeWidth = 0.5f
                    isAntiAlias = true
                }
                canvas.drawRect(rect, paintSlate)

                paintText.color = Color.parseColor("#1E3A8A")
                paintText.isFakeBoldText = true
                paintText.textSize = 10f
                canvas.drawText("EQUIPAMENTO E AMBIENTE", 45f, y + 20f, paintText)
            } else {
                val cardPaint = Paint().apply {
                    color = Color.parseColor("#F8FAFC")
                    isAntiAlias = true
                }
                val borderPaint = Paint().apply {
                    color = Color.parseColor("#E2E8F0")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                    isAntiAlias = true
                }
                canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

                paintText.color = secondaryColor
                paintText.isFakeBoldText = true
                paintText.textSize = 10f
                canvas.drawText("EQUIPAMENTO RELACIONADO", 45f, y + 20f, paintText)
            }

            paintText.color = Color.parseColor("#1E293B")
            paintText.isFakeBoldText = false
            paintText.textSize = 9.5f

            val tagStr = equipamento?.tag?.takeIf { it.isNotBlank() } ?: "-"
            val marcaModeloStr = listOfNotNull(
                equipamento?.marca?.takeIf { it.isNotBlank() },
                equipamento?.modelo?.takeIf { it.isNotBlank() }
            ).joinToString(" / ").ifBlank { "-" }
            val capStr = equipamento?.capacidadeBtu?.takeIf { it > 0 }?.let { "$it BTU/h" } ?: "-"
            val fluidoStr = equipamento?.fluidoRefrigerante?.takeIf { it.isNotBlank() } ?: "-"
            val ambientName = ambiente?.nome?.takeIf { it.isNotBlank() } ?: "-"

            // Draw "TAG: " in normal, tag in bold
            canvas.drawText("TAG: ", 45f, y + 38f, paintText)
            val tagLabelWidth = paintText.measureText("TAG: ")
            paintText.isFakeBoldText = true
            canvas.drawText(tagStr, 45f + tagLabelWidth, y + 38f, paintText)
            paintText.isFakeBoldText = false
            
            // Draw "Marca/Modelo: " in normal, value in bold
            canvas.drawText("Marca/Modelo: ", 300f, y + 38f, paintText)
            val brandLabelWidth = paintText.measureText("Marca/Modelo: ")
            paintText.isFakeBoldText = true
            canvas.drawText(marcaModeloStr, 300f + brandLabelWidth, y + 38f, paintText)
            paintText.isFakeBoldText = false
            
            canvas.drawText("Capacidade: $capStr", 45f, y + 52f, paintText)
            canvas.drawText("Fluido Refrigerante: $fluidoStr", 300f, y + 52f, paintText)
            
            // Draw "Ambiente: " in normal, and environment name in bold!
            canvas.drawText("Ambiente: ", 45f, y + 66f, paintText)
            val ambientLabelWidth = paintText.measureText("Ambiente: ")
            paintText.isFakeBoldText = true
            canvas.drawText(ambientName, 45f + ambientLabelWidth, y + 66f, paintText)
            paintText.isFakeBoldText = false
            
            y += 90f
        }

        // Section drawings
        drawClientCard()
        drawEquipmentCard()

        // Modern separate table for items with zebra striping and subtotals
        fun drawTable(title: String, items: List<Triple<String, Int, Double>>, subtotal: Double) {
            if (items.isEmpty()) return
            
            // Section Header
            drawSectionTitle(title)
            
            // Draw Table Header
            checkAndCreateNewPage(30f)
            val headerRect = RectF(30f, y, 565f, y + 20f)
            val headerPaint = Paint().apply {
                color = primaryColor
                isAntiAlias = true
            }
            canvas.drawRoundRect(headerRect, 4f, 4f, headerPaint)
            
            paintText.color = Color.WHITE
            paintText.isFakeBoldText = true
            paintText.textSize = 9.5f
            canvas.drawText("Descrição do Item", 40f, y + 13f, paintText)
            canvas.drawText("Qtd", 380f, y + 13f, paintText)
            canvas.drawText("Unitário", 430f, y + 13f, paintText)
            canvas.drawText("Total", 500f, y + 13f, paintText)
            
            y += 24f
            
            // Draw Items Rows
            val rowPaintEven = Paint().apply {
                color = Color.parseColor("#F8FAFC")
                isAntiAlias = true
            }
            val rowPaintOdd = Paint().apply {
                color = Color.WHITE
                isAntiAlias = true
            }
            val rowBorderPaint = Paint().apply {
                color = Color.parseColor("#F1F5F9")
                style = Paint.Style.STROKE
                strokeWidth = 0.5f
                isAntiAlias = true
            }
            
            paintText.color = Color.parseColor("#1E293B")
            paintText.isFakeBoldText = false
            paintText.textSize = 9f
            
            items.forEachIndexed { index, item ->
                checkAndCreateNewPage(24f)
                val rectRow = RectF(30f, y, 565f, y + 20f)
                canvas.drawRect(rectRow, if (index % 2 == 0) rowPaintEven else rowPaintOdd)
                canvas.drawRect(rectRow, rowBorderPaint)
                
                val cleanName = when {
                    item.first.contains("[Srv]") -> item.first.substringAfter("[Srv] ").trim()
                    item.first.contains("[Pç]") -> item.first.substringAfter("[Pç] ").trim()
                    else -> item.first
                }
                val totalItem = item.second * item.third
                
                // Truncate description if too long
                var displayDesc = cleanName
                if (paintText.measureText(displayDesc) > 320f) {
                    var length = displayDesc.length
                    while (length > 0 && paintText.measureText(displayDesc.take(length) + "...") > 320f) {
                        length--
                    }
                    displayDesc = displayDesc.take(length) + "..."
                }
                
                canvas.drawText(displayDesc, 40f, y + 13f, paintText)
                canvas.drawText(item.second.toString(), 385f, y + 13f, paintText)
                canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", item.third), 430f, y + 13f, paintText)
                canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", totalItem), 500f, y + 13f, paintText)
                
                y += 20f
            }
            
            // Draw Subtotal for this Table
            checkAndCreateNewPage(25f)
            y += 5f
            paintText.color = secondaryColor
            paintText.isFakeBoldText = true
            paintText.textSize = 9.5f
            canvas.drawText("Subtotal da Categoria:", 300f, y + 12f, paintText)
            canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", subtotal), 500f, y + 12f, paintText)
            y += 25f
        }

        if (itemsList.isEmpty()) {
            drawSectionTitle("Itens do Orçamento")
            canvas.drawText("Nenhum serviço ou peça adicionado a este orçamento.", 40f, y, paintText)
            y += 22f
        } else {
            drawTable("Serviços de Mão de Obra", servicos, subtotalServicos)
            drawTable("Peças e Materiais Aplicados", pecas, subtotalPecas)
            drawTable("Outros Serviços e Taxas", outros, subtotalOutros)
        }

        // Beautiful summary of values
        fun drawSummaryCard() {
            checkAndCreateNewPage(110f)
            val cardHeight = 90f
            val rect = RectF(30f, y, 565f, y + cardHeight)
            val bgPaint = Paint().apply {
                color = Color.parseColor("#F8FAFC")
                isAntiAlias = true
            }
            val borderPaint = Paint().apply {
                color = if (isPremiumTimbrado) secondaryColor else primaryColor
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
                isAntiAlias = true
            }
            canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
            
            paintText.color = if (isPremiumTimbrado) Color.parseColor("#1E3A8A") else secondaryColor
            paintText.isFakeBoldText = true
            paintText.textSize = 10f
            canvas.drawText("RESUMO FINANCEIRO DO ORÇAMENTO", 45f, y + 18f, paintText)
            
            paintText.color = Color.parseColor("#334155")
            paintText.isFakeBoldText = false
            paintText.textSize = 9f
            
            canvas.drawText("Subtotal de Serviços:", 45f, y + 34f, paintText)
            canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", subtotalServicos), 160f, y + 34f, paintText)
            
            canvas.drawText("Subtotal de Peças:", 280f, y + 34f, paintText)
            canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", subtotalPecas), 400f, y + 34f, paintText)
            
            if (subtotalOutros > 0.0) {
                canvas.drawText("Outros Itens:", 45f, y + 48f, paintText)
                canvas.drawText(String.format(Locale.getDefault(), "R$ %.2f", subtotalOutros), 160f, y + 48f, paintText)
            }
            
            canvas.drawText("Desconto Aplicado:", 280f, y + 48f, paintText)
            val discountVal = if (orcamento.desconto > 0.0) {
                String.format(Locale.getDefault(), "- R$ %.2f", orcamento.desconto)
            } else {
                "R$ 0,00"
            }
            canvas.drawText(discountVal, 400f, y + 48f, paintText)
            
            val highlightY = y + 64f
            val finalRect = RectF(30f, highlightY, 565f, rect.bottom)
            val finalBgPaint = Paint().apply {
                color = if (isPremiumTimbrado) secondaryColor else primaryColor
                isAntiAlias = true
            }
            
            // Draw the rounded highlight box first to perfectly match bottom rounded corners of the card
            canvas.drawRoundRect(finalRect, 8f, 8f, finalBgPaint)
            
            // Draw a flat rectangle over the top part of finalRect to make the top corners square/flat
            val topHalfRect = RectF(30f, highlightY, 565f, highlightY + 10f)
            canvas.drawRect(topHalfRect, finalBgPaint)
            
            // Draw the card outline border LAST so it sits perfectly on top of the highlight box and has perfect rounded corners
            canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
            
            paintText.color = Color.WHITE
            paintText.isFakeBoldText = true
            paintText.textSize = 10f
            
            // Draw label aligned to the left
            canvas.drawText("VALOR TOTAL DO ORÇAMENTO:", 45f, highlightY + 16f, paintText)
            
            // Draw value aligned to the right
            paintText.textAlign = Paint.Align.RIGHT
            val valueText = String.format(Locale.getDefault(), "R$ %.2f", orcamento.valorTotal)
            canvas.drawText(valueText, 550f, highlightY + 16f, paintText)
            paintText.textAlign = Paint.Align.LEFT
            
            y += cardHeight
        }

        drawSummaryCard()

        // Observations (All)
        val visibleObs = OrcamentoAvulsoHelper.getVisibleObservacoes(orcamento)
        if (visibleObs.isNotBlank()) {
            drawSectionTitle("Observações e Recomendações")
            y = drawWrappedText(canvas, visibleObs, 40f, y, 480f, paintText)
            y += 28f
        }

        // Signatures Section
        checkAndCreateNewPage(100f)
        y += 30f
        canvas.drawLine(50f, y, 240f, y, paintLine)
        canvas.drawLine(320f, y, 510f, y, paintLine)
        y += 14f
        paintText.textSize = 8f
        paintText.color = Color.parseColor("#4B5563")
        canvas.drawText("Assinatura do Técnico", 95f, y, paintText)
        canvas.drawText("Assinatura do Cliente", 365f, y, paintText)

        pdfDocument.finishPage(page)

        val outputFile = File(
            context.cacheDir,
            OrcamentoPdfGenerator.buildOrcamentoPdfFileName(cliente.nome, orcamento.numeroOrcamento)
        )
        try {
            val fos = FileOutputStream(outputFile)
            pdfDocument.writeTo(fos)
            pdfDocument.close()
            fos.close()
            return outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }
}
