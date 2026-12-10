package com.priorizedev.brizza.util

import android.graphics.Bitmap
import java.util.Locale

// Estrutura de dados com as especificações extraídas da etiqueta do Ar-Condicionado
data class AcLabelData(
    val marca: String,
    val modelo: String,
    val capacidadeBtu: String,
    val fluidoRefrigerante: String,
    val voltagem: String,
    val correnteAmperagem: String,
    val numeroSerie: String,
    val rawText: String,
    val matchedRules: List<String>
)

/**
 * MOTOR DE REGRAS E EXPRESSÕES REGULARES (REGEX ENGINE INTELIGENTE SEM IA)
 * ====================================================================
 * Processa o texto bruto retornado pelo ML Kit OCR localmente no dispositivo.
 */
object AcLabelParser {

    // Dicionário Completo de Marcas e seus Aliases (com todas as marcas e variações de OCR)
    private val BRAND_ALIASES = mapOf(
        "MIDEA" to listOf("MIDEA", "MDIA", "MIDIA", "MEDIA", "MIDE", "MIDEA CARRIER", "CARRIER MIDEA", "MIDEA DO BRASIL", "INVMD"),
        "CONSUL" to listOf("CONSUL", "CNSL", "BRASTEMP CONSUL", "BRASTEMP/CONSUL", "CONSUL S.A."),
        "LG" to listOf("LG", "LG DUAL", "DUAL INVERTER", "LG ELECTRONICS", "LG DO BRASIL"),
        "FUJITSU" to listOf("FUJITSU", "GENERAL", "FUJITSU GENERAL", "GENERAL ELECTRIC"),
        "CARRIER" to listOf("CARRIER", "CARRIER BRASIL", "MIDEA CARRIER", "CARRIER MIDEA"),
        "SPRINGER" to listOf("SPRINGER", "SPRINGER CARRIER", "SPRINGER/CARRIER"),
        "GREE" to listOf("GREE", "GREE ELECTRIC", "GREE DO BRASIL"),
        "ELGIN" to listOf("ELGIN", "ELGIN S.A."),
        "RHEEM" to listOf("RHEEM", "RHEEM DO BRASIL", "RHEEM MANUFACTURING"),
        "SAMSUNG" to listOf("SAMSUNG", "WIND-FREE", "WINDFREE", "SAMSUNG ELECTRONICS"),
        "DAIKIN" to listOf("DAIKIN", "DAIKIN INDUSTRIES", "DAIKIN MCQUAY"),
        "PANASONIC" to listOf("PANASONIC", "PANASONIC DO BRASIL"),
        "HITACHI" to listOf("HITACHI", "HITACHI-JOHNSON", "JOHNSON CONTROLS"),
        "KOMECO" to listOf("KOMECO", "KOMPRA"),
        "YORK" to listOf("YORK", "YORK INTERNATIONAL"),
        "ELECTROLUX" to listOf("ELECTROLUX", "ELECTRO LUX", "ELECTROLUX DO BRASIL"),
        "TOTALINE" to listOf("TOTALINE"),
        "TRANE" to listOf("TRANE", "TRANE TECHNOLOGIES"),
        "BRASTEMP" to listOf("BRASTEMP", "BRASTEMP CONSUL"),
        "BRIZE" to listOf("BRIZE", "BRIZE AIR"),
        "TOSHIBA" to listOf("TOSHIBA", "CARRIER TOSHIBA"),
        "COMFEE" to listOf("COMFEE", "COMFEE MIDEA"),
        "PHILCO" to listOf("PHILCO", "PHILCO ELETRONICOS"),
        "AGRATTO" to listOf("AGRATTO", "AGATTO", "AGATTO-K", "AGRATTO VENTISOL"),
        "ADMIRAL" to listOf("ADMIRAL"),
        "TCL" to listOf("TCL", "TCL AIR CONDITIONER", "SEMP TCL"),
        "MITSUBISHI" to listOf("MITSUBISHI", "MITSUBISHI ELECTRIC", "MITSUBISHI HEAVY"),
        "WESTINGHOUSE" to listOf("WESTINGHOUSE"),
        "DELONGHI" to listOf("DELONGHI", "DE'LONGHI", "DE LONGHI"),
        "BOSCH" to listOf("BOSCH", "ROBERT BOSCH"),
        "TIVAH" to listOf("TIVAH"),
        "FONTAINE" to listOf("FONTAINE"),
        "OLIMPIA SPLENDID" to listOf("OLIMPIA", "SPLENDID", "OLIMPIA SPLENDID"),
        "EOS" to listOf("EOS", "FRIGELAR"),
        "VENTISOL" to listOf("VENTISOL"),
        "BRITÂNIA" to listOf("BRITANIA", "BRITÂNIA"),
        "LEFORT" to listOf("LEFORT")
    )

