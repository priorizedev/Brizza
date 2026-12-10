package com.priorizedev.brizza.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import java.io.Serializable

@Entity(tableName = "clientes")
data class Cliente(
    @PrimaryKey 
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "nome") val nome: String,
    @Json(name = "documento") val documento: String, // CPF/CNPJ
    @Json(name = "telefone") val telefone: String,
    @Json(name = "email") val email: String,
    @Json(name = "endereco") val endereco: String,
    @Json(name = "nome_completo") val nomeCompleto: String = "",
    @Json(name = "tipo_pessoa") val tipoPessoa: String = "Física",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "favorito") val favorito: Boolean = false,
    @Json(name = "observacoes") val observacoes: String = "",
    @Json(name = "cidade") val cidade: String = "",
    @Json(name = "uf") val uf: String = "",
    @Json(name = "acesso_ativo") val acessoAtivo: Boolean = false,
    @Json(name = "email_acesso") val emailAcesso: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis()
) : Serializable

@Entity(
    tableName = "ambientes",
    foreignKeys = [
        ForeignKey(
            entity = Cliente::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Ambiente(
    @PrimaryKey 
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "nome") val nome: String, // e.g. "Sala 101", "Servidor"
    @Json(name = "area_m2") val areaM2: Double,
    @Json(name = "carga_termica_btu") val cargaTermicaBtu: Int,
    @Json(name = "fixos") val fixos: Int = 0,
    @Json(name = "flutuantes") val flutuantes: Int = 0,
    @Json(name = "janelas") val janelas: Int = 0,
    @Json(name = "portas") val portas: Int = 0,
    @Json(name = "fontes_calor") val fontesCalor: Int = 0,
    @Json(name = "incidencia_solar") val incidenciaSolar: String = "Baixa", // "Baixa", "Média", "Alta"
    @Json(name = "endereco") val endereco: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis()
) : Serializable

@Entity(
    tableName = "equipamentos",
    foreignKeys = [
        ForeignKey(
            entity = Cliente::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Equipamento(
    @PrimaryKey 
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "ambiente_id") val ambienteId: String, // Refers to Ambiente but is simplified (not forced cascade for easier deletion of ambients)
    @Json(name = "tag") val tag: String, // e.g. "AC-01"
    @Json(name = "marca") val marca: String,
    @Json(name = "modelo") val modelo: String,
    @Json(name = "numero_serie") val numeroSerie: String,
    @Json(name = "tipo") val tipo: String, // "Split", "Janela", "Cassete", "Piso Teto", "Chiller"
    @Json(name = "capacidade_btu") val capacidadeBtu: Int,
    @Json(name = "fluido_refrigerante") val fluidoRefrigerante: String, // "R-410A", "R-22", "R-32", etc.
    @Json(name = "status") val status: String = "Ativo", // "Ativo", "Inativo", "Manutenção"
    @Json(name = "data_instalacao") val dataInstalacao: String = "",
    @Json(name = "observacoes") val observacoes: String = "",
    @Json(name = "potencia_w") val potenciaW: String = "",
    @Json(name = "tensao") val tensao: String = "220",
    @Json(name = "sistema") val sistema: String = "Inverter",
    @Json(name = "ciclo") val ciclo: String = "Frio",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "foto_etiqueta_interna") val fotoEtiquetaInterna: String = "",
    @Json(name = "foto_etiqueta_externa") val fotoEtiquetaExterna: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis(),
    @Json(ignore = true) val qrCodeGerado: Boolean = false
) : Serializable {
    private fun parseFotoField(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()
        return if (trimmed.startsWith("[")) {
            try {
                val arr = org.json.JSONArray(trimmed)
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i)
                        if (item.isNotBlank()) add(item)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            listOf(trimmed)
        }
    }

    fun getFotos(): List<String> {
        return (parseFotoField(fotoEtiquetaInterna) + parseFotoField(fotoEtiquetaExterna))
            .filter { it.isNotBlank() }
            .take(4)
    }

    fun withFotos(novasFotos: List<String>): Equipamento {
        val clean = novasFotos.filter { it.isNotBlank() }.take(4)
        return when (clean.size) {
            0 -> copy(fotoEtiquetaInterna = "", fotoEtiquetaExterna = "")
            1 -> copy(fotoEtiquetaInterna = clean[0], fotoEtiquetaExterna = "")
            2 -> copy(fotoEtiquetaInterna = clean[0], fotoEtiquetaExterna = clean[1])
            else -> {
                val arr = org.json.JSONArray()
                clean.drop(1).forEach { arr.put(it) }
                copy(fotoEtiquetaInterna = clean[0], fotoEtiquetaExterna = arr.toString())
            }
        }
    }
}

fun generateNextEquipmentTag(clientEquipamentos: List<Equipamento>): String {
    val existingTags = clientEquipamentos.map { it.tag.trim().uppercase() }.toSet()
    val maxAcNumber = clientEquipamentos.mapNotNull { eq ->
        Regex("""^AC-(\d+)$""", RegexOption.IGNORE_CASE)
            .find(eq.tag.trim())
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
    }.maxOrNull() ?: 0
    var candidate = maxOf(clientEquipamentos.size + 1, maxAcNumber + 1)
    while ("AC-${candidate.toString().padStart(2, '0')}" in existingTags) {
        candidate++
    }
    return "AC-${candidate.toString().padStart(2, '0')}"
}

@Entity(tableName = "tecnicos")
data class Tecnico(
    @PrimaryKey 
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "nome") val nome: String, // Nome para exibição (obg)
    @Json(name = "nome_completo") val nomeCompleto: String = "",
    @Json(name = "cpf") val cpf: String = "",
    @Json(name = "data_nascimento") val dataNascimento: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "telefone") val telefone: String = "", // Contato
    @Json(name = "crea_cft") val creaCft: String = "", // Registro CFT/CREA
    @Json(name = "tem_cnh") val temCnh: Boolean = false, // CNH (toggle)
    @Json(name = "disponivel_viagens") val disponivelViagens: Boolean = false, // Disponível para viagens (toggle)
    @Json(name = "obs") val obs: String = "", // Obs
    @Json(name = "status") val status: String = "Ativo", // Status: Ativo / Inativo
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "assinatura_digital") val assinaturaDigital: String = ""
) : Serializable

