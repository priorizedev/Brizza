package com.priorizedev.brizza.data.api

import retrofit2.http.*
import retrofit2.Response
import com.squareup.moshi.Json
import com.priorizedev.brizza.data.model.*

data class SignUpRequestBody(
    val email: String,
    val password: String
)

data class RefreshTokenRequestBody(
    @Json(name = "refresh_token") val refreshToken: String
)

data class RecoverPasswordRequestBody(
    val email: String,
    @Json(name = "redirect_to") val redirectTo: String? = null
)

data class UpdatePasswordRequestBody(
    val password: String
)

data class VerifyOtpRequestBody(
    val type: String = "recovery",
    val token: String? = null,
    @Json(name = "token_hash") val tokenHash: String? = null,
    val email: String? = null
)

data class UsuarioThemePatch(
    @Json(name = "is_dark_mode") val isDarkMode: Boolean
)

data class UsuarioUltimoAcessoPatch(
    @Json(name = "ultimo_acesso") val ultimoAcesso: String
)

data class UsuarioDispositivoInfo(
    @Json(name = "versao_app") val versaoApp: String = "",
    @Json(name = "modelo_dispositivo") val modeloDispositivo: String = "",
    @Json(name = "fabricante") val fabricante: String = "",
    @Json(name = "versao_android") val versaoAndroid: String = "",
    @Json(name = "tipo_conexao") val tipoConexao: String = "",
    @Json(name = "categoria_tela") val categoriaTela: String = "",
    @Json(name = "total_acessos") val totalAcessos: Int = 0,
    @Json(name = "ultima_sincronizacao") val ultimaSincronizacao: String = ""
)

data class UsuarioAcessoTelemetriaPatch(
    @Json(name = "ultimo_acesso") val ultimoAcesso: String,
    @Json(name = "info_dispositivo") val infoDispositivo: UsuarioDispositivoInfo
)

data class UsuarioInfoDispositivoPatch(
    @Json(name = "info_dispositivo") val infoDispositivo: UsuarioDispositivoInfo
)

data class SupabaseUsuarioCore(
    @Json(name = "email") val email: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "usuario_id") val usuarioId: String,
    @Json(name = "premium_ativo") val premiumAtivo: Boolean = false,
    @Json(name = "plano_ativo") val planoAtivo: String = "FREE",
    @Json(name = "is_dark_mode") val isDarkMode: Boolean = false,
    @Json(name = "data_registro") val dataRegistro: String,
    @Json(name = "ultimo_acesso") val ultimoAcesso: String? = null,
    @Json(name = "plano_manual") val planoManual: String = ""
)

fun Usuario.toSupabaseUsuarioCore(): SupabaseUsuarioCore {
    val isManual = isManualPremium()
    return SupabaseUsuarioCore(
        email = email,
        nome = nome,
        usuarioId = usuarioId,
        premiumAtivo = if (isManual) true else premiumAtivo,
        planoAtivo = if (isManual && (planoAtivo.isBlank() || planoAtivo.equals("FREE", true))) "PREMIUM" else planoAtivo,
        isDarkMode = isDarkMode,
        dataRegistro = dataRegistro,
        ultimoAcesso = ultimoAcesso,
        planoManual = planoManual
    )
}

data class SupabaseUsuarioStripe(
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
    @Json(name = "cartao_final") val cartaoFinal: String? = null
)

fun Usuario.toSupabaseUsuarioStripe(): SupabaseUsuarioStripe {
    val isManual = isManualPremium()
    return SupabaseUsuarioStripe(
        email = email,
        nome = nome,
        usuarioId = usuarioId,
        premiumAtivo = if (isManual) true else premiumAtivo,
        planoAtivo = if (isManual && (planoAtivo.isBlank() || planoAtivo.equals("FREE", true))) "PREMIUM" else planoAtivo,
        isDarkMode = isDarkMode,
        dataRegistro = dataRegistro,
        ultimoAcesso = ultimoAcesso,
        planoManual = planoManual,
        customerId = customerId,
        stripeSubscriptionId = stripeSubscriptionId,
        faturamentoData = faturamentoData,
        cartaoFinal = cartaoFinal
    )
}

