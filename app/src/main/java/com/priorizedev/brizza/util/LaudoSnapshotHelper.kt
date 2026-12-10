package com.priorizedev.brizza.util

import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Laudo
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.generateRandomId
import org.json.JSONArray
import org.json.JSONObject
import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ClienteLaudoSnapshot(
    val id: String = "",
    val nome: String = "",
    val nomeCompleto: String = "",
    val documento: String = "",
    val telefone: String = "",
    val email: String = "",
    val endereco: String = ""
) : Serializable

data class TecnicoLaudoSnapshot(
    val id: String = "",
    val nome: String = "",
    val nomeCompleto: String = "",
    val cpf: String = "",
    val creaCft: String = "",
    val telefone: String = "",
    val email: String = ""
) : Serializable

data class OrdemLaudoSnapshot(
    val id: String = "",
    val numeroOrdem: String = "",
    val tipoServico: String = "",
    val atividadeEspecifica: String = "",
    val dataAgendada: String = "",
    val dataChamado: String = "",
    val dataCriacao: Long = 0L,
    val status: String = "",
    val diagnosticoTecnico: String = "",
    val descricao: String = "",
    val equipamentoId: String = "",
    val equipamentoTag: String = "",
    val ambienteNome: String = ""
) : Serializable

data class EquipamentoLaudoSnapshot(
    val id: String = "",
    val tag: String = "",
    val marca: String = "",
    val modelo: String = "",
    val tipo: String = "",
    val capacidadeBtu: Int = 0,
    val numeroSerie: String = "",
    val fluidoRefrigerante: String = "",
    val ambienteId: String = "",
    val ambienteNome: String = ""
) : Serializable

data class ProdutoLaudoItem(
    val id: String = generateRandomId(),
    val nomeComercial: String = "",
    val fabricante: String = "",
    val finalidade: String = "",
    val observacoes: String = ""
) : Serializable

object LaudoSnapshotHelper {

    fun encodeCliente(cliente: Cliente?): String {
        if (cliente == null) return "{}"
        return JSONObject().apply {
            put("id", cliente.id)
            put("nome", cliente.nome)
            put("nome_completo", cliente.nomeCompleto)
            put("documento", cliente.documento)
            put("telefone", cliente.telefone)
            put("email", cliente.email)
            put("endereco", cliente.endereco)
        }.toString()
    }

    fun decodeCliente(laudo: Laudo, fallbackCliente: Cliente? = null): ClienteLaudoSnapshot {
        val raw = laudo.clienteSnapshotJson.trim()
        if (raw.startsWith("{")) {
            try {
                val obj = JSONObject(raw)
                val nome = obj.optString("nome", "").ifBlank { laudo.clienteNome }
                if (nome.isNotBlank() || obj.optString("id", "").isNotBlank()) {
                    return ClienteLaudoSnapshot(
                        id = obj.optString("id", laudo.clienteId),
                        nome = nome,
                        nomeCompleto = obj.optString("nome_completo", ""),
                        documento = obj.optString("documento", ""),
                        telefone = obj.optString("telefone", ""),
                        email = obj.optString("email", ""),
                        endereco = obj.optString("endereco", "")
                    )
                }
            } catch (_: Exception) {
            }
        }
        return if (fallbackCliente != null) {
            ClienteLaudoSnapshot(
                id = fallbackCliente.id,
                nome = fallbackCliente.nome,
                nomeCompleto = fallbackCliente.nomeCompleto,
                documento = fallbackCliente.documento,
                telefone = fallbackCliente.telefone,
                email = fallbackCliente.email,
                endereco = fallbackCliente.endereco
            )
        } else {
            ClienteLaudoSnapshot(
                id = laudo.clienteId,
                nome = laudo.clienteNome.ifBlank { "Cliente não informado" }
            )
        }
    }

    fun encodeTecnico(tecnico: Tecnico?): String {
        if (tecnico == null) return "{}"
        return JSONObject().apply {
            put("id", tecnico.id)
            put("nome", tecnico.nome)
            put("nome_completo", tecnico.nomeCompleto)
            put("cpf", tecnico.cpf)
            put("crea_cft", tecnico.creaCft)
            put("telefone", tecnico.telefone)
            put("email", tecnico.email)
        }.toString()
    }

