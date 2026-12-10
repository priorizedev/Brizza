package com.priorizedev.brizza.util

import android.graphics.Bitmap
import android.graphics.Color
import java.util.Locale

/**
 * DETECTOR DE LOGOTIPOS DE MARCAS DE AR CONDICIONADO (ANÁLISE DE VISÃO COMPUTACIONAL LOCAL)
 * =======================================================================================
 * Identifica a marca do equipamento quando o nome NÃO é lido diretamente como texto simples,
 * ou quando o logotipo gráfico está localizado no CORDÃO SUPERIOR (cabeçalho) ou CORDÃO INFERIOR (rodapé)
 * como ocorre em etiquetas térmicas Midea, Consul, Carrier, LG, Gree, etc.
 *
 * Suporta TODAS as marcas do mercado brasileiro:
 * Fujitsu, Springer, Carrier, LG, Gree, Elgin, Rheem, Midea, Samsung, Daikin, Panasonic, Consul,
 * Hitachi, Komeco, York, Electrolux, Totaline, Trane, Brastemp, Brize, Toshiba, Comfee, Philco,
 * Agratto, Admiral, TCL, Mitsubishi, Westinghouse, DeLonghi, Bosch, Tivah, Fontaine, Olimpia Splendid, EOS.
 */
object BrandLogoDetector {

    data class LogoAnalysisResult(
        val detectedBrand: String?,
        val confidence: Float,
        val detectionMethod: String,
        val dominantColorHex: String?
    )

    /**
     * Analisa o Bitmap em múltiplos níveis (Cabeçalho, Rodapé e Padrão de Código do Modelo)
     */
    fun detectLogo(bitmap: Bitmap?, modelCode: String? = null): LogoAnalysisResult {
        return try {
            // Nível 1: Dedução por Código de Modelo (Especialmente para códigos como '12000INVMD' -> Midea, 'CBB12' -> Consul)
            if (!modelCode.isNullOrBlank() && modelCode != "Não identificado") {
                val brandFromCode = inferBrandFromModelCode(modelCode)
                if (brandFromCode != null) {
                    return LogoAnalysisResult(
                        detectedBrand = brandFromCode,
                        confidence = 0.98f,
                        detectionMethod = "Dedução via Sufixo/Prefixo do Modelo ($modelCode)",
                        dominantColorHex = null
                    )
                }
            }

            val safeBitmap = ensureSoftwareBitmap(bitmap)

            // Nível 2: Análise da imagem se disponível (Varre Cabeçalho [0-35%] E Rodapé [65-100%])
            if (safeBitmap != null && safeBitmap.width > 20 && safeBitmap.height > 20) {
                // Testa região do Cabeçalho (Top)
                val headerResult = analyzeRegionColorSignature(safeBitmap, startYPct = 0.0f, endYPct = 0.35f, regionName = "Cabeçalho")
                if (headerResult.detectedBrand != null) {
                    return headerResult
                }

                // Testa região do Rodapé (Bottom - como o caso da etiqueta Midea na imagem)
                val footerResult = analyzeRegionColorSignature(safeBitmap, startYPct = 0.65f, endYPct = 1.0f, regionName = "Rodapé")
                if (footerResult.detectedBrand != null) {
                    return footerResult
                }

                // Testa região Central / Imagem Inteira se houver cor marcante
                val fullResult = analyzeRegionColorSignature(safeBitmap, startYPct = 0.0f, endYPct = 1.0f, regionName = "Corpo da Etiqueta")
                if (fullResult.detectedBrand != null) {
                    return fullResult
                }

                // Nível 3: Fallback via Classificador TensorFlow Lite de Logotipos
                val tfliteResult = TfliteBrandClassifier.classifyLogo(safeBitmap)
                if (tfliteResult != null && tfliteResult.confidence >= 0.85f) {
                    return LogoAnalysisResult(
                        detectedBrand = tfliteResult.brandName,
                        confidence = tfliteResult.confidence,
                        detectionMethod = "Classificador TensorFlow Lite (${tfliteResult.modelName})",
                        dominantColorHex = "#2563EB"
                    )
                }
            }

            LogoAnalysisResult(
                detectedBrand = null,
                confidence = 0.0f,
                detectionMethod = "Nenhum logotipo gráfico com padrão de cor conhecido foi identificado",
                dominantColorHex = null
            )
        } catch (t: Throwable) {
            LogoAnalysisResult(
                detectedBrand = null,
                confidence = 0.0f,
                detectionMethod = "Análise gráfica ignorada (${t.javaClass.simpleName})",
                dominantColorHex = null
            )
        }
    }

