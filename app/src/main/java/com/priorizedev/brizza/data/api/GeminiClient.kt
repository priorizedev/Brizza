package com.priorizedev.brizza.data.api

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.priorizedev.brizza.BuildConfig
import com.priorizedev.brizza.data.local.AiUsageTracker
import com.priorizedev.brizza.util.AcLabelParser
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class LabelReadMode(
    val displayName: String,
    val loadingText: String,
    val obsTag: String
) {
    OCR("Ler OCR", "Lendo Etiqueta (OCR)...", ""),
    AI_EXISTING("Ler com IA", "Lendo Etiqueta com IA...", ""),
    AI_BRIZZA("Ler com IA Brizza", "Lendo Etiqueta com IA Brizza...", "")
}

data class LabelExtractionOutcome(
    val equipment: ExtractedEquipment?,
    val engineUsed: String,
    val modelUsed: String? = null,
    val errorMessage: String? = null,
    val userNotice: String? = null,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val costBrl: Double = 0.0
)

data class ExtractedEquipment(
    val marca: String? = null,
    val modelo: String? = null,
    val capacidade: String? = null,
    val serial: String? = null,
    val tensao: String? = null,
    val fluido: String? = null,
    val tipo: String? = null,
    val ciclo: String? = null,
    val sistema: String? = null,
    val potenciaW: String? = null
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    const val BRIZZA_AI_MODEL = AiUsageTracker.MODEL_BRIZZA_FLASH_LITE

    private const val AI_OVERALL_TIMEOUT_MS = 10_000L
    private const val MLKIT_OCR_TIMEOUT_MS = 4_000L
    private const val BITMAP_DECODE_TIMEOUT_MS = 4_000L

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Cliente rápido com callTimeout rígido e sem retentativas silenciosas lentas
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(9, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private data class HttpCallResult(
        val code: Int,
        val isSuccessful: Boolean,
        val message: String,
        val body: String
    )

    private suspend fun executeCancellable(request: Request): HttpCallResult =
        suspendCancellableCoroutine { continuation ->
            val call = okHttpClient.newCall(request)
            continuation.invokeOnCancellation {
                try {
                    call.cancel()
                } catch (_: Throwable) {}
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    try {
                        response.use { res ->
                            val bodyStr = res.body?.string().orEmpty()
                            if (continuation.isActive) {
                                continuation.resume(
                                    HttpCallResult(
                                        code = res.code,
                                        isSuccessful = res.isSuccessful,
                                        message = res.message,
                                        body = bodyStr
                                    )
                                )
                            }
                        }
                    } catch (e: Exception) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(e)
                        }
                    }
                }
            })
        }

    private fun isNetworkAvailable(context: Context?): Boolean {
        if (context == null) return true
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            val network = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun isNetworkException(t: Throwable): Boolean {
        return t is java.net.UnknownHostException ||
            t is java.net.ConnectException ||
            t is java.net.NoRouteToHostException ||
            t is java.net.SocketTimeoutException ||
            t is java.io.InterruptedIOException ||
            (t.message?.contains("Unable to resolve host", ignoreCase = true) == true) ||
            (t.message?.contains("No address associated with hostname", ignoreCase = true) == true) ||
            (t.message?.contains("Network is unreachable", ignoreCase = true) == true) ||
            (t.message?.contains("timeout", ignoreCase = true) == true) ||
            (t.message?.contains("Canceled", ignoreCase = true) == true)
    }

    private fun Bitmap.toBase64(maxDimension: Int = 640, quality: Int = 50): String {
        val soft = ensureSoftwareBitmap(this, maxDimension) ?: this
        val scaled = scaleBitmapIfNeeded(soft, maxDimension)
        val outputStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    fun ensureSoftwareBitmap(bitmap: Bitmap?, maxDimension: Int = 1200): Bitmap? {
        if (bitmap == null || bitmap.isRecycled) return null
        return try {
            val soft = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
            } else if (bitmap.config == null) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
            } else {
                bitmap
            }
            scaleBitmapIfNeeded(soft, maxDimension)
        } catch (t: Throwable) {
            Log.e(TAG, "Error ensuring software bitmap", t)
            bitmap
        }
    }

    fun decodeSafeBitmapFromUriSync(
        context: Context,
        uri: android.net.Uri,
        maxDimension: Int = 960
    ): Bitmap? {
        return try {
            val decoded = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    if (w > maxDimension || h > maxDimension) {
                        val ratio = maxDimension.toFloat() / maxOf(w, h).toFloat()
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream)
                }
            }
            ensureSoftwareBitmap(decoded, maxDimension)
        } catch (t: Throwable) {
            Log.e(TAG, "Error decoding bitmap via ImageDecoder, trying BitmapFactory", t)
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val options = android.graphics.BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                        inSampleSize = 2
                    }
                    ensureSoftwareBitmap(android.graphics.BitmapFactory.decodeStream(stream, null, options), maxDimension)
                }
            } catch (e2: Throwable) {
                Log.e(TAG, "BitmapFactory decode also failed", e2)
                null
            }
        }
    }

    suspend fun decodeSafeBitmapFromUri(
        context: Context,
        uri: android.net.Uri,
        maxDimension: Int = 960
    ): Bitmap? = withTimeoutOrNull(BITMAP_DECODE_TIMEOUT_MS) {
        withContext(Dispatchers.IO) {
            decodeSafeBitmapFromUriSync(context, uri, maxDimension)
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return bitmap
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (width > height) {
            newWidth = maxDimension
            newHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return try {
            Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
        } catch (_: Throwable) {
            bitmap
        }
    }

    fun hasExistingGeminiKeyConfigured(): Boolean = resolveExistingGeminiApiKey().isNotBlank()

    fun hasBrizzaAiKeyConfigured(): Boolean = resolveBrizzaAiApiKey().isNotBlank()

    private fun resolveExistingGeminiApiKey(): String {
        return try {
            val keyFromApiKey = try {
                BuildConfig::class.java.getField("API_KEY").get(null) as? String
            } catch (_: Exception) { null }

            val keyFromGeminiKey = try {
                BuildConfig.GEMINI_API_KEY
            } catch (_: Exception) { null }

            listOfNotNull(keyFromApiKey, keyFromGeminiKey).firstOrNull {
                it.isNotBlank() && it != "MY_GEMINI_API_KEY" && it != "DEFAULT_API_KEY"
            }.orEmpty().trim()
        } catch (e: Exception) {
            Log.e(TAG, "Error reading API_KEY/GEMINI_API_KEY from BuildConfig", e)
            ""
        }
    }

    private fun resolveBrizzaAiApiKey(): String {
        return try {
            val raw = try {
                BuildConfig::class.java.getField("BRIZZA_AI_API_KEY").get(null) as? String
            } catch (_: Exception) { null }
            val trimmed = raw.orEmpty().trim()
            if (trimmed.isNotBlank() && trimmed != "MY_BRIZZA_AI_API_KEY" && trimmed != "DEFAULT_API_KEY") {
                trimmed
            } else {
                ""
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading BRIZZA_AI_API_KEY from BuildConfig", e)
            ""
        }
    }

    suspend fun extractEquipmentByMode(
        context: Context,
        bitmap: Bitmap,
        mode: LabelReadMode,
        accountEmail: String? = null
    ): LabelExtractionOutcome = withContext(Dispatchers.IO) {
        val safeBitmap = ensureSoftwareBitmap(bitmap, 960) ?: return@withContext LabelExtractionOutcome(
            equipment = null,
            engineUsed = mode.displayName,
            errorMessage = "Imagem inválida."
        )
        when (mode) {
            LabelReadMode.OCR -> {
                val eq = extractEquipmentWithoutAi(safeBitmap)
                LabelExtractionOutcome(
                    equipment = eq,
                    engineUsed = "OCR Local",
                    modelUsed = "ML Kit"
                )
            }
            LabelReadMode.AI_EXISTING -> {
                extractEquipmentWithExistingAi(safeBitmap, context, accountEmail)
            }
            LabelReadMode.AI_BRIZZA -> {
                extractEquipmentWithBrizzaAi(safeBitmap, context, accountEmail)
            }
        }
    }

    suspend fun extractEquipmentFromImage(
        bitmap: Bitmap,
        context: Context? = null,
        accountEmail: String? = null
    ): ExtractedEquipment? = withContext(Dispatchers.IO) {
        extractEquipmentWithExistingAi(bitmap, context, accountEmail).equipment
    }

    suspend fun extractEquipmentWithExistingAi(
        bitmap: Bitmap,
        context: Context? = null,
        accountEmail: String? = null
    ): LabelExtractionOutcome = withContext(Dispatchers.IO) {
        val safeBitmap = ensureSoftwareBitmap(bitmap, 960) ?: return@withContext LabelExtractionOutcome(
            equipment = null,
            engineUsed = AiUsageTracker.ENGINE_EXISTING_AI,
            errorMessage = "Imagem inválida."
        )

        if (!isNetworkAvailable(context)) {
            return@withContext runOfflineOcrResult(safeBitmap)
        }

        val apiKey = resolveExistingGeminiApiKey().ifBlank { resolveBrizzaAiApiKey() }
        val geminiOutcome = withTimeoutOrNull(AI_OVERALL_TIMEOUT_MS) {
            try {
                tryExtractWithGemini(
                    bitmap = safeBitmap,
                    apiKey = apiKey,
                    modelsToTry = listOf(BRIZZA_AI_MODEL, "gemini-2.0-flash-lite"),
                    engineLabel = AiUsageTracker.ENGINE_EXISTING_AI,
                    context = context,
                    accountEmail = accountEmail,
                    customPrompt = buildBrizzaVisionPrompt(),
                    imageMaxDimension = 640,
                    imageJpegQuality = 50,
                    minimalGenerationConfig = true
                )
            } catch (t: Throwable) {
                Log.e(TAG, "Gemini extraction failed", t)
                LabelExtractionOutcome(null, AiUsageTracker.ENGINE_EXISTING_AI, errorMessage = t.localizedMessage)
            }
        } ?: LabelExtractionOutcome(
            equipment = null,
            engineUsed = AiUsageTracker.ENGINE_EXISTING_AI,
            modelUsed = BRIZZA_AI_MODEL,
            errorMessage = "Tempo esgotado na IA."
        )

        if (geminiOutcome.equipment != null && hasAnyData(geminiOutcome.equipment)) {
            return@withContext geminiOutcome
        }

        val wasOffline = !isNetworkAvailable(context) ||
            (geminiOutcome.errorMessage?.contains("Sem internet", ignoreCase = true) == true)

        return@withContext runOcrAfterAiFailure(
            safeBitmap = safeBitmap,
            wasOffline = wasOffline,
            aiOutcome = geminiOutcome
        )
    }

    suspend fun extractEquipmentWithBrizzaAi(
        bitmap: Bitmap,
        context: Context,
        accountEmail: String? = null
    ): LabelExtractionOutcome = withContext(Dispatchers.IO) {
        val safeBitmap = ensureSoftwareBitmap(bitmap, 960) ?: return@withContext LabelExtractionOutcome(
            equipment = null,
            engineUsed = AiUsageTracker.ENGINE_BRIZZA_AI,
            modelUsed = BRIZZA_AI_MODEL,
            errorMessage = "Imagem inválida."
        )

        // Sem internet: vai direto para OCR local sem esperar rede
        if (!isNetworkAvailable(context)) {
            return@withContext runOfflineOcrResult(safeBitmap)
        }

        val apiKey = resolveBrizzaAiApiKey().ifBlank { resolveExistingGeminiApiKey() }
        if (apiKey.isBlank()) {
            val msg = "Chave BRIZZA_AI_API_KEY não configurada no painel Secrets."
            Log.e(TAG, msg)
            AiUsageTracker.recordCall(
                context = context,
                accountEmail = accountEmail,
                engine = AiUsageTracker.ENGINE_BRIZZA_AI,
                model = BRIZZA_AI_MODEL,
                success = false,
                httpCode = 0,
                errorMessage = msg
            )
            return@withContext runOcrAfterAiFailure(
                safeBitmap = safeBitmap,
                wasOffline = false,
                aiOutcome = LabelExtractionOutcome(
                    equipment = null,
                    engineUsed = AiUsageTracker.ENGINE_BRIZZA_AI,
                    modelUsed = BRIZZA_AI_MODEL,
                    errorMessage = msg
                )
            )
        }

        // Envia diretamente a imagem leve (640px, JPEG 50%) para a IA Brizza com limite rígido de tempo
        val brizzaOutcome = withTimeoutOrNull(AI_OVERALL_TIMEOUT_MS) {
            try {
                tryExtractWithGemini(
                    bitmap = safeBitmap,
                    apiKey = apiKey,
                    modelsToTry = listOf(BRIZZA_AI_MODEL, "gemini-2.0-flash-lite"),
                    engineLabel = AiUsageTracker.ENGINE_BRIZZA_AI,
                    context = context,
                    accountEmail = accountEmail,
                    customPrompt = buildBrizzaVisionPrompt(),
                    imageMaxDimension = 640,
                    imageJpegQuality = 50,
                    minimalGenerationConfig = true
                )
            } catch (t: Throwable) {
                val isOfflineErr = !isNetworkAvailable(context) || (t is java.net.UnknownHostException)
                val err = if (isOfflineErr) {
                    "Sem internet. Não foi possível usar a IA Brizza."
                } else {
                    t.localizedMessage ?: "Erro na IA Brizza"
                }
                Log.e(TAG, "Brizza AI extraction failed", t)
                AiUsageTracker.recordCall(
                    context = context,
                    accountEmail = accountEmail,
                    engine = AiUsageTracker.ENGINE_BRIZZA_AI,
                    model = BRIZZA_AI_MODEL,
                    success = false,
                    httpCode = 0,
                    errorMessage = err
                )
                LabelExtractionOutcome(
                    equipment = null,
                    engineUsed = AiUsageTracker.ENGINE_BRIZZA_AI,
                    modelUsed = BRIZZA_AI_MODEL,
                    errorMessage = err
                )
            }
        } ?: LabelExtractionOutcome(
            equipment = null,
            engineUsed = AiUsageTracker.ENGINE_BRIZZA_AI,
            modelUsed = BRIZZA_AI_MODEL,
            errorMessage = "A IA Brizza demorou para responder."
        )

        if (brizzaOutcome.equipment != null && hasAnyData(brizzaOutcome.equipment)) {
            return@withContext brizzaOutcome
        }

        val wasOffline = !isNetworkAvailable(context) ||
            (brizzaOutcome.errorMessage?.contains("Sem internet", ignoreCase = true) == true)

        return@withContext runOcrAfterAiFailure(
            safeBitmap = safeBitmap,
            wasOffline = wasOffline,
            aiOutcome = brizzaOutcome
        )
    }

    private suspend fun runOfflineOcrResult(safeBitmap: Bitmap): LabelExtractionOutcome {
        val ocrOffline = try {
            extractEquipmentWithoutAi(safeBitmap)
        } catch (t: Throwable) {
            Log.e(TAG, "OCR local falhou sem internet", t)
            null
        }
        return if (ocrOffline != null && hasAnyData(ocrOffline)) {
            LabelExtractionOutcome(
                equipment = ocrOffline,
                engineUsed = "OCR Local",
                modelUsed = "ML Kit",
                userNotice = "Sem internet. Não foi possível usar a IA Brizza, leitura feita pelo OCR."
            )
        } else {
            LabelExtractionOutcome(
                equipment = null,
                engineUsed = "OCR Local",
                modelUsed = "ML Kit",
                errorMessage = "Sem internet. Não foi possível usar a IA Brizza e o OCR não conseguiu ler a etiqueta."
            )
        }
    }

    private suspend fun runOcrAfterAiFailure(
        safeBitmap: Bitmap,
        wasOffline: Boolean,
        aiOutcome: LabelExtractionOutcome
    ): LabelExtractionOutcome {
        val ocrLocal = try {
            extractEquipmentWithoutAi(safeBitmap)
        } catch (t: Throwable) {
            Log.e(TAG, "OCR local falhou após erro na IA", t)
            null
        }
        if (ocrLocal != null && hasAnyData(ocrLocal)) {
            val notice = if (wasOffline) {
                "Sem internet. Não foi possível usar a IA Brizza, leitura feita pelo OCR."
            } else {
                "Não foi possível usar a IA Brizza no momento. Leitura feita pelo OCR."
            }
            return LabelExtractionOutcome(
                equipment = ocrLocal,
                engineUsed = "OCR Local",
                modelUsed = "ML Kit",
                userNotice = notice
            )
        }
        if (wasOffline) {
            return LabelExtractionOutcome(
                equipment = null,
                engineUsed = "OCR Local",
                modelUsed = "ML Kit",
                errorMessage = "Sem internet. Não foi possível usar a IA Brizza e o OCR não conseguiu ler a etiqueta."
            )
        }
        return aiOutcome
    }

    private fun buildBrizzaVisionPrompt(): String {
        return """
            Extraia os dados desta etiqueta de ar-condicionado em JSON puro (use null se não aparecer):
            {"marca":null,"modelo":null,"capacidade":null,"serial":null,"tensao":null,"fluido":null,"tipo":null,"ciclo":null,"sistema":null,"potenciaW":null}
            Regras: capacidade só número BTU (ex:"12000"); tensao "220","110" ou "380"; fluido ex:"R-410A","R-32"; tipo "Split","Janela","Central","Fan Coil","Cassete","Piso Teto" ou "Chiller"; ciclo "Frio","Quente" ou "Quente/Frio"; sistema "Inverter" ou "Convencional"; potenciaW só número.
        """.trimIndent()
    }

    private fun hasAnyData(eq: ExtractedEquipment): Boolean {
        return !eq.marca.isNullOrBlank() ||
            !eq.modelo.isNullOrBlank() ||
            !eq.capacidade.isNullOrBlank() ||
            !eq.serial.isNullOrBlank() ||
            !eq.tensao.isNullOrBlank() ||
            !eq.fluido.isNullOrBlank() ||
            !eq.tipo.isNullOrBlank() ||
            !eq.ciclo.isNullOrBlank() ||
            !eq.sistema.isNullOrBlank() ||
            !eq.potenciaW.isNullOrBlank()
    }

    private data class ParsedUsageMetadata(
        val inputTokens: Long,
        val outputTokens: Long,
        val totalTokens: Long
    )

    private fun extractUsageMetadata(
        responseJsonStr: String,
        fallbackPromptLength: Int,
        fallbackOutputLength: Int
    ): ParsedUsageMetadata {
        return try {
            val root = JSONObject(responseJsonStr)
            val usage = root.optJSONObject("usageMetadata")
            if (usage != null) {
                val promptTokens = usage.optLong("promptTokenCount", 0L)
                val candidateTokens = usage.optLong("candidatesTokenCount", 0L)
                val thoughtTokens = usage.optLong("thoughtsTokenCount", 0L)
                val outputCombined = candidateTokens + thoughtTokens
                val totalTokens = usage.optLong("totalTokenCount", promptTokens + outputCombined)
                ParsedUsageMetadata(
                    inputTokens = promptTokens,
                    outputTokens = outputCombined,
                    totalTokens = totalTokens.coerceAtLeast(promptTokens + outputCombined)
                )
            } else {
                val estIn = (fallbackPromptLength / 4L) + 258L
                val estOut = (fallbackOutputLength / 4L).coerceAtLeast(1L)
                ParsedUsageMetadata(estIn, estOut, estIn + estOut)
            }
        } catch (_: Exception) {
            val estIn = (fallbackPromptLength / 4L) + 258L
            val estOut = (fallbackOutputLength / 4L).coerceAtLeast(1L)
            ParsedUsageMetadata(estIn, estOut, estIn + estOut)
        }
    }

    private fun buildEndpointCandidates(apiKey: String, modelName: String): List<Pair<String, Boolean>> {
        // Pair<url, useHeaderKey>
        // Chaves Vertex AI Express ("AQ.") usam aiplatform.googleapis.com primeiro; chaves AI Studio usam generativelanguage
        return if (apiKey.startsWith("AQ.")) {
            listOf(
                "https://aiplatform.googleapis.com/v1/publishers/google/models/$modelName:generateContent?key=$apiKey" to false,
                "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent" to true
            )
        } else {
            listOf(
                "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent" to true
            )
        }
    }

    private fun buildGenerationConfigJson(
        minimalGenerationConfig: Boolean,
        includeThinkingZero: Boolean
    ): String {
        return when {
            minimalGenerationConfig && includeThinkingZero -> """
                {
                  "responseMimeType": "application/json",
                  "temperature": 0.0,
                  "maxOutputTokens": 220,
                  "thinkingConfig": { "thinkingBudget": 0 }
                }
            """.trimIndent()
            minimalGenerationConfig -> """
                {
                  "responseMimeType": "application/json",
                  "temperature": 0.0,
                  "maxOutputTokens": 220
                }
            """.trimIndent()
            else -> """
                {
                  "responseMimeType": "application/json"
                }
            """.trimIndent()
        }
    }

    private suspend fun tryExtractWithGemini(
        bitmap: Bitmap,
        apiKey: String,
        modelsToTry: List<String>,
        engineLabel: String,
        context: Context? = null,
        accountEmail: String? = null,
        customPrompt: String? = null,
        imageMaxDimension: Int = 640,
        imageJpegQuality: Int = 50,
        minimalGenerationConfig: Boolean = false
    ): LabelExtractionOutcome {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "MY_BRIZZA_AI_API_KEY") {
            val msg = "API key não configurada para $engineLabel."
            Log.e(TAG, msg)
            return LabelExtractionOutcome(null, engineLabel, modelsToTry.firstOrNull(), errorMessage = msg)
        }

        val base64Image = bitmap.toBase64(maxDimension = imageMaxDimension, quality = imageJpegQuality)
        val prompt = customPrompt ?: buildBrizzaVisionPrompt()
        val mediaType = "application/json".toMediaType()

        var lastErrorMsg: String? = null
        var lastHttpCode = 0
        var lastModel = modelsToTry.firstOrNull().orEmpty()

        modelLoop@ for (modelName in modelsToTry) {
            lastModel = modelName
            var tryThinkingZero = minimalGenerationConfig && modelName.contains("2.5", ignoreCase = true)
            val endpoints = buildEndpointCandidates(apiKey, modelName)

            for ((url, useHeaderKey) in endpoints) {
                var retriedWithoutThinking = false
                while (true) {
                    val generationConfigJson = buildGenerationConfigJson(
                        minimalGenerationConfig = minimalGenerationConfig,
                        includeThinkingZero = tryThinkingZero
                    )
                    val requestJson = """
                        {
                          "contents": [{
                            "role": "user",
                            "parts": [
                              { "text": ${escapeJsonString(prompt)} },
                              {
                                "inlineData": {
                                  "mimeType": "image/jpeg",
                                  "data": "$base64Image"
                                }
                              }
                            ]
                          }],
                          "generationConfig": $generationConfigJson
                        }
                    """.trimIndent()

                    val reqBuilder = Request.Builder()
                        .url(url)
                        .post(requestJson.toRequestBody(mediaType))
                    if (useHeaderKey) {
                        reqBuilder.addHeader("x-goog-api-key", apiKey)
                    }
                    val request = reqBuilder.build()

                    try {
                        val response = executeCancellable(request)
                        if (!response.isSuccessful) {
                            lastHttpCode = response.code
                            val apiErrDetail = extractApiErrorMessage(response.body)
                            lastErrorMsg = if (apiErrDetail.isNotBlank()) {
                                "HTTP ${response.code}: $apiErrDetail"
                            } else {
                                "HTTP ${response.code}: ${response.message}"
                            }
                            Log.e(TAG, "Request failed for model $modelName (${url.substringBefore("?")}): ${response.code} $apiErrDetail")

                            // Se o endpoint rejeitar thinkingConfig com HTTP 400, tenta uma vez sem thinkingConfig
                            if (response.code == 400 && tryThinkingZero && !retriedWithoutThinking &&
                                response.body.contains("thinking", ignoreCase = true)
                            ) {
                                tryThinkingZero = false
                                retriedWithoutThinking = true
                                continue
                            }

                            // Se o erro for chave inválida/quota/permissão (401/403/429) e não há outro endpoint útil, para rápido
                            if (response.code == 429) {
                                break@modelLoop
                            }
                            break
                        }

                        val jsonText = extractTextFromResponse(response.body)
                        if (jsonText.isNullOrBlank()) {
                            lastHttpCode = response.code
                            lastErrorMsg = "Resposta vazia do modelo $modelName"
                            break
                        }

                        val usage = extractUsageMetadata(response.body, prompt.length, jsonText.length)
                        val recorded = context?.let { ctx ->
                            AiUsageTracker.recordCall(
                                context = ctx,
                                accountEmail = accountEmail,
                                engine = engineLabel,
                                model = modelName,
                                success = true,
                                httpCode = response.code,
                                inputTokens = usage.inputTokens,
                                outputTokens = usage.outputTokens,
                                totalTokens = usage.totalTokens
                            )
                        }
                        val resolvedUserEmail = if (context != null) {
                            AiUsageTracker.resolveAccountEmail(context, accountEmail)
                        } else {
                            accountEmail.orEmpty().trim()
                        }
                        if (resolvedUserEmail.isNotBlank() && resolvedUserEmail != "conta_local") {
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    SupabaseSyncClient.incrementEmpresaAiUsage(
                                        usuarioEmail = resolvedUserEmail,
                                        inputTokens = usage.inputTokens,
                                        outputTokens = usage.outputTokens
                                    )
                                } catch (syncEx: Exception) {
                                    Log.w(TAG, "Falha ao registrar uso de IA na tabela empresas: ${syncEx.message}")
                                }
                            }
                        }

                        val parsed = parseExtractedEquipmentJson(jsonText)
                        if (parsed != null) {
                            return LabelExtractionOutcome(
                                equipment = parsed,
                                engineUsed = engineLabel,
                                modelUsed = modelName,
                                inputTokens = usage.inputTokens,
                                outputTokens = usage.outputTokens,
                                costBrl = recorded?.costBrl ?: 0.0
                            )
                        } else {
                            lastErrorMsg = "Não foi possível interpretar a resposta da IA."
                            break
                        }
                    } catch (e: Exception) {
                        val noNet = !isNetworkAvailable(context) ||
                            e is java.net.UnknownHostException ||
                            e is java.net.NoRouteToHostException
                        val timedOutOrNet = noNet || isNetworkException(e)
                        lastErrorMsg = if (noNet) {
                            "Sem internet. Não foi possível usar a IA Brizza."
                        } else {
                            e.localizedMessage ?: "Falha de conexão"
                        }
                        Log.e(TAG, "Error during Gemini API call for model $modelName", e)
                        // Se deu timeout ou erro de rede, NÃO perde mais tempo tentando outros modelos/endpoints
                        if (timedOutOrNet) {
                            break@modelLoop
                        }
                        break
                    }
                }
            }

            // Só tenta o segundo modelo se o primeiro realmente retornou 404 (modelo inexistente) ou erro de resposta
            if (lastHttpCode != 404 && lastHttpCode != 400 && lastHttpCode != 503 && lastHttpCode != 500) {
                break@modelLoop
            }
        }

        if (context != null) {
            AiUsageTracker.recordCall(
                context = context,
                accountEmail = accountEmail,
                engine = engineLabel,
                model = lastModel.ifBlank { BRIZZA_AI_MODEL },
                success = false,
                httpCode = lastHttpCode,
                errorMessage = lastErrorMsg ?: "Falha na chamada à API"
            )
        }

        return LabelExtractionOutcome(
            equipment = null,
            engineUsed = engineLabel,
            modelUsed = lastModel,
            errorMessage = lastErrorMsg
        )
    }

    private fun parseExtractedEquipmentJson(rawJsonText: String): ExtractedEquipment? {
        var cleaned = rawJsonText.trim()
        if (cleaned.startsWith("```json", ignoreCase = true)) {
            cleaned = cleaned.removePrefix("```json").removePrefix("```JSON").removeSuffix("```").trim()
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.removePrefix("```").removeSuffix("```").trim()
        }

        return try {
            val jsonObj = when {
                cleaned.startsWith("{") -> JSONObject(cleaned)
                cleaned.startsWith("[") -> JSONArray(cleaned).optJSONObject(0)
                else -> {
                    val start = cleaned.indexOf('{')
                    val end = cleaned.lastIndexOf('}')
                    if (start >= 0 && end > start) {
                        JSONObject(cleaned.substring(start, end + 1))
                    } else {
                        null
                    }
                }
            } ?: return null

            fun cleanField(key: String): String? {
                if (!jsonObj.has(key) || jsonObj.isNull(key)) return null
                val value = jsonObj.opt(key)?.toString()?.trim().orEmpty()
                if (value.isBlank() ||
                    value.equals("null", ignoreCase = true) ||
                    value.equals("n/a", ignoreCase = true) ||
                    value.equals("nao identificado", ignoreCase = true) ||
                    value.equals("não identificado", ignoreCase = true) ||
                    value.equals("nao identificada", ignoreCase = true) ||
                    value.equals("não identificada", ignoreCase = true)
                ) {
                    return null
                }
                return value
            }

            ExtractedEquipment(
                marca = cleanField("marca"),
                modelo = cleanField("modelo"),
                capacidade = cleanField("capacidade")?.replace(Regex("[^0-9]"), "")?.takeIf { it.isNotBlank() },
                serial = cleanField("serial"),
                tensao = cleanField("tensao")?.replace(Regex("[^0-9]"), "")?.takeIf { it.isNotBlank() },
                fluido = cleanField("fluido"),
                tipo = cleanField("tipo"),
                ciclo = cleanField("ciclo"),
                sistema = cleanField("sistema"),
                potenciaW = cleanField("potenciaW")?.replace(Regex("[^0-9]"), "")?.takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse JSON with JSONObject, trying Moshi", e)
            try {
                moshi.adapter(ExtractedEquipment::class.java).fromJson(cleaned)
            } catch (e2: Exception) {
                Log.e(TAG, "Moshi parse also failed", e2)
                null
            }
        }
    }

    private suspend fun recognizeRawTextWithMlKit(safeBitmap: Bitmap): String? =
        withTimeoutOrNull(MLKIT_OCR_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                try {
                    val image = InputImage.fromBitmap(safeBitmap, 0)
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    continuation.invokeOnCancellation {
                        try {
                            recognizer.close()
                        } catch (_: Throwable) {}
                    }
                    recognizer.process(image)
                        .addOnSuccessListener { visionText ->
                            try {
                                recognizer.close()
                            } catch (_: Throwable) {}
                            if (continuation.isActive) {
                                continuation.resume(visionText.text)
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e(TAG, "ML Kit text recognition failed", e)
                            try {
                                recognizer.close()
                            } catch (_: Throwable) {}
                            if (continuation.isActive) {
                                continuation.resume(null)
                            }
                        }
                        .addOnCanceledListener {
                            try {
                                recognizer.close()
                            } catch (_: Throwable) {}
                            if (continuation.isActive) {
                                continuation.resume(null)
                            }
                        }
                } catch (t: Throwable) {
                    Log.e(TAG, "Error starting ML Kit", t)
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
        }

    suspend fun extractEquipmentWithoutAi(bitmap: Bitmap): ExtractedEquipment? = withContext(Dispatchers.Default) {
        try {
            val safeBitmap = ensureSoftwareBitmap(bitmap, 960) ?: return@withContext null
            val rawText = recognizeRawTextWithMlKit(safeBitmap)

            if (rawText.isNullOrBlank()) {
                return@withContext null
            }

            Log.d(TAG, "ML Kit Raw OCR Text:\n$rawText")
            val acLabelData = try {
                AcLabelParser.parse(rawText, safeBitmap)
            } catch (t: Throwable) {
                Log.e(TAG, "Error in AcLabelParser.parse", t)
                null
            }
            val parsedRegex = try {
                parseEquipmentFromRawText(rawText)
            } catch (t: Throwable) {
                Log.e(TAG, "Error in parseEquipmentFromRawText", t)
                ExtractedEquipment()
            }

            val rawUpper = rawText.uppercase()
            val rawMarca = if (acLabelData != null && acLabelData.marca != "Não identificada") acLabelData.marca else parsedRegex.marca
            val marca = if (rawMarca.equals("SPRINGER CARRIER", ignoreCase = true)) {
                val hasSpringer = Regex("""\bSPRINGER\b""").containsMatchIn(rawUpper)
                val hasCarrier = Regex("""\bCARRIER\b""").containsMatchIn(rawUpper)
                when {
                    hasSpringer && !hasCarrier -> "Springer"
                    hasCarrier && !hasSpringer -> "Carrier"
                    else -> rawMarca
                }
            } else {
                rawMarca
            }
            val modelo = if (acLabelData != null && acLabelData.modelo != "Não identificado") acLabelData.modelo else parsedRegex.modelo
            val btuDigits = acLabelData?.capacidadeBtu?.replace(Regex("""[^0-9]"""), "") ?: ""
            val capacidade = if (btuDigits.isNotBlank()) btuDigits else parsedRegex.capacidade
            val serial = if (acLabelData != null && acLabelData.numeroSerie != "Não identificado") acLabelData.numeroSerie else parsedRegex.serial
            val voltDigits = acLabelData?.voltagem?.replace(Regex("""[^0-9]"""), "") ?: ""
            val tensao = if (voltDigits.isNotBlank()) voltDigits else parsedRegex.tensao
            val fluido = if (acLabelData != null && acLabelData.fluidoRefrigerante != "Não identificado") acLabelData.fluidoRefrigerante else parsedRegex.fluido

            ExtractedEquipment(
                marca = marca,
                modelo = modelo,
                capacidade = capacidade,
                serial = serial,
                tensao = tensao,
                fluido = fluido,
                tipo = parsedRegex.tipo ?: "Split",
                ciclo = parsedRegex.ciclo ?: "Frio",
                sistema = parsedRegex.sistema ?: "Inverter",
                potenciaW = parsedRegex.potenciaW
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Error in extractEquipmentWithoutAi", t)
            null
        }
    }

    fun parseEquipmentFromRawText(rawText: String): ExtractedEquipment {
        val textUpper = rawText.uppercase()

        val brands = listOf(
            "MIDEA", "SPRINGER", "CARRIER", "CONSUL", "SAMSUNG", "LG", "ELGIN", "DAIKIN",
            "GREE", "PHILCO", "FUJITSU", "ELECTROLUX", "KOMECO", "AGRATTO", "TRANE",
            "HITACHI", "TOSHIBA", "TCL", "VOLTAS", "HAIER"
        )
        val foundBrand = brands.firstOrNull { textUpper.contains(it) }?.lowercase()?.replaceFirstChar { it.uppercase() }

        var capacidade: String? = null
        val btuRegex = Regex("""(\d{1,2}[\.\,]?\d{3})\s*(BTU|BTUS|BTU/H)?""", RegexOption.IGNORE_CASE)
        val btuMatches = btuRegex.findAll(textUpper)
        for (m in btuMatches) {
            val numStr = m.groupValues[1].replace(".", "").replace(",", "")
            val num = numStr.toIntOrNull()
            if (num != null && num in 7000..90000) {
                capacidade = num.toString()
                break
            }
        }

        val tensao = when {
            textUpper.contains("220V") || textUpper.contains("220 V") || textUpper.contains("220VOLTS") || textUpper.contains("220 V~") -> "220"
            textUpper.contains("110V") || textUpper.contains("127V") || textUpper.contains("110 V") || textUpper.contains("127 V") -> "110"
            textUpper.contains("380V") || textUpper.contains("380 V") -> "380"
            textUpper.contains("220") -> "220"
            else -> null
        }

        val fluido = when {
            textUpper.contains("R410A") || textUpper.contains("R-410A") || textUpper.contains("R 410A") -> "R-410A"
            textUpper.contains("R32") || textUpper.contains("R-32") || textUpper.contains("R 32") -> "R-32"
            textUpper.contains("R22") || textUpper.contains("R-22") || textUpper.contains("R 22") -> "R-22"
            textUpper.contains("R134A") || textUpper.contains("R-134A") -> "R-134A"
            textUpper.contains("R407C") || textUpper.contains("R-407C") -> "R-407C"
            else -> null
        }

        val tipo = when {
            textUpper.contains("CASSETE") || textUpper.contains("CASSETTE") -> "Cassete"
            textUpper.contains("PISO TETO") || textUpper.contains("PISO-TETO") -> "Piso Teto"
            textUpper.contains("FAN COIL") || textUpper.contains("FANCOIL") -> "Fan Coil"
            textUpper.contains("JANELA") -> "Janela"
            textUpper.contains("CENTRAL") -> "Central"
            textUpper.contains("CHILLER") -> "Chiller"
            textUpper.contains("SPLIT") -> "Split"
            else -> "Split"
        }

        val ciclo = when {
            textUpper.contains("QUENTE/FRIO") || textUpper.contains("QUENTE E FRIO") || (textUpper.contains("QUENTE") && textUpper.contains("FRIO")) -> "Quente/Frio"
            textUpper.contains("QUENTE") -> "Quente"
            textUpper.contains("FRIO") -> "Frio"
            else -> "Frio"
        }

        val sistema = when {
            textUpper.contains("INVERTER") -> "Inverter"
            textUpper.contains("CONVENCIONAL") || textUpper.contains("ON/OFF") || textUpper.contains("ON-OFF") -> "Convencional"
            else -> null
        }

        var potenciaW: String? = null
        val potRegex = Regex("""(\d{3,4})\s*W\b""", RegexOption.IGNORE_CASE)
        val potMatch = potRegex.find(rawText)
        if (potMatch != null) {
            potenciaW = potMatch.groupValues[1]
        }

        var modelo: String? = null
        val modelRegex = Regex("""(?:MOD(?:ELO)?|MODEL|CÓDIGO|CODIGO)[:\s]+([A-Z0-9\-\/]{4,20})""", RegexOption.IGNORE_CASE)
        val modelMatch = modelRegex.find(rawText)
        if (modelMatch != null) {
            modelo = modelMatch.groupValues[1].trim()
        }

        var serial: String? = null
        val serialRegex = Regex("""(?:SER(?:IAL|IE|IE)?|S\/N)[:\s]+([A-Z0-9\-\/]{5,25})""", RegexOption.IGNORE_CASE)
        val serialMatch = serialRegex.find(rawText)
        if (serialMatch != null) {
            serial = serialMatch.groupValues[1].trim()
        }

        return ExtractedEquipment(
            marca = foundBrand,
            modelo = modelo,
            capacidade = capacidade,
            serial = serial,
            tensao = tensao,
            fluido = fluido,
            tipo = tipo,
            ciclo = ciclo,
            sistema = sistema,
            potenciaW = potenciaW
        )
    }

    private fun escapeJsonString(str: String): String {
        return moshi.adapter(String::class.java).toJson(str)
    }

    private fun extractTextFromResponse(responseJsonStr: String): String? {
        return try {
            val root = JSONObject(responseJsonStr)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val candidate = candidates.optJSONObject(0) ?: return null
            val content = candidate.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val text = part.optString("text", "")
                if (text.isNotBlank()) {
                    sb.append(text)
                }
            }
            sb.toString().takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse candidates JSON", e)
            null
        }
    }

    private fun extractApiErrorMessage(responseJsonStr: String): String {
        if (responseJsonStr.isBlank()) return ""
        return try {
            val root = JSONObject(responseJsonStr)
            val errObj = root.optJSONObject("error")
            val msg = errObj?.optString("message").orEmpty().trim()
            msg.take(180)
        } catch (_: Exception) {
            ""
        }
    }
}