    // Prefixos e sufixos de modelo avançados que identificam diretamente a fabricante
    private val MODEL_PREFIX_TO_BRAND = listOf(
        Regex("""^(MDIA|MIDE|42AF|38K|42K|MAW|MSI|MS1|MS2|MS3|MS4|MS5|42M|38M|12000INVMD|INVMD)""", RegexOption.IGNORE_CASE) to "MIDEA",
        Regex("""^(CBB|CBN|CCB|CNO|CBP|CBY|CBZ)""", RegexOption.IGNORE_CASE) to "CONSUL",
        Regex("""^(BBY|BBU)""", RegexOption.IGNORE_CASE) to "BRASTEMP",
        Regex("""^(S4|S3|S2|VM|AMQU|BS|US|TS|LA|LSU|LSN)""", RegexOption.IGNORE_CASE) to "LG",
        Regex("""^(AR|AS|AM|AQ|AJ)""", RegexOption.IGNORE_CASE) to "SAMSUNG",
        Regex("""^(FTK|FTX|ATK|ATX|RKY|RXY|RKS)""", RegexOption.IGNORE_CASE) to "DAIKIN",
        Regex("""^(GWH|GWC|GFH|GFC|GS-)""", RegexOption.IGNORE_CASE) to "GREE",
        Regex("""^(42X|38X|42Q|38Q|42LV|38LV)""", RegexOption.IGNORE_CASE) to "CARRIER",
        Regex("""^(HL|HJ|EL|HV|PFI|PFE|HFE|HFI)""", RegexOption.IGNORE_CASE) to "ELGIN",
        Regex("""^(PH|PE|PF|PAC)""", RegexOption.IGNORE_CASE) to "PHILCO",
        Regex("""^(ECS|ECF|QI|QE|TI|TE)""", RegexOption.IGNORE_CASE) to "ELECTROLUX",
        Regex("""^(ASWB|ASYA|AOTG|AOYG|AOT)""", RegexOption.IGNORE_CASE) to "FUJITSU",
        Regex("""^(CS-|CU-|CS)""", RegexOption.IGNORE_CASE) to "PANASONIC",
        Regex("""^(TAC-|TAC)""", RegexOption.IGNORE_CASE) to "TCL",
        Regex("""^(ECST|AGR)""", RegexOption.IGNORE_CASE) to "AGRATTO",
        Regex("""^(KOS|KFX|KOH|KAC)""", RegexOption.IGNORE_CASE) to "KOMECO",
        Regex("""^(RAK|RAC|RAM)""", RegexOption.IGNORE_CASE) to "HITACHI",
        Regex("""^(TTK|TTC|4TW)""", RegexOption.IGNORE_CASE) to "TRANE",
        Regex("""^(MSY|MUY|MSZ)""", RegexOption.IGNORE_CASE) to "MITSUBISHI",
        Regex("""^(RA-|RG-)""", RegexOption.IGNORE_CASE) to "RHEEM",
        Regex("""^(CMF)""", RegexOption.IGNORE_CASE) to "COMFEE",
        Regex("""^(ADM)""", RegexOption.IGNORE_CASE) to "ADMIRAL",
        Regex("""^(BRZ)""", RegexOption.IGNORE_CASE) to "BRIZE"
    )

    // Palavras que NUNCA são códigos de modelo (Stop words de rótulos térmicos e elétricos)
    private val INVALID_MODEL_WORDS = setOf(
        "INTERIOR", "EXTERIOR", "MODELO", "MODEL", "UNIDADE", "EVAPORADORA", "CONDENSADORA",
        "SPLIT", "INVERTER", "REFRIGERACAO", "REFRIGERACÃO", "AQUECIMENTO", "CAPACIDADE",
        "PRESSAO", "PRESSÃO", "CORRENTE", "TENSAO", "TENSÃO", "VOLTAGEM", "FABRICADO",
        "SISTEMA", "TIPO", "PADRAO", "PADRÃO", "OPERACAO", "OPERAÇÃO", "ENTRADA", "SUCCAO",
        "SUCÇÃO", "ALIMENTACAO", "ALIMENTAÇÃO", "CONDICOES", "CONDIÇÕES", "DESCARGA",
        "TRABALHO", "EXCESSIVA", "SERIE", "SÉR", "SÉRIE", "OUTDOOR", "INDOOR", "UNIT",
        "NOMINAL", "POTENCIA", "POTÊNCIA", "PESO", "MASS", "LIQUIDO", "LÍQUIDO", "BRUTO",
        "SAIDA", "SAÍDA", "RESISTENCIA", "RESISTÊNCIA", "CLASSE", "CHINA", "EXPERIOR"
    )

