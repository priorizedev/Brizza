package com.priorizedev.brizza.data.api

import android.util.Log
import com.priorizedev.brizza.BuildConfig
import com.priorizedev.brizza.data.model.HistoricoAssinatura
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Cliente seguro de assinaturas Stripe.
 *
 * Nenhuma chave secreta do Stripe (STRIPE_SECRET_KEY) existe no APK/AAB.
 * Todas as operações de faturamento passam pela Supabase Edge Function `stripe-billing`,
 * autenticada exclusivamente com o JWT do usuário logado no Supabase Auth.
 */
object StripeSyncClient {
    private const val TAG = "StripeSyncClient"
    private const val EDGE_FUNCTION_NAME = "stripe-billing"

    /**
     * Formata um timestamp Unix (em segundos) retornado pelo Stripe para o padrão brasileiro dd/MM/yyyy.
     */
    fun formatStripeTimestamp(epochSeconds: Long): String {
        val millis = epochSeconds * 1000L
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        val tz = if (utcCal.get(Calendar.HOUR_OF_DAY) == 0 &&
            utcCal.get(Calendar.MINUTE) == 0 &&
            utcCal.get(Calendar.SECOND) == 0
        ) {
            TimeZone.getTimeZone("UTC")
        } else {
            TimeZone.getTimeZone("America/Sao_Paulo")
        }
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).apply {
            timeZone = tz
        }
        return sdf.format(Date(millis))
    }

    private fun extractErrorMessage(code: Int, rawErrorBody: String): String {
        val raw = rawErrorBody.trim()
        var apiMsg = raw
        var errCode = ""
        try {
            val json = JSONObject(raw)
            errCode = json.optString("error")
            apiMsg = json.optString("message").ifBlank {
                json.optJSONObject("error")?.optString("message").orEmpty().ifBlank { raw }
            }
        } catch (_: Exception) {
        }
        return when {
            code == 404 && (raw.contains("NOT_FOUND", ignoreCase = true) || raw.contains("not found", ignoreCase = true)) ->
                "Edge Function '$EDGE_FUNCTION_NAME' ainda não foi publicada no Supabase."
            code == 401 ->
                "Sessão expirada. Faça login novamente para consultar sua assinatura."
            errCode == "stripe_not_configured" || code == 503 ->
                "Chave do Stripe ainda não configurada nos Secrets da Edge Function no Supabase."
            errCode == "api_key_expired" || apiMsg.contains("Expired API Key", ignoreCase = true) ->
                "Chave do Stripe expirada no servidor. Atualize o Secret STRIPE_SECRET_KEY no Supabase."
            code == 403 ->
                apiMsg.ifBlank { "Acesso negado à assinatura solicitada (HTTP 403)." }
            apiMsg.isNotBlank() -> apiMsg
            code > 0 -> "Erro no serviço de assinatura (HTTP $code)."
            else -> "Falha de conexão com o servidor de assinaturas."
        }
    }

    private fun isNotConfiguredResponse(code: Int, rawErrorBody: String): Boolean {
        if (code == 503) return true
        return try {
            val json = JSONObject(rawErrorBody)
            json.optString("error") == "stripe_not_configured"
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Consulta no backend (Supabase Edge Function) o status atual da assinatura Stripe
     * do usuário autenticado pelo JWT.
     */
    suspend fun verifySubscriptionDirectly(
        email: String,
        knownCustomerId: String? = null,
        knownSubscriptionId: String? = null
    ): SubscriptionCheckResult {
        return try {
            val payload = JSONObject().apply {
                put("action", "verify_subscription")
                knownCustomerId?.trim()?.takeIf { it.isNotBlank() }?.let { put("knownCustomerId", it) }
                knownSubscriptionId?.trim()?.takeIf { it.isNotBlank() }?.let { put("knownSubscriptionId", it) }
                val annualPriceId = getAnnualPriceId()
                if (annualPriceId.isNotBlank()) put("annualPriceId", annualPriceId)
            }

            Log.i(TAG, "Verificando assinatura via Edge Function '$EDGE_FUNCTION_NAME'")
            val res = SupabaseSyncClient.invokeEdgeFunction(EDGE_FUNCTION_NAME, payload.toString())

            if (!res.isSuccess) {
                if (isNotConfiguredResponse(res.httpCode, res.errorBody)) {
                    return SubscriptionCheckResult.NotConfigured
                }
                val errMsg = extractErrorMessage(res.httpCode, res.errorBody)
                Log.w(TAG, "Falha verify_subscription (HTTP ${res.httpCode}): $errMsg")
                return SubscriptionCheckResult.Error(errMsg)
            }

            val json = JSONObject(res.body)
            when (json.optString("status").lowercase(Locale.ROOT)) {
                "active" -> {
                    val subId = json.optString("subscriptionId")
                    val custId = json.optString("customerId")
                    val planType = json.optString("planType").ifBlank { "PREMIUM" }
                    val periodEnd = if (json.has("currentPeriodEnd") && !json.isNull("currentPeriodEnd")) {
                        json.optLong("currentPeriodEnd", 0L).takeIf { it > 0L }
                    } else null
                    val cardBrand = json.optString("cardBrand").takeIf { it.isNotBlank() && it != "null" }
                    val cardLast4 = json.optString("cardLast4").takeIf { it.isNotBlank() && it != "null" }
                    val paymentMethodType = json.optString("paymentMethodType").takeIf { it.isNotBlank() && it != "null" }
                    val cancelAtPeriodEnd = json.optBoolean("cancelAtPeriodEnd", false)

                    SubscriptionCheckResult.Active(
                        subscriptionId = subId,
                        customerId = custId,
                        planType = planType,
                        currentPeriodEnd = periodEnd,
                        cardBrand = cardBrand,
                        cardLast4 = cardLast4,
                        paymentMethodType = paymentMethodType,
                        cancelAtPeriodEnd = cancelAtPeriodEnd
                    )
                }
                "inactive" -> SubscriptionCheckResult.Inactive(
                    customerId = json.optString("customerId")
                )
                "no_customer" -> SubscriptionCheckResult.NoCustomer
                else -> SubscriptionCheckResult.Error(
                    json.optString("message").ifBlank { "Resposta inesperada ao consultar assinatura." }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao validar assinatura via Edge Function", e)
            SubscriptionCheckResult.Error(e.localizedMessage ?: "Erro na chamada de rede")
        }
    }

    /**
     * Cria uma Checkout Session do Stripe via Supabase Edge Function.
     */
    suspend fun createStripeCheckoutSession(email: String, isAnnualPlan: Boolean): CheckoutSessionResult {
        val priceId = if (isAnnualPlan) getAnnualPriceId() else getMonthlyPriceId()
        if (priceId.startsWith("prod_")) {
            return CheckoutSessionResult.Error("O ID configurado ($priceId) é de um Produto. Informe o ID do Preço (começa com 'price_').")
        }

        return try {
            val payload = JSONObject().apply {
                put("action", "create_checkout")
                put("isAnnualPlan", isAnnualPlan)
                if (priceId.isNotBlank() && priceId != "price_monthly_placeholder" && priceId != "price_annual_placeholder") {
                    put("priceId", priceId)
                }
            }

            Log.i(TAG, "Criando Checkout Session via Edge Function (anual=$isAnnualPlan)")
            val res = SupabaseSyncClient.invokeEdgeFunction(EDGE_FUNCTION_NAME, payload.toString())

            if (!res.isSuccess) {
                if (isNotConfiguredResponse(res.httpCode, res.errorBody)) {
                    return CheckoutSessionResult.NotConfigured
                }
                return CheckoutSessionResult.Error(extractErrorMessage(res.httpCode, res.errorBody))
            }

            val json = JSONObject(res.body)
            val sessionId = json.optString("sessionId")
            val checkoutUrl = json.optString("checkoutUrl")
            if (checkoutUrl.isNotBlank()) {
                CheckoutSessionResult.Success(sessionId, checkoutUrl)
            } else {
                CheckoutSessionResult.Error(
                    json.optString("message").ifBlank { "URL de checkout não retornada pelo servidor." }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao criar checkout session", e)
            CheckoutSessionResult.Error(e.localizedMessage ?: "Falha de conexão com o servidor de pagamentos")
        }
    }

    /**
     * Cria uma sessão do Portal de Faturamento (Billing Portal) do Stripe via Edge Function.
     */
    suspend fun createStripePortalSession(email: String): PortalSessionResult {
        return try {
            val payload = JSONObject().apply {
                put("action", "create_portal")
            }

            Log.i(TAG, "Criando Portal Session via Edge Function")
            val res = SupabaseSyncClient.invokeEdgeFunction(EDGE_FUNCTION_NAME, payload.toString())

            if (!res.isSuccess) {
                if (isNotConfiguredResponse(res.httpCode, res.errorBody)) {
                    return PortalSessionResult.NotConfigured
                }
                return PortalSessionResult.Error(extractErrorMessage(res.httpCode, res.errorBody))
            }

            val json = JSONObject(res.body)
            val portalUrl = json.optString("portalUrl")
            if (portalUrl.isNotBlank()) {
                PortalSessionResult.Success(portalUrl)
            } else {
                PortalSessionResult.Error(
                    json.optString("message").ifBlank { "URL do portal de faturamento não retornada." }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao criar portal billing session", e)
            PortalSessionResult.Error(e.localizedMessage ?: "Falha de rede")
        }
    }

    /**
     * Cancela a renovação automática de uma assinatura no fim do ciclo atual via Edge Function.
     */
    suspend fun cancelSubscriptionRenewal(subscriptionId: String): Boolean {
        val cleanSubId = subscriptionId.trim()
        if (cleanSubId.isBlank()) return false
        return try {
            val payload = JSONObject().apply {
                put("action", "cancel_renewal")
                put("subscriptionId", cleanSubId)
            }
            val res = SupabaseSyncClient.invokeEdgeFunction(EDGE_FUNCTION_NAME, payload.toString())
            if (!res.isSuccess) {
                Log.w(TAG, "Falha ao cancelar renovação (HTTP ${res.httpCode}): ${res.errorBody}")
                return false
            }
            val json = JSONObject(res.body)
            json.optBoolean("success", true)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao cancelar renovação no Stripe", e)
            false
        }
    }

    /**
     * Reativa a renovação automática de uma assinatura via Edge Function.
     */
    suspend fun reactivateSubscriptionRenewal(subscriptionId: String): Boolean {
        val cleanSubId = subscriptionId.trim()
        if (cleanSubId.isBlank()) return false
        return try {
            val payload = JSONObject().apply {
                put("action", "reactivate_renewal")
                put("subscriptionId", cleanSubId)
            }
            val res = SupabaseSyncClient.invokeEdgeFunction(EDGE_FUNCTION_NAME, payload.toString())
            if (!res.isSuccess) {
                Log.w(TAG, "Falha ao reativar renovação (HTTP ${res.httpCode}): ${res.errorBody}")
                return false
            }
            val json = JSONObject(res.body)
            json.optBoolean("success", true)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao reativar renovação no Stripe", e)
            false
        }
    }

    /**
     * Consulta o histórico de assinaturas e faturas pagas no Stripe via Edge Function
     * e converte para a lista de [HistoricoAssinatura] com formatação pt-BR.
     */
    suspend fun fetchBillingHistory(
        email: String,
        usuarioId: String,
        knownCustomerId: String? = null,
        knownSubscriptionId: String? = null
    ): StripeBillingHistoryResult {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return StripeBillingHistoryResult.Success(emptyList())

        return try {
            val payload = JSONObject().apply {
                put("action", "billing_history")
                knownCustomerId?.trim()?.takeIf { it.isNotBlank() }?.let { put("knownCustomerId", it) }
                knownSubscriptionId?.trim()?.takeIf { it.isNotBlank() }?.let { put("knownSubscriptionId", it) }
                val annualPriceId = getAnnualPriceId()
                if (annualPriceId.isNotBlank()) put("annualPriceId", annualPriceId)
            }

            val res = SupabaseSyncClient.invokeEdgeFunction(EDGE_FUNCTION_NAME, payload.toString())
            if (!res.isSuccess) {
                if (isNotConfiguredResponse(res.httpCode, res.errorBody)) {
                    return StripeBillingHistoryResult.NotConfigured
                }
                return StripeBillingHistoryResult.Error(extractErrorMessage(res.httpCode, res.errorBody))
            }

            val json = JSONObject(res.body)
            val resolvedEmail = json.optString("email").takeIf { it.isNotBlank() } ?: cleanEmail
            val items = mutableListOf<HistoricoAssinatura>()

            val subsArr: JSONArray = json.optJSONArray("subscriptions") ?: JSONArray()
            for (i in 0 until subsArr.length()) {
                val obj = subsArr.optJSONObject(i) ?: continue
                val subId = obj.optString("id")
                if (subId.isBlank()) continue
                val startSec = obj.optLong("periodStart", 0L)
                val endSec = obj.optLong("periodEnd", 0L)
                val createdSec = obj.optLong("created", startSec)
                val (refLabel, ym) = if (createdSec > 0L) formatMonthReference(createdSec) else Pair("", "")
                val amountCents = obj.optLong("amountCents", 0L)
                val currency = obj.optString("currency").ifBlank { "brl" }

                items.add(
                    HistoricoAssinatura(
                        id = "sub_$subId",
                        usuarioEmail = resolvedEmail,
                        usuarioId = usuarioId,
                        stripeCustomerId = obj.optString("customerId"),
                        stripeSubscriptionId = subId,
                        stripeInvoiceId = obj.optString("latestInvoiceId"),
                        tipoRegistro = "ASSINATURA",
                        plano = obj.optString("plan").ifBlank { "PREMIUM" },
                        status = obj.optString("statusLabel").ifBlank { "ATIVA" },
                        mesReferencia = refLabel,
                        competenciaYm = ym,
                        valorCentavos = amountCents,
                        valorFormatado = formatCurrencyCents(amountCents, currency),
                        metodoPagamento = obj.optString("paymentMethodType"),
                        cartaoBandeira = obj.optString("cardBrand"),
                        cartaoFinal = obj.optString("cardLast4"),
                        periodoInicio = if (startSec > 0L) formatStripeTimestamp(startSec) else "",
                        periodoFim = if (endSec > 0L) formatStripeTimestamp(endSec) else "",
                        dataPagamento = if (createdSec > 0L) formatStripeTimestamp(createdSec) else "",
                        dataTimestamp = createdSec * 1000L,
                        origem = "STRIPE",
                        faturaUrl = ""
                    )
                )
            }

            val invArr: JSONArray = json.optJSONArray("invoices") ?: JSONArray()
            for (i in 0 until invArr.length()) {
                val obj = invArr.optJSONObject(i) ?: continue
                val invId = obj.optString("id")
                if (invId.isBlank()) continue
                val pStart = obj.optLong("periodStart", 0L)
                val pEnd = obj.optLong("periodEnd", pStart)
                val paidSec = obj.optLong("paidAt", pStart)
                val refEpoch = if (pStart > 0L) pStart else paidSec
                val (mesRef, compYm) = if (refEpoch > 0L) formatMonthReference(refEpoch) else Pair("Pagamento", "")
                val paidAmount = obj.optLong("amountPaid", 0L)
                val currency = obj.optString("currency").ifBlank { "brl" }

                items.add(
                    HistoricoAssinatura(
                        id = "inv_$invId",
                        usuarioEmail = resolvedEmail,
                        usuarioId = usuarioId,
                        stripeCustomerId = obj.optString("customerId"),
                        stripeSubscriptionId = obj.optString("subscriptionId"),
                        stripeInvoiceId = invId,
                        tipoRegistro = "MENSALIDADE",
                        plano = obj.optString("plan").ifBlank { "PREMIUM" },
                        status = "PAGO",
                        mesReferencia = mesRef,
                        competenciaYm = compYm,
                        valorCentavos = paidAmount,
                        valorFormatado = formatCurrencyCents(paidAmount, currency),
                        metodoPagamento = obj.optString("paymentMethodType"),
                        cartaoBandeira = obj.optString("cardBrand"),
                        cartaoFinal = obj.optString("cardLast4"),
                        periodoInicio = if (pStart > 0L) formatStripeTimestamp(pStart) else "",
                        periodoFim = if (pEnd > 0L) formatStripeTimestamp(pEnd) else "",
                        dataPagamento = if (paidSec > 0L) formatStripeTimestamp(paidSec) else "",
                        dataTimestamp = paidSec * 1000L,
                        origem = "STRIPE",
                        faturaUrl = obj.optString("invoiceUrl")
                    )
                )
            }

            StripeBillingHistoryResult.Success(items.sortedByDescending { it.dataTimestamp })
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao buscar histórico de faturamento Stripe: ${e.message}", e)
            StripeBillingHistoryResult.Error(e.localizedMessage ?: "Falha de rede ao consultar histórico Stripe")
        }
    }

    private fun getAnnualPriceId(): String {
        return try {
            BuildConfig.STRIPE_ANNUAL_PRICE_ID.trim().removeSurrounding("\"").removeSurrounding("'")
        } catch (_: Exception) {
            ""
        }
    }

    private fun getMonthlyPriceId(): String {
        return try {
            BuildConfig.STRIPE_MONTHLY_PRICE_ID.trim().removeSurrounding("\"").removeSurrounding("'")
        } catch (_: Exception) {
            ""
        }
    }

    private fun formatCurrencyCents(amountCents: Long, currency: String?): String {
        val cur = currency?.lowercase(Locale.ROOT) ?: "brl"
        val value = amountCents / 100.0
        return if (cur == "brl") {
            val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
            nf.format(value)
        } else {
            String.format(Locale("pt", "BR"), "%s %.2f", cur.uppercase(Locale.ROOT), value)
        }
    }

    private fun formatMonthReference(epochSeconds: Long): Pair<String, String> {
        val millis = epochSeconds * 1000L
        val tz = TimeZone.getTimeZone("America/Sao_Paulo")
        val locale = Locale("pt", "BR")
        val monthFmt = SimpleDateFormat("MMMM/yyyy", locale).apply { timeZone = tz }
        val ymFmt = SimpleDateFormat("yyyy-MM", locale).apply { timeZone = tz }
        val dateObj = Date(millis)
        val label = monthFmt.format(dateObj).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
        return Pair(label, ymFmt.format(dateObj))
    }
}

sealed class StripeBillingHistoryResult {
    object NotConfigured : StripeBillingHistoryResult()
    data class Success(val items: List<HistoricoAssinatura>) : StripeBillingHistoryResult()
    data class Error(val message: String) : StripeBillingHistoryResult()
}

sealed class SubscriptionCheckResult {
    object NotConfigured : SubscriptionCheckResult()
    object NoCustomer : SubscriptionCheckResult()
    data class Inactive(val customerId: String) : SubscriptionCheckResult()
    data class Active(
        val subscriptionId: String,
        val customerId: String,
        val planType: String,
        val currentPeriodEnd: Long? = null,
        val cardBrand: String? = null,
        val cardLast4: String? = null,
        val paymentMethodType: String? = null,
        val cancelAtPeriodEnd: Boolean = false
    ) : SubscriptionCheckResult()
    data class Error(val message: String) : SubscriptionCheckResult()
}

sealed class CheckoutSessionResult {
    object NotConfigured : CheckoutSessionResult()
    data class Success(val sessionId: String, val checkoutUrl: String) : CheckoutSessionResult()
    data class Error(val message: String) : CheckoutSessionResult()
}

sealed class PortalSessionResult {
    object NotConfigured : PortalSessionResult()
    data class Success(val portalUrl: String) : PortalSessionResult()
    data class Error(val message: String) : PortalSessionResult()
}