    fun decodeTecnico(laudo: Laudo, fallbackTecnico: Tecnico? = null): TecnicoLaudoSnapshot {
        val raw = laudo.tecnicoSnapshotJson.trim()
        if (raw.startsWith("{")) {
            try {
                val obj = JSONObject(raw)
                val nome = obj.optString("nome", "").ifBlank { laudo.tecnicoNome }
                if (nome.isNotBlank() || obj.optString("id", "").isNotBlank()) {
                    return TecnicoLaudoSnapshot(
                        id = obj.optString("id", laudo.tecnicoId),
                        nome = nome,
                        nomeCompleto = obj.optString("nome_completo", ""),
                        cpf = obj.optString("cpf", ""),
                        creaCft = obj.optString("crea_cft", ""),
                        telefone = obj.optString("telefone", ""),
                        email = obj.optString("email", "")
                    )
                }
            } catch (_: Exception) {
            }
        }
        return if (fallbackTecnico != null) {
            TecnicoLaudoSnapshot(
                id = fallbackTecnico.id,
                nome = fallbackTecnico.nome,
                nomeCompleto = fallbackTecnico.nomeCompleto,
                cpf = fallbackTecnico.cpf,
                creaCft = fallbackTecnico.creaCft,
                telefone = fallbackTecnico.telefone,
                email = fallbackTecnico.email
            )
        } else {
            TecnicoLaudoSnapshot(
                id = laudo.tecnicoId,
                nome = laudo.tecnicoNome.ifBlank { "Não informado" }
            )
        }
    }

    fun buildOrdensSnapshot(
        selectedOrdens: List<OrdemServico>,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>
    ): List<OrdemLaudoSnapshot> {
        val equipMap = equipamentos.associateBy { it.id }
        val ambMap = ambientes.associateBy { it.id }
        return selectedOrdens.map { ord ->
            val eq = equipMap[ord.equipamentoId]
            val amb = eq?.let { ambMap[it.ambienteId] }
            OrdemLaudoSnapshot(
                id = ord.id,
                numeroOrdem = ord.numeroOrdem,
                tipoServico = ord.tipoServico,
                atividadeEspecifica = ord.atividadeEspecifica,
                dataAgendada = ord.dataAgendada,
                dataChamado = ord.dataChamado,
                dataCriacao = ord.dataCriacao,
                status = ord.status,
                diagnosticoTecnico = ord.diagnosticoTecnico,
                descricao = ord.descricao,
                equipamentoId = ord.equipamentoId,
                equipamentoTag = eq?.tag.orEmpty(),
                ambienteNome = amb?.nome.orEmpty()
            )
        }
    }

    fun buildEquipamentosSnapshot(
        selectedOrdens: List<OrdemServico>,
        equipamentos: List<Equipamento>,
        ambientes: List<Ambiente>
    ): List<EquipamentoLaudoSnapshot> {
        val equipMap = equipamentos.associateBy { it.id }
        val ambMap = ambientes.associateBy { it.id }
        return selectedOrdens
            .mapNotNull { ord -> equipMap[ord.equipamentoId] }
            .distinctBy { it.id }
            .map { eq ->
                val amb = ambMap[eq.ambienteId]
                EquipamentoLaudoSnapshot(
                    id = eq.id,
                    tag = eq.tag,
                    marca = eq.marca,
                    modelo = eq.modelo,
                    tipo = eq.tipo,
                    capacidadeBtu = eq.capacidadeBtu,
                    numeroSerie = eq.numeroSerie,
                    fluidoRefrigerante = eq.fluidoRefrigerante,
                    ambienteId = eq.ambienteId,
                    ambienteNome = amb?.nome.orEmpty()
                )
            }
    }

    fun encodeOrdens(ordens: List<OrdemLaudoSnapshot>): String {
        val arr = JSONArray()
        ordens.forEach { ord ->
            arr.put(
                JSONObject().apply {
                    put("id", ord.id)
                    put("numero_ordem", ord.numeroOrdem)
                    put("tipo_servico", ord.tipoServico)
                    put("atividade_especifica", ord.atividadeEspecifica)
                    put("data_agendada", ord.dataAgendada)
                    put("data_chamado", ord.dataChamado)
                    put("data_criacao", ord.dataCriacao)
                    put("status", ord.status)
                    put("diagnostico_tecnico", ord.diagnosticoTecnico)
                    put("descricao", ord.descricao)
                    put("equipamento_id", ord.equipamentoId)
                    put("equipamento_tag", ord.equipamentoTag)
                    put("ambiente_nome", ord.ambienteNome)
                }
            )
        }
        return arr.toString()
    }

