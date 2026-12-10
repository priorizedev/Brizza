package com.priorizedev.brizza.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

data class AiUsageRecord(
    val timestamp: Long,
    val accountEmail: String,
    val engine: String,
    val model: String,
    val success: Boolean,
    val httpCode: Int,
    val errorMessage: String,
    val inputTokens: Long,
    val outputTokens: Long,
    val totalTokens: Long,
    val costUsd: Double,
    val costBrl: Double,
    val freeTierModel: Boolean
)

data class AiUsageSummary(
    val accountEmail: String,
    val usdToBrlRate: Double,
    val totalCalls: Int,
    val successCalls: Int,
    val failedCalls: Int,
    val brizzaCalls: Int,
    val existingAiCalls: Int,
    val totalInputTokens: Long,
    val totalOutputTokens: Long,
    val totalTokens: Long,
    val totalCostUsd: Double,
    val totalCostBrl: Double,
    val todayCalls: Int,
    val todayCostBrl: Double,
    val monthCalls: Int,
    val monthCostBrl: Double,
    val recentRecords: List<AiUsageRecord>
)

/**
 * Rastreador local de uso e custo estimado (em USD e BRL) da API de IA.
 * Armazena os dados diretamente no dispositivo via SharedPreferences, por conta,
 * sem realizar qualquer alteração ou gravação no Supabase.
 */
object AiUsageTracker {

    private const val PREFS_NAME = "brizza_ai_usage_prefs"
    private const val APP_PREFS_NAME = "climagest_prefs"
    private const val KEY_USD_TO_BRL = "usd_to_brl_rate"
    private const val DEFAULT_USD_TO_BRL = 5.80
    private const val MAX_HISTORY_ITEMS = 200

    const val ENGINE_BRIZZA_AI = "IA Brizza"
    const val ENGINE_EXISTING_AI = "IA Existente"
    const val MODEL_BRIZZA_FLASH_LITE = "gemini-2.5-flash-lite"

