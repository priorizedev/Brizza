package com.priorizedev.brizza.util

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PmocRotinaDataItem(
    val dataPrevista: String,
    val dataRealizacao: String = "",
    val concluido: Boolean = false
)

data class PmocRotinaItem(
    val atividade: String,
    val periodicidade: String,
    val proximaData: String = "",
    val datas: List<PmocRotinaDataItem> = emptyList(),
    val dataRealizacao: String = "",
    val concluido: Boolean = false,
    val visitaAlvo: Int = 0, // > 0: somente naquela visita específica (ex: Sob ocorrência apenas nesta visita)
    val visitaInicio: Int = 0 // > 0: a partir desta visita até a 12 (ex: Sob ocorrência em todas as futuras)
)

data class PmocVisitaRotinaSnapshot(
    val atividade: String = "",
    val periodicidade: String = "",
    val realizada: Boolean = false
)

data class PmocVisitaEquipamentoSnapshot(
    val equipamentoId: String = "",
    val tag: String = "",
    val nome: String = "",
    val modelo: String = "",
    val ambiente: String = "",
    val capacidadeBtu: Int = 0,
    val fluido: String = "",
    val numeroSerie: String = "",
    val observacoes: String = "",
    val rotinas: List<PmocVisitaRotinaSnapshot> = emptyList()
)

data class PmocVisitaHistoricoItem(
    val id: String = "",
    val numeroVisita: Int = 1,
    val data: String = "",
    val hora: String = "",
    val tecnicoNome: String = "",
    val tecnicoRegistro: String = "",
    val totalEquipamentos: Int = 0,
    val equipamentosConcluidos: Int = 0,
    val totalRotinasPrevistas: Int = 0,
    val totalRotinasMarcadas: Int = 0,
    val observacoesResumo: String = "",
    val status: String = PmocRotinasHelper.STATUS_CONCLUIDA,
    val equipamentosConcluidosIds: List<String> = emptyList(),
    val equipamentos: List<PmocVisitaEquipamentoSnapshot> = emptyList()
) {
    val isEmAndamento: Boolean
        get() = status.equals(PmocRotinasHelper.STATUS_EM_ANDAMENTO, ignoreCase = true)

    val isConcluida: Boolean
        get() = !isEmAndamento
}

data class PmocResponsabilidadeTecnica(
    val tipo: String = PmocRotinasHelper.RESP_NENHUM, // "NENHUM", "ART", "TRT"
    val numero: String = "",
    val conselho: String = "", // Ex: CREA-SP / CRT-SP / CFT
    val registroProfissional: String = "",
    val dataEmissao: String = "",
    val validade: String = "",
    val observacoes: String = ""
) {
    val isArt: Boolean get() = tipo.equals(PmocRotinasHelper.RESP_ART, ignoreCase = true)
    val isTrt: Boolean get() = tipo.equals(PmocRotinasHelper.RESP_TRT, ignoreCase = true)
    val isNenhum: Boolean get() = !isArt && !isTrt
}

object PmocRotinasHelper {

    const val TOTAL_VISITAS_CICLO = 12
    const val STATUS_CONCLUIDA = "CONCLUIDA"
    const val STATUS_EM_ANDAMENTO = "EM_ANDAMENTO"

    const val RESP_NENHUM = "NENHUM"
    const val RESP_ART = "ART"
    const val RESP_TRT = "TRT"

    val periodicidadesPadrao: List<String> = listOf(
        "Mensal",
        "Trimestral",
        "Semestral",
        "Anual",
        "Sob ocorrência"
    )

