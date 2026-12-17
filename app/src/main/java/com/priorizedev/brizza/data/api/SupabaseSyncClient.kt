package com.priorizedev.brizza.data.api

import android.util.Log
import com.priorizedev.brizza.BuildConfig
import com.priorizedev.brizza.data.db.AppDatabase
import com.priorizedev.brizza.data.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.FromJson
import com.squareup.moshi.ToJson
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.media.ExifInterface
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

sealed class SyncResult {
    object Success : SyncResult()
    data class Error(val message: String) : SyncResult()
    object NotConfigured : SyncResult()
}

sealed class AuthResult {
    object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
    object NetworkError : AuthResult()
    object NotConfigured : AuthResult()
}

class NullStringAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): String {
        if (reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Unit>()
            return ""
        }
        return reader.nextString()
    }

    @ToJson
    fun toJson(writer: JsonWriter, value: String?) {
        if (value == null) {
            writer.nullValue()
        } else {
            writer.value(value)
        }
    }
}

class NullLongAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): Long {
        if (reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Unit>()
            return 0L
        }
        return try {
            reader.nextLong()
        } catch (_: Exception) {
            try {
                reader.nextString().toLongOrNull() ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }

    @ToJson
    fun toJson(writer: JsonWriter, value: Long?) {
        if (value == null) {
            writer.nullValue()
        } else {
            writer.value(value)
        }
    }
}

class NullBooleanAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): Boolean {
        if (reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Unit>()
            return false
        }
        return try {
            reader.nextBoolean()
        } catch (_: Exception) {
            false
        }
    }

    @ToJson
    fun toJson(writer: JsonWriter, value: Boolean?) {
        if (value == null) {
            writer.nullValue()
        } else {
            writer.value(value)
        }
    }
}

object SupabaseSyncClient {
    private const val TAG = "SupabaseSyncClient"

    private const val PREF_NAME = "supabase_auth_session_prefs"
    private const val KEY_ACCESS_TOKEN = "supabase_access_token"
    private const val KEY_REFRESH_TOKEN = "supabase_refresh_token"

    @Volatile
    private var appContext: android.content.Context? = null

    @Volatile
    private var cachedAccessToken: String = ""

    @Volatile
    private var cachedRefreshToken: String = ""

    private val tokenRefreshMutex = Mutex()

    fun initSessionStorage(context: android.content.Context) {
        val ctx = context.applicationContext
        appContext = ctx
        try {
            val prefs = ctx.getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
            cachedAccessToken = prefs.getString(KEY_ACCESS_TOKEN, "")?.trim().orEmpty()
            cachedRefreshToken = prefs.getString(KEY_REFRESH_TOKEN, "")?.trim().orEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao carregar sessao JWT: ${e.message}")
        }
    }

    private fun persistAuthTokens(accessToken: String, refreshToken: String) {
        cachedAccessToken = accessToken.trim()
        if (refreshToken.isNotBlank()) {
            cachedRefreshToken = refreshToken.trim()
        }
        try {
            appContext?.getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
                ?.edit()
                ?.putString(KEY_ACCESS_TOKEN, cachedAccessToken)
                ?.putString(KEY_REFRESH_TOKEN, cachedRefreshToken)
                ?.apply()
        } catch (_: Exception) {
        }
    }

    fun clearAuthSession() {
        cachedAccessToken = ""
        cachedRefreshToken = ""
        try {
            appContext?.getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
                ?.edit()
                ?.remove(KEY_ACCESS_TOKEN)
                ?.remove(KEY_REFRESH_TOKEN)
                ?.apply()
        } catch (_: Exception) {
        }
    }