    fun resolveAccountEmail(context: Context, explicitEmail: String? = null): String {
        val candidate = explicitEmail?.trim().orEmpty().ifBlank {
            context.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)
                .getString("logged_in_email", null)
                .orEmpty()
                .trim()
        }
        return if (candidate.isNotBlank()) candidate.lowercase(Locale.ROOT) else "conta_local"
    }

    private fun accountKeyPrefix(accountEmail: String): String {
        val safe = accountEmail.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_@.-]"), "_")
        return "acc_${safe}_"
    }

    fun getUsdToBrlRate(context: Context): Double {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_USD_TO_BRL, null)?.toDoubleOrNull()
        return if (raw != null && raw > 0.0) raw else DEFAULT_USD_TO_BRL
    }

    fun setUsdToBrlRate(context: Context, rate: Double) {
        if (rate <= 0.0) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USD_TO_BRL, String.format(Locale.US, "%.4f", rate))
            .apply()
    }

    /**
     * Retorna o par (preço input USD / 1M tokens, preço output USD / 1M tokens).
     */
    fun getModelPricingUsdPerMillion(modelName: String): Pair<Double, Double> {
        val normalized = modelName.lowercase(Locale.ROOT)
        return when {
            normalized.contains("3.5-flash-lite") -> 0.30 to 2.50
            normalized.contains("2.5-flash-lite") -> 0.10 to 0.40
            normalized.contains("2.0-flash-lite") -> 0.075 to 0.30
            normalized.contains("2.0-flash") -> 0.10 to 0.40
            normalized.contains("1.5-flash") -> 0.075 to 0.30
            normalized.contains("3.5-flash") || normalized.contains("3.6-flash") -> 0.50 to 3.00
            else -> 0.30 to 2.50
        }
    }

    fun calculateCostUsd(modelName: String, inputTokens: Long, outputTokens: Long): Double {
        val (inPerMillion, outPerMillion) = getModelPricingUsdPerMillion(modelName)
        val inCost = (inputTokens.coerceAtLeast(0L) / 1_000_000.0) * inPerMillion
        val outCost = (outputTokens.coerceAtLeast(0L) / 1_000_000.0) * outPerMillion
        return inCost + outCost
    }

    @Synchronized
    fun recordCall(
        context: Context,
        accountEmail: String? = null,
        engine: String,
        model: String,
        success: Boolean,
        httpCode: Int,
        errorMessage: String = "",
        inputTokens: Long = 0L,
        outputTokens: Long = 0L,
        totalTokens: Long = inputTokens + outputTokens
    ): AiUsageRecord {
        val resolvedEmail = resolveAccountEmail(context, accountEmail)
        val rate = getUsdToBrlRate(context)
        val safeIn = inputTokens.coerceAtLeast(0L)
        val safeOut = outputTokens.coerceAtLeast(0L)
        val safeTotal = totalTokens.coerceAtLeast(safeIn + safeOut)
        val costUsd = if (success || safeTotal > 0L) calculateCostUsd(model, safeIn, safeOut) else 0.0
        val costBrl = costUsd * rate
        val isFreeTierModel = model.equals(MODEL_BRIZZA_FLASH_LITE, ignoreCase = true) ||
            model.contains("flash-lite", ignoreCase = true)

        val record = AiUsageRecord(
            timestamp = System.currentTimeMillis(),
            accountEmail = resolvedEmail,
            engine = engine,
            model = model,
            success = success,
            httpCode = httpCode,
            errorMessage = errorMessage.take(240),
            inputTokens = safeIn,
            outputTokens = safeOut,
            totalTokens = safeTotal,
            costUsd = costUsd,
            costBrl = costBrl,
            freeTierModel = isFreeTierModel
        )

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = accountKeyPrefix(resolvedEmail)

        val totalCalls = prefs.getInt("${prefix}total_calls", 0) + 1
        val successCalls = prefs.getInt("${prefix}success_calls", 0) + if (success) 1 else 0
        val failedCalls = prefs.getInt("${prefix}failed_calls", 0) + if (!success) 1 else 0
        val brizzaCalls = prefs.getInt("${prefix}brizza_calls", 0) + if (engine == ENGINE_BRIZZA_AI) 1 else 0
        val existingAiCalls = prefs.getInt("${prefix}existing_ai_calls", 0) + if (engine == ENGINE_EXISTING_AI) 1 else 0
        val accInputTokens = prefs.getLong("${prefix}input_tokens", 0L) + safeIn
        val accOutputTokens = prefs.getLong("${prefix}output_tokens", 0L) + safeOut
        val accTotalTokens = prefs.getLong("${prefix}total_tokens", 0L) + safeTotal
        val prevCostUsd = prefs.getString("${prefix}cost_usd", "0.0")?.toDoubleOrNull() ?: 0.0
        val newCostUsd = prevCostUsd + costUsd

        // Append to local JSON history
        val existingArr = try {
            JSONArray(prefs.getString("${prefix}history", "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        val newArr = JSONArray()
        newArr.put(recordToJson(record))
        val limit = minOf(existingArr.length(), MAX_HISTORY_ITEMS - 1)
        for (i in 0 until limit) {
            newArr.put(existingArr.getJSONObject(i))
        }

        prefs.edit()
            .putInt("${prefix}total_calls", totalCalls)
            .putInt("${prefix}success_calls", successCalls)
            .putInt("${prefix}failed_calls", failedCalls)
            .putInt("${prefix}brizza_calls", brizzaCalls)
            .putInt("${prefix}existing_ai_calls", existingAiCalls)
            .putLong("${prefix}input_tokens", accInputTokens)
            .putLong("${prefix}output_tokens", accOutputTokens)
            .putLong("${prefix}total_tokens", accTotalTokens)
            .putString("${prefix}cost_usd", String.format(Locale.US, "%.10f", newCostUsd))
            .putString("${prefix}history", newArr.toString())
            .apply()

        return record
    }

    @Synchronized
    fun getSummary(context: Context, accountEmail: String? = null): AiUsageSummary {
        val resolvedEmail = resolveAccountEmail(context, accountEmail)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = accountKeyPrefix(resolvedEmail)
        val rate = getUsdToBrlRate(context)

        val totalCalls = prefs.getInt("${prefix}total_calls", 0)
        val successCalls = prefs.getInt("${prefix}success_calls", 0)
        val failedCalls = prefs.getInt("${prefix}failed_calls", 0)
        val brizzaCalls = prefs.getInt("${prefix}brizza_calls", 0)
        val existingAiCalls = prefs.getInt("${prefix}existing_ai_calls", 0)
        val totalInputTokens = prefs.getLong("${prefix}input_tokens", 0L)
        val totalOutputTokens = prefs.getLong("${prefix}output_tokens", 0L)
        val totalTokens = prefs.getLong("${prefix}total_tokens", 0L)
        val totalCostUsd = prefs.getString("${prefix}cost_usd", "0.0")?.toDoubleOrNull() ?: 0.0
        val totalCostBrl = totalCostUsd * rate

        val records = mutableListOf<AiUsageRecord>()
        val rawArr = try {
            JSONArray(prefs.getString("${prefix}history", "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        for (i in 0 until rawArr.length()) {
            val obj = rawArr.optJSONObject(i) ?: continue
            val recUsd = obj.optDouble("costUsd", 0.0)
            records.add(
                AiUsageRecord(
                    timestamp = obj.optLong("timestamp", 0L),
                    accountEmail = obj.optString("accountEmail", resolvedEmail),
                    engine = obj.optString("engine", ENGINE_EXISTING_AI),
                    model = obj.optString("model", ""),
                    success = obj.optBoolean("success", false),
                    httpCode = obj.optInt("httpCode", 0),
                    errorMessage = obj.optString("errorMessage", ""),
                    inputTokens = obj.optLong("inputTokens", 0L),
                    outputTokens = obj.optLong("outputTokens", 0L),
                    totalTokens = obj.optLong("totalTokens", 0L),
                    costUsd = recUsd,
                    costBrl = recUsd * rate,
                    freeTierModel = obj.optBoolean("freeTierModel", false)
                )
            )
        }

        val nowCal = Calendar.getInstance()
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH)
        val currentDay = nowCal.get(Calendar.DAY_OF_YEAR)

        var todayCalls = 0
        var todayCostUsd = 0.0
        var monthCalls = 0
        var monthCostUsd = 0.0

        val recCal = Calendar.getInstance()
        for (rec in records) {
            recCal.timeInMillis = rec.timestamp
            if (recCal.get(Calendar.YEAR) == currentYear && recCal.get(Calendar.MONTH) == currentMonth) {
                monthCalls++
                monthCostUsd += rec.costUsd
                if (recCal.get(Calendar.DAY_OF_YEAR) == currentDay) {
                    todayCalls++
                    todayCostUsd += rec.costUsd
                }
            }
        }

        return AiUsageSummary(
            accountEmail = resolvedEmail,
            usdToBrlRate = rate,
            totalCalls = totalCalls,
            successCalls = successCalls,
            failedCalls = failedCalls,
            brizzaCalls = brizzaCalls,
            existingAiCalls = existingAiCalls,
            totalInputTokens = totalInputTokens,
            totalOutputTokens = totalOutputTokens,
            totalTokens = totalTokens,
            totalCostUsd = totalCostUsd,
            totalCostBrl = totalCostBrl,
            todayCalls = todayCalls,
            todayCostBrl = todayCostUsd * rate,
            monthCalls = monthCalls,
            monthCostBrl = monthCostUsd * rate,
            recentRecords = records
        )
    }

    @Synchronized
    fun clearAccountUsage(context: Context, accountEmail: String? = null) {
        val resolvedEmail = resolveAccountEmail(context, accountEmail)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = accountKeyPrefix(resolvedEmail)
        prefs.edit()
            .remove("${prefix}total_calls")
            .remove("${prefix}success_calls")
            .remove("${prefix}failed_calls")
            .remove("${prefix}brizza_calls")
            .remove("${prefix}existing_ai_calls")
            .remove("${prefix}input_tokens")
            .remove("${prefix}output_tokens")
            .remove("${prefix}total_tokens")
            .remove("${prefix}cost_usd")
            .remove("${prefix}history")
            .apply()
    }

    private fun recordToJson(r: AiUsageRecord): JSONObject {
        return JSONObject().apply {
            put("timestamp", r.timestamp)
            put("accountEmail", r.accountEmail)
            put("engine", r.engine)
            put("model", r.model)
            put("success", r.success)
            put("httpCode", r.httpCode)
            put("errorMessage", r.errorMessage)
            put("inputTokens", r.inputTokens)
            put("outputTokens", r.outputTokens)
            put("totalTokens", r.totalTokens)
            put("costUsd", r.costUsd)
            put("costBrl", r.costBrl)
            put("freeTierModel", r.freeTierModel)
        }
    }
}