    fun parse(rawText: String, bitmap: Bitmap? = null): AcLabelData {
        // Passo 0: Pré-processamento e sanitização contra erros comuns de OCR
        val cleanRawText = preprocessOcrText(rawText)
        val lines = cleanRawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val rulesLog = mutableListOf<String>()

        // -------------------------------------------------------------
        // REGRA 1: EXTRAÇÃO INTELIGENTE DE MODELO (Suporte Multilinhas)
        // -------------------------------------------------------------
        var modeloInterior = ""
        var modeloExterior = ""
        var modeloGenerico = ""

        for (i in lines.indices) {
            val lineUpper = lines[i].uppercase(Locale.ROOT)

            if (lineUpper.contains("MODELO") || lineUpper.contains("MODEL") || lineUpper.contains("MOD:")) {
                var afterKeyword = lineUpper
                    .replace(Regex("""^(?:MODELO INTERIOR|MODELO EXTERIOR|MODELO DE UNIDADE|MODELO|MODEL|MOD)[:\s\-]*"""), "")
                    .trim()

                var candidate = extractCandidateFromText(afterKeyword)

                // Varre até 6 linhas abaixo se o código do modelo estiver em coluna separada ou quebrou de linha no OCR
                if (!isValidModelCode(candidate)) {
                    for (offset in 1..6) {
                        if (i + offset < lines.size) {
                            val nextCandidate = extractCandidateFromText(lines[i + offset])
                            if (isValidModelCode(nextCandidate)) {
                                candidate = nextCandidate
                                break
                            }
                        }
                    }
                }

                if (isValidModelCode(candidate)) {
                    if (lineUpper.contains("INTERIOR") || lineUpper.contains("INDOOR") || lineUpper.contains("EVAPORADORA")) {
                        if (modeloInterior.isEmpty()) modeloInterior = candidate
                    } else if (lineUpper.contains("EXTERIOR") || lineUpper.contains("OUTDOOR") || lineUpper.contains("CONDENSADORA")) {
                        if (modeloExterior.isEmpty()) modeloExterior = candidate
                    } else if (modeloGenerico.isEmpty()) {
                        modeloGenerico = candidate
                    }
                }
            }
        }

        // Se não encontrou por palavra-chave, faz busca direta em cada linha por tokens de modelo válidos
        if (modeloInterior.isEmpty() && modeloExterior.isEmpty() && modeloGenerico.isEmpty()) {
            for (line in lines) {
                val candidate = extractCandidateFromText(line)
                if (isValidModelCode(candidate)) {
                    modeloGenerico = candidate
                    rulesLog.add("Modelo identificado por varredura de linha alfanumérica: '$modeloGenerico'")
                    break
                }
            }
        }

        // Se ainda não encontrou por rótulo, busca por padrão alfanumérico estrito (ex: 12000INVMD, MDIA-18000, 42XQB024)
        if (modeloInterior.isEmpty() && modeloExterior.isEmpty() && modeloGenerico.isEmpty()) {
            val standaloneCodeRegex = Regex("""\b[A-Z0-9\-\/]{4,20}\b""", RegexOption.IGNORE_CASE)
            val matches = standaloneCodeRegex.findAll(cleanRawText)
            for (m in matches) {
                val candidate = cleanModelString(m.value)
                if (isValidModelCode(candidate)) {
                    modeloGenerico = candidate
                    rulesLog.add("Modelo identificado por padrão alfanumérico independente: '$modeloGenerico'")
                    break
                }
            }
        }

        val modeloFinal = when {
            modeloInterior.isNotEmpty() && modeloExterior.isNotEmpty() -> {
                if (modeloInterior.equals(modeloExterior, ignoreCase = true)) {
                    rulesLog.add("Modelo Confirmado (Int/Ext Idênticos): '$modeloInterior'")
                    modeloInterior
                } else {
                    rulesLog.add("Modelo Interior: '$modeloInterior' | Modelo Exterior: '$modeloExterior'")
                    "$modeloInterior (Int) / $modeloExterior (Ext)"
                }
            }
            modeloInterior.isNotEmpty() -> {
                rulesLog.add("Modelo Interior identificado: '$modeloInterior'")
                modeloInterior
            }
            modeloExterior.isNotEmpty() -> {
                rulesLog.add("Modelo Exterior identificado: '$modeloExterior'")
                modeloExterior
            }
            modeloGenerico.isNotEmpty() -> {
                rulesLog.add("Modelo do Equipamento extraído: '$modeloGenerico'")
                modeloGenerico
            }
            else -> {
                rulesLog.add("Nenhum modelo alfanumérico válido foi detectado.")
                "Não identificado"
            }
        }

        // -------------------------------------------------------------
        // REGRA 2: IDENTIFICAÇÃO DE MARCA / FABRICANTE
        // -------------------------------------------------------------
        var marcaFound = "Não identificada"

        // 2A: Tenta reconhecer a marca a partir do prefixo do código do modelo
        if (modeloFinal != "Não identificado") {
            for ((prefixRegex, brandName) in MODEL_PREFIX_TO_BRAND) {
                if (prefixRegex.containsMatchIn(modeloFinal)) {
                    marcaFound = brandName
                    rulesLog.add("Marca '$brandName' confirmada pelo prefixo do modelo ($modeloFinal).")
                    break
                }
            }
        }

        // 2B: Procura por aliases ou variações de OCR da marca no texto bruto
        if (marcaFound == "Não identificada") {
            brandSearch@ for ((canonicalBrand, aliases) in BRAND_ALIASES) {
                for (alias in aliases) {
                    val regex = Regex("""\b${Regex.escape(alias)}\b""", RegexOption.IGNORE_CASE)
                    if (regex.containsMatchIn(cleanRawText)) {
                        marcaFound = canonicalBrand
                        rulesLog.add("Marca '$canonicalBrand' identificada via correspondência/variação ($alias).")
                        break@brandSearch
                    }
                }
            }
        }

        // 2C: Fallback para análise do cabeçalho superior (primeiras 3 linhas)
        if (marcaFound == "Não identificada" && lines.isNotEmpty()) {
            val topHeader = lines.take(3).joinToString(" ").uppercase(Locale.ROOT)
            for ((canonicalBrand, aliases) in BRAND_ALIASES) {
                if (aliases.any { topHeader.contains(it) }) {
                    marcaFound = canonicalBrand
                    rulesLog.add("Marca '$canonicalBrand' detectada no cabeçalho da etiqueta.")
                    break
                }
            }
        }

        // 2C-2: Fallback para análise do rodapé inferior (últimas 4 linhas da etiqueta)
        if (marcaFound == "Não identificada" && lines.isNotEmpty()) {
            val bottomFooter = lines.takeLast(4).joinToString(" ").uppercase(Locale.ROOT)
            for ((canonicalBrand, aliases) in BRAND_ALIASES) {
                if (aliases.any { bottomFooter.contains(it) }) {
                    marcaFound = canonicalBrand
                    rulesLog.add("Marca '$canonicalBrand' detectada no rodapé inferior da etiqueta.")
                    break
                }
            }
        }

        // 2D: Visão Computacional / Detector de Logotipo Gráfico (quando a marca não está em texto)
        if (marcaFound == "Não identificada") {
            val logoResult = BrandLogoDetector.detectLogo(bitmap, modeloFinal)
            if (logoResult.detectedBrand != null) {
                marcaFound = logoResult.detectedBrand
                rulesLog.add("Marca '$marcaFound' identificada via Detector de Logotipo (${logoResult.detectionMethod}).")
            }
        }

        // -------------------------------------------------------------
        // REGRA 3: CAPACIDADE TÉRMICA (BTU / WATT FALLBACK)
        // -------------------------------------------------------------
        var btuFound = "Não identificado"
        val btuRegex = Regex("""\b(7000|7\.000|9000|9\.000|12000|12\.000|18000|18\.000|22000|22\.000|24000|24\.000|30000|30\.000|36000|36\.000|48000|60000)\s*(?:BTU|btu|Btuh|Btu\/h)?""", RegexOption.IGNORE_CASE)
        val btuMatch = btuRegex.find(cleanRawText)

        if (btuMatch != null) {
            val numStr = btuMatch.groupValues[1].replace(".", "").replace(",", "")
            btuFound = "$numStr BTU/h"
            rulesLog.add("Capacidade Térmica: '$btuFound'")
        } else {
            // Tenta localizar valor em linhas que mencionam capacidade
            val btuLine = lines.firstOrNull {
                it.contains("BTU", ignoreCase = true) ||
                it.contains("CAPACIDADE", ignoreCase = true) ||
                it.contains("REFRIGERAÇÃO", ignoreCase = true)
            }
            if (btuLine != null) {
                val numMatch = Regex("""\b([0-9]{1,2}[\.\,]?[0-9]{3})\b""").find(btuLine)
                if (numMatch != null) {
                    val valClean = numMatch.value.replace(".", "").replace(",", "")
                    btuFound = "$valClean BTU/h"
                    rulesLog.add("BTU identificado na linha de capacidade: '$btuFound'")
                }
            }
        }

        // -------------------------------------------------------------
        // REGRA 4: FLUIDO REFRIGERANTE (GÁS) - APENAS O CÓDIGO DO GÁS
        // -------------------------------------------------------------
        var gasFound = "Não identificado"
        val gasRegex = Regex(
            """\b(R-?410A|R-?32|R-?22|R-?134A|R-?407C|R-?600A)\b""",
            RegexOption.IGNORE_CASE
        )
        val gasMatch = gasRegex.find(cleanRawText)
        if (gasMatch != null) {
            var rawGas = gasMatch.groupValues[1].uppercase(Locale.ROOT)
            if (!rawGas.contains("-")) rawGas = rawGas.replace("R", "R-")
            gasFound = rawGas
            rulesLog.add("Fluido Refrigerante extraído (apenas o gás): '$gasFound'")
        }

        // -------------------------------------------------------------
        // REGRA 5: TENSÃO / VOLTAGEM - APENAS O VALOR NUMÉRICO DA TENSÃO
        // -------------------------------------------------------------
        var voltFound = "Não identificada"
        val voltRegex = Regex(
            """\b(110|127|220|230|380|440)\s*V~?|\b(115V|127V|220V|380V)\b""",
            RegexOption.IGNORE_CASE
        )
        val voltMatch = voltRegex.find(cleanRawText)
        if (voltMatch != null) {
            val matchedStr = voltMatch.value.uppercase(Locale.ROOT)
            voltFound = when {
                matchedStr.contains("110") || matchedStr.contains("115") -> "110"
                matchedStr.contains("127") -> "127"
                matchedStr.contains("220") || matchedStr.contains("230") -> "220"
                matchedStr.contains("380") -> "380"
                matchedStr.contains("440") -> "440"
                else -> matchedStr.replace(Regex("""[^0-9]"""), "")
            }
            rulesLog.add("Tensão Elétrica extraída (apenas valor): '$voltFound'")
        }

        // -------------------------------------------------------------
        // REGRA 6: CORRENTE ELÉTRICA / AMPERAGEM
        // -------------------------------------------------------------
        var ampFound = "Não identificada"
        val ampRegex = Regex("""(?:CORRENTE|CURRENT|AMPERAGEM)?[:\s]*\b([0-9]{1,2}[\.\,][0-9]{1,2})\s*A\b""", RegexOption.IGNORE_CASE)
        val ampMatch = ampRegex.find(cleanRawText)
        if (ampMatch != null) {
            ampFound = "${ampMatch.groupValues[1]} A"
            rulesLog.add("Corrente elétrica nominal: '$ampFound'")
        }

        // -------------------------------------------------------------
        // REGRA 7: NÚMERO DE SÉRIE
        // -------------------------------------------------------------
        var serieFound = "Não identificado"
        val serieRegex = Regex("""(?:S\/N|SERIAL|SÉR|SÉRIE|Nº DE SÉRIE)[:\s\-]*([A-Z0-9]{6,22})""", RegexOption.IGNORE_CASE)
        val serieMatch = serieRegex.find(cleanRawText)
        if (serieMatch != null && serieMatch.groupValues.size > 1) {
            val candidateSerie = serieMatch.groupValues[1].trim()
            // Evita capturar o próprio modelo ou palavras de parada como número de série
            if (candidateSerie != modeloFinal && !INVALID_MODEL_WORDS.contains(candidateSerie.uppercase(Locale.ROOT))) {
                serieFound = candidateSerie
                rulesLog.add("Número de Série: '$serieFound'")
            }
        }

        return AcLabelData(
            marca = marcaFound,
            modelo = modeloFinal,
            capacidadeBtu = btuFound,
            fluidoRefrigerante = gasFound,
            voltagem = voltFound,
            correnteAmperagem = ampFound,
            numeroSerie = serieFound,
            rawText = rawText,
            matchedRules = rulesLog
        )
    }