fun generateRandomId(): String {
    val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    return (1..15).map { chars.random() }.joinToString("")
}

fun generateOrdemServicoId(): String {
    return generateRandomId()
}

fun generateRandomNumeroOrdem(): String {
    val part1 = (1000..9999).random()
    val part2 = (0..9).random()
    return "$part1-$part2"
}

@Entity(
    tableName = "ordens_servico",
    foreignKeys = [
        ForeignKey(
            entity = Cliente::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class OrdemServico(
    @PrimaryKey 
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "numero_ordem") val numeroOrdem: String = generateRandomNumeroOrdem(),
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "tecnico_id") val tecnicoId: String,
    @Json(name = "equipamento_id") val equipamentoId: String,
    @Json(name = "tipo_servico") val tipoServico: String, // "Preventiva", "Corretiva", "Instalação", "Orçamento"
    @Json(name = "atividade_especifica") val atividadeEspecifica: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis(),
    @Json(name = "data_conc_agen") val dataAgendada: String,
    @Json(name = "descricao") val descricao: String,
    @Json(name = "status") val status: String, // "Aberta", "Em Andamento", "Concluída", "Cancelada"
    @Json(name = "diagnostico_tecnico") val diagnosticoTecnico: String = "",
    @Json(name = "pecas_trocadas") val pecasTrocadas: String = "",
    @Json(name = "valor_servico") val valorServico: Double = 0.0,
    @Json(name = "assinatura_digital") val assinaturaDigital: String = "", // Base64 signature
    @Json(name = "assinatura_cliente_nome") val assinaturaClienteNome: String = "",
    @Json(name = "data_chamado") val dataChamado: String = "",
    @Json(name = "prioridade") val prioridade: String = "Média",
    @Json(name = "descricao_resumida") val descricaoResumida: String = "",
    @Json(name = "corrente_eletrica") val correnteEletrica: String = "",
    @Json(name = "temperatura") val temperatura: String = "",
    @Json(name = "pressao_gas_alta") val pressaoGasAlta: String = "",
    @Json(name = "pressao_gas_baixa") val pressaoGasBaixa: String = "",
    @Json(name = "fotos") val fotos: String = "", // Coluna única armazenando lista de URLs em JSON Array ["url1", "url2", ...]
    @Json(name = "usuario_email") val usuarioEmail: String = ""
) : Serializable {
    fun getFotos(): List<String> {
        if (fotos.isBlank()) return emptyList()
        return try {
            val trimmed = fotos.trim()
            if (trimmed.startsWith("[")) {
                val arr = org.json.JSONArray(trimmed)
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i)
                    if (item.isNotBlank()) list.add(item)
                }
                list
            } else if (trimmed.contains("||")) {
                trimmed.split("||").filter { it.isNotBlank() }
            } else {
                listOf(trimmed)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun withFotos(novasFotos: List<String>): OrdemServico {
        val f = novasFotos.filter { it.isNotBlank() }.take(10)
        val jsonArray = org.json.JSONArray()
        f.forEach { jsonArray.put(it) }
        return copy(fotos = jsonArray.toString())
    }
}

@Entity(
    tableName = "pmoc_reports",
    foreignKeys = [
        ForeignKey(
            entity = Cliente::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PmocReport(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "numero_pmoc") val numeroPmoc: String, // e.g. "PMOC-2026-0001"
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "tecnico_id") val tecnicoId: String = "",
    @Json(name = "data_geracao") val dataGeracao: Long = System.currentTimeMillis(),
    @Json(name = "mes_ref") val mesRef: String, // e.g. "Dezembro/2026"
    @Json(name = "art_trt") val artTrt: String = "",
    @Json(name = "tipo_responsabilidade") val tipoResponsabilidade: String = "NENHUM", // "NENHUM", "ART", "TRT"
    @Json(name = "responsabilidade_tecnica_json") val responsabilidadeTecnicaJson: String = "",
    @Json(name = "assinatura_digital_tecnico") val assinaturaDigitalTecnico: String = "", // Base64
    @Json(name = "assinatura_digital_cliente") val assinaturaDigitalCliente: String = "", // Base64
    @Json(name = "equipamentos_selecionados_ids") val equipamentosSelecionadosIds: String = "", // Comma-separated equipment IDs
    @Json(name = "procedimentos_operacionais_json") val procedimentosOperacionaisJson: String = "", // JSON array of operational procedures
    @Json(name = "procedimentos_emergenciais_json") val procedimentosEmergenciaisJson: String = "", // JSON array of emergency procedures
    @Json(name = "ultima_visita") val ultimaVisita: String = "",
    @Json(name = "total_visitas") val totalVisitas: Int = 0,
    @Json(name = "historico_visitas_json") val historicoVisitasJson: String = "[]",
    @Json(name = "usuario_email") val usuarioEmail: String = ""
) : Serializable

@Entity(
    tableName = "pmoc_equipamentos",
    foreignKeys = [
        ForeignKey(
            entity = PmocReport::class,
            parentColumns = ["id"],
            childColumns = ["pmocId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PmocEquipamento(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "pmoc_id") val pmocId: String,
    @Json(name = "numero_pmoc") val numeroPmoc: String = "",
    @Json(name = "equipamento_id") val equipamentoId: String,
    @Json(name = "equipamento_tag") val equipamentoTag: String = "",
    @Json(name = "equipamento_nome") val equipamentoNome: String = "",
    @Json(name = "ambiente_nome") val ambienteNome: String = "",
    @Json(name = "rotinas_json") val rotinasJson: String = "[]", // JSON array with routines, scheduled dates, and logbook executions
    @Json(name = "observacoes") val observacoes: String = "",
    @Json(name = "ultima_visita") val ultimaVisita: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = ""
) : Serializable

@Entity(tableName = "usuarios")
data class Usuario(
    @PrimaryKey 
    @Json(name = "email") val email: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "usuario_id") val usuarioId: String,
    @Json(name = "premium_ativo") val premiumAtivo: Boolean = false,
    @Json(name = "plano_ativo") val planoAtivo: String = "FREE",
    @Json(name = "is_dark_mode") val isDarkMode: Boolean = false,
    @Json(name = "data_registro") val dataRegistro: String,
    @Json(name = "ultimo_acesso") val ultimoAcesso: String? = null,
    @Json(name = "plano_manual") val planoManual: String = "",
    @Json(name = "customer_id") val customerId: String? = null,
    @Json(name = "stripe_subscription_id") val stripeSubscriptionId: String? = null,
    @Json(name = "faturamento_data") val faturamentoData: String? = null,
    @Json(name = "cartao_final") val cartaoFinal: String? = null,
    @Json(name = "cartao_bandeira") val cartaoBandeira: String? = null,
    @Json(name = "assinatura_digital") val assinaturaDigital: String? = null,
    @Json(name = "tipo_conta") val tipoConta: String = "TECNICO",
    @Json(name = "metodo_pagamento") val metodoPagamento: String? = null,
    @Json(name = "ja_foi_premium") val jaFoiPremium: Boolean = false
) : Serializable

fun Usuario.isManualPremium(): Boolean {
    val manual = planoManual.trim().lowercase(java.util.Locale.getDefault())
    if (manual.isNotBlank() && manual != "free" && manual != "gratis" && manual != "nenhum" && manual != "false" && manual != "0") {
        return true
    }
    val plan = planoAtivo.trim().uppercase(java.util.Locale.getDefault())
    if (plan == "PREMIUM_MANUAL" || plan == "TESTE_PREMIUM" || plan == "MANUAL" || plan == "VIP") {
        return true
    }
    return false
}

@Entity(tableName = "pecas")
data class Peca(
    @PrimaryKey 
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "nome") val nome: String,
    @Json(name = "marca") val marca: String,
    @Json(name = "preco") val preco: Double,
    @Json(name = "detalhes") val detalhes: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "unidade") val unidade: String = "UN",
    @Json(ignore = true) val quantidade: Double = 1.0
) : Serializable

@Entity(
    tableName = "programas_preventivos",
    foreignKeys = [
        ForeignKey(
            entity = Cliente::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ProgramaPreventivo(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "ambiente_id") val ambienteId: String = "",
    @Json(name = "equipamento_id") val equipamentoId: String = "",
    @Json(name = "data_agendada") val dataAgendada: String, // format "dd/MM/yyyy"
    @Json(name = "periodo") val periodo: String, // "3 meses", "6 meses", "1 ano", "2 anos"
    @Json(name = "ordem_servico_original_id") val ordemServicoOriginalId: String = "",
    @Json(name = "ordem_servico_criada_id") val ordemServicoCriadaId: String = "",
    @Json(name = "ativo") val ativo: Boolean = true,
    @Json(name = "cancelado") val cancelado: Boolean = false,
    @Json(name = "notificar_cliente") val notificarCliente: Boolean = false,
    @Json(name = "notificar_app") val notificarApp: Boolean = true,
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "status") val status: String = "Pendente", // "Pendente" or "Concluído"
    @Json(name = "tecnico_id") val tecnicoId: String = "",
    @Json(name = "equipamentos_serialized") val equipamentosSerialized: String = "" // Format: "eq1|Pendente|;eq2|Concluído|10/06/2026"
) : Serializable

@Entity(tableName = "marcas_equipamentos")
data class MarcaEquipamento(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "nome") val nome: String,
    @Json(name = "usuario_email") val usuarioEmail: String? = ""
) : Serializable


@Entity(tableName = "log_versao")
data class LogVersao(
    @PrimaryKey
    @Json(name = "id") val id: Int,
    @Json(name = "versao") val versao: String,
    @Json(name = "data") val data: String,
    @Json(name = "alteracoes") val alteracoes: String, // Newline-separated items for easy grid-editing in Supabase
    @Json(name = "versao_id") val versao_id: String? = null,
    @Json(name = "versão_id") val versao_id_accent: String? = null
) : Serializable {
    val effectiveVersaoId: String
        get() = versao_id ?: versao_id_accent ?: versao
}

data class LogVersaoRemoteDto(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "versao") val versao: String? = null,
    @Json(name = "data") val data: String? = null,
    @Json(name = "alteracoes") val alteracoes: String? = null,
    @Json(name = "versao_id") val versao_id: String? = null,
    @Json(name = "versão_id") val versao_id_accent: String? = null
) : Serializable {
    fun toLogVersaoOrNull(): LogVersao? {
        val safeId = id ?: return null
        val safeVersao = (versao ?: versao_id ?: versao_id_accent).orEmpty().trim()
        val safeData = data.orEmpty().trim()
        val safeAlteracoes = alteracoes.orEmpty().trim()
        if (safeVersao.isBlank() && safeAlteracoes.isBlank()) return null
        return LogVersao(
            id = safeId,
            versao = safeVersao.ifBlank { safeId.toString() },
            data = safeData,
            alteracoes = safeAlteracoes,
            versao_id = versao_id,
            versao_id_accent = versao_id_accent
        )
    }
}


data class ConfigPlano(
    @Json(name = "id") val id: Int = 1,
    @Json(name = "valor_mensal") val valorMensal: String = "R$ 19,90",
    @Json(name = "valor_anual") val valorAnual: String = "R$ 189,90",
    @Json(name = "subtexto_anual") val subtextoAnual: String = "Equivale a R$ 15,82/mês • Economize R$ 48,90 ao ano",
    @Json(name = "beneficios") val beneficios: String = "Clientes e equipamentos ILIMITADOS\nOrdens de serviço e técnicos ilimitados\nAdicionar logo da empresa nos documentos e PDFs\nAnexo de fotos em alta resolução nas ordens\nCriação de programas preventivos e PMOC\nEmissão de documentos, laudos e orçamentos\nLeitor de etiquetas com IA e scanner/gerador de QR Code",
    @Json(name = "tag_desconto") val tagDesconto: String = "-20%"
) : Serializable

data class AppConfig(
    @Json(name = "id") val id: Int = 1,
    @Json(name = "latest_version") val latestVersion: String = "1.27",
    @Json(name = "maintenance_enabled") val maintenanceEnabled: Boolean = false,
    @Json(name = "maintenance_message") val maintenanceMessage: String = "Estamos atualizando o sistema.",
    @Json(name = "maintenance_until") val maintenanceUntil: String = "",
    @Json(name = "download_url") val downloadUrl: String = "",
    @Json(name = "changelog") val changelog: String = ""
) : Serializable


@Entity(tableName = "laudos")
data class Laudo(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "tipo") val tipo: String = "Higienização",
    @Json(name = "numero_laudo") val numeroLaudo: String = "",
    @Json(name = "cliente_id") val clienteId: String = "",
    @Json(name = "tecnico_id") val tecnicoId: String = "",
    @Json(name = "cliente_nome") val clienteNome: String = "",
    @Json(name = "tecnico_nome") val tecnicoNome: String = "",
    @Json(name = "periodo_inicio") val periodoInicio: String = "",
    @Json(name = "periodo_fim") val periodoFim: String = "",
    @Json(name = "data_emissao") val dataEmissao: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis(),
    @Json(name = "status") val status: String = "Emitido",
    @Json(name = "quantidade_equipamentos") val quantidadeEquipamentos: Int = 0,
    @Json(name = "cliente_snapshot_json") val clienteSnapshotJson: String = "{}",
    @Json(name = "tecnico_snapshot_json") val tecnicoSnapshotJson: String = "{}",
    @Json(name = "ordens_json") val ordensJson: String = "[]",
    @Json(name = "equipamentos_json") val equipamentosJson: String = "[]",
    @Json(name = "produtos_json") val produtosJson: String = "[]",
    @Json(name = "metodos") val metodos: String = "",
    @Json(name = "observacoes") val observacoes: String = "",
    @Json(name = "recomendacoes") val recomendacoes: String = "",
    @Json(name = "design") val design: String = "Personalizado",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "assinatura_digital_tecnico") val assinaturaDigitalTecnico: String = "",
    @Json(name = "assinatura_digital_cliente") val assinaturaDigitalCliente: String = ""
) : Serializable