data class SupabaseUsuario(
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
    @Json(name = "ja_foi_premium") val jaFoiPremium: Boolean = false,
    @Json(name = "info_dispositivo") val infoDispositivo: UsuarioDispositivoInfo? = null
)

fun SupabaseUsuario.isManualPremium(): Boolean {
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

fun Usuario.toSupabaseUsuario(): SupabaseUsuario {
    val isManual = isManualPremium()
    return SupabaseUsuario(
        email = email,
        nome = nome,
        usuarioId = usuarioId,
        premiumAtivo = if (isManual) true else premiumAtivo,
        planoAtivo = if (isManual && (planoAtivo.isBlank() || planoAtivo.equals("FREE", true))) "PREMIUM" else planoAtivo,
        isDarkMode = isDarkMode,
        dataRegistro = dataRegistro,
        ultimoAcesso = ultimoAcesso,
        planoManual = planoManual,
        customerId = customerId,
        stripeSubscriptionId = stripeSubscriptionId,
        faturamentoData = faturamentoData,
        cartaoFinal = cartaoFinal,
        cartaoBandeira = cartaoBandeira,
        assinaturaDigital = assinaturaDigital,
        tipoConta = tipoConta.ifBlank { "TECNICO" },
        metodoPagamento = metodoPagamento,
        jaFoiPremium = jaFoiPremium || premiumAtivo || isManual
    )
}

fun SupabaseUsuario.toUsuario(localUser: Usuario? = null): Usuario {
    val isManual = isManualPremium()
    val manualVal = planoManual

    val finalPremium = if (isManual) true else premiumAtivo
    val finalPlano = if (isManual) {
        if (planoAtivo.isNotBlank() && !planoAtivo.equals("FREE", true)) {
            planoAtivo
        } else {
            "PREMIUM"
        }
    } else {
        planoAtivo.ifBlank { localUser?.planoAtivo ?: "FREE" }
    }

    val remoteBilling = faturamentoData?.takeIf { it.isNotBlank() }
    val localBilling = localUser?.faturamentoData?.takeIf { it.isNotBlank() }
    val resolvedPaymentMethod = metodoPagamento?.takeIf { it.isNotBlank() } ?: localUser?.metodoPagamento
    val isNonCardMethod = resolvedPaymentMethod.equals("PIX", ignoreCase = true) ||
        resolvedPaymentMethod.equals("BOLETO", ignoreCase = true)
    val everPremium = jaFoiPremium || finalPremium || (localUser?.jaFoiPremium == true)
    return Usuario(
        email = email,
        nome = nome,
        usuarioId = usuarioId,
        premiumAtivo = finalPremium,
        planoAtivo = finalPlano,
        isDarkMode = isDarkMode,
        dataRegistro = dataRegistro,
        ultimoAcesso = ultimoAcesso?.takeIf { it.isNotBlank() } ?: localUser?.ultimoAcesso,
        planoManual = manualVal,
        customerId = customerId?.takeIf { it.isNotBlank() } ?: localUser?.customerId,
        stripeSubscriptionId = stripeSubscriptionId?.takeIf { it.isNotBlank() } ?: localUser?.stripeSubscriptionId,
        faturamentoData = localBilling ?: remoteBilling,
        cartaoFinal = if (isNonCardMethod) "" else (cartaoFinal?.takeIf { it.isNotBlank() } ?: localUser?.cartaoFinal),
        cartaoBandeira = if (isNonCardMethod) "" else (cartaoBandeira?.takeIf { it.isNotBlank() } ?: localUser?.cartaoBandeira),
        assinaturaDigital = assinaturaDigital?.takeIf { it.isNotBlank() } ?: localUser?.assinaturaDigital,
        tipoConta = tipoConta.takeIf { it.isNotBlank() } ?: (localUser?.tipoConta?.takeIf { it.isNotBlank() } ?: "TECNICO"),
        metodoPagamento = resolvedPaymentMethod,
        jaFoiPremium = everPremium
    )
}

interface SupabaseApi {
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: SignUpRequestBody
    ): Response<okhttp3.ResponseBody>

    @POST("auth/v1/token")
    suspend fun signIn(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("grant_type") grantType: String,
        @Body body: SignUpRequestBody
    ): Response<okhttp3.ResponseBody>

    @POST("auth/v1/token")
    suspend fun refreshToken(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("grant_type") grantType: String = "refresh_token",
        @Body body: RefreshTokenRequestBody
    ): Response<okhttp3.ResponseBody>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("redirect_to") redirectTo: String? = null,
        @Body body: RecoverPasswordRequestBody
    ): Response<okhttp3.ResponseBody>

    @PUT("auth/v1/user")
    suspend fun updateUserPassword(
        @Header("apikey") apiKey: String,
        @Header("Authorization") userAuthHeader: String,
        @Body body: UpdatePasswordRequestBody
    ): Response<okhttp3.ResponseBody>

    @POST("auth/v1/verify")
    suspend fun verifyOtp(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: VerifyOtpRequestBody
    ): Response<okhttp3.ResponseBody>

    @GET("rest/v1/usuarios")
    suspend fun getUsuarioByEmail(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email") emailFilter: String
    ): Response<List<SupabaseUsuario>>

    @POST("rest/v1/clientes?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertClientes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<Cliente>
    ): Response<Unit>

    @POST("rest/v1/clientes?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertClientesSemDataCriacao(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<ClienteSemDataCriacaoDto>
    ): Response<Unit>

    @POST("rest/v1/ambientes?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertAmbientes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<Ambiente>
    ): Response<Unit>

    @POST("rest/v1/ambientes?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertAmbientesLegacy(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<AmbienteLegacyDto>
    ): Response<Unit>

    @POST("rest/v1/equipamentos?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertEquipamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: okhttp3.RequestBody
    ): Response<Unit>

    @POST("rest/v1/tecnicos?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertTecnicos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<Tecnico>
    ): Response<Unit>

    @POST("rest/v1/ordens_servico?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertOrdensServico(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<OrdemServico>
    ): Response<Unit>

    @POST("rest/v1/pmoc_reports?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertPmocReports(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<PmocReport>
    ): Response<Unit>

    @POST("rest/v1/pmoc_reports?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertPmocReportsRaw(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: okhttp3.RequestBody
    ): Response<Unit>

    @POST("rest/v1/pmoc_equipamentos?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertPmocEquipamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<PmocEquipamento>
    ): Response<Unit>

    @POST("rest/v1/usuarios?on_conflict=email")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertUsuarios(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<SupabaseUsuario>
    ): Response<Unit>

    @POST("rest/v1/usuarios?on_conflict=email")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertUsuariosStripe(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<SupabaseUsuarioStripe>
    ): Response<Unit>

    @POST("rest/v1/usuarios?on_conflict=email")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertUsuariosCore(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<SupabaseUsuarioCore>
    ): Response<Unit>

    @PATCH("rest/v1/usuarios")
    suspend fun patchUsuario(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email") emailQuery: String,
        @Body body: SupabaseUsuario
    ): Response<Unit>

    @PATCH("rest/v1/usuarios")
    suspend fun patchUsuarioTheme(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email") emailQuery: String,
        @Body body: UsuarioThemePatch
    ): Response<Unit>

    @PATCH("rest/v1/usuarios")
    suspend fun patchUsuarioUltimoAcesso(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email") emailQuery: String,
        @Body body: UsuarioUltimoAcessoPatch
    ): Response<Unit>

    @PATCH("rest/v1/usuarios")
    suspend fun patchUsuarioAcessoTelemetria(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email") emailQuery: String,
        @Body body: UsuarioAcessoTelemetriaPatch
    ): Response<Unit>

    @PATCH("rest/v1/usuarios")
    suspend fun patchUsuarioInfoDispositivo(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email") emailQuery: String,
        @Body body: UsuarioInfoDispositivoPatch
    ): Response<Unit>

    @POST("rest/v1/marcas_equipamentos?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertMarcasEquipamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<MarcaEquipamento>
    ): Response<Unit>

    @GET("rest/v1/marcas_equipamentos")
    suspend fun getMarcasEquipamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("or") orFilter: String
    ): Response<List<MarcaEquipamento>>

    @GET("rest/v1/clientes")
    suspend fun getClientes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<Cliente>>

    @GET("rest/v1/clientes")
    suspend fun getClientesByEmailAcesso(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email_acesso") emailFilter: String
    ): Response<List<Cliente>>

    @GET("rest/v1/clientes")
    suspend fun getClientesByEmailField(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("email") emailFilter: String
    ): Response<List<Cliente>>

    @GET("rest/v1/clientes")
    suspend fun getClientesByOrFilter(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("or") orFilter: String
    ): Response<List<Cliente>>

    @GET("rest/v1/ambientes")
    suspend fun getAmbientesByClienteId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("cliente_id") clienteIdFilter: String
    ): Response<List<Ambiente>>

    @GET("rest/v1/equipamentos")
    suspend fun getEquipamentosByClienteId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("cliente_id") clienteIdFilter: String
    ): Response<List<Equipamento>>

    @GET("rest/v1/ordens_servico")
    suspend fun getOrdensServicoByClienteId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("cliente_id") clienteIdFilter: String
    ): Response<List<OrdemServico>>

    @GET("rest/v1/pmoc_reports")
    suspend fun getPmocReportsByClienteId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("cliente_id") clienteIdFilter: String
    ): Response<List<PmocReport>>

    @GET("rest/v1/programas_preventivos")
    suspend fun getProgramasPreventivosByClienteId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("cliente_id") clienteIdFilter: String
    ): Response<List<ProgramaPreventivo>>

    @GET("rest/v1/orcamentos")
    suspend fun getOrcamentosByClienteId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("cliente_id") clienteIdFilter: String
    ): Response<List<OrcamentoDto>>

    @GET("rest/v1/chamados_clientes")
    suspend fun getChamadosClientesByClienteId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("cliente_id") clienteIdFilter: String
    ): Response<List<ChamadoCliente>>

    @GET("rest/v1/ambientes")
    suspend fun getAmbientes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<Ambiente>>

    @GET("rest/v1/equipamentos")
    suspend fun getEquipamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<Equipamento>>

    @GET("rest/v1/tecnicos")
    suspend fun getTecnicos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<Tecnico>>

    @GET("rest/v1/ordens_servico")
    suspend fun getOrdensServico(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<OrdemServico>>

    @GET("rest/v1/pmoc_reports")
    suspend fun getPmocReports(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<PmocReport>>

    @GET("rest/v1/pmoc_equipamentos")
    suspend fun getPmocEquipamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<PmocEquipamento>>

    @GET("rest/v1/pmoc_equipamentos")
    suspend fun getPmocEquipamentosByPmocId(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("pmoc_id") pmocIdFilter: String
    ): Response<List<PmocEquipamento>>

    @GET("rest/v1/pecas")
    suspend fun getPecas(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<Peca>>

    @POST("rest/v1/pecas?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertPecas(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<Peca>
    ): Response<Unit>

    @GET("rest/v1/programas_preventivos")
    suspend fun getProgramasPreventivos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<ProgramaPreventivo>>

    @POST("rest/v1/programas_preventivos?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertProgramasPreventivos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<ProgramaPreventivo>
    ): Response<Unit>

    @POST("storage/v1/object/fotos_tecnicas/{path}")
    suspend fun uploadFotoTecnica(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Content-Type") contentType: String,
        @Path(value = "path", encoded = true) path: String,
        @Body fileBody: okhttp3.RequestBody
    ): Response<okhttp3.ResponseBody>

    @POST("storage/v1/object/logos/{path}")
    suspend fun uploadLogoEmpresa(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Content-Type") contentType: String,
        @Header("x-upsert") upsert: String = "true",
        @Path(value = "path", encoded = true) path: String,
        @Body fileBody: okhttp3.RequestBody
    ): Response<okhttp3.ResponseBody>

    @DELETE("storage/v1/object/logos/{path}")
    suspend fun deleteLogoEmpresa(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Path(value = "path", encoded = true) path: String
    ): Response<okhttp3.ResponseBody>

    @DELETE("rest/v1/clientes")
    suspend fun deleteCliente(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/ambientes")
    suspend fun deleteAmbiente(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/equipamentos")
    suspend fun deleteEquipamento(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/tecnicos")
    suspend fun deleteTecnico(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/ordens_servico")
    suspend fun deleteOrdemServico(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/pmoc_reports")
    suspend fun deletePmocReport(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/pecas")
    suspend fun deletePeca(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/programas_preventivos")
    suspend fun deleteProgramaPreventivo(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/marcas_equipamentos")
    suspend fun deleteMarcaEquipamento(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @GET("rest/v1/log_versao")
    suspend fun getLogsVersao(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("order") order: String = "id.desc"
    ): Response<List<LogVersaoRemoteDto>>

    @GET("rest/v1/config_planos")
    suspend fun getConfigPlanos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String
    ): Response<List<ConfigPlano>>

    @GET("rest/v1/app_config")
    suspend fun getAppConfig(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String
    ): Response<List<AppConfig>>

    @POST("rest/v1/orcamentos")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertOrcamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<OrcamentoDto>
    ): Response<Unit>

    @GET("rest/v1/orcamentos")
    suspend fun getOrcamentos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<OrcamentoDto>>

    @DELETE("rest/v1/orcamentos")
    suspend fun deleteOrcamento(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @POST("rest/v1/servicos_realizados")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertServicosRealizados(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<ServicoRealizado>
    ): Response<Unit>

    @GET("rest/v1/servicos_realizados")
    suspend fun getServicosRealizados(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<ServicoRealizado>>

    @DELETE("rest/v1/servicos_realizados")
    suspend fun deleteServicoRealizado(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @POST("rest/v1/empresas")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertEmpresas(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<com.priorizedev.brizza.data.model.EmpresaConfigUpsertDto>
    ): Response<Unit>

    @POST("rest/v1/empresas")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertEmpresasSemTitulo(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<com.priorizedev.brizza.data.model.EmpresaSemTituloDto>
    ): Response<Unit>

    @POST("rest/v1/empresas")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertEmpresasSemLogo(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<com.priorizedev.brizza.data.model.EmpresaSemLogoDto>
    ): Response<Unit>

    @POST("rest/v1/empresas")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertEmpresasSemCor(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<com.priorizedev.brizza.data.model.EmpresaSemCorDto>
    ): Response<Unit>

    @POST("rest/v1/empresas")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertEmpresasCore(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<com.priorizedev.brizza.data.model.EmpresaCoreDto>
    ): Response<Unit>

    @PATCH("rest/v1/empresas")
    suspend fun patchEmpresaUsoIa(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: com.priorizedev.brizza.data.model.EmpresaUsoIaPatchDto
    ): Response<Unit>

    @PATCH("rest/v1/empresas")
    suspend fun patchEmpresaLogo(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: com.priorizedev.brizza.data.model.EmpresaLogoPatchDto
    ): Response<Unit>

    @GET("rest/v1/empresas")
    suspend fun getEmpresas(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<Empresa>>

    @POST("rest/v1/dias_bloqueados")
    @Headers("Prefer: resolution=merge-duplicates, return=minimal")
    suspend fun upsertDiasBloqueados(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query(value = "on_conflict", encoded = true) onConflict: String,
        @Body body: List<DiaBloqueado>
    ): Response<Unit>

    @POST("rest/v1/dias_bloqueados")
    @Headers("Prefer: resolution=merge-duplicates, return=minimal")
    suspend fun upsertDiasBloqueadosSimple(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query(value = "on_conflict", encoded = true) onConflict: String,
        @Body body: List<DiaBloqueadoSimplePayload>
    ): Response<Unit>

    @POST("rest/v1/dias_bloqueados")
    @Headers("Prefer: return=minimal")
    suspend fun insertDiasBloqueadosPlain(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<DiaBloqueado>
    ): Response<Unit>

    @POST("rest/v1/dias_bloqueados")
    @Headers("Prefer: return=minimal")
    suspend fun insertDiasBloqueadosSimplePlain(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<DiaBloqueadoSimplePayload>
    ): Response<Unit>

    @GET("rest/v1/dias_bloqueados")
    suspend fun getDiasBloqueados(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String? = null
    ): Response<List<DiaBloqueado>>

    @GET("rest/v1/dias_bloqueados")
    suspend fun getAllDiasBloqueadosNoFilter(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String
    ): Response<List<DiaBloqueado>>

    @DELETE("rest/v1/dias_bloqueados")
    suspend fun deleteDiaBloqueado(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("data") dataFilter: String,
        @Query("usuario_email") emailFilter: String? = null
    ): Response<Unit>

    // Chamados de Clientes (Solicitações)
    @POST("rest/v1/chamados_clientes?on_conflict=id")
    suspend fun upsertChamadosClientes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body chamados: List<ChamadoCliente>,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates"
    ): Response<Unit>

    @GET("rest/v1/chamados_clientes")
    suspend fun getChamadosClientes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") usuarioEmail: String? = null
    ): Response<List<ChamadoCliente>>

    @DELETE("rest/v1/chamados_clientes")
    suspend fun deleteChamadoCliente(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @POST("rest/v1/clientes?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertClientesLegacy(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<ClienteLegacyDto>
    ): Response<Unit>

    // Relatórios de Erros (Suporte & Diagnóstico)
    @POST("rest/v1/relatorios_erros?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertRelatoriosErros(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body relatorios: List<RelatorioErro>
    ): Response<Unit>

    @GET("rest/v1/relatorios_erros")
    suspend fun getRelatoriosErros(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("order") order: String = "data_criacao.desc"
    ): Response<List<RelatorioErro>>

    @DELETE("rest/v1/relatorios_erros")
    suspend fun deleteRelatorioErro(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    // Laudos Técnicos (com RLS exclusiva via JWT do usuário autenticado)
    @POST("rest/v1/laudos_tecnicos?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertLaudosTecnicos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<Laudo>
    ): Response<Unit>

    @GET("rest/v1/laudos_tecnicos")
    suspend fun getLaudosTecnicos(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String
    ): Response<List<Laudo>>

    @DELETE("rest/v1/laudos_tecnicos")
    suspend fun deleteLaudoTecnico(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    // Histórico de Assinaturas e Meses Pagos (controle permanente de quem já foi Premium)
    @POST("rest/v1/historico_assinaturas?on_conflict=id")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertHistoricoAssinaturas(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: List<HistoricoAssinatura>
    ): Response<Unit>

    @GET("rest/v1/historico_assinaturas")
    suspend fun getHistoricoAssinaturas(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("usuario_email") emailFilter: String,
        @Query("order") order: String = "data_timestamp.desc"
    ): Response<List<HistoricoAssinatura>>

    @POST("functions/v1/{functionName}")
    suspend fun invokeEdgeFunction(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Path("functionName") functionName: String,
        @Body body: okhttp3.RequestBody
    ): Response<okhttp3.ResponseBody>
}

data class ClienteSemDataCriacaoDto(
    @Json(name = "id") val id: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "documento") val documento: String,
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
    @Json(name = "email_acesso") val emailAcesso: String = ""
)

data class AmbienteLegacyDto(
    @Json(name = "id") val id: String,
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "area_m2") val areaM2: Double,
    @Json(name = "carga_termica_btu") val cargaTermicaBtu: Int,
    @Json(name = "fixos") val fixos: Int = 0,
    @Json(name = "flutuantes") val flutuantes: Int = 0,
    @Json(name = "janelas") val janelas: Int = 0,
    @Json(name = "portas") val portas: Int = 0,
    @Json(name = "fontes_calor") val fontesCalor: Int = 0,
    @Json(name = "incidencia_solar") val incidenciaSolar: String = "Baixa",
    @Json(name = "endereco") val endereco: String = "",
    @Json(name = "usuario_email") val usuarioEmail: String = ""
)

data class ClienteLegacyDto(
    @Json(name = "id") val id: String,
    @Json(name = "nome") val nome: String,
    @Json(name = "documento") val documento: String,
    @Json(name = "telefone") val telefone: String,
    @Json(name = "email") val email: String,
    @Json(name = "endereco") val endereco: String,
    @Json(name = "nome_completo") val nomeCompleto: String = "",
    @Json(name = "tipo_pessoa") val tipoPessoa: String = "Física",
    @Json(name = "usuario_email") val usuarioEmail: String = "",
    @Json(name = "favorito") val favorito: Boolean = false,
    @Json(name = "observacoes") val observacoes: String = "",
    @Json(name = "cidade") val cidade: String = "",
    @Json(name = "uf") val uf: String = ""
)

data class SupabaseEquipamentoPayload(
    @Json(name = "id") val id: String,
    @Json(name = "cliente_id") val clienteId: String,
    @Json(name = "ambiente_id") val ambienteId: String?,
    @Json(name = "tag") val tag: String,
    @Json(name = "marca") val marca: String,
    @Json(name = "modelo") val modelo: String,
    @Json(name = "numero_serie") val numeroSerie: String,
    @Json(name = "tipo") val tipo: String,
    @Json(name = "capacidade_btu") val capacidadeBtu: Int,
    @Json(name = "fluido_refrigerante") val fluidoRefrigerante: String,
    @Json(name = "status") val status: String,
    @Json(name = "data_instalacao") val dataInstalacao: String,
    @Json(name = "observacoes") val observacoes: String,
    @Json(name = "potencia_w") val potenciaW: String,
    @Json(name = "tensao") val tensao: String,
    @Json(name = "sistema") val sistema: String,
    @Json(name = "ciclo") val ciclo: String,
    @Json(name = "usuario_email") val usuarioEmail: String,
    @Json(name = "foto_etiqueta_interna") val fotoEtiquetaInterna: String = "",
    @Json(name = "foto_etiqueta_externa") val fotoEtiquetaExterna: String = ""
)

fun Equipamento.toSupabasePayload(): SupabaseEquipamentoPayload = SupabaseEquipamentoPayload(
    id = id,
    clienteId = clienteId,
    ambienteId = ambienteId.trim().ifEmpty { null },
    tag = tag,
    marca = marca,
    modelo = modelo,
    numeroSerie = numeroSerie,
    tipo = tipo,
    capacidadeBtu = capacidadeBtu,
    fluidoRefrigerante = fluidoRefrigerante,
    status = status,
    dataInstalacao = dataInstalacao,
    observacoes = observacoes,
    potenciaW = potenciaW,
    tensao = tensao,
    sistema = sistema,
    ciclo = ciclo,
    usuarioEmail = usuarioEmail,
    fotoEtiquetaInterna = fotoEtiquetaInterna,
    fotoEtiquetaExterna = fotoEtiquetaExterna
)