    private fun saveAuthSessionFromJson(rawBody: String) {
        if (rawBody.isBlank()) return
        try {
            val root = org.json.JSONObject(rawBody)
            val sessionObj = root.optJSONObject("session") ?: root
            val access = sessionObj.optString("access_token", "").trim()
            val refresh = sessionObj.optString("refresh_token", "").trim()
            if (access.isNotBlank()) {
                persistAuthTokens(access, refresh)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao extrair tokens de sessao Supabase: ${e.message}")
        }
    }

    enum class JwtSessionStatus {
        VALID,
        MISSING_OR_REVOKED,
        OFFLINE_UNVERIFIED
    }

    @Volatile
    var onAuthSessionRequired: (() -> Unit)? = null

    fun hasActiveUserJwt(): Boolean = cachedAccessToken.isNotBlank() || cachedRefreshToken.isNotBlank()

    suspend fun checkUserJwtSession(): JwtSessionStatus = withContext(Dispatchers.IO) {
        if (!hasActiveUserJwt()) return@withContext JwtSessionStatus.MISSING_OR_REVOKED
        val header = ensureFreshUserJwtHeader()
        if (header != null) {
            JwtSessionStatus.VALID
        } else if (!hasActiveUserJwt()) {
            JwtSessionStatus.MISSING_OR_REVOKED
        } else {
            JwtSessionStatus.OFFLINE_UNVERIFIED
        }
    }

    private fun isJwtExpiredOrExpiringSoon(token: String, leewaySeconds: Long = 60L): Boolean {
        val clean = token.trim()
        if (clean.isBlank()) return true
        return try {
            val parts = clean.split(".")
            if (parts.size < 2) return true
            val decodedBytes = android.util.Base64.decode(
                parts[1],
                android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
            )
            val payload = org.json.JSONObject(String(decodedBytes, Charsets.UTF_8))
            val exp = payload.optLong("exp", 0L)
            if (exp <= 0L) false else (System.currentTimeMillis() / 1000L) + leewaySeconds >= exp
        } catch (_: Exception) {
            false
        }
    }

    private fun extractJwtEmail(token: String): String {
        val clean = token.trim()
        if (clean.isBlank()) return ""
        return try {
            val parts = clean.split(".")
            if (parts.size < 2) return ""
            val decodedBytes = android.util.Base64.decode(
                parts[1],
                android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
            )
            val payload = org.json.JSONObject(String(decodedBytes, Charsets.UTF_8))
            payload.optString("email", "").trim()
        } catch (_: Exception) {
            ""
        }
    }

    private fun isJwtExpiredError(code: Int, errorBody: String): Boolean {
        return code == 401 ||
            errorBody.contains("JWT expired", ignoreCase = true) ||
            errorBody.contains("PGRST301", ignoreCase = true) ||
            errorBody.contains("invalid jwt", ignoreCase = true)
    }

    private fun buildPmocReportsJsonArray(reports: List<PmocReport>, includeResponsabilidade: Boolean): String {
        val arr = org.json.JSONArray()
        reports.forEach { p ->
            val obj = org.json.JSONObject()
            obj.put("id", p.id)
            obj.put("numero_pmoc", p.numeroPmoc)
            obj.put("cliente_id", p.clienteId)
            obj.put("tecnico_id", p.tecnicoId)
            obj.put("data_geracao", p.dataGeracao)
            obj.put("mes_ref", p.mesRef)
            obj.put("art_trt", p.artTrt)
            if (includeResponsabilidade) {
                obj.put("tipo_responsabilidade", p.tipoResponsabilidade)
                obj.put("responsabilidade_tecnica_json", p.responsabilidadeTecnicaJson)
            }
            obj.put("assinatura_digital_tecnico", p.assinaturaDigitalTecnico)
            obj.put("assinatura_digital_cliente", p.assinaturaDigitalCliente)
            obj.put("equipamentos_selecionados_ids", p.equipamentosSelecionadosIds)
            obj.put("procedimentos_operacionais_json", p.procedimentosOperacionaisJson)
            obj.put("procedimentos_emergenciais_json", p.procedimentosEmergenciaisJson)
            obj.put("ultima_visita", p.ultimaVisita)
            obj.put("total_visitas", p.totalVisitas)
            obj.put("historico_visitas_json", p.historicoVisitasJson)
            obj.put("usuario_email", p.usuarioEmail)
            arr.put(obj)
        }
        return arr.toString()
    }

    private suspend fun ensureFreshUserJwtHeader(): String? {
        if (cachedAccessToken.isBlank() || isJwtExpiredOrExpiringSoon(cachedAccessToken)) {
            if (cachedRefreshToken.isNotBlank()) {
                refreshUserSessionIfNeeded(force = false)
            }
        }
        val token = cachedAccessToken.trim()
        if (token.isBlank() || isJwtExpiredOrExpiringSoon(token, leewaySeconds = 0L)) {
            return null
        }
        return "Bearer $token"
    }

    private fun getUserAuthHeader(apiKey: String): String {
        val token = cachedAccessToken.trim()
        return if (token.isNotBlank() && !isJwtExpiredOrExpiringSoon(token, leewaySeconds = 0L)) {
            "Bearer $token"
        } else {
            "Bearer $apiKey"
        }
    }

    private fun peekErrorBody(response: retrofit2.Response<*>): String {
        return try {
            val body = response.errorBody() ?: return ""
            val source = body.source()
            source.request(1024L)
            source.buffer.clone().readUtf8().take(1024)
        } catch (_: Exception) {
            ""
        }
    }

    private suspend fun resolvePreferredAuthHeader(apiKey: String): String {
        return ensureFreshUserJwtHeader() ?: getUserAuthHeader(apiKey)
    }

    /**
     * Executa chamadas REST/Storage do Supabase sempre priorizando o JWT do usuário autenticado:
     * - Renova automaticamente o token caso esteja expirado ou próximo de expirar;
     * - Em caso de 401/JWT inválido, força um refresh e repete a requisição 1 vez;
     * - Mantém fallback seguro para a anon key apenas quando não há sessão JWT ativa ou o refresh
     *   falhou (evitando quebrar tabelas onde o RLS ainda não foi ativado).
     */
    private suspend fun <T> executeWithUserJwt(
        apiKey: String,
        allowAnonFallbackOnAuthFailure: Boolean = true,
        requireUserJwt: Boolean = false,
        call: suspend (authHeader: String) -> retrofit2.Response<T>
    ): retrofit2.Response<T> {
        val anonHeader = "Bearer $apiKey"
        if (requireUserJwt) {
            val freshHeader = ensureFreshUserJwtHeader()
            if (freshHeader.isNullOrBlank()) {
                if (!hasActiveUserJwt()) {
                    onAuthSessionRequired?.invoke()
                }
                return retrofit2.Response.error(
                    401,
                    okhttp3.ResponseBody.create(
                        "application/json".toMediaTypeOrNull(),
                        "{\"code\":\"401\",\"message\":\"JWT session required\"}"
                    )
                )
            }
            var res = call(freshHeader)
            if (!res.isSuccessful) {
                val errPreview = peekErrorBody(res)
                if (isJwtExpiredError(res.code(), errPreview)) {
                    val refreshed = refreshUserSessionIfNeeded(force = true)
                    val newHeader = if (refreshed) ensureFreshUserJwtHeader() else null
                    if (!newHeader.isNullOrBlank() && newHeader != freshHeader) {
                        res = call(newHeader)
                    } else if (!hasActiveUserJwt()) {
                        onAuthSessionRequired?.invoke()
                    }
                }
            }
            return res
        }

        var authHeader = resolvePreferredAuthHeader(apiKey)
        var res = call(authHeader)
        if (!res.isSuccessful && authHeader != anonHeader) {
            val errPreview = peekErrorBody(res)
            if (isJwtExpiredError(res.code(), errPreview)) {
                val refreshed = refreshUserSessionIfNeeded(force = true)
                val newHeader = if (refreshed) ensureFreshUserJwtHeader() else null
                if (!newHeader.isNullOrBlank() && newHeader != authHeader) {
                    authHeader = newHeader
                    res = call(authHeader)
                }
                if (!res.isSuccessful && allowAnonFallbackOnAuthFailure && authHeader != anonHeader) {
                    val errPreview2 = peekErrorBody(res)
                    if (isJwtExpiredError(res.code(), errPreview2)) {
                        res = call(anonHeader)
                    }
                }
            }
        }
        return res
    }

    private suspend fun refreshUserSessionIfNeeded(force: Boolean = false): Boolean = tokenRefreshMutex.withLock {
        if (!force && cachedAccessToken.isNotBlank() && !isJwtExpiredOrExpiringSoon(cachedAccessToken)) {
            return@withLock true
        }
        val refresh = cachedRefreshToken.trim()
        if (refresh.isBlank()) return@withLock false
        val api = getApi() ?: return@withLock false
        val apiKey = getSupabaseKey() ?: return@withLock false
        return@withLock try {
            val res = api.refreshToken(
                apiKey = apiKey,
                authHeader = "Bearer $apiKey",
                grantType = "refresh_token",
                body = RefreshTokenRequestBody(refreshToken = refresh)
            )
            if (res.isSuccessful) {
                val body = res.body()?.string().orEmpty()
                saveAuthSessionFromJson(body)
                cachedAccessToken.isNotBlank() && !isJwtExpiredOrExpiringSoon(cachedAccessToken, leewaySeconds = 0L)
            } else {
                val errBody = res.errorBody()?.string().orEmpty()
                Log.w(TAG, "Refresh token Supabase rejeitado (${res.code()}): $errBody")
                if (res.code() == 400 || res.code() == 401) {
                    if (errBody.contains("invalid_grant", ignoreCase = true) ||
                        errBody.contains("Already Used", ignoreCase = true) ||
                        errBody.contains("Not Found", ignoreCase = true) ||
                        errBody.contains("Invalid Refresh Token", ignoreCase = true) ||
                        errBody.contains("refresh_token_not_found", ignoreCase = true)
                    ) {
                        clearAuthSession()
                    }
                }
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao atualizar token JWT Supabase: ${e.message}")
            false
        }
    }

    private val moshi = Moshi.Builder()
        .add(NullStringAdapter())
        .add(NullLongAdapter())
        .add(NullBooleanAdapter())
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun getSupabaseUrl(): String? {
        // Use reflections or check BuildConfig.
        // We can safely read compiled build config field.
        return try {
            val url = BuildConfig.SUPABASE_URL
            if (url.isBlank() || url == "https://your-project.supabase.co" || url.startsWith("YOUR_") || url == "SUPABASE_URL_DEFAULT_VALUE") {
                null
            } else {
                if (url.endsWith("/")) url else "$url/"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro lendo SUPABASE_URL: ${e.message}")
            null
        }
    }

    private fun getSupabaseKey(): String? {
        return try {
            val key = BuildConfig.SUPABASE_ANON_KEY
            if (key.isBlank() || key == "your-anon-key" || key.startsWith("YOUR_") || key == "SUPABASE_ANON_KEY_DEFAULT_VALUE") {
                null
            } else {
                key
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro lendo SUPABASE_ANON_KEY: ${e.message}")
            null
        }
    }

    private fun getApi(): SupabaseApi? {
        val baseUrl = getSupabaseUrl() ?: return null
        return try {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SupabaseApi::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao instanciar API do Supabase: ${e.message}")
            null
        }
    }

    suspend fun syncAllData(
        database: AppDatabase,
        loggedInEmail: String? = null,
        isClientAccount: Boolean? = null
    ): SyncResult = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext SyncResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext SyncResult.NotConfigured
        val authHeader = "Bearer $apiKey"

        try {
            when (checkUserJwtSession()) {
                JwtSessionStatus.MISSING_OR_REVOKED -> {
                    onAuthSessionRequired?.invoke()
                    return@withContext SyncResult.Error("Sessão expirada. Faça login novamente para continuar sincronizando na nuvem.")
                }
                JwtSessionStatus.OFFLINE_UNVERIFIED -> {
                    return@withContext SyncResult.Error("Sem conexão para validar sua sessão. Tente novamente quando estiver online.")
                }
                JwtSessionStatus.VALID -> Unit
            }
            val dao = database.appDao()
            val activeJwtEmail = extractJwtEmail(cachedAccessToken)
            val cleanLoggedEmail = loggedInEmail?.trim().orEmpty()
            val localAccountEmail = dao.getAllUsuarios().first().firstOrNull()?.email?.trim().orEmpty()
            val activeSyncEmail = activeJwtEmail.ifBlank { cleanLoggedEmail }.ifBlank { localAccountEmail }
            val activeLocalUser = if (activeSyncEmail.isNotBlank()) {
                dao.getAllUsuarios().first().firstOrNull { it.email.equals(activeSyncEmail, ignoreCase = true) }
            } else {
                null
            }
            val isClientPortalSession = isClientAccount ?: activeLocalUser?.tipoConta.equals("CLIENTE", ignoreCase = true)

            fun belongsToActiveUser(rowEmail: String?): Boolean {
                val cleanRow = rowEmail?.trim().orEmpty()
                if (activeSyncEmail.isBlank()) return true
                return cleanRow.isBlank() || cleanRow.equals(activeSyncEmail, ignoreCase = true)
            }

            // 1. Usuarios: Gerenciado de forma dedicada por syncUsuario() e downloadAllData() 
            // para garantir que plano_manual e status configurados diretamente no Supabase nunca sejam sobrescritos acidentalmente.

            // 2. Clientes
            val allLocalClientes = dao.getAllClientes().first()
            val ownPortalClientes = if (activeSyncEmail.isNotBlank()) {
                allLocalClientes.filter {
                    it.acessoAtivo && it.emailAcesso.trim().equals(activeSyncEmail, ignoreCase = true)
                }
            } else {
                emptyList()
            }
            val ownPortalClienteIds = ownPortalClientes.map { it.id }.toSet()

            val clientes = if (isClientPortalSession) {
                ownPortalClientes
            } else {
                allLocalClientes
                    .filter { belongsToActiveUser(it.usuarioEmail) }
                    .map { cli ->
                        if (activeSyncEmail.isNotBlank() && cli.usuarioEmail != activeSyncEmail) {
                            val normalized = cli.copy(usuarioEmail = activeSyncEmail)
                            dao.insertCliente(normalized)
                            normalized
                        } else {
                            cli
                        }
                    }
            }
            val clienteIds = clientes.map { it.id }.toSet()
            if (clientes.isNotEmpty()) {
                val (ok, errMsg) = upsertClientesSafely(api, apiKey, clientes)
                if (!ok) {
                    return@withContext SyncResult.Error("Erro ao sincronizar Clientes: ${errMsg ?: "falha desconhecida"}")
                }
            }

            fun belongsToActiveTechClientRow(rowEmail: String?, rowClienteId: String): Boolean {
                val cleanRow = rowEmail?.trim().orEmpty()
                if (activeSyncEmail.isBlank()) return true
                if (cleanRow.equals(activeSyncEmail, ignoreCase = true)) return true
                if (cleanRow.isBlank()) return rowClienteId.isBlank() || rowClienteId in clienteIds
                return false
            }

            // 3. Ambientes (somente técnico)
            if (!isClientPortalSession) {
                val ambientes = dao.getAllAmbientes().first()
                    .filter { belongsToActiveTechClientRow(it.usuarioEmail, it.clienteId) }
                    .map { amb ->
                        if (activeSyncEmail.isNotBlank() && amb.usuarioEmail != activeSyncEmail) {
                            val normalized = amb.copy(usuarioEmail = activeSyncEmail)
                            dao.insertAmbiente(normalized)
                            normalized
                        } else {
                            amb
                        }
                    }
                if (ambientes.isNotEmpty()) {
                    val (ok, errMsg) = upsertAmbientesSafely(api, apiKey, ambientes)
                    if (!ok) {
                        return@withContext SyncResult.Error("Erro ao sincronizar Ambientes: ${errMsg ?: "falha desconhecida"}")
                    }
                }
            }

            // 4. Equipamentos (somente técnico; envia fotos pendentes antes de sincronizar)
            if (!isClientPortalSession) {
                val rawEquipamentos = dao.getAllEquipamentos().first()
                    .filter { belongsToActiveTechClientRow(it.usuarioEmail, it.clienteId) }
                val equipamentos = rawEquipamentos.map { eq ->
                    var updatedEq = if (activeSyncEmail.isNotBlank() && eq.usuarioEmail != activeSyncEmail) {
                        eq.copy(usuarioEmail = activeSyncEmail)
                    } else {
                        eq
                    }
                    var changed = updatedEq.usuarioEmail != eq.usuarioEmail
                    val currentFotos = updatedEq.getFotos()
                    if (currentFotos.any { it.isNotBlank() && !it.startsWith("http") && !it.startsWith("sim_") }) {
                        val uploadedFotos = currentFotos.map { path ->
                            if (path.isNotBlank() && !path.startsWith("http") && !path.startsWith("sim_")) {
                                val uploaded = uploadEtiquetaEquipamentoImage(null, path)
                                if (!uploaded.isNullOrBlank()) {
                                    changed = true
                                    uploaded
                                } else {
                                    path
                                }
                            } else {
                                path
                            }
                        }
                        if (changed) {
                            updatedEq = updatedEq.withFotos(uploadedFotos)
                        }
                    }
                    if (changed) {
                        dao.insertEquipamento(updatedEq)
                    }
                    updatedEq
                }
                if (equipamentos.isNotEmpty()) {
                    val jsonPayload = buildEquipamentosJsonArray(equipamentos, includeEtiquetas = true, includeDataCriacao = true)
                    val body = jsonPayload.toRequestBody("application/json".toMediaTypeOrNull())
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertEquipamentos(apiKey, hdr, body) }
                    if (!res.isSuccessful) {
                        val batchErrMsg = res.errorBody()?.string() ?: res.message()
                        val missingEtiquetaCols = batchErrMsg.contains("foto_etiqueta_interna") || batchErrMsg.contains("foto_etiqueta_externa")
                        val missingDataCriacaoCol = batchErrMsg.contains("data_criacao") || batchErrMsg.contains("PGRST204")
                        Log.w(TAG, "Falha no envio em lote de Equipamentos ($batchErrMsg). Tentando fallback...")
                        val compatBatchJson = buildEquipamentosJsonArray(
                            equipamentos,
                            includeEtiquetas = !missingEtiquetaCols,
                            includeDataCriacao = !missingDataCriacaoCol
                        )
                        val compatBatchRes = executeWithUserJwt(apiKey) { hdr ->
                            api.upsertEquipamentos(
                                apiKey,
                                hdr,
                                compatBatchJson.toRequestBody("application/json".toMediaTypeOrNull())
                            )
                        }
                        if (!compatBatchRes.isSuccessful) {
                            var singleError: String? = null
                            for (eq in equipamentos) {
                                val singleJson = buildEquipamentosJsonArray(
                                    listOf(eq),
                                    includeEtiquetas = !missingEtiquetaCols,
                                    includeDataCriacao = !missingDataCriacaoCol
                                )
                                val singleBody = singleJson.toRequestBody("application/json".toMediaTypeOrNull())
                                var singleRes = executeWithUserJwt(apiKey) { hdr -> api.upsertEquipamentos(apiKey, hdr, singleBody) }
                                if (!singleRes.isSuccessful && !missingDataCriacaoCol) {
                                    val fallbackSingleJson = buildEquipamentosJsonArray(
                                        listOf(eq),
                                        includeEtiquetas = false,
                                        includeDataCriacao = false
                                    )
                                    singleRes = executeWithUserJwt(apiKey) { hdr ->
                                        api.upsertEquipamentos(
                                            apiKey,
                                            hdr,
                                            fallbackSingleJson.toRequestBody("application/json".toMediaTypeOrNull())
                                        )
                                    }
                                }
                                if (!singleRes.isSuccessful) {
                                    singleError = singleRes.errorBody()?.string() ?: singleRes.message()
                                    Log.e(TAG, "Erro ao enviar equipamento individualmente (id=${eq.id}): $singleError")
                                    break
                                }
                            }
                            if (singleError != null) {
                                return@withContext SyncResult.Error("Erro ao sincronizar Equipamentos: $singleError")
                            }
                        }
                    }
                }
            }

            // 5. Tecnicos (somente técnico)
            if (!isClientPortalSession) {
                val tecnicos = dao.getAllTecnicos().first()
                    .filter { belongsToActiveUser(it.usuarioEmail) }
                    .map { tec ->
                        if (activeSyncEmail.isNotBlank() && tec.usuarioEmail != activeSyncEmail) {
                            val normalized = tec.copy(usuarioEmail = activeSyncEmail)
                            dao.insertTecnico(normalized)
                            normalized
                        } else {
                            tec
                        }
                    }
                if (tecnicos.isNotEmpty()) {
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertTecnicos(apiKey, hdr, tecnicos) }
                    if (!res.isSuccessful) {
                        val errMsg = res.errorBody()?.string() ?: res.message()
                        return@withContext SyncResult.Error("Erro ao sincronizar Tecnicos: $errMsg")
                    }
                }
            }

            // 6. Ordens de Serviço (somente técnico; garante compressão JPEG 75% e upload de fotos locais pendentes antes de sincronizar)
            if (!isClientPortalSession) {
                val rawOrdens = dao.getAllOrdensServico().first()
                    .filter { belongsToActiveTechClientRow(it.usuarioEmail, it.clienteId) }
                val ordens = rawOrdens.map { os ->
                    val osWithEmail = if (activeSyncEmail.isNotBlank() && os.usuarioEmail != activeSyncEmail) {
                        os.copy(usuarioEmail = activeSyncEmail)
                    } else {
                        os
                    }
                    val currentFotos = osWithEmail.getFotos()
                    if (currentFotos.any { it.isNotBlank() && !it.startsWith("http") && !it.startsWith("sim_") }) {
                        val uploadedFotos = currentFotos.map { path ->
                            if (path.isNotBlank() && !path.startsWith("http") && !path.startsWith("sim_")) {
                                uploadImage(null, path, folder = "ordens") ?: path
                            } else {
                                path
                            }
                        }
                        val updatedOs = osWithEmail.withFotos(uploadedFotos)
                        if (updatedOs.fotos != os.fotos || updatedOs.usuarioEmail != os.usuarioEmail) {
                            dao.insertOrdemServico(updatedOs)
                        }
                        updatedOs
                    } else {
                        if (osWithEmail.usuarioEmail != os.usuarioEmail) {
                            dao.insertOrdemServico(osWithEmail)
                        }
                        osWithEmail
                    }
                }
                if (ordens.isNotEmpty()) {
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertOrdensServico(apiKey, hdr, ordens) }
                    if (!res.isSuccessful) {
                        val errMsg = res.errorBody()?.string() ?: res.message()
                        return@withContext SyncResult.Error("Erro ao sincronizar Ordens de Serviço: $errMsg")
                    }
                }
            }

            // 7 & 8. PMOC Reports e PMOC Equipamentos (somente técnico; tabelas com RLS via JWT do usuário autenticado)
            if (!isClientPortalSession) run {
                var pmocUserAuth = ensureFreshUserJwtHeader()
                val jwtEmail = extractJwtEmail(cachedAccessToken)
                val ownerEmail = jwtEmail.ifBlank { activeSyncEmail }

                val pmocs = dao.getAllPmocReports().first().filter { p ->
                    ownerEmail.isBlank() ||
                        p.usuarioEmail.equals(ownerEmail, ignoreCase = true) ||
                        (p.usuarioEmail.isBlank() && (p.clienteId.isBlank() || p.clienteId in clienteIds))
                }
                val syncedPmocIds = pmocs.map { it.id }.toSet()
                val pmocEquipamentos = dao.getAllPmocEquipamentos().first().filter { pe ->
                    ownerEmail.isBlank() ||
                        pe.usuarioEmail.equals(ownerEmail, ignoreCase = true) ||
                        (pe.usuarioEmail.isBlank() && pe.pmocId in syncedPmocIds)
                }

                if (pmocs.isNotEmpty() || pmocEquipamentos.isNotEmpty()) {
                    // Se o JWT expirou e não foi possível renovar, tenta fallback com anon key (caso RLS permita) antes de desistir
                    val effectiveAuthHeader = pmocUserAuth ?: authHeader
                    val usedFallbackAnon = (pmocUserAuth == null)
                    var activePmocAuth = effectiveAuthHeader

                    if (pmocs.isNotEmpty()) {
                        val normalizedPmocs = pmocs.map { p ->
                            if (ownerEmail.isNotBlank() && p.usuarioEmail != ownerEmail) {
                                val fixed = p.copy(usuarioEmail = ownerEmail)
                                dao.insertPmocReport(fixed)
                                fixed
                            } else {
                                p
                            }
                        }
                        var res = api.upsertPmocReports(apiKey, activePmocAuth, normalizedPmocs)
                        var errMsg = if (!res.isSuccessful) (res.errorBody()?.string() ?: res.message()) else ""

                        if (!res.isSuccessful && (isJwtExpiredError(res.code(), errMsg) || res.code() == 403)) {
                            if (refreshUserSessionIfNeeded(force = true)) {
                                val refreshedAuth = ensureFreshUserJwtHeader()
                                if (refreshedAuth != null) {
                                    activePmocAuth = refreshedAuth
                                    val refreshedEmail = extractJwtEmail(cachedAccessToken).ifBlank { ownerEmail }
                                    val refreshedPmocs = normalizedPmocs.map { p ->
                                        if (refreshedEmail.isNotBlank() && p.usuarioEmail != refreshedEmail) p.copy(usuarioEmail = refreshedEmail) else p
                                    }
                                    res = api.upsertPmocReports(apiKey, activePmocAuth, refreshedPmocs)
                                    errMsg = if (!res.isSuccessful) (res.errorBody()?.string() ?: res.message()) else ""
                                }
                            } else if (!usedFallbackAnon) {
                                // Tenta fallback com chave anon caso o projeto não exija JWT em pmoc_reports
                                val anonRes = api.upsertPmocReports(apiKey, authHeader, normalizedPmocs)
                                if (anonRes.isSuccessful) {
                                    res = anonRes
                                    activePmocAuth = authHeader
                                    errMsg = ""
                                }
                            }
                        }

                        // Fallback caso as colunas novas de responsabilidade técnica ainda não existam no Supabase
                        if (!res.isSuccessful && (
                            errMsg.contains("tipo_responsabilidade", ignoreCase = true) ||
                            errMsg.contains("responsabilidade_tecnica_json", ignoreCase = true) ||
                            errMsg.contains("PGRST204", ignoreCase = true)
                        )) {
                            val legacyJson = buildPmocReportsJsonArray(normalizedPmocs, includeResponsabilidade = false)
                            val legacyBody = legacyJson.toRequestBody("application/json".toMediaTypeOrNull())
                            val legacyRes = api.upsertPmocReportsRaw(apiKey, activePmocAuth, legacyBody)
                            if (legacyRes.isSuccessful) {
                                res = legacyRes
                                errMsg = ""
                            } else {
                                errMsg = legacyRes.errorBody()?.string() ?: legacyRes.message()
                            }
                        }

                        if (!res.isSuccessful) {
                            if (isJwtExpiredError(res.code(), errMsg) || usedFallbackAnon) {
                                Log.w(TAG, "Sessão JWT expirada ao sincronizar pmoc_reports (${res.code()}): $errMsg")
                                return@withContext SyncResult.Error("Sessão expirada ao sincronizar PMOC. Saia da conta e entre novamente para continuar sincronizando na nuvem.")
                            }
                            return@withContext SyncResult.Error("Erro ao sincronizar Relatórios PMOC (${res.code()}): $errMsg")
                        }
                    }

                    if (pmocEquipamentos.isNotEmpty()) {
                        val finalOwnerEmail = extractJwtEmail(cachedAccessToken).ifBlank { ownerEmail }
                        val normalizedPmocEqs = pmocEquipamentos.map { pe ->
                            if (finalOwnerEmail.isNotBlank() && pe.usuarioEmail != finalOwnerEmail) {
                                val fixed = pe.copy(usuarioEmail = finalOwnerEmail)
                                dao.insertPmocEquipamento(fixed)
                                fixed
                            } else {
                                pe
                            }
                        }
                        var res = api.upsertPmocEquipamentos(apiKey, activePmocAuth, normalizedPmocEqs)
                        var errMsg = if (!res.isSuccessful) (res.errorBody()?.string() ?: res.message()) else ""

                        if (!res.isSuccessful && (isJwtExpiredError(res.code(), errMsg) || res.code() == 403)) {
                            if (refreshUserSessionIfNeeded(force = true)) {
                                val refreshedAuth = ensureFreshUserJwtHeader()
                                if (refreshedAuth != null) {
                                    activePmocAuth = refreshedAuth
                                    val refreshedEmail = extractJwtEmail(cachedAccessToken).ifBlank { finalOwnerEmail }
                                    val refreshedEqs = normalizedPmocEqs.map { pe ->
                                        if (refreshedEmail.isNotBlank() && pe.usuarioEmail != refreshedEmail) pe.copy(usuarioEmail = refreshedEmail) else pe
                                    }
                                    res = api.upsertPmocEquipamentos(apiKey, activePmocAuth, refreshedEqs)
                                    errMsg = if (!res.isSuccessful) (res.errorBody()?.string() ?: res.message()) else ""
                                }
                            } else if (activePmocAuth != authHeader) {
                                val anonRes = api.upsertPmocEquipamentos(apiKey, authHeader, normalizedPmocEqs)
                                if (anonRes.isSuccessful) {
                                    res = anonRes
                                    errMsg = ""
                                }
                            }
                        }

                        if (!res.isSuccessful) {
                            if (isJwtExpiredError(res.code(), errMsg) || usedFallbackAnon) {
                                Log.w(TAG, "Sessão JWT expirada ao sincronizar pmoc_equipamentos (${res.code()}): $errMsg")
                                return@withContext SyncResult.Error("Sessão expirada ao sincronizar equipamentos do PMOC. Saia da conta e entre novamente para continuar sincronizando na nuvem.")
                            }
                            return@withContext SyncResult.Error("Erro ao sincronizar Equipamentos do PMOC (${res.code()}): $errMsg")
                        }
                    }
                }
            }

            // 9. Marcas de Equipamentos (somente marcas customizadas do próprio técnico)
            if (!isClientPortalSession) {
                val marcas = dao.getAllMarcasEquipamentosRaw().first()
                val marcasToSync = marcas
                    .filter {
                        !it.usuarioEmail.isNullOrBlank() &&
                            (activeSyncEmail.isBlank() || it.usuarioEmail.equals(activeSyncEmail, ignoreCase = true))
                    }
                    .map { marca ->
                        if (activeSyncEmail.isNotBlank() && marca.usuarioEmail != activeSyncEmail) {
                            val normalized = marca.copy(usuarioEmail = activeSyncEmail)
                            dao.insertMarcaEquipamento(normalized)
                            normalized
                        } else {
                            marca
                        }
                    }
                if (marcasToSync.isNotEmpty()) {
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertMarcasEquipamentos(apiKey, hdr, marcasToSync) }
                    if (!res.isSuccessful) {
                        val errMsg = res.errorBody()?.string() ?: res.message()
                        return@withContext SyncResult.Error("Erro ao sincronizar Marcas: $errMsg")
                    }
                }
            }

            // 10. Peças (somente técnico)
            if (!isClientPortalSession) {
                val pecas = dao.getAllPecas().first()
                    .filter { belongsToActiveUser(it.usuarioEmail) }
                    .map { peca ->
                        if (activeSyncEmail.isNotBlank() && peca.usuarioEmail != activeSyncEmail) {
                            val normalized = peca.copy(usuarioEmail = activeSyncEmail)
                            dao.insertPeca(normalized)
                            normalized
                        } else {
                            peca
                        }
                    }
                if (pecas.isNotEmpty()) {
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertPecas(apiKey, hdr, pecas) }
                    if (!res.isSuccessful) {
                        val errMsg = res.errorBody()?.string() ?: res.message()
                        return@withContext SyncResult.Error("Erro ao sincronizar Peças: $errMsg")
                    }
                }
            }