@Entity(tableName = "servicos_realizados")
data class ServicoRealizado(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "descricao") val descricao: String,
    @Json(name = "valor") val valor: Double,
    @Json(name = "tempo_estimado") val tempoEstimado: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = ""
) : Serializable


@Entity(tableName = "orcamentos")
data class Orcamento(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "numero_orcamento") val numeroOrcamento: String,
    @Json(name = "cliente_id") val clienteId: String = "",
    @Json(name = "equipamento_id") val equipamentoId: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis(),
    @Json(name = "validade_dias") val validadeDias: Int = 10,
    @Json(name = "status") val status: String = "Pendente", // "Pendente", "Aprovado", "Rejeitado"
    @Json(name = "itens_serialized") val itensSerialized: String = "", // format: "desc1;qty1;val1|desc2;qty2;val2"
    @Json(name = "desconto") val desconto: Double = 0.0,
    @Json(name = "valor_total") val valorTotal: Double = 0.0,
    @Json(name = "observacoes") val observacoes: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "design") val design: String = "Clássico Teal"
) : Serializable

data class OrcamentoDto(
    @Json(name = "id") val id: String,
    @Json(name = "numero_orcamento") val numeroOrcamento: String,
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "equipamento_id") val equipamentoId: String,
    @Json(name = "data_criacao") val dataCriacao: Long,
    @Json(name = "validade_dias") val validadeDias: Int,
    @Json(name = "status") val status: String,
    @Json(name = "itens_serialized") val itensSerialized: String,
    @Json(name = "desconto") val desconto: Double,
    @Json(name = "valor_total") val valorTotal: Double,
    @Json(name = "observacoes") val observacoes: String,
    @Json(name = "usuario_email") val usuarioEmail: String,
    @Json(name = "design") val design: String = "Clássico Teal"
) : Serializable