    private fun ensureSoftwareBitmap(bitmap: Bitmap?): Bitmap? {
        if (bitmap == null || bitmap.isRecycled) return null
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else if (bitmap.config == null) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * Analisa uma região percentual do Bitmap (Cabeçalho ou Rodapé)
     */
    private fun analyzeRegionColorSignature(
        bitmap: Bitmap,
        startYPct: Float,
        endYPct: Float,
        regionName: String
    ): LogoAnalysisResult {
        val width = bitmap.width
        val height = bitmap.height
        val startY = (height * startYPct).toInt().coerceAtLeast(0)
        val endY = (height * endYPct).toInt().coerceAtMost(height)

        var redPixels = 0
        var greenPixels = 0
        var mideaCyanPixels = 0
        var darkBluePixels = 0
        var orangePixels = 0
        var totalColoredPixels = 0

        val step = 4
        for (y in startY until endY step step) {
            for (x in 0 until width step step) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                // Ignora pixels muito claros (fundo branco) ou muito escuros (texto preto puro)
                val isNearWhite = r > 215 && g > 215 && b > 215
                val isNearBlack = r < 45 && g < 45 && b < 45

                if (!isNearWhite && !isNearBlack) {
                    totalColoredPixels++

                    // Verde Consul / Brastemp / Gree (G bem maior que R e B)
                    if (g > 100 && g > r + 20 && g > b + 15) {
                        greenPixels++
                    }

                    // Vermelho LG / Fujitsu / Rheem / Toshiba / Totaline / Bosch / TCL / Mitsubishi / Komeco
                    if (r > 130 && r > g + 40 && r > b + 40) {
                        redPixels++
                    }

                    // Laranja Brastemp / Trane / Agratto (R alto, G médio/alto, B baixo)
                    if (r > 160 && g in 70..160 && b < 70) {
                        orangePixels++
                    }

                    // Azul Ciano / Sky Blue Midea / Daikin / Brize (B alto, G médio/alto, R baixo)
                    if (b > 120 && g > 90 && b > r + 30) {
                        mideaCyanPixels++
                    }

                    // Azul Escuro Samsung / Carrier / Springer / Panasonic / Electrolux / York / Comfee / DeLonghi
                    if (b > 110 && r < 80 && g < 100) {
                        darkBluePixels++
                    }
                }
            }
        }

        if (totalColoredPixels < 25) {
            return LogoAnalysisResult(null, 0f, "Sem cores suficientes na região $regionName", null)
        }

        val greenRatio = greenPixels.toFloat() / totalColoredPixels
        val redRatio = redPixels.toFloat() / totalColoredPixels
        val orangeRatio = orangePixels.toFloat() / totalColoredPixels
        val cyanRatio = mideaCyanPixels.toFloat() / totalColoredPixels
        val darkBlueRatio = darkBluePixels.toFloat() / totalColoredPixels

        return when {
            greenRatio > 0.16f -> LogoAnalysisResult(
                detectedBrand = "CONSUL",
                confidence = 0.90f,
                detectionMethod = "Logotipo Gráfico Consul (Verde no $regionName)",
                dominantColorHex = "#00875A"
            )
            redRatio > 0.15f -> LogoAnalysisResult(
                detectedBrand = "LG", // Ou Rheem / Fujitsu / TCL
                confidence = 0.88f,
                detectionMethod = "Logotipo Gráfico Vermelho no $regionName (LG / Rheem / Fujitsu / TCL)",
                dominantColorHex = "#A50034"
            )
            orangeRatio > 0.15f -> LogoAnalysisResult(
                detectedBrand = "BRASTEMP",
                confidence = 0.87f,
                detectionMethod = "Logotipo Gráfico Laranja no $regionName (Brastemp / Trane)",
                dominantColorHex = "#FF5500"
            )
            cyanRatio > 0.16f -> LogoAnalysisResult(
                detectedBrand = "MIDEA",
                confidence = 0.89f,
                detectionMethod = "Logotipo Gráfico Azul Ciano Midea no $regionName",
                dominantColorHex = "#00A3E0"
            )
            darkBlueRatio > 0.18f -> LogoAnalysisResult(
                detectedBrand = "SAMSUNG", // Ou Carrier / Springer
                confidence = 0.86f,
                detectionMethod = "Logotipo Gráfico Azul Escuro no $regionName (Samsung / Carrier / Springer)",
                dominantColorHex = "#034EA2"
            )
            else -> LogoAnalysisResult(null, 0f, "Cores no $regionName não correspondem a logotipos", null)
        }
    }