    fun decodeOrdens(rawJson: String): List<OrdemLaudoSnapshot> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        return try {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        OrdemLaudoSnapshot(
                            id = obj.optString("id", ""),
                            numeroOrdem = obj.optString("numero_ordem", ""),
                            tipoServico = obj.optString("tipo_servico", ""),
                            atividadeEspecifica = obj.optString("atividade_especifica", ""),
                            dataAgendada = obj.optString("data_agendada", ""),
                            dataChamado = obj.optString("data_chamado", ""),
                            dataCriacao = obj.optLong("data_criacao", 0L),
                            status = obj.optString("status", ""),
                            diagnosticoTecnico = obj.optString("diagnostico_tecnico", ""),
                            descricao = obj.optString("descricao", ""),
                            equipamentoId = obj.optString("equipamento_id", ""),
                            equipamentoTag = obj.optString("equipamento_tag", ""),
                            ambienteNome = obj.optString("ambiente_nome", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeEquipamentos(equipamentos: List<EquipamentoLaudoSnapshot>): String {
        val arr = JSONArray()
        equipamentos.forEach { eq ->
            arr.put(
                JSONObject().apply {
                    put("id", eq.id)
                    put("tag", eq.tag)
                    put("marca", eq.marca)
                    put("modelo", eq.modelo)
                    put("tipo", eq.tipo)
                    put("capacidade_btu", eq.capacidadeBtu)
                    put("numero_serie", eq.numeroSerie)
                    put("fluido_refrigerante", eq.fluidoRefrigerante)
                    put("ambiente_id", eq.ambienteId)
                    put("ambiente_nome", eq.ambienteNome)
                }
            )
        }
        return arr.toString()
    }

    fun decodeEquipamentos(rawJson: String): List<EquipamentoLaudoSnapshot> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        return try {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        EquipamentoLaudoSnapshot(
                            id = obj.optString("id", ""),
                            tag = obj.optString("tag", ""),
                            marca = obj.optString("marca", ""),
                            modelo = obj.optString("modelo", ""),
                            tipo = obj.optString("tipo", ""),
                            capacidadeBtu = obj.optInt("capacidade_btu", 0),
                            numeroSerie = obj.optString("numero_serie", ""),
                            fluidoRefrigerante = obj.optString("fluido_refrigerante", ""),
                            ambienteId = obj.optString("ambiente_id", ""),
                            ambienteNome = obj.optString("ambiente_nome", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeProdutos(produtos: List<ProdutoLaudoItem>): String {
        val arr = JSONArray()
        produtos.forEach { prod ->
            arr.put(
                JSONObject().apply {
                    put("id", prod.id)
                    put("nome_comercial", prod.nomeComercial)
                    put("fabricante", prod.fabricante)
                    put("finalidade", prod.finalidade)
                    put("observacoes", prod.observacoes)
                }
            )
        }
        return arr.toString()
    }

    fun decodeProdutos(rawJson: String): List<ProdutoLaudoItem> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        return try {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        ProdutoLaudoItem(
                            id = obj.optString("id", generateRandomId()),
                            nomeComercial = obj.optString("nome_comercial", ""),
                            fabricante = obj.optString("fabricante", ""),
                            finalidade = obj.optString("finalidade", ""),
                            observacoes = obj.optString("observacoes", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseDateStartOfDayMillis(raw: String): Long? {
        val clean = raw.trim().substringBefore("T").substringBefore(" ")
        if (clean.isBlank()) return null
        val patterns = listOf("dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy")
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.getDefault()).apply {
                    isLenient = false
                }
                val parsed = sdf.parse(clean)
                if (parsed != null) {
                    return toStartOfDayMillis(parsed.time)
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun toStartOfDayMillis(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun isOrdemConcluida(ordem: OrdemServico): Boolean {
        val norm = ordem.status.trim().lowercase(Locale.getDefault())
        return norm == "concluída" || norm == "concluida"
    }

    fun resolveOrdemReferenceDateMillis(ordem: OrdemServico): Long {
        return parseDateStartOfDayMillis(ordem.dataAgendada)
            ?: parseDateStartOfDayMillis(ordem.dataChamado)
            ?: toStartOfDayMillis(ordem.dataCriacao)
    }

    fun resolveOrdemDateDisplay(ordem: OrdemServico): String {
        val agendada = ordem.dataAgendada.trim()
        if (agendada.isNotBlank()) return agendada.substringBefore(" ")
        val chamado = ordem.dataChamado.trim()
        if (chamado.isNotBlank()) return chamado.substringBefore(" ")
        return if (ordem.dataCriacao > 0L) {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ordem.dataCriacao))
        } else {
            "-"
        }
    }

    fun resolveOrdemSnapshotDateDisplay(ordem: OrdemLaudoSnapshot): String {
        val agendada = ordem.dataAgendada.trim()
        if (agendada.isNotBlank()) return agendada.substringBefore(" ")
        val chamado = ordem.dataChamado.trim()
        if (chamado.isNotBlank()) return chamado.substringBefore(" ")
        return if (ordem.dataCriacao > 0L) {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ordem.dataCriacao))
        } else {
            "-"
        }
    }

    fun isOrdemInPeriodo(ordem: OrdemServico, periodoInicio: String, periodoFim: String): Boolean {
        val startMillis = parseDateStartOfDayMillis(periodoInicio)
        val endMillis = parseDateStartOfDayMillis(periodoFim)
        if (startMillis == null && endMillis == null) return true
        val ordemDay = resolveOrdemReferenceDateMillis(ordem)
        if (startMillis != null && ordemDay < startMillis) return false
        if (endMillis != null && ordemDay > endMillis) return false
        return true
    }

    fun formatPeriodoLabel(inicio: String, fim: String): String {
        val i = inicio.trim()
        val f = fim.trim()
        return when {
            i.isNotBlank() && f.isNotBlank() -> "$i a $f"
            i.isNotBlank() -> "A partir de $i"
            f.isNotBlank() -> "Até $f"
            else -> "Não informado"
        }
    }
}