fun getAtividadesEspecificas(tipoServico: String): List<String> {
    return when (tipoServico.trim().lowercase()) {
        "corretiva" -> listOf(
            "Troca de capacitor",
            "Carga de gás refrigerante",
            "Correção de vazamento de gás",
            "Reparo elétrico",
            "Troca de sensor de temperatura",
            "Diagnóstico de defeito",
            "Troca de compressor",
            "Troca de placa eletrônica",
            "Troca de motor ou turbina",
            "Desobstrução do dreno",
            "Correção de falha de refrigeração",
            "Correção de ruído ou vibração",
            "Reparo de tubulação",
            "Correção de falha de comunicação",
            "Higienização completa do equipamento",
            "Limpeza dos filtros",
            "Higienização de evaporadora",
            "Higienização de condensadora",
            "Outro reparo"
        )
        "preventiva", "programada" -> listOf(
            "Higienização completa do equipamento",
            "Limpeza de filtros",
            "Higienização de evaporadora",
            "Higienização de evaporadora e condensadora",
            "Limpeza de condensadora",
            "Limpeza e desobstrução do dreno",
            "Verificação de pressão do refrigerante",
            "Inspeção de vazamentos",
            "Limpeza de bandeja de condensado",
            "Verificação das conexões elétricas",
            "Medição de tensão e corrente",
            "Verificação de capacitores",
            "Inspeção de motores e ventiladores",
            "Verificação de ruídos e vibrações",
            "Verificação de temperatura e desempenho",
            "Inspeção geral do equipamento"
        )
        "instalação", "instalacao" -> listOf(
            "Instalação de ar-condicionado Split",
            "Instalação de ar-condicionado Multi Split",
            "Instalação de ar-condicionado Cassete",
            "Instalação de ar-condicionado Piso-Teto",
            "Instalação de ar-condicionado de janela",
            "Desinstalação de equipamento",
            "Instalação de tubulação embutida",
            "Instalação de sistema dutado",
            "Instalação de condensadora",
            "Instalação de evaporadora",
            "Instalação de tubulação frigorígena",
            "Instalação de linha de dreno",
            "Instalação de infraestrutura elétrica",
            "Fixação de suportes",
            "Execução de vácuo no sistema",
            "Teste de estanqueidade",
            "Comissionamento e teste de funcionamento",
            "Remanejamento de equipamento",
            "Outro serviço de instalação"
        )
        "orçamento", "orcamento" -> listOf(
            "Orçamento para manutenção corretiva",
            "Orçamento para manutenção preventiva",
            "Orçamento para instalação",
            "Orçamento para substituição de equipamento",
            "Orçamento para troca de compressor",
            "Orçamento para carga de gás",
            "Orçamento para correção de vazamento",
            "Orçamento para higienização",
            "Orçamento para limpeza de dutos",
            "Orçamento para adequação elétrica",
            "Orçamento para remanejamento",
            "Orçamento para contrato de PMOC",
            "Vistoria técnica para orçamento",
            "Levantamento de equipamentos",
            "Outro serviço para orçamento"
        )
        else -> emptyList()
    }
}