    /**
     * Limpa e pré-processa ruídos e erros clássicos de OCR do ML Kit
     */
    private fun preprocessOcrText(rawText: String): String {
        return rawText
            .uppercase(Locale.ROOT)
            .replace("—", "-")
            .replace("–", "-")
            // Corrige falhas comuns no OCR para gás R-410A e R-32
            .replace(Regex("""R[-_\s]?4[I|l]0[A|4]""", RegexOption.IGNORE_CASE), "R-410A")
            .replace(Regex("""R[-_\s]?32\b""", RegexOption.IGNORE_CASE), "R-32")
    }

    /**
     * Extrai o primeiro token candidato a modelo
     */
    private fun extractCandidateFromText(text: String): String {
        val tokens = text.split(Regex("""[\s,;|]+"""))
        for (token in tokens) {
            val cleaned = cleanModelString(token)
            if (isValidModelCode(cleaned)) {
                return cleaned
            }
        }
        return ""
    }

    private fun cleanModelString(str: String): String {
        return str.trim()
            .replace(Regex("""^[^A-Za-z0-9]+"""), "")
            .replace(Regex("""[^A-Za-z0-9\-\/]+$"""), "")
    }

    /**
     * Validação Estrita de Estrutura Intercalada de Modelo:
     * - DEVE conter letras E números intercalados/misturados (ex: 12000INVMD, MDIA-18000, 42XQB024, S4-Q09WA2AA).
     * - NÃO pode ter sequências longas puramente numéricas (> 6 dígitos seguidos), prevenindo captura de N/S ou código de barras.
     * - NÃO pode ser especificação técnica isolada (ex: 220V, 60HZ, 1.7MPA, 1260W).
     */
    private fun isValidModelCode(code: String): Boolean {
        if (code.length < 4 || code.length > 25) return false

        val cleanUpper = code.uppercase(Locale.ROOT)

        // Rejeita palavras reservadas / stop words
        if (INVALID_MODEL_WORDS.contains(cleanUpper)) return false

        // Proteção contra Números de Série Longos e Códigos de Barra (> 6 dígitos contínuos)
        if (cleanUpper.contains(Regex("""\d{7,}"""))) return false

        // Rejeita estritamente capacidades técnicas contendo BTU, BTUH, BTU/H, BTUS, KCAL
        if (cleanUpper.contains("BTU") || cleanUpper.contains("BTUH") || cleanUpper.contains("KCAL")) {
            return false
        }

        // Rejeita grandezas de pressão, frequência, grau de proteção e grandezas elétricas
        if (cleanUpper.contains("MPA") || cleanUpper.contains("KPA") || 
            cleanUpper.contains("BAR") || cleanUpper.contains("PSI") || 
            cleanUpper.contains("HZ") || cleanUpper.contains("IPX") ||
            cleanUpper.contains("VAC") || cleanUpper.contains("PH") ||
            cleanUpper.contains("FASE") || cleanUpper.contains("POTENCIA") ||
            cleanUpper.contains("CORRENTE") || cleanUpper.contains("ENTRADA")) {
            return false
        }

        // Extrai apenas as letras da string do modelo candidate
        val allLetters = cleanUpper.replace(Regex("""[^A-Z]"""), "")
        // Remove símbolos típicos de unidades elétricas isoladas (V, W, A, H, Z, P, K, F, C, G)
        val meaningfulLetters = allLetters.replace(Regex("""[VWAHZPFKCG]"""), "")

        // Se após remover os símbolos de unidades elétricas e físicas não restarem pelo menos 2 letras significativas de série,
        // trata-se de especificação elétrica/potência (ex: 1200W 220, 1260W, 220V, 60HZ, 10.0A, 0.45KG) e rejeita.
        if (meaningfulLetters.length < 2) {
            return false
        }

        // Exige presença concomitante de dígitos E letras
        val hasDigit = cleanUpper.any { it.isDigit() }
        val hasLetter = cleanUpper.any { it.isLetter() }
        if (!hasDigit || !hasLetter) return false

        // Exige estrutura com transição/intercalação entre letras e números (ex: DÍGITO->LETRA ou LETRA->DÍGITO, aceitando hífen/barra)
        val hasIntercalation = cleanUpper.contains(Regex("""[A-Z][\-_/]*[0-9]|[0-9][\-_/]*[A-Z]"""))
        return hasIntercalation
    }
}