    fun defaultRoutinesPairs(equipmentType: String = "Split"): List<Pair<String, String>> {
        val norm = normalizeText(equipmentType)
        return when {
            norm.contains("cassete") || norm.contains("cassette") -> listOf(
                "Limpeza e inspeção dos filtros de ar" to "Mensal",
                "Verificação geral de funcionamento e desempenho" to "Mensal",
                "Verificação e limpeza da bandeja, bomba e dreno" to "Trimestral",
                "Inspeção das conexões elétricas e tubulações" to "Semestral",
                "Higienização da unidade evaporadora" to "Semestral",
                "Limpeza da unidade condensadora" to "Anual"
            )
            norm.contains("janela") -> listOf(
                "Limpeza e inspeção dos filtros de ar" to "Mensal",
                "Inspeção da bandeja e do sistema de drenagem" to "Trimestral",
                "Higienização do gabinete e da estrutura interna" to "Semestral",
                "Limpeza das serpentinas evaporadora e condensadora" to "Semestral",
                "Inspeção elétrica, cabos e componentes" to "Semestral",
                "Verificação da fixação, vedação e inclinação do equipamento" to "Anual"
            )
            norm.contains("piso") && norm.contains("teto") -> listOf(
                "Limpeza e inspeção dos filtros de ar" to "Mensal",
                "Verificação geral de funcionamento e desempenho" to "Mensal",
                "Verificação e limpeza do sistema de drenagem" to "Trimestral",
                "Inspeção das conexões elétricas e tubulações" to "Semestral",
                "Higienização da unidade evaporadora e turbina" to "Semestral",
                "Limpeza da unidade condensadora" to "Anual"
            )
            norm.contains("central") || norm.contains("fan coil") || norm.contains("fancoil") || norm.contains("chiller") -> listOf(
                "Inspeção e limpeza dos filtros de ar" to "Mensal",
                "Verificação geral de funcionamento e desempenho" to "Mensal",
                "Inspeção e limpeza das bandejas e drenos de condensado" to "Trimestral",
                "Inspeção elétrica e dos sistemas de comando" to "Trimestral",
                "Limpeza e inspeção das serpentinas e trocadores de calor" to "Semestral",
                "Inspeção dos ventiladores, motores e correias" to "Semestral",
                "Inspeção dos dutos, conexões e isolamento térmico" to "Semestral",
                "Verificação de dampers, válvulas e controles" to "Semestral"
            )
            else -> listOf(
                // Split (padrão)
                "Limpeza e inspeção dos filtros de ar" to "Mensal",
                "Verificação geral de funcionamento e desempenho" to "Mensal",
                "Verificação e limpeza do dreno" to "Trimestral",
                "Inspeção das conexões elétricas e tubulações" to "Semestral",
                "Higienização da unidade evaporadora" to "Semestral",
                "Limpeza da unidade condensadora" to "Anual"
            )
        }
    }

    /**
     * Regras do ciclo de 12 visitas:
     * - Mensal: todas as 12 visitas (1..12)
     * - Bimestral: visitas pares (2, 4, 6, 8, 10, 12)
     * - Trimestral: visitas 3, 6, 9, 12
     * - Semestral: visitas 1 e 7
     * - Anual: visita 12
     * - Sob ocorrência: vazia (disponível sob demanda em qualquer visita)
     */
    fun visitNumbersForPeriodicity(periodicidade: String): List<Int> {
        val normalized = normalizeText(periodicidade)
        return when {
            normalized.contains("mensal") -> (1..12).toList()
            normalized.contains("bimestral") -> listOf(2, 4, 6, 8, 10, 12)
            normalized.contains("trimestral") -> listOf(3, 6, 9, 12)
            normalized.contains("semestral") -> listOf(1, 7)
            normalized.contains("anual") -> listOf(12)
            else -> emptyList()
        }
    }

    fun isSobOcorrencia(periodicidade: String): Boolean {
        val normalized = normalizeText(periodicidade)
        return normalized.contains("ocorrencia") || normalized.contains("eventual")
    }

    fun appliesToVisit(periodicidade: String, visitNumber: Int): Boolean {
        if (isSobOcorrencia(periodicidade)) return true
        val visits = visitNumbersForPeriodicity(periodicidade)
        return visitNumber in visits
    }

    fun appliesToVisit(item: PmocRotinaItem, visitNumber: Int): Boolean {
        if (item.visitaAlvo > 0) {
            return visitNumber == item.visitaAlvo
        }
        if (item.visitaInicio > 0 && visitNumber < item.visitaInicio) {
            return false
        }
        return appliesToVisit(item.periodicidade, visitNumber)
    }

    fun slotIndexForVisit(periodicidade: String, visitNumber: Int, datas: List<PmocRotinaDataItem>): Int {
        if (datas.isEmpty()) return -1
        val visits = visitNumbersForPeriodicity(periodicidade)
        val mapped = visits.indexOf(visitNumber)
        if (mapped in datas.indices) return mapped
        return datas.indexOfFirst { !it.concluido }.let { if (it >= 0) it else datas.lastIndex }
    }