val ORCAMENTO_DOCUMENT_TITLE_OPTIONS = listOf(
    "Orçamento",
    "Proposta comercial",
    "Proposta",
    "Cotação de serviços",
    "Cotação de peças"
)

const val DEFAULT_ORCAMENTO_DOCUMENT_TITLE = "Orçamento"

data class Empresa(
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "nome") val nome: String,
    @Json(name = "cnpj") val cnpj: String = "",
    @Json(name = "telefone") val telefone: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "slogan") val slogan: String = "",
    @Json(name = "cidade") val cidade: String = "",
    @Json(name = "uf") val uf: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "cor_padrao") val corPadrao: String = "#0284C7",
    @Json(name = "uso_ia") val usoIa: String = "",
    @Json(name = "logo_url") val logoUrl: String = "",
    @Json(name = "titulo_orcamento") val tituloOrcamento: String = DEFAULT_ORCAMENTO_DOCUMENT_TITLE
) : Serializable {
    fun toConfigUpsertDto() = EmpresaConfigUpsertDto(
        id = id,
        nome = nome,
        cnpj = cnpj,
        telefone = telefone,
        email = email,
        slogan = slogan,
        cidade = cidade,
        uf = uf,
        usuarioEmail = usuarioEmail,
        corPadrao = corPadrao,
        logoUrl = logoUrl,
        tituloOrcamento = tituloOrcamento.trim().ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
    )

    fun toSemTituloDto() = EmpresaSemTituloDto(
        id = id,
        nome = nome,
        cnpj = cnpj,
        telefone = telefone,
        email = email,
        slogan = slogan,
        cidade = cidade,
        uf = uf,
        usuarioEmail = usuarioEmail,
        corPadrao = corPadrao,
        logoUrl = logoUrl
    )

    fun toSemLogoDto() = EmpresaSemLogoDto(
        id = id,
        nome = nome,
        cnpj = cnpj,
        telefone = telefone,
        email = email,
        slogan = slogan,
        cidade = cidade,
        uf = uf,
        usuarioEmail = usuarioEmail,
        corPadrao = corPadrao
    )

    fun toSemCorDto() = EmpresaSemCorDto(
        id = id,
        nome = nome,
        cnpj = cnpj,
        telefone = telefone,
        email = email,
        slogan = slogan,
        cidade = cidade,
        uf = uf,
        usuarioEmail = usuarioEmail
    )

    fun toCoreDto() = EmpresaCoreDto(
        id = id,
        nome = nome,
        cnpj = cnpj,
        telefone = telefone,
        email = email,
        usuarioEmail = usuarioEmail
    )
}