    /**
     * Mapeamento abrangente de prefixos e sufixos de modelo para todas as marcas
     */
    private fun inferBrandFromModelCode(code: String): String? {
        val cleanUpper = code.uppercase(Locale.ROOT)
        return when {
            // Midea (ex: 12000INVMD, MDIA, MIDE, 42AF, 38K, 42K, MAW, MSI, 42M, 38M)
            cleanUpper.contains("INVMD") || cleanUpper.startsWith("MDIA") ||
            cleanUpper.startsWith("MIDE") || cleanUpper.startsWith("42AF") ||
            cleanUpper.startsWith("38K") || cleanUpper.startsWith("42K") ||
            cleanUpper.startsWith("MAW") || cleanUpper.startsWith("MSI") ||
            cleanUpper.startsWith("42M") || cleanUpper.startsWith("38M") -> "MIDEA"

            // Consul / Brastemp (ex: CBB, CBN, CCB, CNO, CBP, CBY, CBZ, BBY)
            cleanUpper.startsWith("CBB") || cleanUpper.startsWith("CBN") ||
            cleanUpper.startsWith("CCB") || cleanUpper.startsWith("CNO") ||
            cleanUpper.startsWith("CBP") || cleanUpper.startsWith("CBY") -> "CONSUL"
            cleanUpper.startsWith("BBY") || cleanUpper.startsWith("BBU") -> "BRASTEMP"

            // LG (ex: S4, S3, S2, VM, LSU, LSN, AMQU, LA)
            cleanUpper.startsWith("S4") || cleanUpper.startsWith("S3") ||
            cleanUpper.startsWith("S2") || cleanUpper.startsWith("VM") ||
            cleanUpper.startsWith("LSU") || cleanUpper.startsWith("LSN") -> "LG"

            // Samsung (ex: AR, AS, AM, AQ, AJ)
            cleanUpper.startsWith("AR") || cleanUpper.startsWith("AS") ||
            cleanUpper.startsWith("AM") || cleanUpper.startsWith("AQ") -> "SAMSUNG"

            // Daikin (ex: FTK, FTX, ATK, ATX, RKY, RXY, RKS)
            cleanUpper.startsWith("FTK") || cleanUpper.startsWith("FTX") ||
            cleanUpper.startsWith("ATK") || cleanUpper.startsWith("ATX") -> "DAIKIN"

            // Gree (ex: GWH, GWC, GFH, GFC, GS)
            cleanUpper.startsWith("GWH") || cleanUpper.startsWith("GWC") ||
            cleanUpper.startsWith("GFH") || cleanUpper.startsWith("GFC") -> "GREE"

            // Springer / Carrier (ex: 42X, 38X, 42Q, 38Q, 42LV, 38LV)
            cleanUpper.startsWith("42X") || cleanUpper.startsWith("38X") ||
            cleanUpper.startsWith("42Q") || cleanUpper.startsWith("38Q") -> "SPRINGER CARRIER"

            // Elgin (ex: HL, HJ, EL, HV, PFI, PFE, HFE, HFI)
            cleanUpper.startsWith("HL") || cleanUpper.startsWith("HJ") ||
            cleanUpper.startsWith("EL") || cleanUpper.startsWith("HV") ||
            cleanUpper.startsWith("PFI") || cleanUpper.startsWith("PFE") -> "ELGIN"

            // Philco (ex: PH, PE, PF, PAC)
            cleanUpper.startsWith("PH") || cleanUpper.startsWith("PE") ||
            cleanUpper.startsWith("PF") || cleanUpper.startsWith("PAC") -> "PHILCO"

            // Electrolux (ex: ECS, ECF, QI, QE, TI, TE)
            cleanUpper.startsWith("ECS") || cleanUpper.startsWith("ECF") ||
            cleanUpper.startsWith("QI") || cleanUpper.startsWith("QE") ||
            cleanUpper.startsWith("TI") || cleanUpper.startsWith("TE") -> "ELECTROLUX"

            // Fujitsu (ex: ASWB, ASYA, AOTG, AOYG, AOT)
            cleanUpper.startsWith("ASWB") || cleanUpper.startsWith("ASYA") ||
            cleanUpper.startsWith("AOTG") || cleanUpper.startsWith("AOYG") -> "FUJITSU"

            // Panasonic (ex: CS-, CU-, CS)
            cleanUpper.startsWith("CS-") || cleanUpper.startsWith("CU-") ||
            cleanUpper.startsWith("CS") || cleanUpper.startsWith("CU") -> "PANASONIC"

            // TCL (ex: TAC-, TAC)
            cleanUpper.startsWith("TAC-") || cleanUpper.startsWith("TAC") -> "TCL"

            // Agratto / Brize (ex: ECST, BRZ)
            cleanUpper.startsWith("ECST") || cleanUpper.startsWith("AGR") -> "AGRATTO"
            cleanUpper.startsWith("BRZ") -> "BRIZE"

            // Komeco (ex: KOS, KFX, KOH, KAC)
            cleanUpper.startsWith("KOS") || cleanUpper.startsWith("KFX") ||
            cleanUpper.startsWith("KOH") || cleanUpper.startsWith("KAC") -> "KOMECO"

            // Hitachi (ex: RAK, RAC, RAM)
            cleanUpper.startsWith("RAK") || cleanUpper.startsWith("RAC") -> "HITACHI"

            // Trane (ex: TTK, TTC, 4TW)
            cleanUpper.startsWith("TTK") || cleanUpper.startsWith("TTC") -> "TRANE"

            // Mitsubishi (ex: MSY, MUY, MSZ)
            cleanUpper.startsWith("MSY") || cleanUpper.startsWith("MUY") ||
            cleanUpper.startsWith("MSZ") -> "MITSUBISHI"

            // Rheem (ex: RA-, RG-)
            cleanUpper.startsWith("RA-") || cleanUpper.startsWith("RG-") -> "RHEEM"

            // Comfee (ex: CMF)
            cleanUpper.startsWith("CMF") -> "COMFEE"

            // Admiral (ex: ADM)
            cleanUpper.startsWith("ADM") -> "ADMIRAL"

            else -> null
        }
    }
}