    fun buildRotinaItem(
        atividade: String,
        periodicidade: String,
        mesRef: String,
        baseTimestamp: Long = System.currentTimeMillis()
    ): PmocRotinaItem {
        val scheduled = generateScheduledDates(periodicidade, mesRef, baseTimestamp)
        return PmocRotinaItem(
            atividade = atividade.trim(),
            periodicidade = periodicidade.trim().ifBlank { "Mensal" },
            proximaData = scheduled.firstOrNull { !it.concluido }?.dataPrevista ?: "",
            datas = scheduled,
            dataRealizacao = "",
            concluido = false
        )
    }

    fun buildRotinasList(
        pairs: List<Pair<String, String>>,
        mesRef: String,
        baseTimestamp: Long = System.currentTimeMillis()
    ): List<PmocRotinaItem> {
        return pairs.map { (atividade, periodicidade) ->
            buildRotinaItem(atividade, periodicidade, mesRef, baseTimestamp)
        }
    }

    fun generateScheduledDates(
        periodicidade: String,
        mesRef: String,
        baseTimestamp: Long = System.currentTimeMillis()
    ): List<PmocRotinaDataItem> {
        val visitNumbers = visitNumbersForPeriodicity(periodicidade)
        if (visitNumbers.isEmpty()) return emptyList()

        val startCal = parseStartCalendar(mesRef, baseTimestamp)
        val baseDay = startCal.get(Calendar.DAY_OF_MONTH)
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))
        val result = mutableListOf<PmocRotinaDataItem>()

        for (visitNum in visitNumbers) {
            val monthOffset = (visitNum - 1).coerceAtLeast(0)
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, startCal.get(Calendar.YEAR))
                set(Calendar.MONTH, startCal.get(Calendar.MONTH))
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, monthOffset)
                val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                set(Calendar.DAY_OF_MONTH, baseDay.coerceAtMost(maxDay))
            }
            result.add(
                PmocRotinaDataItem(
                    dataPrevista = sdf.format(cal.time),
                    dataRealizacao = "",
                    concluido = false
                )
            )
        }
        return result
    }

    fun scheduledDateForVisit(
        visitNumber: Int,
        allRotinas: List<PmocRotinaItem>,
        mesRef: String,
        baseTimestamp: Long
    ): String {
        val safeVisit = visitNumber.coerceIn(1, TOTAL_VISITAS_CICLO)
        // 1. Tenta obter diretamente das datas programadas do cronograma das rotinas
        for (rotina in allRotinas) {
            if (rotina.datas.isEmpty()) continue
            val visits = visitNumbersForPeriodicity(rotina.periodicidade)
            val idx = visits.indexOf(safeVisit)
            if (idx in rotina.datas.indices) {
                val planned = rotina.datas[idx].dataPrevista.trim()
                if (planned.isNotBlank()) return planned
            }
        }
        // 2. Fallback calculado a partir do mês de referência + (visitNumber - 1) meses
        val startCal = parseStartCalendar(mesRef, baseTimestamp)
        val baseDay = startCal.get(Calendar.DAY_OF_MONTH)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, startCal.get(Calendar.YEAR))
            set(Calendar.MONTH, startCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, safeVisit - 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, baseDay.coerceAtMost(maxDay))
        }
        return SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(cal.time)
    }

    private fun parseStartCalendar(mesRef: String, baseTimestamp: Long): Calendar {
        val baseCal = Calendar.getInstance().apply { timeInMillis = baseTimestamp }
        val trimmed = mesRef.trim()
        if (trimmed.isBlank()) return baseCal

        val parts = trimmed.split("/", "-", " ").filter { it.isNotBlank() }
        if (parts.size >= 2) {
            val year = parts.last().toIntOrNull()?.takeIf { it in 2000..2100 }
            val monthToken = normalizeText(parts.first())
            val monthIndex = when {
                monthToken.toIntOrNull() in 1..12 -> monthToken.toInt() - 1
                monthToken.startsWith("jan") -> Calendar.JANUARY
                monthToken.startsWith("fev") -> Calendar.FEBRUARY
                monthToken.startsWith("mar") -> Calendar.MARCH
                monthToken.startsWith("abr") -> Calendar.APRIL
                monthToken.startsWith("mai") -> Calendar.MAY
                monthToken.startsWith("jun") -> Calendar.JUNE
                monthToken.startsWith("jul") -> Calendar.JULY
                monthToken.startsWith("ago") -> Calendar.AUGUST
                monthToken.startsWith("set") -> Calendar.SEPTEMBER
                monthToken.startsWith("out") -> Calendar.OCTOBER
                monthToken.startsWith("nov") -> Calendar.NOVEMBER
                monthToken.startsWith("dez") -> Calendar.DECEMBER
                else -> null
            }
            if (year != null && monthIndex != null) {
                val baseDay = baseCal.get(Calendar.DAY_OF_MONTH)
                return Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, monthIndex)
                    set(Calendar.DAY_OF_MONTH, 1)
                    val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, baseDay.coerceAtMost(maxDay))
                }
            }
        }
        return baseCal
    }

    private fun normalizeText(input: String): String {
        return Normalizer.normalize(input.lowercase(Locale.ROOT).trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    fun recalculateSummary(item: PmocRotinaItem): PmocRotinaItem {
        if (item.datas.isEmpty()) {
            return item.copy(proximaData = "")
        }
        val nextPending = item.datas.firstOrNull { !it.concluido }?.dataPrevista ?: ""
        val lastDoneDate = item.datas.lastOrNull { it.concluido && it.dataRealizacao.isNotBlank() }?.dataRealizacao
            ?: item.datas.lastOrNull { it.concluido }?.dataPrevista
            ?: ""
        val anyDone = item.datas.any { it.concluido }
        return item.copy(
            proximaData = nextPending,
            dataRealizacao = lastDoneDate,
            concluido = anyDone
        )
    }

    fun encodeRotinas(rotinas: List<PmocRotinaItem>): String {
        val arr = JSONArray()
        rotinas.forEach { raw ->
            val item = recalculateSummary(raw)
            val obj = JSONObject()
            obj.put("atividade", item.atividade)
            obj.put("periodicidade", item.periodicidade)
            obj.put("proxima_data", item.proximaData)
            obj.put("data_realizacao", item.dataRealizacao)
            obj.put("concluido", item.concluido)
            if (item.visitaAlvo > 0) obj.put("visita_alvo", item.visitaAlvo)
            if (item.visitaInicio > 0) obj.put("visita_inicio", item.visitaInicio)

            val datasArr = JSONArray()
            item.datas.forEach { d ->
                val dObj = JSONObject()
                dObj.put("data_prevista", d.dataPrevista)
                dObj.put("data_realizacao", d.dataRealizacao)
                dObj.put("concluido", d.concluido)
                datasArr.put(dObj)
            }
            obj.put("datas", datasArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeRotinas(json: String): List<PmocRotinaItem> {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) return emptyList()
        return try {
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val atividade = obj.optString("atividade", "").trim()
                        if (atividade.isEmpty()) continue
                        val periodicidade = obj.optString("periodicidade", "Mensal").trim().ifBlank { "Mensal" }
                        val proximaData = obj.optString("proxima_data", "")
                        val dataRealizacao = obj.optString("data_realizacao", "")
                        val concluido = obj.optBoolean("concluido", false)
                        val visitaAlvo = obj.optInt("visita_alvo", 0)
                        val visitaInicio = obj.optInt("visita_inicio", 0)
                        val datasArr = obj.optJSONArray("datas")
                        val datas = buildList {
                            if (datasArr != null) {
                                for (j in 0 until datasArr.length()) {
                                    val dObj = datasArr.optJSONObject(j) ?: continue
                                    add(
                                        PmocRotinaDataItem(
                                            dataPrevista = dObj.optString("data_prevista", ""),
                                            dataRealizacao = dObj.optString("data_realizacao", ""),
                                            concluido = dObj.optBoolean("concluido", false)
                                        )
                                    )
                                }
                            }
                        }
                        add(
                            recalculateSummary(
                                PmocRotinaItem(
                                    atividade = atividade,
                                    periodicidade = periodicidade,
                                    proximaData = proximaData,
                                    datas = datas,
                                    dataRealizacao = dataRealizacao,
                                    concluido = concluido,
                                    visitaAlvo = visitaAlvo,
                                    visitaInicio = visitaInicio
                                )
                            )
                        )
                    }
                }
            } else {
                // Fallback for legacy pipe-delimited format
                trimmed.split("\n").filter { it.contains("|") }.map { line ->
                    val parts = line.split("|", limit = 2)
                    PmocRotinaItem(
                        atividade = parts[0].trim(),
                        periodicidade = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "Mensal" }
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeProcedimentos(items: List<Pair<String, String>>): String {
        val arr = JSONArray()
        items.forEach { (titulo, descricao) ->
            val obj = JSONObject()
            obj.put("titulo", titulo)
            obj.put("descricao", descricao)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeProcedimentos(raw: String): List<Pair<String, String>> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[")) {
            return try {
                val arr = JSONArray(trimmed)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val titulo = obj.optString("titulo", "")
                        val descricao = obj.optString("descricao", "")
                        if (titulo.isNotBlank() || descricao.isNotBlank()) {
                            add(titulo to descricao)
                        }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        // Fallback for legacy "===" / ":::" format
        return trimmed.split("\n===\n").filter { it.contains(":::") }.map { chunk ->
            val parts = chunk.split(":::", limit = 2)
            parts[0] to parts.getOrElse(1) { "" }
        }
    }

    fun encodeHistoricoVisitas(items: List<PmocVisitaHistoricoItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("numero_visita", item.numeroVisita)
            obj.put("data", item.data)
            obj.put("hora", item.hora)
            obj.put("tecnico_nome", item.tecnicoNome)
            obj.put("tecnico_registro", item.tecnicoRegistro)
            obj.put("total_equipamentos", item.totalEquipamentos)
            obj.put("equipamentos_concluidos", item.equipamentosConcluidos)
            obj.put("total_rotinas_previstas", item.totalRotinasPrevistas)
            obj.put("total_rotinas_marcadas", item.totalRotinasMarcadas)
            obj.put("observacoes_resumo", item.observacoesResumo)
            obj.put("status", item.status.ifBlank { STATUS_CONCLUIDA })

            val doneIdsArr = JSONArray()
            item.equipamentosConcluidosIds.forEach { doneIdsArr.put(it) }
            obj.put("equipamentos_concluidos_ids", doneIdsArr)

            val equipsArr = JSONArray()
            item.equipamentos.forEach { eq ->
                val eqObj = JSONObject()
                eqObj.put("equipamento_id", eq.equipamentoId)
                eqObj.put("tag", eq.tag)
                eqObj.put("nome", eq.nome)
                eqObj.put("modelo", eq.modelo)
                eqObj.put("ambiente", eq.ambiente)
                eqObj.put("capacidade_btu", eq.capacidadeBtu)
                eqObj.put("fluido", eq.fluido)
                eqObj.put("numero_serie", eq.numeroSerie)
                eqObj.put("observacoes", eq.observacoes)

                val rotsArr = JSONArray()
                eq.rotinas.forEach { r ->
                    val rObj = JSONObject()
                    rObj.put("atividade", r.atividade)
                    rObj.put("periodicidade", r.periodicidade)
                    rObj.put("realizada", r.realizada)
                    rotsArr.put(rObj)
                }
                eqObj.put("rotinas", rotsArr)
                equipsArr.put(eqObj)
            }
            obj.put("equipamentos", equipsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeHistoricoVisitas(raw: String): List<PmocVisitaHistoricoItem> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
        return try {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val data = obj.optString("data", "").trim()
                    if (data.isEmpty()) continue
                    val equipsArr = obj.optJSONArray("equipamentos")
                    val equips = buildList {
                        if (equipsArr != null) {
                            for (j in 0 until equipsArr.length()) {
                                val eqObj = equipsArr.optJSONObject(j) ?: continue
                                val rotsArr = eqObj.optJSONArray("rotinas")
                                val rots = buildList {
                                    if (rotsArr != null) {
                                        for (k in 0 until rotsArr.length()) {
                                            val rObj = rotsArr.optJSONObject(k) ?: continue
                                            val ativ = rObj.optString("atividade", "").trim()
                                            if (ativ.isNotEmpty()) {
                                                add(
                                                    PmocVisitaRotinaSnapshot(
                                                        atividade = ativ,
                                                        periodicidade = rObj.optString("periodicidade", "Mensal"),
                                                        realizada = rObj.optBoolean("realizada", false)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                add(
                                    PmocVisitaEquipamentoSnapshot(
                                        equipamentoId = eqObj.optString("equipamento_id", ""),
                                        tag = eqObj.optString("tag", ""),
                                        nome = eqObj.optString("nome", ""),
                                        modelo = eqObj.optString("modelo", ""),
                                        ambiente = eqObj.optString("ambiente", ""),
                                        capacidadeBtu = eqObj.optInt("capacidade_btu", 0),
                                        fluido = eqObj.optString("fluido", ""),
                                        numeroSerie = eqObj.optString("numero_serie", ""),
                                        observacoes = eqObj.optString("observacoes", ""),
                                        rotinas = rots
                                    )
                                )
                            }
                        }
                    }
                    val doneIdsArr = obj.optJSONArray("equipamentos_concluidos_ids")
                    val doneIds = buildList {
                        if (doneIdsArr != null) {
                            for (m in 0 until doneIdsArr.length()) {
                                val eid = doneIdsArr.optString(m, "").trim()
                                if (eid.isNotEmpty()) add(eid)
                            }
                        }
                    }
                    val rawStatus = obj.optString("status", STATUS_CONCLUIDA).trim()
                        .ifBlank { STATUS_CONCLUIDA }
                    add(
                        PmocVisitaHistoricoItem(
                            id = obj.optString("id", ""),
                            numeroVisita = obj.optInt("numero_visita", (arr.length() - i).coerceIn(1, TOTAL_VISITAS_CICLO)),
                            data = data,
                            hora = obj.optString("hora", ""),
                            tecnicoNome = obj.optString("tecnico_nome", ""),
                            tecnicoRegistro = obj.optString("tecnico_registro", ""),
                            totalEquipamentos = obj.optInt("total_equipamentos", equips.size),
                            equipamentosConcluidos = obj.optInt("equipamentos_concluidos", equips.size),
                            totalRotinasPrevistas = obj.optInt("total_rotinas_previstas", equips.sumOf { it.rotinas.size }),
                            totalRotinasMarcadas = obj.optInt("total_rotinas_marcadas", 0),
                            observacoesResumo = obj.optString("observacoes_resumo", ""),
                            status = rawStatus,
                            equipamentosConcluidosIds = doneIds,
                            equipamentos = equips
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeResponsabilidadeTecnica(info: PmocResponsabilidadeTecnica): String {
        val obj = JSONObject()
        obj.put("tipo", info.tipo)
        obj.put("numero", info.numero.trim())
        obj.put("conselho", info.conselho.trim())
        obj.put("registro_profissional", info.registroProfissional.trim())
        obj.put("data_emissao", info.dataEmissao.trim())
        obj.put("validade", info.validade.trim())
        obj.put("observacoes", info.observacoes.trim())
        return obj.toString()
    }

    fun decodeResponsabilidadeTecnica(
        json: String,
        fallbackTipo: String = RESP_NENHUM,
        fallbackArtTrt: String = ""
    ): PmocResponsabilidadeTecnica {
        if (json.isNotBlank()) {
            try {
                val obj = JSONObject(json)
                val tipo = obj.optString("tipo", fallbackTipo).trim().uppercase(Locale.ROOT)
                    .let { if (it == RESP_ART || it == RESP_TRT) it else RESP_NENHUM }
                return PmocResponsabilidadeTecnica(
                    tipo = tipo,
                    numero = obj.optString("numero", ""),
                    conselho = obj.optString("conselho", ""),
                    registroProfissional = obj.optString("registro_profissional", ""),
                    dataEmissao = obj.optString("data_emissao", ""),
                    validade = obj.optString("validade", ""),
                    observacoes = obj.optString("observacoes", "")
                )
            } catch (_: Exception) {
            }
        }
        val cleanFallbackTipo = fallbackTipo.trim().uppercase(Locale.ROOT)
        val cleanArtTrt = fallbackArtTrt.trim()
        val inferredTipo = when {
            cleanFallbackTipo == RESP_ART || cleanFallbackTipo == RESP_TRT -> cleanFallbackTipo
            cleanArtTrt.startsWith("ART", ignoreCase = true) -> RESP_ART
            cleanArtTrt.startsWith("TRT", ignoreCase = true) -> RESP_TRT
            else -> RESP_NENHUM
        }
        return PmocResponsabilidadeTecnica(
            tipo = inferredTipo,
            numero = cleanArtTrt
        )
    }

    fun formatResponsabilidadeDisplay(
        info: PmocResponsabilidadeTecnica,
        fallbackArtTrt: String = ""
    ): String {
        if (info.isNenhum) {
            return fallbackArtTrt.trim()
        }
        val num = info.numero.trim()
        return if (num.isNotBlank()) {
            val base = "${info.tipo} Nº $num"
            val extra = info.conselho.trim().takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
            "$base$extra"
        } else {
            info.tipo
        }
    }

    fun todayBr(): String = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(Date())

    fun nowHourBr(): String = SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date())
}