data class EmpresaConfigUpsertDto(
    @Json(name = "id") val id: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "cnpj") val cnpj: String = "",
    @Json(name = "telefone") val telefone: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "slogan") val slogan: String = "",
    @Json(name = "cidade") val cidade: String = "",
    @Json(name = "uf") val uf: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "cor_padrao") val corPadrao: String = "#0284C7",
    @Json(name = "logo_url") val logoUrl: String = "",
    @Json(name = "titulo_orcamento") val tituloOrcamento: String = DEFAULT_ORCAMENTO_DOCUMENT_TITLE
) : Serializable

data class EmpresaSemTituloDto(
    @Json(name = "id") val id: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "cnpj") val cnpj: String = "",
    @Json(name = "telefone") val telefone: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "slogan") val slogan: String = "",
    @Json(name = "cidade") val cidade: String = "",
    @Json(name = "uf") val uf: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "cor_padrao") val corPadrao: String = "#0284C7",
    @Json(name = "logo_url") val logoUrl: String = ""
) : Serializable

data class EmpresaSemLogoDto(
    @Json(name = "id") val id: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "cnpj") val cnpj: String = "",
    @Json(name = "telefone") val telefone: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "slogan") val slogan: String = "",
    @Json(name = "cidade") val cidade: String = "",
    @Json(name = "uf") val uf: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "cor_padrao") val corPadrao: String = "#0284C7"
) : Serializable

