package com.priorizedev.brizza.util

import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Orcamento
import org.json.JSONObject

data class AvulsoOrcamentoData(
    val nome: String = "",
    val telefone: String = "",
    val email: String = "",
    val endereco: String = "",
    val marca: String = "",
    val capacidadeBtu: Int = 0,
    val ambiente: String = "",
    val tag: String = ""
)

object OrcamentoAvulsoHelper {
    private const val MARKER_START = "[[AVULSO_META:"
    private const val MARKER_END = "]]"

    fun isAvulso(orcamento: Orcamento): Boolean {
        return orcamento.clienteId.isBlank() || orcamento.observacoes.contains(MARKER_START)
    }

    fun getVisibleObservacoes(orcamento: Orcamento): String {
        return stripMarker(orcamento.observacoes)
    }

    fun stripMarker(observacoes: String): String {
        val idx = observacoes.indexOf(MARKER_START)
        if (idx < 0) return observacoes.trim()
        val endIdx = observacoes.indexOf(MARKER_END, idx + MARKER_START.length)
        val cleaned = if (endIdx >= 0) {
            observacoes.removeRange(idx, endIdx + MARKER_END.length)
        } else {
            observacoes.substring(0, idx)
        }
        return cleaned.trim()
    }

    fun parseAvulsoData(orcamento: Orcamento): AvulsoOrcamentoData? {
        val raw = orcamento.observacoes
        val idx = raw.indexOf(MARKER_START)
        if (idx < 0) return null
        val jsonStart = idx + MARKER_START.length
        val endIdx = raw.indexOf(MARKER_END, jsonStart)
        if (endIdx < 0) return null
        val jsonStr = raw.substring(jsonStart, endIdx)
        return try {
            val obj = JSONObject(jsonStr)
            AvulsoOrcamentoData(
                nome = obj.optString("nome", ""),
                telefone = obj.optString("telefone", ""),
                email = obj.optString("email", ""),
                endereco = obj.optString("endereco", ""),
                marca = obj.optString("marca", ""),
                capacidadeBtu = obj.optInt("capacidadeBtu", 0),
                ambiente = obj.optString("ambiente", ""),
                tag = obj.optString("tag", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeObservacoes(visibleObservacoes: String, avulsoData: AvulsoOrcamentoData?): String {
        val cleanObs = stripMarker(visibleObservacoes)
        if (avulsoData == null) return cleanObs
        val json = JSONObject().apply {
            put("nome", avulsoData.nome.trim())
            put("telefone", avulsoData.telefone.trim())
            put("email", avulsoData.email.trim())
            put("endereco", avulsoData.endereco.trim())
            put("marca", avulsoData.marca.trim())
            put("capacidadeBtu", avulsoData.capacidadeBtu)
            put("ambiente", avulsoData.ambiente.trim())
            put("tag", avulsoData.tag.trim())
        }.toString()
        val tag = "$MARKER_START$json$MARKER_END"
        return if (cleanObs.isBlank()) tag else "$cleanObs\n\n$tag"
    }

    fun resolveCliente(orcamento: Orcamento, clientes: List<Cliente>): Cliente? {
        if (orcamento.clienteId.isNotBlank()) {
            clientes.find { it.id == orcamento.clienteId }?.let { return it }
        }
        val avulso = parseAvulsoData(orcamento) ?: return null
        if (avulso.nome.isBlank()) return null
        return Cliente(
            id = "",
            nome = avulso.nome,
            documento = "",
            telefone = avulso.telefone,
            email = avulso.email,
            endereco = avulso.endereco
        )
    }

    fun resolveEquipamento(orcamento: Orcamento, equipamentos: List<Equipamento>): Equipamento? {
        if (orcamento.equipamentoId.isNotBlank()) {
            equipamentos.find { it.id == orcamento.equipamentoId }?.let { return it }
        }
        val avulso = parseAvulsoData(orcamento) ?: return null
        val hasEquipmentInfo = avulso.marca.isNotBlank() ||
            avulso.capacidadeBtu > 0 ||
            avulso.tag.isNotBlank() ||
            avulso.ambiente.isNotBlank()
        if (!hasEquipmentInfo) return null
        return Equipamento(
            id = "",
            tag = avulso.tag,
            marca = avulso.marca,
            modelo = "",
            capacidadeBtu = avulso.capacidadeBtu,
            fluidoRefrigerante = "",
            numeroSerie = "",
            clienteId = "",
            ambienteId = "",
            tipo = ""
        )
    }

    fun resolveAmbiente(
        orcamento: Orcamento,
        equipamento: Equipamento?,
        ambientes: List<Ambiente>
    ): Ambiente? {
        if (orcamento.equipamentoId.isNotBlank() && equipamento != null && equipamento.ambienteId.isNotBlank()) {
            ambientes.find { it.id == equipamento.ambienteId }?.let { return it }
        }
        val avulso = parseAvulsoData(orcamento) ?: return null
        if (avulso.ambiente.isBlank()) return null
        return Ambiente(
            id = "",
            clienteId = "",
            nome = avulso.ambiente,
            areaM2 = 0.0,
            cargaTermicaBtu = 0
        )
    }
}