            // 11. Programas Preventivos (somente técnico)
            if (!isClientPortalSession) {
                try {
                    val programas = dao.getAllProgramasPreventivos().first()
                        .filter { belongsToActiveTechClientRow(it.usuarioEmail, it.clienteId) }
                        .map { prog ->
                            if (activeSyncEmail.isNotBlank() && prog.usuarioEmail != activeSyncEmail) {
                                val normalized = prog.copy(usuarioEmail = activeSyncEmail)
                                dao.insertProgramaPreventivo(normalized)
                                normalized
                            } else {
                                prog
                            }
                        }
                    if (programas.isNotEmpty()) {
                        val res = executeWithUserJwt(apiKey) { hdr -> api.upsertProgramasPreventivos(apiKey, hdr, programas) }
                        if (!res.isSuccessful) {
                            val errMsg = res.errorBody()?.string() ?: res.message()
                            Log.e(TAG, "Erro ao sincronizar Programas Preventivos: $errMsg")
                            if (errMsg.contains("42P01") || errMsg.contains("relation") || errMsg.contains("not found")) {
                                return@withContext SyncResult.Error("Erro ao sincronizar Programas: A tabela 'programas_preventivos' não foi encontrada no seu Supabase. Por favor, copie e execute a query desta tabela presente em 'supabase_setup.sql' no SQL Editor do Supabase.")
                            }
                            return@withContext SyncResult.Error("Erro ao sincronizar Programas Preventivos: $errMsg")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Exception ao sincronizar Programas Preventivos", e)
                    return@withContext SyncResult.Error("Erro ao sincronizar Programas Preventivos: ${e.localizedMessage}")
                }
            }

            // 12. Orçamentos
            try {
                val allOrcamentos = dao.getAllOrcamentos().first()
                val scopedOrcamentos = if (isClientPortalSession) {
                    allOrcamentos.filter { it.clienteId.isNotBlank() && it.clienteId in ownPortalClienteIds }
                } else {
                    allOrcamentos
                        .filter { belongsToActiveTechClientRow(it.usuarioEmail, it.clienteId) }
                        .map { orc ->
                            if (activeSyncEmail.isNotBlank() && orc.usuarioEmail != activeSyncEmail) {
                                val normalized = orc.copy(usuarioEmail = activeSyncEmail)
                                dao.insertOrcamento(normalized)
                                normalized
                            } else {
                                orc
                            }
                        }
                }
                val regularOrcamentos = scopedOrcamentos.filter { it.clienteId.isNotBlank() && it.clienteId in clienteIds }
                val avulsoOrcamentos = if (isClientPortalSession) {
                    emptyList()
                } else {
                    scopedOrcamentos.filter { it.clienteId.isBlank() }
                }

                fun toDto(o: Orcamento) = OrcamentoDto(
                    id = o.id,
                    numeroOrcamento = o.numeroOrcamento,
                    clienteId = o.clienteId,
                    equipamentoId = o.equipamentoId,
                    dataCriacao = o.dataCriacao,
                    validadeDias = o.validadeDias,
                    status = o.status,
                    itensSerialized = o.itensSerialized,
                    desconto = o.desconto,
                    valorTotal = o.valorTotal,
                    observacoes = o.observacoes,
                    usuarioEmail = o.usuarioEmail,
                    design = o.design
                )

                if (regularOrcamentos.isNotEmpty()) {
                    val regularDtos = regularOrcamentos.map(::toDto)
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertOrcamentos(apiKey, hdr, regularDtos) }
                    if (!res.isSuccessful) {
                        val errMsg = res.errorBody()?.string() ?: res.message()
                        Log.e(TAG, "Erro ao sincronizar Orçamentos: $errMsg")
                        if (errMsg.contains("42P01") || errMsg.contains("relation") || errMsg.contains("not found")) {
                            return@withContext SyncResult.Error("Erro ao sincronizar Orçamentos: A tabela 'orcamentos' não foi encontrada no seu Supabase. Por favor, execute a query SQL de criação da tabela.")
                        }
                        return@withContext SyncResult.Error("Erro ao sincronizar Orçamentos: $errMsg")
                    }
                }

                if (avulsoOrcamentos.isNotEmpty()) {
                    val avulsoDtos = avulsoOrcamentos.map(::toDto)
                    val resAvulso = executeWithUserJwt(apiKey) { hdr -> api.upsertOrcamentos(apiKey, hdr, avulsoDtos) }
                    if (!resAvulso.isSuccessful) {
                        val errMsg = resAvulso.errorBody()?.string() ?: resAvulso.message()
                        Log.e(TAG, "Erro ao sincronizar Orçamentos Avulsos (verifique FK orcamentos_cliente_id_fkey no Supabase): $errMsg")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception ao sincronizar Orçamentos", e)
                return@withContext SyncResult.Error("Erro ao sincronizar Orçamentos: ${e.localizedMessage}")
            }

            // 13. Serviços Realizados (somente técnico)
            if (!isClientPortalSession) {
                try {
                    val servicos = dao.getAllServicosRealizados().first()
                        .filter { belongsToActiveUser(it.usuarioEmail) }
                        .map { serv ->
                            if (activeSyncEmail.isNotBlank() && serv.usuarioEmail != activeSyncEmail) {
                                val normalized = serv.copy(usuarioEmail = activeSyncEmail)
                                dao.insertServicoRealizado(normalized)
                                normalized
                            } else {
                                serv
                            }
                        }
                    if (servicos.isNotEmpty()) {
                        val res = executeWithUserJwt(apiKey) { hdr -> api.upsertServicosRealizados(apiKey, hdr, servicos) }
                        if (!res.isSuccessful) {
                            val errMsg = res.errorBody()?.string() ?: res.message()
                            Log.e(TAG, "Erro ao sincronizar Serviços Realizados: $errMsg")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Exception ao sincronizar Serviços Realizados", e)
                }
            }

            // 14. Dias Bloqueados (somente técnico)
            if (!isClientPortalSession) {
                try {
                    val diasBloqueados = dao.getAllDiasBloqueados().first()
                        .filter { belongsToActiveUser(it.usuarioEmail) }
                        .map { dia ->
                            if (activeSyncEmail.isNotBlank() && dia.usuarioEmail != activeSyncEmail) {
                                dia.copy(usuarioEmail = activeSyncEmail)
                            } else {
                                dia
                            }
                        }
                    if (diasBloqueados.isNotEmpty()) {
                        val diasIso = diasBloqueados.map { it.copy(data = toIsoDate(it.data)) }
                        var res = executeWithUserJwt(apiKey) { hdr -> api.upsertDiasBloqueados(apiKey, hdr, onConflict = "data,usuario_email", body = diasIso) }
                        if (!res.isSuccessful) {
                            res = executeWithUserJwt(apiKey) { hdr -> api.upsertDiasBloqueados(apiKey, hdr, onConflict = "data", body = diasIso) }
                        }
                        if (!res.isSuccessful) {
                            res = executeWithUserJwt(apiKey) { hdr -> api.insertDiasBloqueadosPlain(apiKey, hdr, body = diasIso) }
                        }
                        if (!res.isSuccessful) {
                            // Fallback com formato BR caso a coluna seja VARCHAR
                            res = executeWithUserJwt(apiKey) { hdr -> api.upsertDiasBloqueados(apiKey, hdr, onConflict = "data,usuario_email", body = diasBloqueados) }
                        }
                        if (!res.isSuccessful) {
                            val errMsg = res.errorBody()?.string() ?: res.message()
                            Log.e(TAG, "Erro ao sincronizar Dias Bloqueados: $errMsg")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Exception ao sincronizar Dias Bloqueados", e)
                }
            }

            // 15. Chamados de Clientes (Solicitações)
            try {
                val chamados = dao.getAllChamadosClientes().first()
                val validChamados = if (isClientPortalSession) {
                    chamados.filter { it.clienteId in ownPortalClienteIds && it.clienteId != "cliente_direto" }
                } else {
                    chamados
                        .filter {
                            belongsToActiveTechClientRow(it.usuarioEmail, it.clienteId) &&
                                it.clienteId in clienteIds &&
                                it.clienteId != "cliente_direto"
                        }
                        .map { ch ->
                            if (activeSyncEmail.isNotBlank() && ch.usuarioEmail != activeSyncEmail) {
                                val normalized = ch.copy(usuarioEmail = activeSyncEmail)
                                dao.insertChamadoCliente(normalized)
                                normalized
                            } else {
                                ch
                            }
                        }
                }
                if (validChamados.isNotEmpty()) {
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertChamadosClientes(apiKey, hdr, validChamados) }
                    if (!res.isSuccessful) {
                        val errMsg = res.errorBody()?.string() ?: res.message()
                        Log.w(TAG, "Aviso ao sincronizar lote de Chamados de Clientes: $errMsg. Tentando individualmente...")
                        validChamados.forEach { ch ->
                            try {
                                executeWithUserJwt(apiKey) { hdr -> api.upsertChamadosClientes(apiKey, hdr, listOf(ch)) }
                            } catch (_: Exception) {}
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception ao sincronizar Chamados de Clientes", e)
            }

            // 16. Relatórios de Erros (Suporte & Diagnóstico)
            try {
                val relatorios = dao.getAllRelatoriosErros().first()
                    .filter { belongsToActiveUser(it.usuarioEmail) }
                    .map { rel ->
                        if (activeSyncEmail.isNotBlank() && rel.usuarioEmail != activeSyncEmail) {
                            val normalized = rel.copy(usuarioEmail = activeSyncEmail)
                            dao.insertRelatorioErro(normalized)
                            normalized
                        } else {
                            rel
                        }
                    }
                if (relatorios.isNotEmpty()) {
                    val res = executeWithUserJwt(apiKey) { hdr -> api.upsertRelatoriosErros(apiKey, hdr, relatorios) }
                    if (!res.isSuccessful) {
                        val errMsg = res.errorBody()?.string() ?: res.message()
                        Log.w(TAG, "Aviso ao sincronizar lote de Relatórios de Erros: $errMsg")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception ao sincronizar Relatórios de Erros", e)
            }

            // 17. Laudos Técnicos (somente técnico; tabela laudos_tecnicos com RLS via JWT do usuário autenticado)
            if (!isClientPortalSession) {
                try {
                    var userAuth = ensureFreshUserJwtHeader()
                    val jwtEmail = extractJwtEmail(cachedAccessToken)
                    val ownerEmail = jwtEmail.ifBlank { activeSyncEmail }
                    val laudos = dao.getAllLaudos().first().filter { l ->
                        ownerEmail.isBlank() ||
                            l.usuarioEmail.equals(ownerEmail, ignoreCase = true) ||
                            (l.usuarioEmail.isBlank() && (l.clienteId.isBlank() || l.clienteId in clienteIds))
                    }
                    if (laudos.isNotEmpty()) {
                        if (userAuth == null) {
                            Log.w(TAG, "Sessão JWT do usuário ausente ao sincronizar laudos_tecnicos (RLS requer login com e-mail/senha).")
                        } else {
                            val normalizedLaudos = laudos.map { l ->
                                if (ownerEmail.isNotBlank() && l.usuarioEmail != ownerEmail) {
                                    val fixed = l.copy(usuarioEmail = ownerEmail)
                                    dao.insertLaudo(fixed)
                                    fixed
                                } else {
                                    l
                                }
                            }
                            var res = api.upsertLaudosTecnicos(apiKey, userAuth, normalizedLaudos)
                            if (!res.isSuccessful && (res.code() == 401 || res.code() == 403) && refreshUserSessionIfNeeded()) {
                                userAuth = ensureFreshUserJwtHeader() ?: getUserAuthHeader(apiKey)
                                val refreshedEmail = extractJwtEmail(cachedAccessToken).ifBlank { ownerEmail }
                                val refreshedLaudos = normalizedLaudos.map { l ->
                                    if (refreshedEmail.isNotBlank() && l.usuarioEmail != refreshedEmail) l.copy(usuarioEmail = refreshedEmail) else l
                                }
                                res = api.upsertLaudosTecnicos(apiKey, userAuth, refreshedLaudos)
                            }
                            if (!res.isSuccessful) {
                                val errMsg = res.errorBody()?.string() ?: res.message()
                                if (res.code() == 403 || res.code() == 401 || errMsg.contains("42501")) {
                                    Log.w(TAG, "Lote de Laudos Técnicos falhou (${res.code()}), tentando fallback individual com reenvio de cliente/OS...")
                                    var lastFailure: String? = null
                                    for (laudo in normalizedLaudos) {
                                        val (singleOk, singleErr) = syncLaudoTecnico(laudo, database)
                                        if (!singleOk) {
                                            lastFailure = singleErr ?: errMsg
                                        }
                                    }
                                    if (lastFailure != null) {
                                        Log.e(TAG, "Erro ao sincronizar Laudos Técnicos após fallback: $lastFailure")
                                        return@withContext SyncResult.Error("Erro ao sincronizar Laudos Técnicos (${res.code()}): $lastFailure")
                                    }
                                } else {
                                    Log.e(TAG, "Erro ao sincronizar lote de Laudos Técnicos: ${res.code()} - $errMsg")
                                    return@withContext SyncResult.Error("Erro ao sincronizar Laudos Técnicos (${res.code()}): $errMsg")
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Exception ao sincronizar Laudos Técnicos", e)
                }
            }

            Log.i(TAG, "Sincronização offline-first concluída com sucesso com o Supabase!")
            if (activeSyncEmail.isNotBlank() && !isClientPortalSession) {
                try {
                    updateUsuarioUltimaSincronizacao(activeSyncEmail)
                } catch (e: Exception) {
                    Log.w(TAG, "Aviso ao registrar ultima_sincronizacao em info_dispositivo: ${e.message}")
                }
            }
            SyncResult.Success
        } catch (e: Exception) {
            Log.e(TAG, "Exception durante a sincronização com o Supabase", e)
            SyncResult.Error("Conexão falhou: ${e.localizedMessage ?: "Verifique sua internet"}")
        }
    }

    suspend fun downloadAllData(
        database: AppDatabase,
        email: String,
        deletedIds: Set<String> = emptySet(),
        includeUserProfile: Boolean = true
    ): SyncResult = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext SyncResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext SyncResult.NotConfigured
        val filter = "eq.$email"

        try {
            when (checkUserJwtSession()) {
                JwtSessionStatus.MISSING_OR_REVOKED -> {
                    onAuthSessionRequired?.invoke()
                    return@withContext SyncResult.Error("Sessão expirada. Faça login novamente para continuar sincronizando na nuvem.")
                }
                JwtSessionStatus.OFFLINE_UNVERIFIED -> {
                    return@withContext SyncResult.Error("Sem conexão para validar sua sessão. Tente novamente quando estiver online.")
                }
                JwtSessionStatus.VALID -> Unit
            }
            val dao = database.appDao()
            Log.i(TAG, "Iniciando download completo de dados para: $email")

            // 0. Usuário (Sincroniza o perfil do usuário para atualizar plano, premium_ativo, etc.)
            if (includeUserProfile) {
                try {
                    val remoteUser = fetchUsuarioByEmail(email)
                    if (remoteUser != null) {
                        val localUser = dao.getUsuarioByEmail(email)
                        val mergedUser = remoteUser.toUsuario(localUser)
                        dao.insertUsuario(mergedUser)
                        Log.i(TAG, "Perfil do usuário sincronizado e atualizado localmente!")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Falha ao baixar/atualizar dados do usuário: ${e.message}")
                }
            }

            // 1. Clientes
            try {
                val clientesResponse = executeWithUserJwt(apiKey) { hdr -> api.getClientes(apiKey, hdr, filter) }
                if (clientesResponse.isSuccessful) {
                    clientesResponse.body()?.forEach { cliente ->
                        if (!deletedIds.contains(cliente.id)) {
                            val localCliente = dao.getClienteById(cliente.id).first()
                            val mergedCliente = if (localCliente != null) {
                                cliente.copy(
                                    acessoAtivo = if (cliente.acessoAtivo) true else localCliente.acessoAtivo,
                                    emailAcesso = cliente.emailAcesso.ifBlank { localCliente.emailAcesso },
                                    dataCriacao = if (cliente.dataCriacao > 0L) cliente.dataCriacao else localCliente.dataCriacao
                                )
                            } else cliente
                            dao.insertCliente(mergedCliente)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar Clientes: ${e.message}", e)
            }

            val validClienteIds = dao.getAllClienteIds().toMutableSet()

            // 2. Ambientes
            try {
                val ambientesResponse = executeWithUserJwt(apiKey) { hdr -> api.getAmbientes(apiKey, hdr, filter) }
                if (ambientesResponse.isSuccessful) {
                    ambientesResponse.body()?.forEach { amb ->
                        if (!deletedIds.contains(amb.id) && amb.clienteId in validClienteIds) {
                            try {
                                val localAmb = dao.getAmbienteById(amb.id)
                                val mergedAmb = if (localAmb != null && amb.dataCriacao <= 0L && localAmb.dataCriacao > 0L) {
                                    amb.copy(dataCriacao = localAmb.dataCriacao)
                                } else amb
                                dao.insertAmbiente(mergedAmb)
                            } catch (e: Exception) {
                                Log.w(TAG, "Ignorando ambiente órfão (${amb.id}): ${e.message}")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar Ambientes: ${e.message}", e)
            }

            // 3. Equipamentos
            try {
                val equipamentosResponse = executeWithUserJwt(apiKey) { hdr -> api.getEquipamentos(apiKey, hdr, filter) }
                if (equipamentosResponse.isSuccessful) {
                    equipamentosResponse.body()?.forEach { equip ->
                        if (!deletedIds.contains(equip.id) && equip.clienteId in validClienteIds) {
                            try {
                                val localEq = dao.getEquipamentoById(equip.id)
                                val mergedEq = if (localEq != null && equip.dataCriacao <= 0L && localEq.dataCriacao > 0L) {
                                    equip.copy(dataCriacao = localEq.dataCriacao)
                                } else equip
                                dao.insertEquipamento(mergedEq)
                            } catch (e: Exception) {
                                Log.w(TAG, "Ignorando equipamento órfão (${equip.id}): ${e.message}")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar Equipamentos: ${e.message}", e)
            }

            // 4. Tecnicos
            try {
                val tecnicosResponse = executeWithUserJwt(apiKey) { hdr -> api.getTecnicos(apiKey, hdr, filter) }
                if (tecnicosResponse.isSuccessful) {
                    tecnicosResponse.body()?.forEach { tec ->
                        if (!deletedIds.contains(tec.id)) {
                            dao.insertTecnico(tec)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar Técnicos: ${e.message}", e)
            }

            // 5. Ordens de Servico
            try {
                val ordensResponse = executeWithUserJwt(apiKey) { hdr -> api.getOrdensServico(apiKey, hdr, filter) }
                if (ordensResponse.isSuccessful) {
                    ordensResponse.body()?.forEach { os ->
                        if (!deletedIds.contains(os.id) && os.clienteId in validClienteIds) {
                            try {
                                dao.insertOrdemServico(os)
                            } catch (e: Exception) {
                                Log.w(TAG, "Ignorando OS órfã (${os.id}): ${e.message}")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar Ordens de Serviço: ${e.message}", e)
            }

            // 6. PMOC Reports (com RLS via JWT do usuário autenticado)
            try {
                var pmocUserAuth = ensureFreshUserJwtHeader()
                if (pmocUserAuth != null) {
                    var pmocResponse = api.getPmocReports(apiKey, pmocUserAuth, filter)
                    if (!pmocResponse.isSuccessful && pmocResponse.code() == 401 && refreshUserSessionIfNeeded()) {
                        pmocUserAuth = ensureFreshUserJwtHeader() ?: getUserAuthHeader(apiKey)
                        pmocResponse = api.getPmocReports(apiKey, pmocUserAuth, filter)
                    }
                    if (pmocResponse.isSuccessful) {
                        pmocResponse.body()?.forEach { report ->
                            if (!deletedIds.contains(report.id) && report.clienteId in validClienteIds) {
                                try {
                                    dao.insertPmocReport(report)
                                } catch (e: Exception) {
                                    Log.w(TAG, "Ignorando PMOC órfão (${report.id}): ${e.message}")
                                }
                            }
                        }
                    } else {
                        Log.w(TAG, "Aviso ao baixar PMOC Reports: ${pmocResponse.code()} - ${pmocResponse.errorBody()?.string()}")
                    }
                } else {
                    Log.w(TAG, "Download de pmoc_reports ignorado: sessão JWT do usuário ausente.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar PMOC Reports: ${e.message}", e)
            }

            val validPmocIds = dao.getAllPmocReportIds().toSet()

            // 7. PMOC Equipamentos (com RLS via JWT; filtra apenas registros de PMOCs existentes localmente para evitar FK code 787)
            try {
                var pmocUserAuth = ensureFreshUserJwtHeader()
                if (pmocUserAuth != null) {
                    var pmocEqResponse = api.getPmocEquipamentos(apiKey, pmocUserAuth, filter)
                    if (!pmocEqResponse.isSuccessful && pmocEqResponse.code() == 401 && refreshUserSessionIfNeeded()) {
                        pmocUserAuth = ensureFreshUserJwtHeader() ?: getUserAuthHeader(apiKey)
                        pmocEqResponse = api.getPmocEquipamentos(apiKey, pmocUserAuth, filter)
                    }
                    if (pmocEqResponse.isSuccessful) {
                        val allPmocEqs = pmocEqResponse.body() ?: emptyList()
                        val filteredPmocEqs = allPmocEqs.filter {
                            !deletedIds.contains(it.id) && it.pmocId in validPmocIds
                        }
                        if (filteredPmocEqs.isNotEmpty()) {
                            try {
                                dao.insertPmocEquipamentos(filteredPmocEqs)
                            } catch (e: Exception) {
                                Log.w(TAG, "Falha em lote em pmoc_equipamentos, inserindo individualmente: ${e.message}")
                                filteredPmocEqs.forEach { item ->
                                    try {
                                        dao.insertPmocEquipamento(item)
                                    } catch (_: Exception) {}
                                }
                            }
                        }
                    } else {
                        Log.w(TAG, "Aviso ao baixar PMOC Equipamentos: ${pmocEqResponse.code()} - ${pmocEqResponse.errorBody()?.string()}")
                    }
                } else {
                    Log.w(TAG, "Download de pmoc_equipamentos ignorado: sessão JWT do usuário ausente.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar PMOC Equipamentos: ${e.message}", e)
            }

            // 8. Pecas
            try {
                val pecasResponse = executeWithUserJwt(apiKey) { hdr -> api.getPecas(apiKey, hdr, filter) }
                if (pecasResponse.isSuccessful) {
                    pecasResponse.body()?.forEach { peca ->
                        if (!deletedIds.contains(peca.id)) {
                            dao.insertPeca(peca)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar Peças: ${e.message}", e)
            }

            // 9. Programas Preventivos
            try {
                val progResponse = executeWithUserJwt(apiKey) { hdr -> api.getProgramasPreventivos(apiKey, hdr, filter) }
                if (progResponse.isSuccessful) {
                    progResponse.body()?.forEach { prog ->
                        if (!deletedIds.contains(prog.id) && prog.clienteId in validClienteIds) {
                            try {
                                dao.insertProgramaPreventivo(prog)
                            } catch (e: Exception) {
                                Log.w(TAG, "Ignorando programa preventivo órfão (${prog.id}): ${e.message}")
                            }
                        }
                    }
                } else {
                    val errMsg = progResponse.errorBody()?.string() ?: progResponse.message()
                    Log.w(TAG, "Aviso ao baixar Programas Preventivos: $errMsg")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao baixar Programas Preventivos", e)
            }

            // 10. Marcas de Equipamentos
            try {
                val marcasOrFilter = "(usuario_email.eq.$email,usuario_email.eq.,usuario_email.is.null)"
                val marcasResponse = executeWithUserJwt(apiKey) { hdr -> api.getMarcasEquipamentos(apiKey, hdr, marcasOrFilter) }
                if (marcasResponse.isSuccessful) {
                    marcasResponse.body()?.forEach { marca ->
                        if (!deletedIds.contains(marca.id)) {
                            dao.insertMarcaEquipamento(marca)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar Marcas de Equipamentos: ${e.message}", e)
            }

            // 11. Logs de Versões (Resiliente, sincroniza e substitui cache local pelos dados do Supabase)
            fetchAndSyncLogsVersao(database)

            // 12. Orçamentos (Resiliente, caso a tabela ainda não exista no Supabase remoto do usuário)
            try {
                val orcResponse = executeWithUserJwt(apiKey) { hdr -> api.getOrcamentos(apiKey, hdr, filter) }
                if (orcResponse.isSuccessful) {
                    orcResponse.body()?.forEach { dto ->
                        if (!deletedIds.contains(dto.id)) {
                            val orc = Orcamento(
                                id = dto.id,
                                numeroOrcamento = dto.numeroOrcamento,
                                clienteId = dto.clienteId,
                                equipamentoId = dto.equipamentoId,
                                dataCriacao = dto.dataCriacao,
                                validadeDias = dto.validadeDias,
                                status = dto.status,
                                itensSerialized = dto.itensSerialized,
                                desconto = dto.desconto,
                                valorTotal = dto.valorTotal,
                                observacoes = dto.observacoes,
                                usuarioEmail = dto.usuarioEmail,
                                design = dto.design
                            )
                            dao.insertOrcamento(orc)
                        }
                    }
                } else {
                    val errMsg = orcResponse.errorBody()?.string() ?: orcResponse.message()
                    Log.e(TAG, "Erro ao baixar Orçamentos: $errMsg")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao baixar Orçamentos", e)
            }

            // 13. Serviços Realizados (Resiliente)
            try {
                val servResponse = executeWithUserJwt(apiKey) { hdr -> api.getServicosRealizados(apiKey, hdr, filter) }
                if (servResponse.isSuccessful) {
                    servResponse.body()?.forEach { serv ->
                        if (!deletedIds.contains(serv.id)) {
                            dao.insertServicoRealizado(serv)
                        }
                    }
                } else {
                    val errMsg = servResponse.errorBody()?.string() ?: servResponse.message()
                    Log.e(TAG, "Erro ao baixar Serviços Realizados: $errMsg")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao baixar Serviços Realizados", e)
            }

            // 14. Dias Bloqueados (Resiliente)
            try {
                var diasResponse = executeWithUserJwt(apiKey) { hdr -> api.getDiasBloqueados(apiKey, hdr, filter) }
                if (!diasResponse.isSuccessful || diasResponse.body().isNullOrEmpty()) {
                    diasResponse = executeWithUserJwt(apiKey) { hdr -> api.getAllDiasBloqueadosNoFilter(apiKey, hdr) }
                }
                if (diasResponse.isSuccessful) {
                    diasResponse.body()
                        ?.filter { it.usuarioEmail.isBlank() || it.usuarioEmail.equals(email, ignoreCase = true) }
                        ?.forEach { dia ->
                            val normalized = dia.copy(
                                data = normalizeDateToBr(dia.data),
                                usuarioEmail = dia.usuarioEmail.ifBlank { email }
                            )
                            dao.insertDiaBloqueado(normalized)
                        }
                } else {
                    val errMsg = diasResponse.errorBody()?.string() ?: diasResponse.message()
                    Log.e(TAG, "Erro ao baixar Dias Bloqueados: $errMsg")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao baixar Dias Bloqueados", e)
            }

            // 15. Chamados de Clientes (Solicitações)
            try {
                val chamadosResponse = executeWithUserJwt(apiKey) { hdr -> api.getChamadosClientes(apiKey, hdr, filter) }
                if (chamadosResponse.isSuccessful) {
                    chamadosResponse.body()?.forEach { chamado ->
                        if (!deletedIds.contains(chamado.id)) {
                            dao.insertChamadoCliente(chamado)
                        }
                    }
                } else {
                    val errMsg = chamadosResponse.errorBody()?.string() ?: chamadosResponse.message()
                    Log.w(TAG, "Aviso ao baixar Chamados de Clientes: $errMsg")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao baixar Chamados de Clientes", e)
            }

            // 15b. Laudos Técnicos (tabela laudos_tecnicos com RLS via JWT do usuário autenticado)
            try {
                var userAuth = ensureFreshUserJwtHeader()
                if (userAuth != null) {
                    var laudosResponse = api.getLaudosTecnicos(apiKey, userAuth, filter)
                    if (!laudosResponse.isSuccessful && laudosResponse.code() == 401 && refreshUserSessionIfNeeded()) {
                        userAuth = ensureFreshUserJwtHeader() ?: getUserAuthHeader(apiKey)
                        laudosResponse = api.getLaudosTecnicos(apiKey, userAuth, filter)
                    }
                    if (laudosResponse.isSuccessful) {
                        laudosResponse.body()?.forEach { laudo ->
                            if (!deletedIds.contains(laudo.id)) {
                                dao.insertLaudo(laudo)
                            }
                        }
                    } else {
                        val errMsg = laudosResponse.errorBody()?.string() ?: laudosResponse.message()
                        Log.w(TAG, "Aviso ao baixar Laudos Técnicos: ${laudosResponse.code()} - $errMsg")
                    }
                } else {
                    Log.w(TAG, "Download de laudos_tecnicos ignorado: sessão JWT do usuário ausente.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao baixar Laudos Técnicos", e)
            }

            // 16. Verificação especial para Perfil de Cliente:
            // Se o usuário logado for um Cliente com email_acesso vinculado a um técnico,
            // baixa automaticamente os Ambientes, Equipamentos, OS, PMOCs e Chamados associados ao clienteId no Supabase
                val linkedClient = fetchClienteByEmail(email)
                if (linkedClient != null) {
                    dao.insertCliente(linkedClient)
                    if (linkedClient.acessoAtivo) {
                        Log.i(TAG, "Cliente vinculado encontrado (${linkedClient.id}, acessoAtivo=true). Baixando dados do cliente...")
                        downloadClientDataByClienteId(database, linkedClient.id, linkedClient.usuarioEmail)
                    } else {
                        Log.i(TAG, "Acesso do cliente vinculado está desativado (${linkedClient.id}). Limpando dados locais do cliente...")
                        dao.deleteEquipamentosByCliente(linkedClient.id)
                        dao.deleteOrdensServicoByCliente(linkedClient.id)
                        dao.deleteAmbientesByCliente(linkedClient.id)
                        dao.deletePmocReportsByCliente(linkedClient.id)
                    }
                }

            Log.i(TAG, "Download completo e atualização do Room concluída!")
            SyncResult.Success
        } catch (e: Exception) {
            Log.e(TAG, "Erro baixando dados do Supabase", e)
            SyncResult.Error("Download falhou: ${e.localizedMessage}")
        }
    }

    private fun parseSupabaseError(errorBody: String, defaultMessage: String): String {
        try {
            // Simple robust regex parsing to extract error_description or message/msg
            val descRegex = """"(error_description|message|msg)"\s*:\s*"([^"]+)"""".toRegex()
            val match = descRegex.find(errorBody)
            if (match != null) {
                val rawMsg = match.groupValues[2]
                // Translate the most common messages
                return when {
                    rawMsg.contains("Email not confirmed", ignoreCase = true) -> 
                        "O e-mail ainda não foi confirmado no Supabase. Por favor, desative a opção 'Confirm email' nas configurações de Auth do seu painel do Supabase ou verifique sua caixa de entrada para confirmá-lo."
                    rawMsg.contains("Invalid login credentials", ignoreCase = true) || rawMsg.contains("invalid_credentials", ignoreCase = true) ->
                        "E-mail ou senha incorretos."
                    rawMsg.contains("User already exists", ignoreCase = true) || rawMsg.contains("already registered", ignoreCase = true) ->
                        "Este e-mail já está cadastrado."
                    rawMsg.contains("Password should be at least", ignoreCase = true) ->
                        "A senha deve ter pelo menos 6 caracteres."
                    rawMsg.contains("requires a valid Bearer token", ignoreCase = true) || rawMsg.contains("Bearer token", ignoreCase = true) ->
                        "Sessão de recuperação expirada ou link inválido. Por favor, abra o e-mail mais recente recebido e toque no botão 'Redefinir minha senha'."
                    rawMsg.contains("otp_expired", ignoreCase = true) || rawMsg.contains("token has expired", ignoreCase = true) || rawMsg.contains("invalid or has expired", ignoreCase = true) || rawMsg.contains("Email link is invalid", ignoreCase = true) ->
                        "Este link de recuperação já foi utilizado ou expirou. Por favor, envie uma nova solicitação na tela de login e abra o link mais recente recebido no seu e-mail."
                    else -> "Erro: $rawMsg"
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao parsear erro do Supabase: ${e.message}")
        }
        return defaultMessage
    }

    suspend fun signUpAuth(email: String, passwordId: String): AuthResult = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext AuthResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext AuthResult.NotConfigured
        val authHeader = "Bearer $apiKey"
        try {
            val res = api.signUp(apiKey, authHeader, SignUpRequestBody(email, passwordId))
            if (res.isSuccessful) {
                saveAuthSessionFromJson(res.body()?.string().orEmpty())
                AuthResult.Success
            } else {
                val errorBody = res.errorBody()?.string() ?: ""
                Log.e(TAG, "Erro signup auth code ${res.code()}: $errorBody")
                val cleanMsg = parseSupabaseError(errorBody, "Cadastro falhou na nuvem.")
                AuthResult.Error(cleanMsg)
            }
        } catch (e: java.io.IOException) {
            Log.e(TAG, "Erro de rede no signup auth supabase: ${e.message}", e)
            AuthResult.NetworkError
        } catch (e: Exception) {
            Log.e(TAG, "Erro desconhecido no signup auth supabase: ${e.message}", e)
            AuthResult.Error("Erro: ${e.localizedMessage}")
        }
    }

    suspend fun signInAuth(email: String, passwordId: String): AuthResult = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext AuthResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext AuthResult.NotConfigured
        val authHeader = "Bearer $apiKey"
        try {
            val res = api.signIn(apiKey, authHeader, "password", SignUpRequestBody(email, passwordId))
            if (res.isSuccessful) {
                saveAuthSessionFromJson(res.body()?.string().orEmpty())
                AuthResult.Success
            } else {
                val errorBody = res.errorBody()?.string() ?: ""
                Log.e(TAG, "Erro signin auth code ${res.code()}: $errorBody")
                val cleanMsg = parseSupabaseError(errorBody, "Login falhou: E-mail ou senha incorretos.")
                AuthResult.Error(cleanMsg)
            }
        } catch (e: java.io.IOException) {
            Log.e(TAG, "Erro de rede no signin auth supabase: ${e.message}", e)
            AuthResult.NetworkError
        } catch (e: Exception) {
            Log.e(TAG, "Erro desconhecido no signin auth supabase: ${e.message}", e)
            AuthResult.Error("Erro: ${e.localizedMessage}")
        }
    }

    suspend fun recoverPasswordAuth(email: String, redirectTo: String = "brizza://reset-password"): AuthResult = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext AuthResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext AuthResult.NotConfigured
        val authHeader = "Bearer $apiKey"
        try {
            val res = api.recoverPassword(apiKey, authHeader, redirectTo, RecoverPasswordRequestBody(email.trim(), redirectTo))
            if (res.isSuccessful) {
                AuthResult.Success
            } else {
                val errorBody = res.errorBody()?.string() ?: ""
                Log.e(TAG, "Erro recover auth code ${res.code()}: $errorBody")
                val cleanMsg = parseSupabaseError(errorBody, "Recuperação falhou: verifique o e-mail informado.")
                AuthResult.Error(cleanMsg)
            }
        } catch (e: java.io.IOException) {
            Log.e(TAG, "Erro de rede no recover auth supabase: ${e.message}", e)
            AuthResult.NetworkError
        } catch (e: Exception) {
            Log.e(TAG, "Erro desconhecido no recover auth supabase: ${e.message}", e)
            AuthResult.Error("Erro: ${e.localizedMessage}")
        }
    }

    suspend fun updateUserPassword(accessToken: String, newPassword: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank() || cleanToken == "RECOVERY_ACTIVE" || cleanToken == "MANUAL" || cleanToken.length < 10) {
            return@withContext AuthResult.Error("Sessão ou token de recuperação ausente. Por favor, clique novamente no link recebido em seu e-mail para validar.")
        }
        val api = getApi() ?: return@withContext AuthResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext AuthResult.NotConfigured
        val userAuthHeader = "Bearer $cleanToken"
        try {
            val res = api.updateUserPassword(apiKey, userAuthHeader, UpdatePasswordRequestBody(newPassword))
            if (res.isSuccessful) {
                AuthResult.Success
            } else {
                val errorBody = res.errorBody()?.string() ?: ""
                Log.e(TAG, "Erro update password code ${res.code()}: $errorBody")
                val cleanMsg = parseSupabaseError(errorBody, "Não foi possível atualizar a senha.")
                AuthResult.Error(cleanMsg)
            }
        } catch (e: java.io.IOException) {
            Log.e(TAG, "Erro de rede no update password supabase: ${e.message}", e)
            AuthResult.NetworkError
        } catch (e: Exception) {
            Log.e(TAG, "Erro desconhecido no update password supabase: ${e.message}", e)
            AuthResult.Error("Erro: ${e.localizedMessage}")
        }
    }

    suspend fun verifyOtpAndResetPassword(email: String, tokenOrCode: String, newPassword: String): AuthResult = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext AuthResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext AuthResult.NotConfigured
        val authHeader = "Bearer $apiKey"
        try {
            val cleanToken = tokenOrCode.trim()
            if (cleanToken.isBlank() || cleanToken == "RECOVERY_ACTIVE" || cleanToken == "MANUAL") {
                return@withContext AuthResult.Error("Token de recuperação não fornecido. Por favor, abra o link recebido no seu e-mail.")
            }
            val isLongHash = cleanToken.length >= 20 && !cleanToken.contains("@") && !cleanToken.contains(".")
            val verifyRes = api.verifyOtp(
                apiKey,
                authHeader,
                VerifyOtpRequestBody(
                    type = "recovery",
                    token = if (isLongHash) null else cleanToken,
                    tokenHash = if (isLongHash) cleanToken else null,
                    email = if (isLongHash) null else email.trim().takeIf { it.isNotBlank() }
                )
            )
            if (verifyRes.isSuccessful) {
                val resBody = verifyRes.body()?.string() ?: ""
                val json = org.json.JSONObject(resBody)
                val accessToken = json.optString("access_token", "")
                if (accessToken.isNotBlank()) {
                    return@withContext updateUserPassword(accessToken, newPassword)
                }
                return@withContext AuthResult.Error("Link validado, mas não foi possível obter sessão segura.")
            } else {
                val errorBody = verifyRes.errorBody()?.string() ?: ""
                Log.e(TAG, "Erro verify otp code ${verifyRes.code()}: $errorBody")
                val cleanMsg = parseSupabaseError(errorBody, "Código ou token de verificação inválido ou expirado. Toque novamente no link do e-mail.")
                AuthResult.Error(cleanMsg)
            }
        } catch (e: java.io.IOException) {
            Log.e(TAG, "Erro de rede no verify otp: ${e.message}", e)
            AuthResult.NetworkError
        } catch (e: Exception) {
            Log.e(TAG, "Erro desconhecido no verify otp: ${e.message}", e)
            AuthResult.Error("Erro: ${e.localizedMessage}")
        }
    }

    suspend fun exchangeVerifyUrl(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val client = okhttp3.OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
            val req = okhttp3.Request.Builder()
                .url(url.trim())
                .get()
                .build()
            val resp = client.newCall(req).execute()
            val location = resp.header("Location") ?: resp.header("location") ?: ""
            if (location.isNotBlank()) {
                val tokenRegex = Regex("(?:access_token)=([^&#]+)")
                tokenRegex.find(location)?.groupValues?.get(1)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao trocar verify url por token: ${e.message}")
            null
        }
    }

    suspend fun fetchUsuarioByEmail(email: String): com.priorizedev.brizza.data.api.SupabaseUsuario? = withContext(Dispatchers.IO) {
        val clean = email.trim()
        if (clean.isBlank()) return@withContext null
        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null
        if (checkUserJwtSession() != JwtSessionStatus.VALID) {
            if (!hasActiveUserJwt()) onAuthSessionRequired?.invoke()
            return@withContext null
        }
        try {
            val res = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr -> api.getUsuarioByEmail(apiKey, hdr, "eq.$clean") }
            val fetched = if (res.isSuccessful && !res.body().isNullOrEmpty()) {
                res.body()?.firstOrNull()
            } else {
                val ilikeRes = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr -> api.getUsuarioByEmail(apiKey, hdr, "ilike.$clean") }
                if (ilikeRes.isSuccessful) ilikeRes.body()?.firstOrNull() else null
            }
            if (fetched != null) {
                reconcileRemoteDeviceTelemetry(fetched.email, fetched.infoDispositivo)
            }
            fetched
        } catch (e: Exception) {
            Log.e(TAG, "Erro fetchUsuarioByEmail supabase: ${e.message}", e)
            null
        }
    }

    suspend fun fetchClienteByEmail(email: String): Cliente? = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null
        try {
            val clean = email.trim()
            if (clean.isBlank()) return@withContext null

            // 1. Busca direta exclusivamente pela coluna email_acesso (exato)
            try {
                val resAcesso = executeWithUserJwt(apiKey) { hdr -> api.getClientesByEmailAcesso(apiKey, hdr, "eq.$clean") }
                if (resAcesso.isSuccessful && !resAcesso.body().isNullOrEmpty()) {
                    val list = resAcesso.body()!!
                    val active = list.firstOrNull { it.acessoAtivo } ?: list.firstOrNull()
                    if (active != null) return@withContext active
                }
            } catch (e: Exception) {
                Log.w(TAG, "Tentativa de busca por email_acesso exato: ${e.message}")
            }

            // 2. Busca exclusivamente pela coluna email_acesso case-insensitive (ilike)
            try {
                val resAcessoIlike = executeWithUserJwt(apiKey) { hdr -> api.getClientesByEmailAcesso(apiKey, hdr, "ilike.$clean") }
                if (resAcessoIlike.isSuccessful && !resAcessoIlike.body().isNullOrEmpty()) {
                    val list = resAcessoIlike.body()!!
                    val active = list.firstOrNull { it.acessoAtivo } ?: list.firstOrNull()
                    if (active != null) return@withContext active
                }
            } catch (e: Exception) {
                Log.w(TAG, "Tentativa de busca por email_acesso ilike: ${e.message}")
            }

            null
        } catch (e: Exception) {
            Log.e(TAG, "Erro fetchClienteByEmail supabase: ${e.message}", e)
            null
        }
    }

    suspend fun downloadClientDataByClienteId(
        database: AppDatabase,
        clienteId: String,
        tecnicoEmail: String
    ): SyncResult = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext SyncResult.NotConfigured
        val apiKey = getSupabaseKey() ?: return@withContext SyncResult.NotConfigured
        val dao = database.appDao()

        try {
            val clienteFilter = "eq.$clienteId"

            // 1. Ambientes do Cliente
            try {
                val ambRes = executeWithUserJwt(apiKey) { hdr -> api.getAmbientesByClienteId(apiKey, hdr, clienteFilter) }
                if (ambRes.isSuccessful) {
                    ambRes.body()?.forEach { dao.insertAmbiente(it) }
                } else {
                    Log.w(TAG, "Falha ao baixar ambientes do cliente: ${ambRes.code()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar ambientes do cliente: ${e.message}")
            }

            // 2. Equipamentos do Cliente
            try {
                val equipRes = executeWithUserJwt(apiKey) { hdr -> api.getEquipamentosByClienteId(apiKey, hdr, clienteFilter) }
                if (equipRes.isSuccessful) {
                    equipRes.body()?.forEach { dao.insertEquipamento(it) }
                } else {
                    Log.w(TAG, "Falha ao baixar equipamentos do cliente: ${equipRes.code()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar equipamentos do cliente: ${e.message}")
            }

            // 3. Ordens de Serviço do Cliente
            try {
                val osRes = executeWithUserJwt(apiKey) { hdr -> api.getOrdensServicoByClienteId(apiKey, hdr, clienteFilter) }
                if (osRes.isSuccessful) {
                    osRes.body()?.forEach { dao.insertOrdemServico(it) }
                } else {
                    Log.w(TAG, "Falha ao baixar OS do cliente: ${osRes.code()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar OS do cliente: ${e.message}")
            }

            // 4. PMOCs do Cliente e seus equipamentos/rotinas (com RLS via JWT)
            try {
                val pmocRes = executeWithUserJwt(apiKey) { hdr -> api.getPmocReportsByClienteId(apiKey, hdr, clienteFilter) }
                if (pmocRes.isSuccessful) {
                    val pmocs = pmocRes.body() ?: emptyList()
                    pmocs.forEach { pmoc ->
                        dao.insertPmocReport(pmoc)
                        try {
                            val eqRes = executeWithUserJwt(apiKey) { hdr -> api.getPmocEquipamentosByPmocId(apiKey, hdr, "eq.${pmoc.id}") }
                            if (eqRes.isSuccessful) {
                                eqRes.body()?.let { dao.insertPmocEquipamentos(it) }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Erro ao baixar equipamentos do PMOC ${pmoc.id}: ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar PMOC do cliente: ${e.message}")
            }

            // 5. Programas Preventivos do Cliente
            try {
                val progRes = executeWithUserJwt(apiKey) { hdr -> api.getProgramasPreventivosByClienteId(apiKey, hdr, clienteFilter) }
                if (progRes.isSuccessful) {
                    progRes.body()?.forEach { dao.insertProgramaPreventivo(it) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar programas preventivos do cliente: ${e.message}")
            }

            // 6. Orçamentos do Cliente
            try {
                val orcRes = executeWithUserJwt(apiKey) { hdr -> api.getOrcamentosByClienteId(apiKey, hdr, clienteFilter) }
                if (orcRes.isSuccessful) {
                    orcRes.body()?.forEach { dto ->
                        val orc = Orcamento(
                            id = dto.id,
                            numeroOrcamento = dto.numeroOrcamento,
                            clienteId = dto.clienteId,
                            equipamentoId = dto.equipamentoId,
                            dataCriacao = dto.dataCriacao,
                            validadeDias = dto.validadeDias,
                            status = dto.status,
                            itensSerialized = dto.itensSerialized,
                            desconto = dto.desconto,
                            valorTotal = dto.valorTotal,
                            observacoes = dto.observacoes,
                            usuarioEmail = dto.usuarioEmail,
                            design = dto.design
                        )
                        dao.insertOrcamento(orc)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar orçamentos do cliente: ${e.message}")
            }

            // 7. Chamados do Cliente
            try {
                val chamRes = executeWithUserJwt(apiKey) { hdr -> api.getChamadosClientesByClienteId(apiKey, hdr, clienteFilter) }
                if (chamRes.isSuccessful) {
                    chamRes.body()?.forEach { dao.insertChamadoCliente(it) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar chamados do cliente: ${e.message}")
            }

            // 8. Técnicos vinculados (se tiver email do técnico)
            if (tecnicoEmail.isNotBlank()) {
                try {
                    val tecRes = executeWithUserJwt(apiKey) { hdr -> api.getTecnicos(apiKey, hdr, "eq.$tecnicoEmail") }
                    if (tecRes.isSuccessful) {
                        tecRes.body()?.forEach { dao.insertTecnico(it) }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Erro ao baixar técnico vinculado: ${e.message}")
                }
            }

            Log.i(TAG, "Download de dados do cliente ($clienteId) concluído com sucesso!")
            SyncResult.Success
        } catch (e: Exception) {
            Log.e(TAG, "Falha no download dos dados do cliente $clienteId", e)
            SyncResult.Error(e.message ?: "Falha ao baixar dados do cliente")
        }
    }

    suspend fun fetchConfigPlanos(): com.priorizedev.brizza.data.model.ConfigPlano? = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.getConfigPlanos(apiKey, hdr) }
            if (res.isSuccessful) {
                res.body()?.firstOrNull()
            } else {
                Log.e(TAG, "Erro fetchConfigPlanos supabase: code=${res.code()} msg=${res.errorBody()?.string()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro fetchConfigPlanos exception: ${e.message}", e)
            null
        }
    }

    suspend fun fetchAppConfig(): com.priorizedev.brizza.data.model.AppConfig? = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.getAppConfig(apiKey, hdr) }
            if (res.isSuccessful) {
                val list = res.body()
                if (!list.isNullOrEmpty()) {
                    return@withContext list.first()
                }
            } else {
                val errorBody = res.errorBody()?.string() ?: ""
                if (res.code() == 404 || errorBody.contains("PGRST205") || errorBody.contains("not find the table")) {
                    Log.i(TAG, "Tabela 'app_config' não encontrada no Supabase (404/PGRST205). O app continuará normalmente.")
                } else {
                    Log.w(TAG, "Aviso fetchAppConfig supabase: code=${res.code()} msg=$errorBody")
                }
            }

            // Fallback inteligente: se app_config ainda não foi criado no Supabase, tenta checar log_versao
            try {
                val logsRes = executeWithUserJwt(apiKey) { hdr -> api.getLogsVersao(apiKey, hdr) }
                if (logsRes.isSuccessful) {
                    val latestLog = logsRes.body()?.mapNotNull { it.toLogVersaoOrNull() }?.firstOrNull()
                    val versionId = latestLog?.effectiveVersaoId
                    if (!versionId.isNullOrBlank()) {
                        return@withContext com.priorizedev.brizza.data.model.AppConfig(
                            id = 1,
                            latestVersion = versionId,
                            maintenanceEnabled = false,
                            maintenanceMessage = "Estamos atualizando o sistema.",
                            maintenanceUntil = "",
                            downloadUrl = "",
                            changelog = latestLog.alteracoes
                        )
                    }
                }
            } catch (e: Exception) {
                // Silencioso se log_versao também não estiver disponível
            }
            null
        } catch (e: Exception) {
            Log.w(TAG, "Aviso fetchAppConfig exception: ${e.message}")
            null
        }
    }

    suspend fun fetchAndSyncLogsVersao(database: AppDatabase): List<com.priorizedev.brizza.data.model.LogVersao> = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext emptyList()
        val apiKey = getSupabaseKey() ?: return@withContext emptyList()
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.getLogsVersao(apiKey, hdr) }
            if (res.isSuccessful) {
                val remoteLogs = res.body().orEmpty().mapNotNull { it.toLogVersaoOrNull() }
                if (remoteLogs.isNotEmpty()) {
                    database.appDao().replaceAllLogsVersao(remoteLogs)
                    Log.i(TAG, "${remoteLogs.size} logs de versão sincronizados do Supabase!")
                }
                remoteLogs
            } else {
                Log.w(TAG, "Aviso ao buscar log_versao no Supabase: ${res.code()} - ${res.errorBody()?.string()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao baixar log_versao do Supabase: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun syncUsuario(
        usuario: com.priorizedev.brizza.data.model.Usuario,
        allowPlanDowngrade: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        if (checkUserJwtSession() != JwtSessionStatus.VALID) {
            if (!hasActiveUserJwt()) onAuthSessionRequired?.invoke()
            return@withContext false
        }
        try {
            // SEGURANÇA: Se no Supabase já existir plano_manual ou premium_ativo = true,
            // o app NUNCA rebaixa para FREE acidentalmente a menos que allowPlanDowngrade = true
            // (exclusivo da confirmação negativa explícita do Stripe).
            val remoteUser = fetchUsuarioByEmail(usuario.email)
            val everPremiumHistory = usuario.jaFoiPremium ||
                usuario.premiumAtivo ||
                usuario.isManualPremium() ||
                (remoteUser?.jaFoiPremium == true) ||
                (remoteUser?.premiumAtivo == true) ||
                (remoteUser?.isManualPremium() == true)
            val finalUser = if (remoteUser != null) {
                val remoteManual = remoteUser.planoManual.trim()
                val isRemoteManual = remoteUser.isManualPremium()
                if (isRemoteManual) {
                    usuario.copy(
                        planoManual = if (remoteManual.isNotBlank()) remoteManual else (usuario.planoManual.takeIf { it.isNotBlank() } ?: "premium_manual"),
                        premiumAtivo = true,
                        planoAtivo = if (usuario.planoAtivo.isNotBlank() && !usuario.planoAtivo.equals("FREE", true)) usuario.planoAtivo else (if (remoteUser.planoAtivo.isNotBlank() && !remoteUser.planoAtivo.equals("FREE", true)) remoteUser.planoAtivo else "PREMIUM"),
                        jaFoiPremium = true
                    )
                } else if (usuario.isManualPremium()) {
                    usuario.copy(
                        planoManual = if (usuario.planoManual.isNotBlank()) usuario.planoManual else (remoteManual.takeIf { it.isNotBlank() } ?: "premium_manual"),
                        premiumAtivo = true,
                        planoAtivo = if (usuario.planoAtivo.isNotBlank() && !usuario.planoAtivo.equals("FREE", true)) usuario.planoAtivo else "PREMIUM",
                        jaFoiPremium = true
                    )
                } else if (!allowPlanDowngrade && remoteUser.premiumAtivo && !usuario.premiumAtivo) {
                    usuario.copy(
                        premiumAtivo = true,
                        planoAtivo = if (remoteUser.planoAtivo.isNotBlank() && !remoteUser.planoAtivo.equals("FREE", true)) remoteUser.planoAtivo else "PREMIUM",
                        planoManual = remoteManual.takeIf { it.isNotBlank() } ?: usuario.planoManual,
                        customerId = remoteUser.customerId?.takeIf { it.isNotBlank() } ?: usuario.customerId,
                        stripeSubscriptionId = remoteUser.stripeSubscriptionId?.takeIf { it.isNotBlank() } ?: usuario.stripeSubscriptionId,
                        faturamentoData = remoteUser.faturamentoData?.takeIf { it.isNotBlank() } ?: usuario.faturamentoData,
                        cartaoFinal = remoteUser.cartaoFinal?.takeIf { it.isNotBlank() } ?: usuario.cartaoFinal,
                        cartaoBandeira = remoteUser.cartaoBandeira?.takeIf { it.isNotBlank() } ?: usuario.cartaoBandeira,
                        metodoPagamento = remoteUser.metodoPagamento?.takeIf { it.isNotBlank() } ?: usuario.metodoPagamento,
                        jaFoiPremium = true
                    )
                } else {
                    usuario.copy(
                        planoManual = remoteManual.takeIf { it.isNotBlank() } ?: usuario.planoManual,
                        customerId = if (!allowPlanDowngrade) (usuario.customerId?.takeIf { it.isNotBlank() } ?: remoteUser.customerId) else usuario.customerId,
                        stripeSubscriptionId = if (!allowPlanDowngrade) (usuario.stripeSubscriptionId?.takeIf { it.isNotBlank() } ?: remoteUser.stripeSubscriptionId) else usuario.stripeSubscriptionId,
                        metodoPagamento = if (!allowPlanDowngrade) (usuario.metodoPagamento?.takeIf { it.isNotBlank() } ?: remoteUser.metodoPagamento) else usuario.metodoPagamento,
                        jaFoiPremium = everPremiumHistory
                    )
                }
            } else {
                usuario.copy(jaFoiPremium = everPremiumHistory)
            }

            val supabaseDto = finalUser.toSupabaseUsuario()
            val res = if (remoteUser != null) {
                executeWithUserJwt(apiKey, requireUserJwt = true) { hdr -> api.patchUsuario(apiKey, hdr, "eq.${remoteUser.email}", supabaseDto) }
            } else {
                executeWithUserJwt(apiKey, requireUserJwt = true) { hdr -> api.upsertUsuarios(apiKey, hdr, listOf(supabaseDto)) }
            }
            if (res.isSuccessful) {
                Log.i(TAG, "Perfil de usuário ${usuario.email} sincronizado na tabela 'usuarios' com sucesso!")
                true
            } else {
                val errorBody = res.errorBody()?.string() ?: ""
                if (errorBody.contains("PGRST102") ||
                    errorBody.contains("PGRST204") ||
                    errorBody.contains("customer_id") ||
                    errorBody.contains("ja_foi_premium") ||
                    errorBody.contains("metodo_pagamento") ||
                    errorBody.contains("column")
                ) {
                    val stripeList = listOf(finalUser.toSupabaseUsuarioStripe())
                    val resStripe = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr -> api.upsertUsuariosStripe(apiKey, hdr, stripeList) }
                    if (resStripe.isSuccessful) {
                        Log.i(TAG, "Perfil de usuário ${usuario.email} (Stripe) sincronizado com sucesso!")
                        true
                    } else {
                        val coreList = listOf(finalUser.toSupabaseUsuarioCore())
                        val resCore = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr -> api.upsertUsuariosCore(apiKey, hdr, coreList) }
                        if (resCore.isSuccessful) {
                            Log.i(TAG, "Perfil de usuário ${usuario.email} (Core) sincronizado com sucesso!")
                            true
                        } else {
                            Log.e(TAG, "Erro ao sincronizar perfil (Core): ${resCore.code()} - ${resCore.errorBody()?.string()}")
                            false
                        }
                    }
                } else {
                    Log.e(TAG, "Erro ao sincronizar perfil do usuário: ${res.code()} - $errorBody")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha na chamada de sincronização do perfil: ${e.message}", e)
            false
        }
    }

    private fun telemetryKeyPrefix(email: String): String {
        return email.trim().lowercase(java.util.Locale.ROOT)
    }

    private fun reconcileRemoteDeviceTelemetry(email: String, remoteInfo: UsuarioDispositivoInfo?) {
        if (remoteInfo == null) return
        val ctx = appContext ?: return
        val key = telemetryKeyPrefix(email)
        if (key.isBlank()) return
        try {
            val prefs = ctx.getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
            val localCount = prefs.getInt("telemetry_acessos_$key", 0)
            val localSync = prefs.getString("telemetry_sync_$key", "").orEmpty()
            val editor = prefs.edit()
            var changed = false
            if (remoteInfo.totalAcessos > localCount) {
                editor.putInt("telemetry_acessos_$key", remoteInfo.totalAcessos)
                changed = true
            }
            if (localSync.isBlank() && remoteInfo.ultimaSincronizacao.isNotBlank()) {
                editor.putString("telemetry_sync_$key", remoteInfo.ultimaSincronizacao)
                changed = true
            }
            if (changed) editor.apply()
        } catch (_: Exception) {
        }
    }

    private fun detectConnectionType(ctx: android.content.Context?): String {
        if (ctx == null) return "Desconhecida"
        return try {
            val cm = ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                ?: return "Desconhecida"
            val network = cm.activeNetwork ?: return "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
            when {
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "Dados móveis"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "Outra"
            }
        } catch (_: Exception) {
            "Desconhecida"
        }
    }

    private fun detectScreenCategoryAndDp(ctx: android.content.Context?): String {
        if (ctx == null) return "Desconhecida"
        return try {
            val dm = ctx.resources.displayMetrics
            val density = dm.density.takeIf { it > 0f } ?: 1f
            val widthDp = (dm.widthPixels / density).roundToInt()
            val heightDp = (dm.heightPixels / density).roundToInt()
            val smallestDp = minOf(widthDp, heightDp)
            val category = if (smallestDp >= 600) "Tablet" else "Celular"
            "$category (${widthDp}x${heightDp} dp)"
        } catch (_: Exception) {
            "Desconhecida"
        }
    }

    private fun buildUsuarioDispositivoInfo(
        email: String,
        incrementAccess: Boolean,
        syncTimestampOverride: String? = null
    ): UsuarioDispositivoInfo {
        val ctx = appContext
        val key = telemetryKeyPrefix(email)
        val prefs = ctx?.getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
        val currentCount = prefs?.getInt("telemetry_acessos_$key", 0) ?: 0
        val finalCount = if (incrementAccess) {
            val next = currentCount + 1
            prefs?.edit()?.putInt("telemetry_acessos_$key", next)?.apply()
            next
        } else {
            currentCount.coerceAtLeast(1)
        }

        val finalSync = if (!syncTimestampOverride.isNullOrBlank()) {
            prefs?.edit()?.putString("telemetry_sync_$key", syncTimestampOverride)?.apply()
            syncTimestampOverride
        } else {
            prefs?.getString("telemetry_sync_$key", "").orEmpty()
        }

        val rawManufacturer = android.os.Build.MANUFACTURER.orEmpty().trim()
        val manufacturer = rawManufacturer.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString()
        }
        val model = android.os.Build.MODEL.orEmpty().trim()
        val androidVersion = "Android ${android.os.Build.VERSION.RELEASE.orEmpty()} (API ${android.os.Build.VERSION.SDK_INT})"

        return UsuarioDispositivoInfo(
            versaoApp = BuildConfig.VERSION_NAME,
            modeloDispositivo = model,
            fabricante = manufacturer,
            versaoAndroid = androidVersion,
            tipoConexao = detectConnectionType(ctx),
            categoriaTela = detectScreenCategoryAndDp(ctx),
            totalAcessos = finalCount,
            ultimaSincronizacao = finalSync
        )
    }

    suspend fun updateUsuarioUltimoAcesso(email: String, ultimoAcesso: String): Boolean = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return@withContext false
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        if (checkUserJwtSession() != JwtSessionStatus.VALID) {
            if (!hasActiveUserJwt()) onAuthSessionRequired?.invoke()
            return@withContext false
        }
        try {
            val deviceInfo = buildUsuarioDispositivoInfo(cleanEmail, incrementAccess = true)
            val res = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr ->
                api.patchUsuarioAcessoTelemetria(
                    apiKey = apiKey,
                    authHeader = hdr,
                    emailQuery = "eq.$cleanEmail",
                    body = UsuarioAcessoTelemetriaPatch(
                        ultimoAcesso = ultimoAcesso,
                        infoDispositivo = deviceInfo
                    )
                )
            }
            if (res.isSuccessful) return@withContext true

            // Fallback seguro caso a coluna info_dispositivo ainda não tenha sido criada no Supabase
            val fallbackRes = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr ->
                api.patchUsuarioUltimoAcesso(
                    apiKey = apiKey,
                    authHeader = hdr,
                    emailQuery = "eq.$cleanEmail",
                    body = UsuarioUltimoAcessoPatch(ultimoAcesso = ultimoAcesso)
                )
            }
            fallbackRes.isSuccessful
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao atualizar ultimo_acesso/info_dispositivo no Supabase: ${e.message}")
            false
        }
    }

    suspend fun updateUsuarioUltimaSincronizacao(email: String): Boolean = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return@withContext false
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        if (checkUserJwtSession() != JwtSessionStatus.VALID) {
            return@withContext false
        }
        try {
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault())
            val syncNow = sdf.format(java.util.Date())
            val deviceInfo = buildUsuarioDispositivoInfo(
                email = cleanEmail,
                incrementAccess = false,
                syncTimestampOverride = syncNow
            )
            val res = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr ->
                api.patchUsuarioInfoDispositivo(
                    apiKey = apiKey,
                    authHeader = hdr,
                    emailQuery = "eq.$cleanEmail",
                    body = UsuarioInfoDispositivoPatch(infoDispositivo = deviceInfo)
                )
            }
            res.isSuccessful
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao atualizar ultima_sincronizacao no Supabase: ${e.message}")
            false
        }
    }

    suspend fun updateUsuarioTheme(email: String, isDarkMode: Boolean): Boolean = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return@withContext false
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        if (checkUserJwtSession() != JwtSessionStatus.VALID) {
            if (!hasActiveUserJwt()) onAuthSessionRequired?.invoke()
            return@withContext false
        }
        try {
            val res = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr ->
                api.patchUsuarioTheme(
                    apiKey = apiKey,
                    authHeader = hdr,
                    emailQuery = "eq.$cleanEmail",
                    body = UsuarioThemePatch(isDarkMode = isDarkMode)
                )
            }
            if (res.isSuccessful) {
                Log.i(TAG, "is_dark_mode ($isDarkMode) atualizado no Supabase para $cleanEmail")
                true
            } else {
                Log.e(TAG, "Erro ao atualizar is_dark_mode no Supabase: ${res.code()} - ${res.errorBody()?.string()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao atualizar is_dark_mode no Supabase: ${e.message}", e)
            false
        }
    }

    suspend fun syncServicoRealizado(servico: ServicoRealizado): Boolean = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.upsertServicosRealizados(apiKey, hdr, listOf(servico)) }
            if (!res.isSuccessful) {
                Log.e(TAG, "Erro ao sincronizar ServicoRealizado no Supabase: ${res.code()} - ${res.errorBody()?.string()}")
            }
            res.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao sincronizar ServicoRealizado no Supabase: ${e.message}", e)
            false
        }
    }

    fun copyUriToLocalCache(context: android.content.Context, uriString: String): String {
        if (uriString.isBlank() || uriString.startsWith("http://") || uriString.startsWith("https://") || uriString.startsWith("sim_")) {
            return uriString
        }
        return try {
            val uri = android.net.Uri.parse(uriString)
            val inputStream = context.contentResolver.openInputStream(uri) ?: return uriString
            // Ensure safe file name
            val file = java.io.File(context.cacheDir, "cached_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.jpg")
            file.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Error copying uri to local cache: ${e.message}", e)
            uriString
        }
    }

    suspend fun syncLaudoTecnico(
        laudo: Laudo,
        database: AppDatabase? = null
    ): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext Pair(false, "Supabase não configurado (SUPABASE_URL ou ANON_KEY ausente).")
        val apiKey = getSupabaseKey() ?: return@withContext Pair(false, "Chave anon do Supabase ausente.")
        try {
            var userAuth = ensureFreshUserJwtHeader()
            if (userAuth == null) {
                val msg = "Sessão de autenticação para Laudos (RLS) ausente. Saia da conta e entre novamente com seu e-mail e senha para salvar na nuvem."
                Log.e(TAG, msg)
                return@withContext Pair(false, msg)
            }

            val jwtEmail = extractJwtEmail(cachedAccessToken)
            val normalizedLaudo = if (jwtEmail.isNotBlank()) {
                laudo.copy(usuarioEmail = jwtEmail)
            } else {
                laudo
            }

            var res = api.upsertLaudosTecnicos(apiKey, userAuth, listOf(normalizedLaudo))
            if (!res.isSuccessful && res.code() == 401 && refreshUserSessionIfNeeded()) {
                userAuth = ensureFreshUserJwtHeader() ?: getUserAuthHeader(apiKey)
                val refreshedEmail = extractJwtEmail(cachedAccessToken)
                val retryLaudo = if (refreshedEmail.isNotBlank()) normalizedLaudo.copy(usuarioEmail = refreshedEmail) else normalizedLaudo
                res = api.upsertLaudosTecnicos(apiKey, userAuth, listOf(retryLaudo))
            }

            // Se falhou com 403/42501 (RLS), garante que cliente e ordens do laudo já existam no Supabase com usuario_email sincronizado e tenta novamente
            if (!res.isSuccessful && (res.code() == 403 || res.code() == 401) && database != null) {
                val firstErr = res.errorBody()?.string().orEmpty()
                if (firstErr.contains("42501") || firstErr.contains("row-level security", ignoreCase = true)) {
                    try {
                        val dao = database.appDao()
                        val ownerEmail = extractJwtEmail(cachedAccessToken).ifBlank { normalizedLaudo.usuarioEmail }
                        val cli = dao.getClienteById(normalizedLaudo.clienteId).first()
                        if (cli != null) {
                            val cliFixed = if (ownerEmail.isNotBlank() && !cli.usuarioEmail.equals(ownerEmail, ignoreCase = true)) {
                                cli.copy(usuarioEmail = ownerEmail)
                            } else cli
                            upsertClientesSafely(api, apiKey, listOf(cliFixed))
                        }
                        val ordemIds = com.priorizedev.brizza.util.LaudoSnapshotHelper.decodeOrdens(normalizedLaudo.ordensJson)
                            .map { it.id }
                            .filter { it.isNotBlank() }
                            .toSet()
                        if (ordemIds.isNotEmpty()) {
                            val allOrdens = dao.getAllOrdensServico().first()
                            val targetOrdens = allOrdens.filter { it.id in ordemIds }.map { o ->
                                if (ownerEmail.isNotBlank() && !o.usuarioEmail.equals(ownerEmail, ignoreCase = true)) {
                                    o.copy(usuarioEmail = ownerEmail)
                                } else o
                            }
                            if (targetOrdens.isNotEmpty()) {
                                executeWithUserJwt(apiKey) { hdr -> api.upsertOrdensServico(apiKey, hdr, targetOrdens) }
                            }
                        }
                        val retryHeader = ensureFreshUserJwtHeader() ?: userAuth
                        val retryRes = api.upsertLaudosTecnicos(apiKey, retryHeader, listOf(normalizedLaudo))
                        if (retryRes.isSuccessful) {
                            Log.i(TAG, "Laudo Técnico #${normalizedLaudo.numeroLaudo} salvo no Supabase após sincronizar cliente/OS!")
                            return@withContext Pair(true, null)
                        } else {
                            val retryErr = retryRes.errorBody()?.string() ?: retryRes.message()
                            Log.e(TAG, "Erro ao sincronizar Laudo Técnico após retry: ${retryRes.code()} - $retryErr")
                            return@withContext Pair(
                                false,
                                "Permissão negada pelo RLS no Supabase (${retryRes.code()}). Verifique se a seção 14 do supabase_setup.sql foi executada e se você fez login com e-mail e senha. Detalhe: $retryErr"
                            )
                        }
                    } catch (retryEx: Exception) {
                        Log.e(TAG, "Falha no retry de cliente/OS antes do laudo: ${retryEx.message}", retryEx)
                    }
                }
                return@withContext Pair(
                    false,
                    "Permissão negada pelo RLS no Supabase (${res.code()}). Saia da conta e entre novamente com seu e-mail e senha. Detalhe: $firstErr"
                )
            }

            if (res.isSuccessful) {
                Log.i(TAG, "Laudo Técnico #${normalizedLaudo.numeroLaudo} salvo no Supabase com sucesso!")
                Pair(true, null)
            } else {
                val errBody = res.errorBody()?.string() ?: res.message()
                Log.e(TAG, "Erro ao sincronizar Laudo Técnico no Supabase: ${res.code()} - $errBody")
                val friendlyMsg = when {
                    res.code() == 404 || errBody.contains("PGRST205") || errBody.contains("42P01") ->
                        "Tabela 'laudos_tecnicos' não encontrada no Supabase. Execute a seção 14 do arquivo supabase_setup.sql no SQL Editor."
                    res.code() == 401 || res.code() == 403 || errBody.contains("42501") ->
                        "Permissão negada pelo RLS no Supabase (${res.code()}). Saia da conta e entre novamente para renovar sua sessão."
                    else -> "Falha ao salvar laudo no Supabase (${res.code()}): $errBody"
                }
                Pair(false, friendlyMsg)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao sincronizar Laudo Técnico no Supabase: ${e.message}", e)
            Pair(false, "Erro de conexão ao salvar laudo no Supabase: ${e.localizedMessage ?: e.message}")
        }
    }

    suspend fun deleteCliente(id: String): Boolean = deleteRow("clientes", id)
    suspend fun deleteAmbiente(id: String): Boolean = deleteRow("ambientes", id)
    suspend fun deleteEquipamento(id: String): Boolean = deleteRow("equipamentos", id)
    suspend fun deleteTecnico(id: String): Boolean = deleteRow("tecnicos", id)
    suspend fun deleteOrdemServico(id: String): Boolean = deleteRow("ordens_servico", id)
    suspend fun deletePmocReport(id: String): Boolean = deleteRow("pmoc_reports", id)
    suspend fun deletePeca(id: String): Boolean = deleteRow("pecas", id)
    suspend fun deleteProgramaPreventivo(id: String): Boolean = deleteRow("programas_preventivos", id)
    suspend fun deleteMarcaEquipamento(id: String): Boolean = deleteRow("marcas_equipamentos", id)
    suspend fun deleteOrcamento(id: String): Boolean = deleteRow("orcamentos", id)
    suspend fun deleteServicoRealizado(id: String): Boolean = deleteRow("servicos_realizados", id)
    suspend fun deleteChamadoCliente(id: String): Boolean = deleteRow("chamados_clientes", id)
    suspend fun deleteRelatorioErro(id: String): Boolean = deleteRow("relatorios_erros", id)
    suspend fun deleteLaudoTecnico(id: String): Boolean = deleteRow("laudos_tecnicos", id)

    fun toIsoDate(dateStr: String): String {
        val trimmed = dateStr.trim()
        if (trimmed.contains("/")) {
            val parts = trimmed.split("/")
            if (parts.size == 3) {
                val day = parts[0].padStart(2, '0')
                val month = parts[1].padStart(2, '0')
                val year = parts[2]
                return "$year-$month-$day"
            }
        }
        return trimmed
    }

    fun normalizeDateToBr(dateStr: String): String {
        val trimmed = dateStr.trim()
        if (trimmed.contains("-")) {
            val parts = trimmed.split("-")
            if (parts.size >= 3 && parts[0].length == 4) {
                val y = parts[0]
                val m = parts[1].padStart(2, '0')
                val d = parts[2].substringBefore("T").substringBefore(" ").padStart(2, '0')
                return "$d/$m/$y"
            }
        }
        return trimmed
    }

    suspend fun insertDiaBloqueado(dia: DiaBloqueado): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext Pair(false, "Supabase não configurado (SUPABASE_URL ou ANON_KEY ausente)")
        val apiKey = getSupabaseKey() ?: return@withContext Pair(false, "Chave anon do Supabase ausente")

        val jwtEmail = extractJwtEmail(cachedAccessToken)
        val effectiveEmail = if (jwtEmail.isNotBlank() && (dia.usuarioEmail.isBlank() || dia.usuarioEmail.equals(jwtEmail, ignoreCase = true))) {
            jwtEmail
        } else {
            dia.usuarioEmail
        }

        val isoDate = toIsoDate(dia.data)
        val brDate = normalizeDateToBr(dia.data)

        val diaIso = dia.copy(data = isoDate, usuarioEmail = effectiveEmail)
        val diaIsoSimple = DiaBloqueadoSimplePayload(
            data = isoDate,
            usuarioEmail = effectiveEmail,
            motivo = dia.motivo
        )

        val diaBr = dia.copy(data = brDate, usuarioEmail = effectiveEmail)
        val diaBrSimple = DiaBloqueadoSimplePayload(
            data = brDate,
            usuarioEmail = effectiveEmail,
            motivo = dia.motivo
        )

        try {
            // Tentativa 1: ISO date com on_conflict=data,usuario_email (essencial para coluna DATE no Postgres)
            var res = executeWithUserJwt(apiKey) { hdr -> api.upsertDiasBloqueados(apiKey, hdr, onConflict = "data,usuario_email", body = listOf(diaIso)) }
            if (res.isSuccessful) {
                Log.i(TAG, "Dia bloqueado salvo no Supabase (ISO data,usuario_email): $isoDate")
                return@withContext Pair(true, null)
            }

            // Tentativa 2: ISO date com on_conflict=data
            res = executeWithUserJwt(apiKey) { hdr -> api.upsertDiasBloqueados(apiKey, hdr, onConflict = "data", body = listOf(diaIso)) }
            if (res.isSuccessful) {
                Log.i(TAG, "Dia bloqueado salvo no Supabase (ISO on_conflict=data): $isoDate")
                return@withContext Pair(true, null)
            }

            // Tentativa 3: ISO date payload simples (sem criado_em)
            val resSimple = executeWithUserJwt(apiKey) { hdr -> api.upsertDiasBloqueadosSimple(apiKey, hdr, onConflict = "data,usuario_email", body = listOf(diaIsoSimple)) }
            if (resSimple.isSuccessful) {
                Log.i(TAG, "Dia bloqueado salvo no Supabase (ISO simple on_conflict): $isoDate")
                return@withContext Pair(true, null)
            }

            // Tentativa 4: ISO date inserção simples (sem on_conflict)
            res = executeWithUserJwt(apiKey) { hdr -> api.insertDiasBloqueadosPlain(apiKey, hdr, body = listOf(diaIso)) }
            if (res.isSuccessful) {
                Log.i(TAG, "Dia bloqueado salvo no Supabase (ISO plain): $isoDate")
                return@withContext Pair(true, null)
            }

            // Tentativa 5: ISO date inserção simples payload reduzido
            val resSimplePlain = executeWithUserJwt(apiKey) { hdr -> api.insertDiasBloqueadosSimplePlain(apiKey, hdr, body = listOf(diaIsoSimple)) }
            if (resSimplePlain.isSuccessful) {
                Log.i(TAG, "Dia bloqueado salvo no Supabase (ISO simple plain): $isoDate")
                return@withContext Pair(true, null)
            }

            // Tentativa 6: Formato BR caso coluna seja VARCHAR e rejeite ISO
            if (isoDate != brDate) {
                res = executeWithUserJwt(apiKey) { hdr -> api.upsertDiasBloqueados(apiKey, hdr, onConflict = "data,usuario_email", body = listOf(diaBr)) }
                if (res.isSuccessful) {
                    Log.i(TAG, "Dia bloqueado salvo no Supabase (BR on_conflict): $brDate")
                    return@withContext Pair(true, null)
                }

                val resBrSimple = executeWithUserJwt(apiKey) { hdr -> api.insertDiasBloqueadosSimplePlain(apiKey, hdr, body = listOf(diaBrSimple)) }
                if (resBrSimple.isSuccessful) {
                    Log.i(TAG, "Dia bloqueado salvo no Supabase (BR simple plain): $brDate")
                    return@withContext Pair(true, null)
                }
            }

            val errMsg = res.errorBody()?.string() ?: res.message()
            Log.e(TAG, "Erro insertDiaBloqueado final: code=${res.code()} msg=$errMsg")
            val friendlyError = if (errMsg.contains("42P01") || errMsg.contains("relation") || errMsg.contains("not found") || res.code() == 404) {
                "A tabela 'dias_bloqueados' não foi criada no seu Supabase. Execute o script 'supabase_setup.sql'."
            } else if (res.code() == 401 || res.code() == 403) {
                "Permissão negada no Supabase (RLS ativado ou chave inválida)."
            } else {
                errMsg
            }
            Pair(false, friendlyError)
        } catch (e: Exception) {
            Log.e(TAG, "Erro insertDiaBloqueado: ${e.message}", e)
            Pair(false, e.localizedMessage)
        }
    }

    suspend fun deleteDiaBloqueado(data: String, userEmail: String): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext Pair(false, "Supabase não configurado")
        val apiKey = getSupabaseKey() ?: return@withContext Pair(false, "Chave anon ausente")
        val isoDate = toIsoDate(data)
        val brDate = normalizeDateToBr(data)
        try {
            // Tentativa 1: Formato ISO com filtro de usuário
            var res = executeWithUserJwt(apiKey) { hdr ->
                api.deleteDiaBloqueado(
                    apiKey = apiKey,
                    authHeader = hdr,
                    dataFilter = "eq.$isoDate",
                    emailFilter = if (userEmail.isNotBlank()) "eq.$userEmail" else null
                )
            }
            // Tentativa 2: Formato ISO sem filtro de usuário
            if (!res.isSuccessful && userEmail.isNotBlank()) {
                res = executeWithUserJwt(apiKey) { hdr ->
                    api.deleteDiaBloqueado(
                        apiKey = apiKey,
                        authHeader = hdr,
                        dataFilter = "eq.$isoDate",
                        emailFilter = null
                    )
                }
            }
            // Tentativa 3: Formato BR com filtro de usuário
            if (!res.isSuccessful && isoDate != brDate) {
                res = executeWithUserJwt(apiKey) { hdr ->
                    api.deleteDiaBloqueado(
                        apiKey = apiKey,
                        authHeader = hdr,
                        dataFilter = "eq.$brDate",
                        emailFilter = if (userEmail.isNotBlank()) "eq.$userEmail" else null
                    )
                }
                // Tentativa 4: Formato BR sem filtro de usuário
                if (!res.isSuccessful && userEmail.isNotBlank()) {
                    res = executeWithUserJwt(apiKey) { hdr ->
                        api.deleteDiaBloqueado(
                            apiKey = apiKey,
                            authHeader = hdr,
                            dataFilter = "eq.$brDate",
                            emailFilter = null
                        )
                    }
                }
            }

            if (!res.isSuccessful) {
                val err = res.errorBody()?.string() ?: res.message()
                Log.e(TAG, "Erro deleteDiaBloqueado: code=${res.code()} msg=$err")
                Pair(false, err)
            } else {
                Log.i(TAG, "Dia desbloqueado excluído do Supabase com sucesso: $data (ISO: $isoDate)")
                Pair(true, null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro deleteDiaBloqueado: ${e.message}", e)
            Pair(false, e.localizedMessage)
        }
    }

    private suspend fun deleteRow(table: String, id: String): Boolean = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        val idFilter = "eq.$id"
        try {
            val response = when (table) {
                "clientes" -> executeWithUserJwt(apiKey) { hdr -> api.deleteCliente(apiKey, hdr, idFilter) }
                "ambientes" -> executeWithUserJwt(apiKey) { hdr -> api.deleteAmbiente(apiKey, hdr, idFilter) }
                "equipamentos" -> executeWithUserJwt(apiKey) { hdr -> api.deleteEquipamento(apiKey, hdr, idFilter) }
                "tecnicos" -> executeWithUserJwt(apiKey) { hdr -> api.deleteTecnico(apiKey, hdr, idFilter) }
                "ordens_servico" -> executeWithUserJwt(apiKey) { hdr -> api.deleteOrdemServico(apiKey, hdr, idFilter) }
                "pmoc_reports" -> executeWithUserJwt(apiKey) { hdr -> api.deletePmocReport(apiKey, hdr, idFilter) }
                "pecas" -> executeWithUserJwt(apiKey) { hdr -> api.deletePeca(apiKey, hdr, idFilter) }
                "programas_preventivos" -> executeWithUserJwt(apiKey) { hdr -> api.deleteProgramaPreventivo(apiKey, hdr, idFilter) }
                "marcas_equipamentos" -> executeWithUserJwt(apiKey) { hdr -> api.deleteMarcaEquipamento(apiKey, hdr, idFilter) }
                "orcamentos" -> executeWithUserJwt(apiKey) { hdr -> api.deleteOrcamento(apiKey, hdr, idFilter) }
                "servicos_realizados" -> executeWithUserJwt(apiKey) { hdr -> api.deleteServicoRealizado(apiKey, hdr, idFilter) }
                "chamados_clientes" -> executeWithUserJwt(apiKey) { hdr -> api.deleteChamadoCliente(apiKey, hdr, idFilter) }
                "relatorios_erros" -> executeWithUserJwt(apiKey) { hdr -> api.deleteRelatorioErro(apiKey, hdr, idFilter) }
                "laudos_tecnicos", "laudos" -> executeWithUserJwt(apiKey) { hdr -> api.deleteLaudoTecnico(apiKey, hdr, idFilter) }
                else -> null
            }
            if (response != null && response.isSuccessful) {
                Log.i(TAG, "Deletado com sucesso de $table: $id")
                true
            } else {
                Log.e(TAG, "Falha ao deletar de $table: $id, code=${response?.code()} error=${response?.errorBody()?.string()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro de excecao ao deletar de $table: $id, msg=${e.message}")
            false
        }
    }

    private const val JPEG_UPLOAD_QUALITY = 75
    private const val TARGET_MIN_IMAGE_BYTES = 200 * 1024 // 200 KB
    private const val TARGET_MAX_IMAGE_BYTES = 400 * 1024 // 400 KB
    private const val TARGET_MID_IMAGE_BYTES = 300 * 1024 // 300 KB (alvo central entre 200 e 400 KB)

    /**
     * Comprime a imagem antes do upload para o Supabase Storage seguindo os parâmetros:
     * - Formato: JPEG
     * - Qualidade JPEG: 75%
     * - Tamanho desejado: 200–400 KB
     * - Compressão: Antes do upload
     */
    private fun compressImageBeforeUpload(rawBytes: ByteArray): ByteArray {
        if (rawBytes.isEmpty()) return rawBytes
        return try {
            // 1. Lê orientação EXIF para manter a rotação correta de fotos tiradas pela câmera
            val exifOrientation = try {
                ExifInterface(ByteArrayInputStream(rawBytes)).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            // 2. Decodifica apenas as dimensões originais
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) {
                return rawBytes
            }

            // 3. Calcula inSampleSize seguro para evitar OutOfMemoryError em fotos de alta resolução (ex: 12MP/48MP)
            // mantendo resolução suficiente para atingir a faixa de 200–400 KB com qualidade JPEG 75%
            val maxInitialSide = 2560
            var sampleSize = 1
            while ((srcWidth / sampleSize) > maxInitialSide * 2 || (srcHeight / sampleSize) > maxInitialSide * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decodedBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: return rawBytes

            // 4. Aplica rotação/espelhamento EXIF se necessário
            val rotatedBitmap = applyExifOrientation(decodedBitmap, exifOrientation)
            if (rotatedBitmap !== decodedBitmap) {
                decodedBitmap.recycle()
            }

            // 5. Garante fundo branco opaco caso a imagem original tenha transparência (ex: PNG convertido para JPEG)
            val baseBitmap = ensureOpaqueBitmap(rotatedBitmap)
            if (baseBitmap !== rotatedBitmap) {
                rotatedBitmap.recycle()
            }

            // Helper para redimensionar proporcionalmente pelo maior lado
            fun scaleToMaxSide(source: Bitmap, targetMaxSide: Int): Bitmap {
                val longest = max(source.width, source.height)
                if (longest <= targetMaxSide) return source
                val ratio = targetMaxSide.toFloat() / longest.toFloat()
                val newW = (source.width * ratio).roundToInt().coerceAtLeast(1)
                val newH = (source.height * ratio).roundToInt().coerceAtLeast(1)
                return Bitmap.createScaledBitmap(source, newW, newH, true)
            }

            fun encodeJpeg(bitmap: Bitmap, quality: Int): ByteArray {
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(10, 100), out)
                return out.toByteArray()
            }

            // 6. Primeira tentativa na resolução padrão de trabalho (até 1920px no maior lado) com Qualidade JPEG = 75%
            var workingBitmap = scaleToMaxSide(baseBitmap, 1920)
            var compressedBytes = encodeJpeg(workingBitmap, JPEG_UPLOAD_QUALITY)

            // Se ficou abaixo de 200 KB mas a imagem original tinha mais resolução (> 1920px),
            // usa o baseBitmap (até 2560px) na qualidade 75% para se aproximar da faixa de 200–400 KB
            if (compressedBytes.size < TARGET_MIN_IMAGE_BYTES && max(baseBitmap.width, baseBitmap.height) > 1920) {
                val hiResBytes = encodeJpeg(baseBitmap, JPEG_UPLOAD_QUALITY)
                if (hiResBytes.size <= TARGET_MAX_IMAGE_BYTES) {
                    if (workingBitmap !== baseBitmap) workingBitmap.recycle()
                    baseBitmap.recycle()
                    Log.i(
                        TAG,
                        "Imagem comprimida para JPEG (75%): ${rawBytes.size / 1024} KB -> ${hiResBytes.size / 1024} KB"
                    )
                    return hiResBytes
                } else {
                    if (workingBitmap !== baseBitmap) workingBitmap.recycle()
                    workingBitmap = baseBitmap
                    compressedBytes = hiResBytes
                }
            }

            // 7. Se ultrapassar 400 KB na qualidade 75%, reduz proporcionalmente as dimensões mantendo a qualidade JPEG em 75%
            // mirando em ~300 KB (centro do intervalo de 200–400 KB)
            var pass = 0
            while (compressedBytes.size > TARGET_MAX_IMAGE_BYTES && pass < 5 && max(workingBitmap.width, workingBitmap.height) > 640) {
                val scaleFactor = sqrt(TARGET_MID_IMAGE_BYTES.toDouble() / compressedBytes.size.toDouble())
                    .coerceIn(0.55, 0.88)
                val nextW = (workingBitmap.width * scaleFactor).roundToInt().coerceAtLeast(320)
                val nextH = (workingBitmap.height * scaleFactor).roundToInt().coerceAtLeast(320)
                if (nextW == workingBitmap.width && nextH == workingBitmap.height) break

                val scaled = Bitmap.createScaledBitmap(workingBitmap, nextW, nextH, true)
                if (workingBitmap !== baseBitmap && workingBitmap !== scaled) {
                    workingBitmap.recycle()
                }
                workingBitmap = scaled
                compressedBytes = encodeJpeg(workingBitmap, JPEG_UPLOAD_QUALITY)
                pass++
            }

            // 8. Fallback final: caso ainda passe de 400 KB mesmo após ajuste de escala, reduz a qualidade gradualmente até <= 400 KB
            var fallbackQuality = JPEG_UPLOAD_QUALITY - 5
            while (compressedBytes.size > TARGET_MAX_IMAGE_BYTES && fallbackQuality >= 40) {
                compressedBytes = encodeJpeg(workingBitmap, fallbackQuality)
                fallbackQuality -= 5
            }

            if (workingBitmap !== baseBitmap) {
                workingBitmap.recycle()
            }
            if (!baseBitmap.isRecycled) {
                baseBitmap.recycle()
            }

            Log.i(
                TAG,
                "Imagem comprimida para JPEG (75% | meta 200-400 KB): ${rawBytes.size / 1024} KB -> ${compressedBytes.size / 1024} KB"
            )
            compressedBytes
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao comprimir imagem antes do upload, usando bytes originais: ${e.message}", e)
            rawBytes
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun ensureOpaqueBitmap(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap
        return try {
            val opaque = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(opaque)
            canvas.drawColor(android.graphics.Color.WHITE)
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            opaque
        } catch (_: Exception) {
            bitmap
        }
    }

    suspend fun uploadImage(
        context: android.content.Context?,
        uriString: String,
        folder: String = ""
    ): String? = withContext(Dispatchers.IO) {
        if (uriString.isBlank()) return@withContext null
        if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
            return@withContext uriString
        }
        if (uriString.startsWith("sim_")) {
            return@withContext uriString
        }

        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null

        try {
            // Check if it's a content URI, file URI, or an absolute path
            val inputStream = if (uriString.startsWith("content://") || uriString.startsWith("file://")) {
                val uri = android.net.Uri.parse(uriString)
                context?.contentResolver?.openInputStream(uri)
            } else {
                val file = java.io.File(uriString)
                if (file.exists()) java.io.FileInputStream(file) else null
            }
            
            if (inputStream == null) {
                Log.e(TAG, "Nao foi possivel abrir input stream para a URI: $uriString")
                return@withContext null
            }
            
            val rawBytes = inputStream.use { it.readBytes() }

            // Comprime a imagem para JPEG (qualidade 75%, tamanho alvo 200-400 KB) antes do upload
            val compressedBytes = compressImageBeforeUpload(rawBytes)

            val mimeType = "image/jpeg"
            val extension = "jpg"
            val fileName = "ft_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.$extension"
            val cleanFolder = folder.trim('/')
            val objectPath = if (cleanFolder.isNotEmpty()) "$cleanFolder/$fileName" else fileName

            val mediaType = mimeType.toMediaTypeOrNull()
            val requestBody = compressedBytes.toRequestBody(mediaType)

            var response = executeWithUserJwt(apiKey) { hdr ->
                api.uploadFotoTecnica(apiKey, hdr, mimeType, objectPath, requestBody)
            }
            if (!response.isSuccessful && cachedAccessToken.isNotBlank()) {
                response = api.uploadFotoTecnica(apiKey, "Bearer $apiKey", mimeType, objectPath, requestBody)
            }
            if (response.isSuccessful) {
                var baseUrl = getSupabaseUrl() ?: return@withContext null
                if (!baseUrl.endsWith("/")) {
                    baseUrl = "$baseUrl/"
                }
                val publicUrl = "${baseUrl}storage/v1/object/public/fotos_tecnicas/$objectPath"
                Log.i(TAG, "Upload de foto técnica JPEG comprimida (${compressedBytes.size / 1024} KB) para fotos_tecnicas/$objectPath concluído! URL pública: $publicUrl")
                publicUrl
            } else {
                val errorMsg = response.errorBody()?.string() ?: response.message()
                Log.e(TAG, "Erro ao fazer upload da foto para Supabase Storage: code=${response.code()} msg=$errorMsg")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception no upload de imagem para Supabase: ${e.message}", e)
            null
        }
    }

    suspend fun uploadEtiquetaEquipamentoImage(
        context: android.content.Context?,
        uriString: String
    ): String? = withContext(Dispatchers.IO) {
        if (uriString.isBlank()) return@withContext null
        if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
            return@withContext uriString
        }
        if (uriString.startsWith("sim_")) {
            return@withContext uriString
        }

        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null

        try {
            val inputStream = if (uriString.startsWith("content://") || uriString.startsWith("file://")) {
                val uri = android.net.Uri.parse(uriString)
                context?.contentResolver?.openInputStream(uri)
            } else {
                val file = java.io.File(uriString)
                if (file.exists()) java.io.FileInputStream(file) else null
            }

            if (inputStream == null) {
                Log.e(TAG, "Nao foi possivel abrir input stream da foto do equipamento: $uriString")
                return@withContext null
            }

            val rawBytes = inputStream.use { it.readBytes() }
            val compressedBytes = compressImageBeforeUpload(rawBytes)

            val mimeType = "image/jpeg"
            val fileName = "eq_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.jpg"
            val objectPath = "equipamentos/$fileName"

            val requestBody = compressedBytes.toRequestBody(mimeType.toMediaTypeOrNull())
            var response = executeWithUserJwt(apiKey) { hdr ->
                api.uploadFotoTecnica(apiKey, hdr, mimeType, objectPath, requestBody)
            }
            if (!response.isSuccessful && cachedAccessToken.isNotBlank()) {
                response = api.uploadFotoTecnica(apiKey, "Bearer $apiKey", mimeType, objectPath, requestBody)
            }
            if (response.isSuccessful) {
                var baseUrl = getSupabaseUrl() ?: return@withContext null
                if (!baseUrl.endsWith("/")) {
                    baseUrl = "$baseUrl/"
                }
                val publicUrl = "${baseUrl}storage/v1/object/public/fotos_tecnicas/$objectPath"
                Log.i(TAG, "Upload de foto do equipamento para bucket 'fotos_tecnicas/equipamentos' concluído! URL: $publicUrl")
                publicUrl
            } else {
                val errorMsg = response.errorBody()?.string() ?: response.message()
                Log.e(TAG, "Erro ao enviar etiqueta para Supabase Storage: code=${response.code()} msg=$errorMsg")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception no upload de etiqueta para Supabase: ${e.message}", e)
            null
        }
    }

    fun buildCompanyLogoFileName(
        userName: String,
        userId: String,
        userEmail: String
    ): String {
        fun sanitizeSlug(raw: String): String {
            return java.text.Normalizer.normalize(raw.trim(), java.text.Normalizer.Form.NFD)
                .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                .lowercase(java.util.Locale.ROOT)
                .replace(Regex("[^a-z0-9]"), "")
        }

        val nameParts = userName.trim()
            .split(Regex("\\s+"))
            .map { sanitizeSlug(it) }
            .filter { it.isNotBlank() }

        val firstName = nameParts.getOrNull(0)
            ?: sanitizeSlug(userEmail.substringBefore("@")).ifBlank { "usuario" }
        val secondName = nameParts.getOrNull(1).orEmpty()

        val cleanUserId = userId.trim()
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .ifBlank { sanitizeSlug(userEmail.substringBefore("@")).ifBlank { "id" } }

        val base = buildList {
            add("logo")
            add(firstName)
            if (secondName.isNotBlank()) add(secondName)
            add(cleanUserId)
        }.joinToString("_")

        return "$base.png"
    }

    suspend fun uploadCompanyLogo(
        bitmap: Bitmap,
        userName: String,
        userId: String,
        userEmail: String
    ): String? = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null

        try {
            // Redimensiona preservando proporção (quadrada ou retangular) até 1024px no maior lado
            val maxDim = 1024
            val w = bitmap.width.coerceAtLeast(1)
            val h = bitmap.height.coerceAtLeast(1)
            val maxSide = maxOf(w, h)
            val scaledBitmap = if (maxSide > maxDim) {
                val scale = maxDim.toFloat() / maxSide.toFloat()
                val targetW = (w * scale).roundToInt().coerceAtLeast(1)
                val targetH = (h * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            } else {
                bitmap
            }

            val pngBytes = ByteArrayOutputStream().use { out ->
                scaledBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            if (scaledBitmap !== bitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }

            val mimeType = "image/png"
            val fileName = buildCompanyLogoFileName(userName, userId, userEmail)
            val requestBody = pngBytes.toRequestBody(mimeType.toMediaTypeOrNull())

            var response = executeWithUserJwt(apiKey) { hdr ->
                api.uploadLogoEmpresa(
                    apiKey = apiKey,
                    authHeader = hdr,
                    contentType = mimeType,
                    upsert = "true",
                    path = fileName,
                    fileBody = requestBody
                )
            }
            if (!response.isSuccessful && cachedAccessToken.isNotBlank()) {
                response = api.uploadLogoEmpresa(
                    apiKey = apiKey,
                    authHeader = "Bearer $apiKey",
                    contentType = mimeType,
                    upsert = "true",
                    path = fileName,
                    fileBody = requestBody
                )
            }

            if (response.isSuccessful) {
                var baseUrl = getSupabaseUrl() ?: return@withContext null
                if (!baseUrl.endsWith("/")) {
                    baseUrl = "$baseUrl/"
                }
                val publicUrl = "${baseUrl}storage/v1/object/public/logos/$fileName?v=${System.currentTimeMillis()}"
                Log.i(TAG, "Upload da logo (${pngBytes.size / 1024} KB) para bucket 'logos/$fileName' concluído! URL: $publicUrl")
                publicUrl
            } else {
                val errorMsg = response.errorBody()?.string() ?: response.message()
                Log.e(TAG, "Erro ao fazer upload da logo para Supabase Storage (logos): code=${response.code()} msg=$errorMsg")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception no upload da logo para Supabase: ${e.message}", e)
            null
        }
    }

    suspend fun deleteCompanyLogoFromStorage(
        logoUrl: String,
        userName: String,
        userId: String,
        userEmail: String
    ): Boolean = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        try {
            val fileNameFromUrl = logoUrl.substringAfter("/logos/", "")
                .substringBefore("?")
                .trim()
            val fileName = fileNameFromUrl.ifBlank {
                buildCompanyLogoFileName(userName, userId, userEmail)
            }
            var res = executeWithUserJwt(apiKey) { hdr -> api.deleteLogoEmpresa(apiKey, hdr, fileName) }
            if (!res.isSuccessful && res.code() != 404 && cachedAccessToken.isNotBlank()) {
                res = api.deleteLogoEmpresa(apiKey, "Bearer $apiKey", fileName)
            }
            res.isSuccessful || res.code() == 404
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao remover logo do storage: ${e.message}")
            false
        }
    }

    suspend fun downloadCompanyLogoToLocalFile(
        logoUrl: String,
        destFile: java.io.File
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanUrl = logoUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) return@withContext false
        try {
            val req = okhttp3.Request.Builder().url(cleanUrl).get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val bytes = resp.body?.bytes() ?: return@withContext false
                if (bytes.isEmpty()) return@withContext false
                destFile.parentFile?.mkdirs()
                destFile.writeBytes(bytes)
                true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao baixar logo da empresa para cache local: ${e.message}")
            false
        }
    }

    suspend fun syncEmpresa(empresa: com.priorizedev.brizza.data.model.Empresa): Boolean = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        val jwtEmail = extractJwtEmail(cachedAccessToken)
        val normalizedEmpresa = if (jwtEmail.isNotBlank() && (empresa.usuarioEmail.isBlank() || empresa.usuarioEmail.equals(jwtEmail, ignoreCase = true))) {
            empresa.copy(usuarioEmail = jwtEmail)
        } else {
            empresa
        }
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.upsertEmpresas(apiKey, hdr, listOf(normalizedEmpresa.toConfigUpsertDto())) }
            if (res.isSuccessful) {
                Log.i(TAG, "Configuração da empresa '${normalizedEmpresa.nome}' sincronizada na tabela 'empresas' com sucesso!")
                true
            } else {
                val errorBody = res.errorBody()?.string() ?: ""
                Log.w(TAG, "Aviso ao sincronizar empresa completa (${res.code()}): $errorBody. Tentando fallback sem titulo_orcamento...")
                val resSemTitulo = executeWithUserJwt(apiKey) { hdr -> api.upsertEmpresasSemTitulo(apiKey, hdr, listOf(normalizedEmpresa.toSemTituloDto())) }
                if (resSemTitulo.isSuccessful) {
                    Log.i(TAG, "Configuração da empresa '${normalizedEmpresa.nome}' sincronizada (sem titulo_orcamento) na tabela 'empresas' com sucesso!")
                    true
                } else {
                    Log.w(TAG, "Aviso ao sincronizar empresa sem titulo_orcamento (${resSemTitulo.code()}). Tentando fallback sem logo_url...")
                    val resSemLogo = executeWithUserJwt(apiKey) { hdr -> api.upsertEmpresasSemLogo(apiKey, hdr, listOf(normalizedEmpresa.toSemLogoDto())) }
                    if (resSemLogo.isSuccessful) {
                        Log.i(TAG, "Configuração da empresa '${normalizedEmpresa.nome}' sincronizada (sem logo_url) na tabela 'empresas' com sucesso!")
                        true
                    } else {
                        Log.w(TAG, "Aviso ao sincronizar empresa sem logo_url (${resSemLogo.code()}). Tentando fallback sem cor_padrao...")
                        val resSemCor = executeWithUserJwt(apiKey) { hdr -> api.upsertEmpresasSemCor(apiKey, hdr, listOf(normalizedEmpresa.toSemCorDto())) }
                        if (resSemCor.isSuccessful) {
                            Log.i(TAG, "Configuração da empresa '${normalizedEmpresa.nome}' sincronizada (sem cor_padrao) na tabela 'empresas' com sucesso!")
                            true
                        } else {
                            val resCore = executeWithUserJwt(apiKey) { hdr -> api.upsertEmpresasCore(apiKey, hdr, listOf(normalizedEmpresa.toCoreDto())) }
                            if (resCore.isSuccessful) {
                                Log.i(TAG, "Configuração da empresa '${normalizedEmpresa.nome}' sincronizada (core) na tabela 'empresas' com sucesso!")
                                true
                            } else {
                                Log.e(TAG, "Erro ao sincronizar empresa no Supabase (core): ${resCore.code()} - ${resCore.errorBody()?.string()}")
                                false
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha na chamada de sincronização da empresa: ${e.message}", e)
            false
        }
    }

    suspend fun fetchEmpresa(usuarioEmail: String): com.priorizedev.brizza.data.model.Empresa? = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext null
        val apiKey = getSupabaseKey() ?: return@withContext null
        try {
            val filter = "eq.$usuarioEmail"
            val res = executeWithUserJwt(apiKey) { hdr -> api.getEmpresas(apiKey, hdr, filter) }
            if (res.isSuccessful) {
                res.body()?.firstOrNull()
            } else {
                Log.e(TAG, "Erro ao buscar empresa no Supabase: code=${res.code()} msg=${res.errorBody()?.string()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception ao buscar empresa no Supabase: ${e.message}", e)
            null
        }
    }

    suspend fun incrementEmpresaAiUsage(
        usuarioEmail: String,
        inputTokens: Long,
        outputTokens: Long
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanEmail = usuarioEmail.trim()
        if (cleanEmail.isBlank() || cleanEmail == "conta_local") return@withContext false
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        try {
            val existing = fetchEmpresa(cleanEmail)
                ?: if (cleanEmail != cleanEmail.lowercase()) fetchEmpresa(cleanEmail.lowercase()) else null

            val targetEmpresa = if (existing != null) {
                existing
            } else {
                // Garante registro mínimo caso a linha da empresa ainda não exista no Supabase
                val fallbackEmp = com.priorizedev.brizza.data.model.Empresa(
                    id = cleanEmail,
                    nome = "Empresa",
                    email = cleanEmail,
                    usuarioEmail = cleanEmail
                )
                syncEmpresa(fallbackEmp)
                fetchEmpresa(cleanEmail) ?: fallbackEmp
            }

            val obj = try {
                val raw = targetEmpresa.usoIa.trim()
                if (raw.startsWith("{")) org.json.JSONObject(raw) else org.json.JSONObject()
            } catch (_: Exception) {
                org.json.JSONObject()
            }

            val prevCalls = obj.optLong("chamadas", 0L)
            val prevIn = obj.optLong("tokens_entrada", 0L)
            val prevOut = obj.optLong("tokens_saida", 0L)

            val updatedJson = org.json.JSONObject().apply {
                put("chamadas", prevCalls + 1L)
                put("tokens_entrada", prevIn + inputTokens.coerceAtLeast(0L))
                put("tokens_saida", prevOut + outputTokens.coerceAtLeast(0L))
            }.toString()

            val res = executeWithUserJwt(apiKey) { hdr ->
                api.patchEmpresaUsoIa(
                    apiKey = apiKey,
                    authHeader = hdr,
                    idFilter = "eq.${targetEmpresa.id}",
                    body = com.priorizedev.brizza.data.model.EmpresaUsoIaPatchDto(usoIa = updatedJson)
                )
            }
            if (res.isSuccessful) {
                Log.i(TAG, "Uso de IA atualizado na tabela 'empresas' ($cleanEmail): $updatedJson")
                true
            } else {
                Log.w(TAG, "Falha ao atualizar uso_ia na tabela 'empresas': ${res.code()} ${res.errorBody()?.string()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception ao atualizar uso_ia na tabela 'empresas': ${e.message}", e)
            false
        }
    }

    suspend fun syncChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente): Boolean = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.upsertChamadosClientes(apiKey, hdr, listOf(chamado)) }
            if (res.isSuccessful) {
                Log.i(TAG, "Chamado '${chamado.id}' sincronizado diretamente na tabela 'chamados_clientes' com sucesso!")
                true
            } else {
                val errBody = res.errorBody()?.string() ?: res.message()
                Log.e(TAG, "Erro ao sincronizar chamado '${chamado.id}' na tabela 'chamados_clientes': ${res.code()} - $errBody")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception ao sincronizar chamado na tabela 'chamados_clientes': ${e.message}", e)
            false
        }
    }

    suspend fun syncRelatorioErro(relatorio: com.priorizedev.brizza.data.model.RelatorioErro): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext Pair(false, "Supabase não configurado")
        val apiKey = getSupabaseKey() ?: return@withContext Pair(false, "Chave do Supabase ausente")
        if (checkUserJwtSession() != JwtSessionStatus.VALID) {
            return@withContext Pair(false, "Sessão não autenticada")
        }
        val jwtEmail = extractJwtEmail(cachedAccessToken)
        val normalizedRelatorio = if (jwtEmail.isNotBlank() && (relatorio.usuarioEmail.isBlank() || relatorio.usuarioEmail.equals(jwtEmail, ignoreCase = true))) {
            relatorio.copy(usuarioEmail = jwtEmail)
        } else {
            relatorio
        }
        try {
            val res = executeWithUserJwt(apiKey, requireUserJwt = true) { hdr -> api.upsertRelatoriosErros(apiKey, hdr, listOf(normalizedRelatorio)) }
            if (res.isSuccessful) {
                Log.i(TAG, "Relatório de erro '${normalizedRelatorio.id}' salvo na tabela 'relatorios_erros' com sucesso!")
                Pair(true, null)
            } else {
                val errBody = res.errorBody()?.string() ?: res.message()
                Log.e(TAG, "Erro ao salvar relatório de erro '${normalizedRelatorio.id}': ${res.code()} - $errBody")
                Pair(false, errBody)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception ao salvar relatório de erro no Supabase: ${e.message}", e)
            Pair(false, e.localizedMessage)
        }
    }

    suspend fun fetchRelatoriosErros(database: AppDatabase): List<com.priorizedev.brizza.data.model.RelatorioErro> = withContext(Dispatchers.IO) {
        val api = getApi() ?: return@withContext emptyList()
        val apiKey = getSupabaseKey() ?: return@withContext emptyList()
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.getRelatoriosErros(apiKey, hdr) }
            if (res.isSuccessful) {
                val list = res.body() ?: emptyList()
                if (list.isNotEmpty()) {
                    database.appDao().insertRelatoriosErros(list)
                }
                list
            } else {
                Log.w(TAG, "Aviso ao buscar relatórios de erros no Supabase: ${res.code()} - ${res.errorBody()?.string()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception ao buscar relatórios de erros no Supabase: ${e.message}", e)
            emptyList()
        }
    }

    private suspend fun upsertClientesSafely(
        api: SupabaseApi,
        apiKey: String,
        clientes: List<Cliente>
    ): Pair<Boolean, String?> {
        if (clientes.isEmpty()) return Pair(true, null)
        val res = executeWithUserJwt(apiKey) { hdr -> api.upsertClientes(apiKey, hdr, clientes) }
        if (res.isSuccessful) return Pair(true, null)

        val errBody = res.errorBody()?.string() ?: res.message()
        Log.w(TAG, "Fallback upsertClientes sem data_criacao: $errBody")

        val semDataList = clientes.map {
            ClienteSemDataCriacaoDto(
                id = it.id,
                nome = it.nome,
                documento = it.documento,
                telefone = it.telefone,
                email = it.email,
                endereco = it.endereco,
                nomeCompleto = it.nomeCompleto,
                tipoPessoa = it.tipoPessoa,
                usuarioEmail = it.usuarioEmail,
                favorito = it.favorito,
                observacoes = it.observacoes,
                cidade = it.cidade,
                uf = it.uf,
                acessoAtivo = it.acessoAtivo,
                emailAcesso = it.emailAcesso
            )
        }
        val resSemData = executeWithUserJwt(apiKey) { hdr -> api.upsertClientesSemDataCriacao(apiKey, hdr, semDataList) }
        if (resSemData.isSuccessful) return Pair(true, null)

        val legacyClientes = clientes.map {
            ClienteLegacyDto(
                id = it.id,
                nome = it.nome,
                documento = it.documento,
                telefone = it.telefone,
                email = it.email,
                endereco = it.endereco,
                nomeCompleto = it.nomeCompleto,
                tipoPessoa = it.tipoPessoa,
                usuarioEmail = it.usuarioEmail,
                favorito = it.favorito,
                observacoes = it.observacoes,
                cidade = it.cidade,
                uf = it.uf
            )
        }
        val fallbackRes = executeWithUserJwt(apiKey) { hdr -> api.upsertClientesLegacy(apiKey, hdr, legacyClientes) }
        return if (fallbackRes.isSuccessful) {
            Pair(true, null)
        } else {
            Pair(false, fallbackRes.errorBody()?.string() ?: fallbackRes.message())
        }
    }

    private suspend fun upsertAmbientesSafely(
        api: SupabaseApi,
        apiKey: String,
        ambientes: List<Ambiente>
    ): Pair<Boolean, String?> {
        if (ambientes.isEmpty()) return Pair(true, null)
        val res = executeWithUserJwt(apiKey) { hdr -> api.upsertAmbientes(apiKey, hdr, ambientes) }
        if (res.isSuccessful) return Pair(true, null)

        val errBody = res.errorBody()?.string() ?: res.message()
        if (errBody.contains("data_criacao", ignoreCase = true) ||
            errBody.contains("PGRST204", ignoreCase = true) ||
            errBody.contains("column", ignoreCase = true)
        ) {
            Log.w(TAG, "Fallback upsertAmbientesLegacy sem data_criacao: $errBody")
            val legacyAmbientes = ambientes.map {
                AmbienteLegacyDto(
                    id = it.id,
                    clienteId = it.clienteId,
                    nome = it.nome,
                    areaM2 = it.areaM2,
                    cargaTermicaBtu = it.cargaTermicaBtu,
                    fixos = it.fixos,
                    flutuantes = it.flutuantes,
                    janelas = it.janelas,
                    portas = it.portas,
                    fontesCalor = it.fontesCalor,
                    incidenciaSolar = it.incidenciaSolar,
                    endereco = it.endereco,
                    usuarioEmail = it.usuarioEmail
                )
            }
            val legacyRes = executeWithUserJwt(apiKey) { hdr -> api.upsertAmbientesLegacy(apiKey, hdr, legacyAmbientes) }
            return if (legacyRes.isSuccessful) {
                Pair(true, null)
            } else {
                Pair(false, legacyRes.errorBody()?.string() ?: legacyRes.message())
            }
        }
        return Pair(false, errBody)
    }

    suspend fun upsertHistoricoAssinaturas(
        items: List<com.priorizedev.brizza.data.model.HistoricoAssinatura>
    ): Boolean = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext true
        val api = getApi() ?: return@withContext false
        val apiKey = getSupabaseKey() ?: return@withContext false
        val jwtEmail = extractJwtEmail(cachedAccessToken)
        val scopedItems = if (jwtEmail.isNotBlank()) {
            items
                .filter { it.usuarioEmail.isBlank() || it.usuarioEmail.equals(jwtEmail, ignoreCase = true) }
                .map { if (it.usuarioEmail != jwtEmail) it.copy(usuarioEmail = jwtEmail) else it }
        } else {
            items
        }
        if (scopedItems.isEmpty()) return@withContext true
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.upsertHistoricoAssinaturas(apiKey, hdr, scopedItems) }
            if (res.isSuccessful) {
                true
            } else {
                val errBody = res.errorBody()?.string().orEmpty()
                if (res.code() == 404 || errBody.contains("PGRST205") || errBody.contains("42P01") || errBody.contains("not find the table")) {
                    Log.i(TAG, "Tabela 'historico_assinaturas' ainda não criada no Supabase. Mantendo histórico em cache local e Stripe.")
                } else {
                    Log.w(TAG, "Aviso ao sincronizar historico_assinaturas: ${res.code()} - $errBody")
                }
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao enviar historico_assinaturas: ${e.message}")
            false
        }
    }

    suspend fun fetchHistoricoAssinaturas(email: String): List<com.priorizedev.brizza.data.model.HistoricoAssinatura> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return@withContext emptyList()
        val api = getApi() ?: return@withContext emptyList()
        val apiKey = getSupabaseKey() ?: return@withContext emptyList()
        try {
            val res = executeWithUserJwt(apiKey) { hdr -> api.getHistoricoAssinaturas(apiKey, hdr, "eq.$cleanEmail") }
            if (res.isSuccessful) {
                val list = res.body().orEmpty()
                if (list.isNotEmpty()) return@withContext list
                val ilikeRes = executeWithUserJwt(apiKey) { hdr -> api.getHistoricoAssinaturas(apiKey, hdr, "ilike.$cleanEmail") }
                if (ilikeRes.isSuccessful) ilikeRes.body().orEmpty() else emptyList()
            } else {
                val errBody = res.errorBody()?.string().orEmpty()
                if (res.code() == 404 || errBody.contains("PGRST205") || errBody.contains("42P01") || errBody.contains("not find the table")) {
                    Log.i(TAG, "Tabela 'historico_assinaturas' não encontrada no Supabase. Usando cache local e Stripe.")
                } else {
                    Log.w(TAG, "Aviso ao consultar historico_assinaturas: ${res.code()} - $errBody")
                }
                emptyList()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao buscar historico_assinaturas: ${e.message}")
            emptyList()
        }
    }

    private fun buildEquipamentosJsonArray(
        equipamentos: List<Equipamento>,
        includeEtiquetas: Boolean = true,
        includeDataCriacao: Boolean = true
    ): String {
        val array = org.json.JSONArray()
        for (eq in equipamentos) {
            val obj = org.json.JSONObject()
            obj.put("id", eq.id)
            obj.put("cliente_id", eq.clienteId)
            val ambId = eq.ambienteId.trim()
            if (ambId.isNotEmpty()) {
                obj.put("ambiente_id", ambId)
            } else {
                obj.put("ambiente_id", org.json.JSONObject.NULL)
            }
            obj.put("tag", eq.tag)
            obj.put("marca", eq.marca)
            obj.put("modelo", eq.modelo)
            obj.put("numero_serie", eq.numeroSerie)
            obj.put("tipo", eq.tipo)
            obj.put("capacidade_btu", eq.capacidadeBtu)
            obj.put("fluido_refrigerante", eq.fluidoRefrigerante)
            obj.put("status", eq.status)
            obj.put("data_instalacao", eq.dataInstalacao)
            obj.put("observacoes", eq.observacoes)
            obj.put("potencia_w", eq.potenciaW)
            obj.put("tensao", eq.tensao)
            obj.put("sistema", eq.sistema)
            obj.put("ciclo", eq.ciclo)
            obj.put("usuario_email", eq.usuarioEmail)
            if (includeEtiquetas) {
                obj.put("foto_etiqueta_interna", eq.fotoEtiquetaInterna)
                obj.put("foto_etiqueta_externa", eq.fotoEtiquetaExterna)
            }
            if (includeDataCriacao) {
                obj.put("data_criacao", eq.dataCriacao)
            }
            array.put(obj)
        }
        return array.toString()
    }

    data class EdgeFunctionCallResult(
        val isSuccess: Boolean,
        val httpCode: Int,
        val body: String,
        val errorBody: String
    )

    private val edgeFunctionOkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun getEdgeFunctionApi(): SupabaseApi? {
        val baseUrl = getSupabaseUrl() ?: return null
        return try {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(edgeFunctionOkHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SupabaseApi::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao instanciar Edge Function API: ${e.message}")
            null
        }
    }

    /**
     * Chama uma Supabase Edge Function autenticada exclusivamente com o JWT do usuário logado.
     * Renova o token automaticamente se estiver expirado e nunca envia chamadas anônimas.
     */
    suspend fun invokeEdgeFunction(functionName: String, jsonPayload: String): EdgeFunctionCallResult {
        val api = getEdgeFunctionApi() ?: return EdgeFunctionCallResult(
            isSuccess = false,
            httpCode = 0,
            body = "",
            errorBody = "Supabase não configurado no aplicativo."
        )
        val apiKey = getSupabaseKey() ?: return EdgeFunctionCallResult(
            isSuccess = false,
            httpCode = 0,
            body = "",
            errorBody = "Chave pública do Supabase ausente."
        )
        return try {
            val reqBody = jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
            val res = executeWithUserJwt(apiKey, requireUserJwt = true) { authHeader ->
                api.invokeEdgeFunction(
                    apiKey = apiKey,
                    authHeader = authHeader,
                    functionName = functionName,
                    body = reqBody
                )
            }
            if (res.isSuccessful) {
                EdgeFunctionCallResult(
                    isSuccess = true,
                    httpCode = res.code(),
                    body = res.body()?.string().orEmpty(),
                    errorBody = ""
                )
            } else {
                EdgeFunctionCallResult(
                    isSuccess = false,
                    httpCode = res.code(),
                    body = "",
                    errorBody = res.errorBody()?.string().orEmpty().ifBlank { res.message() }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao chamar Edge Function '$functionName': ${e.message}", e)
            EdgeFunctionCallResult(
                isSuccess = false,
                httpCode = -1,
                body = "",
                errorBody = e.localizedMessage ?: "Falha de rede ao comunicar com o servidor."
            )
        }
    }
}