data class EmpresaLogoPatchDto(
    @Json(name = "logo_url") val logoUrl: String
) : Serializable

data class EmpresaUsoIaPatchDto(
    @Json(name = "uso_ia") val usoIa: String
) : Serializable

data class EmpresaSemCorDto(
    @Json(name = "id") val id: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "cnpj") val cnpj: String = "",
    @Json(name = "telefone") val telefone: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "slogan") val slogan: String = "",
    @Json(name = "cidade") val cidade: String = "",
    @Json(name = "uf") val uf: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = ""
) : Serializable

data class EmpresaCoreDto(
    @Json(name = "id") val id: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "cnpj") val cnpj: String = "",
    @Json(name = "telefone") val telefone: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = ""
) : Serializable

@Entity(
    tableName = "dias_bloqueados",
    primaryKeys = ["data", "usuarioEmail"]
)
data class DiaBloqueado(
    @Json(name = "data") val data: String = "", // Formato dd/MM/yyyy
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "motivo") val motivo: String = "Bloqueado",
    @Json(name = "criado_em") val criadoEm: Long = System.currentTimeMillis()
) : Serializable

data class DiaBloqueadoSimplePayload(
    @Json(name = "data") val data: String,
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "motivo") val motivo: String = "Bloqueado"
) : Serializable

@Entity(tableName = "chamados_clientes")
data class ChamadoCliente(
    @PrimaryKey
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "tecnico_id") val tecnicoId: String = "",
    @Json(name = "equipamento_id") val equipamentoId: String = "",
    @Json(name = "ambiente_id") val ambienteId: String = "",
    @Json(name = "status") val status: String = "SOLICITADO", // "SOLICITADO", "ACEITA", "RECUSADA"
    @Json(name = "tipo") val tipo: String = "Corretiva", // "Corretiva", "Preventiva", "Instalação"
    @Json(name = "descricao") val descricao: String = "",
    @Json(name = "fotos") val fotos: String = "", // JSON Array ["url1", "url2", ...]
    @Json(name = "obs") val obs: String = "",
    @Json(name = "data_solicitacao") val dataSolicitacao: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis(),
    @Json(name = "usuario_email") val usuarioEmail: String = ""
) : Serializable {
    fun getFotos(): List<String> {
        if (fotos.isBlank()) return emptyList()
        return try {
            val trimmed = fotos.trim()
            if (trimmed.startsWith("[")) {
                val arr = org.json.JSONArray(trimmed)
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i)
                    if (item.isNotBlank()) list.add(item)
                }
                list
            } else if (trimmed.contains("||")) {
                trimmed.split("||").filter { it.isNotBlank() }
            } else {
                listOf(trimmed)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun withFotos(novasFotos: List<String>): ChamadoCliente {
        val f = novasFotos.filter { it.isNotBlank() }.take(10)
        val jsonArray = org.json.JSONArray()
        f.forEach { jsonArray.put(it) }
        return copy(fotos = jsonArray.toString())
    }
}

data class UserActionLogEntry(
    val timestamp: String,
    val acao: String,
    val detalhes: String = "",
    val isErro: Boolean = false
) : Serializable

@Entity(tableName = "relatorios_erros")
data class RelatorioErro(
    @PrimaryKey
    @Json(name = "id") val id: String = "ERR-${generateRandomId()}",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "usuario_nome") val usuarioNome: String = "",
    @Json(name = "tipo_conta") val tipoConta: String = "TECNICO",
    @Json(name = "plano_ativo") val planoAtivo: String = "FREE",
    @Json(name = "categoria") val categoria: String = "Geral",
    @Json(name = "titulo") val titulo: String = "",
    @Json(name = "descricao") val descricao: String = "",
    @Json(name = "status") val status: String = "ABERTO", // "ABERTO", "EM_ANALISE", "RESOLVIDO"
    @Json(name = "versao_app") val versaoApp: String = "",
    @Json(name = "dispositivo") val dispositivo: String = "",
    @Json(name = "status_sincronizacao") val statusSincronizacao: String = "",
    @Json(name = "ultimo_erro_sync") val ultimoErroSync: String = "",
    @Json(name = "total_clientes") val totalClientes: Int = 0,
    @Json(name = "total_tecnicos") val totalTecnicos: Int = 0,
    @Json(name = "total_equipamentos") val totalEquipamentos: Int = 0,
    @Json(name = "total_ambientes") val totalAmbientes: Int = 0,
    @Json(name = "total_ordens") val totalOrdens: Int = 0,
    @Json(name = "resumo_ordens") val resumoOrdens: String = "",
    @Json(name = "total_pmocs") val totalPmocs: Int = 0,
    @Json(name = "total_orcamentos") val totalOrcamentos: Int = 0,
    @Json(name = "total_chamados") val totalChamados: Int = 0,
    @Json(name = "logs_acoes") val logsAcoes: String = "", // JSON Array com os últimos 30 logs de ações/erros do usuário
    @Json(name = "data_formatada") val dataFormatada: String = "",
    @Json(name = "data_criacao") val dataCriacao: Long = System.currentTimeMillis(),
    @Json(name = "automatico") val automatico: Boolean = false
) : Serializable {
    fun getLogsList(): List<UserActionLogEntry> {
        if (logsAcoes.isBlank()) return emptyList()
        return try {
            val trimmed = logsAcoes.trim()
            if (trimmed.startsWith("[")) {
                val arr = org.json.JSONArray(trimmed)
                val list = mutableListOf<UserActionLogEntry>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i)
                    if (obj != null) {
                        list.add(
                            UserActionLogEntry(
                                timestamp = obj.optString("timestamp", ""),
                                acao = obj.optString("acao", ""),
                                detalhes = obj.optString("detalhes", ""),
                                isErro = obj.optBoolean("is_erro", false)
                            )
                        )
                    } else {
                        val rawLine = arr.optString(i, "")
                        if (rawLine.isNotBlank()) {
                            list.add(UserActionLogEntry(timestamp = "", acao = rawLine))
                        }
                    }
                }
                list
            } else {
                trimmed.lines().filter { it.isNotBlank() }.map {
                    UserActionLogEntry(timestamp = "", acao = it)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

data class HistoricoAssinatura(
    @Json(name = "id") val id: String = generateRandomId(),
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "usuario_id") val usuarioId: String = "",
    @Json(name = "stripe_customer_id") val stripeCustomerId: String = "",
    @Json(name = "stripe_subscription_id") val stripeSubscriptionId: String = "",
    @Json(name = "stripe_invoice_id") val stripeInvoiceId: String = "",
    @Json(name = "tipo_registro") val tipoRegistro: String = "MENSALIDADE", // "MENSALIDADE", "ASSINATURA", "LIBERACAO_MANUAL"
    @Json(name = "plano") val plano: String = "PREMIUM",
    @Json(name = "status") val status: String = "PAGO",
    @Json(name = "mes_referencia") val mesReferencia: String = "",
    @Json(name = "competencia_ym") val competenciaYm: String = "",
    @Json(name = "valor_centavos") val valorCentavos: Long = 0L,
    @Json(name = "valor_formatado") val valorFormatado: String = "",
    @Json(name = "metodo_pagamento") val metodoPagamento: String = "",
    @Json(name = "cartao_bandeira") val cartaoBandeira: String = "",
    @Json(name = "cartao_final") val cartaoFinal: String = "",
    @Json(name = "periodo_inicio") val periodoInicio: String = "",
    @Json(name = "periodo_fim") val periodoFim: String = "",
    @Json(name = "data_pagamento") val dataPagamento: String = "",
    @Json(name = "data_timestamp") val dataTimestamp: Long = 0L,
    @Json(name = "origem") val origem: String = "STRIPE", // "STRIPE", "MANUAL_ADM"
    @Json(name = "fatura_url") val faturaUrl: String = ""
) : Serializable
