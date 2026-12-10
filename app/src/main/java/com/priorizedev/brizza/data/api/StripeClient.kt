package com.priorizedev.brizza.data.api

import android.util.Log
import com.priorizedev.brizza.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

// 1. Stripe API Input/Output Models
data class StripeCustomerList(
    @Json(name = "object") val obj: String?,
    @Json(name = "data") val data: List<StripeCustomer>?,
    @Json(name = "has_more") val hasMore: Boolean? = false
)

data class StripeCustomer(
    @Json(name = "id") val id: String,
    @Json(name = "email") val email: String?
)

data class StripeSubscriptionList(
    @Json(name = "object") val obj: String?,
    @Json(name = "data") val data: List<StripeSubscription>?,
    @Json(name = "has_more") val hasMore: Boolean? = false
)

data class StripeSubscription(
    @Json(name = "id") val id: String,
    @Json(name = "status") val status: String, // "active", "trialing", "past_due", "unpaid", "canceled"
    @Json(name = "customer") val customer: String,
    @Json(name = "items") val items: StripeSubscriptionItems? = null,
    @Json(name = "current_period_end") val currentPeriodEnd: Long? = null,
    @Json(name = "current_period_start") val currentPeriodStart: Long? = null,
    @Json(name = "billing_cycle_anchor") val billingCycleAnchor: Long? = null,
    @Json(name = "trial_end") val trialEnd: Long? = null,
    @Json(name = "cancel_at") val cancelAt: Long? = null,
    @Json(name = "cancel_at_period_end") val cancelAtPeriodEnd: Boolean? = false,
    @Json(name = "canceled_at") val canceledAt: Long? = null,
    @Json(name = "created") val created: Long? = null,
    @Json(name = "start_date") val startDate: Long? = null,
    @Json(name = "default_payment_method") val defaultPaymentMethod: String? = null,
    @Json(name = "latest_invoice") val latestInvoice: String? = null
)

data class StripeSubscriptionItems(
    @Json(name = "data") val data: List<StripeSubscriptionItem>? = null
)

data class StripeSubscriptionItem(
    @Json(name = "id") val id: String? = null,
    @Json(name = "price") val price: StripePrice? = null,
    @Json(name = "plan") val plan: StripePlan? = null,
    @Json(name = "current_period_end") val currentPeriodEnd: Long? = null,
    @Json(name = "current_period_start") val currentPeriodStart: Long? = null
)

data class StripePrice(
    @Json(name = "id") val id: String? = null,
    @Json(name = "unit_amount") val unitAmount: Long? = null,
    @Json(name = "currency") val currency: String? = null,
    @Json(name = "recurring") val recurring: StripeRecurring? = null
)

data class StripePlan(
    @Json(name = "id") val id: String? = null,
    @Json(name = "amount") val amount: Long? = null,
    @Json(name = "currency") val currency: String? = null,
    @Json(name = "interval") val interval: String? = null,
    @Json(name = "interval_count") val intervalCount: Int? = null
)

data class StripeRecurring(
    @Json(name = "interval") val interval: String? = null, // "month", "year"
    @Json(name = "interval_count") val intervalCount: Int? = null
)

data class StripeCheckoutSession(
    @Json(name = "id") val id: String,
    @Json(name = "url") val url: String?
)

data class StripePortalSession(
    @Json(name = "id") val id: String,
    @Json(name = "url") val url: String?
)

data class StripePaymentMethodsList(
    @Json(name = "object") val obj: String?,
    @Json(name = "data") val data: List<StripePaymentMethod>?
)

data class StripePaymentMethod(
    @Json(name = "id") val id: String,
    @Json(name = "type") val type: String?,
    @Json(name = "card") val card: StripeCardDetails? = null
)

data class StripeCardDetails(
    @Json(name = "brand") val brand: String?,
    @Json(name = "last4") val last4: String?
)

data class StripePaymentMethodDetails(
    @Json(name = "type") val type: String? = null,
    @Json(name = "card") val card: StripeCardDetails? = null
)

data class StripeCharge(
    @Json(name = "id") val id: String,
    @Json(name = "paid") val paid: Boolean? = false,
    @Json(name = "status") val status: String? = null,
    @Json(name = "created") val created: Long? = null,
    @Json(name = "payment_method") val paymentMethod: String? = null,
    @Json(name = "payment_method_details") val paymentMethodDetails: StripePaymentMethodDetails? = null
)

data class StripeChargeList(
    @Json(name = "data") val data: List<StripeCharge>? = null
)

data class StripePaymentIntent(
    @Json(name = "id") val id: String,
    @Json(name = "status") val status: String? = null,
    @Json(name = "created") val created: Long? = null,
    @Json(name = "payment_method") val paymentMethod: String? = null,
    @Json(name = "payment_method_types") val paymentMethodTypes: List<String>? = null,
    @Json(name = "latest_charge") val latestCharge: String? = null
)

data class StripePaymentIntentList(
    @Json(name = "data") val data: List<StripePaymentIntent>? = null
)

data class StripePeriod(
    @Json(name = "start") val start: Long? = null,
    @Json(name = "end") val end: Long? = null
)

data class StripeInvoiceLineItem(
    @Json(name = "id") val id: String? = null,
    @Json(name = "amount") val amount: Long? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "period") val period: StripePeriod? = null
)

data class StripeInvoiceLineList(
    @Json(name = "data") val data: List<StripeInvoiceLineItem>? = null
)

data class StripeInvoiceStatusTransitions(
    @Json(name = "paid_at") val paidAt: Long? = null
)

data class StripeInvoice(
    @Json(name = "id") val id: String,
    @Json(name = "status") val status: String? = null,
    @Json(name = "customer") val customer: String? = null,
    @Json(name = "subscription") val subscription: String? = null,
    @Json(name = "charge") val charge: String? = null,
    @Json(name = "payment_intent") val paymentIntent: String? = null,
    @Json(name = "amount_paid") val amountPaid: Long? = null,
    @Json(name = "currency") val currency: String? = null,
    @Json(name = "created") val created: Long? = null,
    @Json(name = "period_start") val periodStart: Long? = null,
    @Json(name = "period_end") val periodEnd: Long? = null,
    @Json(name = "billing_reason") val billingReason: String? = null,
    @Json(name = "hosted_invoice_url") val hostedInvoiceUrl: String? = null,
    @Json(name = "invoice_pdf") val invoicePdf: String? = null,
    @Json(name = "status_transitions") val statusTransitions: StripeInvoiceStatusTransitions? = null,
    @Json(name = "lines") val lines: StripeInvoiceLineList? = null
)

data class StripeInvoiceList(
    @Json(name = "data") val data: List<StripeInvoice>? = null
)

// 2. Retrofit Interface for Stripe v1 API
interface StripeApi {
    @GET("v1/customers")
    suspend fun findCustomersByEmail(
        @Header("Authorization") authHeader: String,
        @Query("email") email: String,
        @Query("limit") limit: Int = 100
    ): Response<StripeCustomerList>

    @GET("v1/customers")
    suspend fun listCustomers(
        @Header("Authorization") authHeader: String,
        @Query("limit") limit: Int = 100,
        @Query("starting_after") startingAfter: String? = null
    ): Response<StripeCustomerList>

    @GET("v1/subscriptions")
    suspend fun getSubscriptions(
        @Header("Authorization") authHeader: String,
        @Query("customer") customerId: String,
        @Query("status") status: String = "all",
        @Query("limit") limit: Int = 100
    ): Response<StripeSubscriptionList>

    @GET("v1/subscriptions/{subscription_id}")
    suspend fun getSubscriptionById(
        @Header("Authorization") authHeader: String,
        @Path("subscription_id") subscriptionId: String
    ): Response<StripeSubscription>

    @GET("v1/payment_methods")
    suspend fun getCustomerPaymentMethods(
        @Header("Authorization") authHeader: String,
        @Query("customer") customerId: String,
        @Query("type") type: String? = null
    ): Response<StripePaymentMethodsList>

    @GET("v1/payment_methods/{payment_method_id}")
    suspend fun getPaymentMethodById(
        @Header("Authorization") authHeader: String,
        @Path("payment_method_id") paymentMethodId: String
    ): Response<StripePaymentMethod>

    @GET("v1/invoices/{invoice_id}")
    suspend fun getInvoiceById(
        @Header("Authorization") authHeader: String,
        @Path("invoice_id") invoiceId: String
    ): Response<StripeInvoice>

    @GET("v1/invoices")
    suspend fun getInvoices(
        @Header("Authorization") authHeader: String,
        @Query("subscription") subscriptionId: String,
        @Query("status") status: String = "paid",
        @Query("limit") limit: Int = 5
    ): Response<StripeInvoiceList>

    @GET("v1/invoices")
    suspend fun getInvoicesByCustomer(
        @Header("Authorization") authHeader: String,
        @Query("customer") customerId: String,
        @Query("status") status: String? = "paid",
        @Query("limit") limit: Int = 100
    ): Response<StripeInvoiceList>

    @GET("v1/charges/{charge_id}")
    suspend fun getChargeById(
        @Header("Authorization") authHeader: String,
        @Path("charge_id") chargeId: String
    ): Response<StripeCharge>

    @GET("v1/charges")
    suspend fun getCustomerCharges(
        @Header("Authorization") authHeader: String,
        @Query("customer") customerId: String,
        @Query("limit") limit: Int = 10
    ): Response<StripeChargeList>

    @GET("v1/payment_intents/{payment_intent_id}")
    suspend fun getPaymentIntentById(
        @Header("Authorization") authHeader: String,
        @Path("payment_intent_id") paymentIntentId: String
    ): Response<StripePaymentIntent>

    @GET("v1/payment_intents")
    suspend fun getCustomerPaymentIntents(
        @Header("Authorization") authHeader: String,
        @Query("customer") customerId: String,
        @Query("limit") limit: Int = 10
    ): Response<StripePaymentIntentList>

    @FormUrlEncoded
    @POST("v1/checkout/sessions")
    suspend fun createCheckoutSession(
        @Header("Authorization") authHeader: String,
        @Header("Stripe-Version") stripeVersion: String? = null,
        @FieldMap fields: Map<String, String>
    ): Response<StripeCheckoutSession>

    @FormUrlEncoded
    @POST("v1/billing_portal/sessions")
    suspend fun createPortalSession(
        @Header("Authorization") authHeader: String,
        @Field("customer") customerId: String,
        @Field("return_url") returnUrl: String
    ): Response<StripePortalSession>

    @FormUrlEncoded
    @POST("v1/subscriptions/{subscription_id}")
    suspend fun updateSubscription(
        @Header("Authorization") authHeader: String,
        @Path("subscription_id") subscriptionId: String,
        @Field("cancel_at_period_end") cancelAtPeriodEnd: Boolean
    ): Response<StripeSubscription>
}

// 3. Singleton StripeSyncClient
object StripeSyncClient {
    private const val TAG = "StripeSyncClient"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun getStripeApi(): StripeApi? {
        return try {
            Retrofit.Builder()
                .baseUrl("https://api.stripe.com/")
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(StripeApi::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao instanciar API do Stripe: ${e.message}", e)
            null
        }
    }

    private fun getStripeAuthHeader(): String? {
        return try {
            val secretKey = BuildConfig.STRIPE_SECRET_KEY.trim().removeSurrounding("\"").removeSurrounding("'")
            if (secretKey.isBlank() || secretKey == "sk_test_placeholder" || secretKey.startsWith("YOUR_")) {
                null
            } else {
                "Bearer $secretKey"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro lendo STRIPE_SECRET_KEY: ${e.message}", e)
            null
        }
    }

    /**
     * Formata um timestamp Unix (em segundos) retornado pela API do Stripe para o padrão brasileiro dd/MM/yyyy.
     */
    fun formatStripeTimestamp(epochSeconds: Long): String {
        val millis = epochSeconds * 1000L
        val utcCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        val tz = if (utcCal.get(java.util.Calendar.HOUR_OF_DAY) == 0 &&
            utcCal.get(java.util.Calendar.MINUTE) == 0 &&
            utcCal.get(java.util.Calendar.SECOND) == 0
        ) {
            java.util.TimeZone.getTimeZone("UTC")
        } else {
            java.util.TimeZone.getTimeZone("America/Sao_Paulo")
        }
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("pt", "BR")).apply {
            timeZone = tz
        }
        return sdf.format(java.util.Date(millis))
    }

    /**
     * Caso a versão da API do Stripe não retorne current_period_end diretamente na assinatura ou no item,
     * calcula o fim do período atual exclusivamente a partir do ciclo da própria assinatura no Stripe
     * (current_period_start / billing_cycle_anchor + interval do plano no Stripe).
     */
    private fun resolveSubscriptionPeriodEndSeconds(sub: StripeSubscription): Long? {
        // 1. Campo direto current_period_end na assinatura
        sub.currentPeriodEnd?.takeIf { it > 0L }?.let { return it }

        // 2. Campo current_period_end nos itens da assinatura (Stripe API 2025-03-31.basil+)
        val itemPeriodEnd = sub.items?.data
            ?.mapNotNull { it.currentPeriodEnd }
            ?.filter { it > 0L }
            ?.maxOrNull()
        if (itemPeriodEnd != null) return itemPeriodEnd

        // 3. Caso esteja em período de avaliação (trialing) ou com cancelamento agendado (cancel_at)
        if (sub.status == "trialing") {
            sub.trialEnd?.takeIf { it > 0L }?.let { return it }
        }
        sub.cancelAt?.takeIf { it > 0L }?.let { return it }
        sub.trialEnd?.takeIf { it > 0L }?.let { return it }

        // 4. Fallback estritamente baseado nos timestamps da assinatura no Stripe (current_period_start / billing_cycle_anchor)
        val item = sub.items?.data?.firstOrNull()
        val interval = item?.price?.recurring?.interval ?: item?.plan?.interval ?: "month"
        val intervalCount = (item?.price?.recurring?.intervalCount ?: item?.plan?.intervalCount ?: 1).coerceAtLeast(1)
        val anchorSec = sub.currentPeriodStart
            ?: item?.currentPeriodStart
            ?: sub.billingCycleAnchor
            ?: sub.startDate
            ?: sub.created
            ?: return null

        if (anchorSec <= 0L) return null

        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = anchorSec * 1000L
        }
        val nowMillis = System.currentTimeMillis()
        val calendarField = when (interval.lowercase()) {
            "year" -> java.util.Calendar.YEAR
            "week" -> java.util.Calendar.WEEK_OF_YEAR
            "day" -> java.util.Calendar.DAY_OF_YEAR
            else -> java.util.Calendar.MONTH
        }
        var safetyCounter = 0
        while (cal.timeInMillis <= nowMillis && safetyCounter < 120) {
            cal.add(calendarField, intervalCount)
            safetyCounter++
        }
        return cal.timeInMillis / 1000L
    }

    private fun extractStripeErrorMessage(code: Int, rawErrorBody: String?, fallbackMsg: String?): String {
        val raw = rawErrorBody?.takeIf { it.isNotBlank() } ?: fallbackMsg.orEmpty()
        var apiMsg = raw
        var errCode = ""
        try {
            val errObj = org.json.JSONObject(raw).optJSONObject("error")
            if (errObj != null) {
                apiMsg = errObj.optString("message").ifBlank { raw }
                errCode = errObj.optString("code")
            }
        } catch (_: Exception) {
        }
        return when {
            errCode == "api_key_expired" || apiMsg.contains("Expired API Key", ignoreCase = true) ->
                "Chave STRIPE_SECRET_KEY expirada no Stripe (HTTP 401). Gere uma nova chave secreta no painel do Stripe e atualize nos Secrets do AI Studio."
            code == 401 -> "Chave STRIPE_SECRET_KEY inválida ou sem autenticação (HTTP 401): $apiMsg"
            code == 403 -> "Chave Stripe sem permissão para consultar assinaturas (HTTP 403): $apiMsg"
            else -> "Erro Stripe HTTP $code: $apiMsg"
        }
    }

    private fun isSubscriptionStatusActive(status: String): Boolean {
        return status == "active" || status == "trialing" || status == "past_due"
    }

    /**
     * Searches Stripe for a customer with the given email, retrieves their subscription list,
     * and returns the active plan and exact Stripe billing period end.
     */
    suspend fun verifySubscriptionDirectly(
        email: String,
        knownCustomerId: String? = null,
        knownSubscriptionId: String? = null
    ): SubscriptionCheckResult {
        val api = getStripeApi() ?: return SubscriptionCheckResult.Error("API Stripe não inicializada")
        val authHeader = getStripeAuthHeader() ?: return SubscriptionCheckResult.NotConfigured
        val cleanEmail = email.trim()

        try {
            Log.i(TAG, "Verificando assinatura via Stripe API para: $cleanEmail (custId=$knownCustomerId, subId=$knownSubscriptionId)")
            val verifiedCustomerIds = LinkedHashSet<String>()
            val activeSubscriptions = mutableListOf<StripeSubscription>()
            var lastApiError: String? = null

            // 0. Se já conhecemos um stripe_subscription_id salvo, consulta diretamente no Stripe primeiro
            val cleanKnownSubId = knownSubscriptionId?.trim()?.takeIf { it.isNotBlank() }
            if (cleanKnownSubId != null) {
                val subRes = api.getSubscriptionById(authHeader, cleanKnownSubId)
                if (subRes.isSuccessful) {
                    val sub = subRes.body()
                    if (sub != null) {
                        if (sub.customer.isNotBlank()) {
                            verifiedCustomerIds.add(sub.customer)
                        }
                        if (isSubscriptionStatusActive(sub.status)) {
                            activeSubscriptions.add(sub)
                        } else {
                            Log.i(TAG, "Assinatura conhecida ${sub.id} está com status='${sub.status}'")
                        }
                    }
                } else if (subRes.code() == 404) {
                    // ID de assinatura antigo (ex.: de outra conta Stripe ou modo teste/produção) não deve bloquear verificação por e-mail
                    Log.i(TAG, "Assinatura conhecida ($cleanKnownSubId) não existe nesta conta Stripe (404). Seguindo busca por e-mail.")
                } else {
                    val err = extractStripeErrorMessage(subRes.code(), subRes.errorBody()?.string(), subRes.message())
                    Log.w(TAG, "Falha ao consultar assinatura conhecida ($cleanKnownSubId): $err")
                    lastApiError = err
                }
            }

            // 1. Busca clientes pelo e-mail (exato e lowercase)
            val customersRes = api.findCustomersByEmail(authHeader, cleanEmail, 100)
            if (customersRes.isSuccessful) {
                customersRes.body()?.data?.forEach { verifiedCustomerIds.add(it.id) }
            } else {
                val err = extractStripeErrorMessage(customersRes.code(), customersRes.errorBody()?.string(), customersRes.message())
                Log.w(TAG, "Falha findCustomersByEmail ($cleanEmail): $err")
                lastApiError = lastApiError ?: err
            }

            if (cleanEmail != cleanEmail.lowercase()) {
                val lowerRes = api.findCustomersByEmail(authHeader, cleanEmail.lowercase(), 100)
                if (lowerRes.isSuccessful) {
                    lowerRes.body()?.data?.forEach { verifiedCustomerIds.add(it.id) }
                } else if (lastApiError == null) {
                    lastApiError = extractStripeErrorMessage(lowerRes.code(), lowerRes.errorBody()?.string(), lowerRes.message())
                }
            }

            // Fallback case-insensitive paginado caso o email no Stripe tenha capitalização diferente
            if (verifiedCustomerIds.isEmpty() && lastApiError == null) {
                var startingAfter: String? = null
                var pagesChecked = 0
                while (pagesChecked < 5) {
                    val listRes = api.listCustomers(authHeader, 100, startingAfter)
                    if (!listRes.isSuccessful) {
                        lastApiError = extractStripeErrorMessage(listRes.code(), listRes.errorBody()?.string(), listRes.message())
                        break
                    }
                    val body = listRes.body()
                    val list = body?.data.orEmpty()
                    list.filter { it.email?.trim()?.equals(cleanEmail, ignoreCase = true) == true }
                        .forEach { verifiedCustomerIds.add(it.id) }
                    if (verifiedCustomerIds.isNotEmpty() || body?.hasMore != true || list.isEmpty()) {
                        break
                    }
                    startingAfter = list.last().id
                    pagesChecked++
                }
            }

            // 2. Consulta todas as assinaturas de todos os clientes encontrados nesta conta Stripe
            for (custId in verifiedCustomerIds) {
                val subsRes = api.getSubscriptions(authHeader, custId, "all", 100)
                if (subsRes.isSuccessful) {
                    val subs = subsRes.body()?.data ?: emptyList()
                    subs.filter { isSubscriptionStatusActive(it.status) }
                        .forEach { sub ->
                            if (activeSubscriptions.none { it.id == sub.id }) {
                                activeSubscriptions.add(sub)
                            }
                        }
                } else {
                    val err = extractStripeErrorMessage(subsRes.code(), subsRes.errorBody()?.string(), subsRes.message())
                    Log.w(TAG, "Falha getSubscriptions ($custId): $err")
                    lastApiError = lastApiError ?: err
                }
            }

            // 2b. Se há um customer_id salvo que ainda não foi consultado, verifica (ignorando 404 de conta antiga)
            val cleanKnownCustId = knownCustomerId?.trim()?.takeIf { it.isNotBlank() }
            if (cleanKnownCustId != null && cleanKnownCustId !in verifiedCustomerIds) {
                val knownCustSubsRes = api.getSubscriptions(authHeader, cleanKnownCustId, "all", 100)
                if (knownCustSubsRes.isSuccessful) {
                    verifiedCustomerIds.add(cleanKnownCustId)
                    val subs = knownCustSubsRes.body()?.data ?: emptyList()
                    subs.filter { isSubscriptionStatusActive(it.status) }
                        .forEach { sub ->
                            if (activeSubscriptions.none { it.id == sub.id }) {
                                activeSubscriptions.add(sub)
                            }
                        }
                } else if (knownCustSubsRes.code() == 404) {
                    Log.i(TAG, "Customer conhecido ($cleanKnownCustId) não existe nesta conta Stripe (404). Ignorando ID legado.")
                } else {
                    val err = extractStripeErrorMessage(knownCustSubsRes.code(), knownCustSubsRes.errorBody()?.string(), knownCustSubsRes.message())
                    Log.w(TAG, "Falha getSubscriptions para customer conhecido ($cleanKnownCustId): $err")
                    lastApiError = lastApiError ?: err
                }
            }

            val activeSubscription = activeSubscriptions.maxByOrNull { sub ->
                resolveSubscriptionPeriodEndSeconds(sub) ?: sub.created ?: 0L
            }

            if (activeSubscription != null) {
                // Subscription active! Determine plan type (Monthly or Annual)
                val item = activeSubscription.items?.data?.firstOrNull()
                val priceId = (item?.price?.id ?: item?.plan?.id ?: "").trim()
                val interval = item?.price?.recurring?.interval ?: item?.plan?.interval ?: ""
                val annualPriceId = try {
                    BuildConfig.STRIPE_ANNUAL_PRICE_ID.trim().removeSurrounding("\"").removeSurrounding("'")
                } catch (_: Exception) {
                    ""
                }

                val plan = if (interval == "year" || (annualPriceId.isNotBlank() && priceId == annualPriceId)) {
                    "ANUAL"
                } else {
                    "PREMIUM"
                }

                val resolvedPayment = resolvePaymentMethodForSubscription(
                    api = api,
                    authHeader = authHeader,
                    subscription = activeSubscription
                )

                val currentPeriodEndSec = resolveSubscriptionPeriodEndSeconds(activeSubscription)
                val isCanceledAtPeriodEnd = activeSubscription.cancelAtPeriodEnd == true ||
                    activeSubscription.canceledAt != null ||
                    activeSubscription.status == "canceled"

                Log.i(
                    TAG,
                    "Assinatura ativa detectada: ID ${activeSubscription.id}, Status ${activeSubscription.status}, Plano: $plan, Fim Periodo: $currentPeriodEndSec, CancelAtPeriodEnd: $isCanceledAtPeriodEnd, Metodo: ${resolvedPayment.paymentMethodType}, Cartao: ${resolvedPayment.cardBrand} •••• ${resolvedPayment.cardLast4}"
                )
                return SubscriptionCheckResult.Active(
                    subscriptionId = activeSubscription.id,
                    customerId = activeSubscription.customer,
                    planType = plan,
                    currentPeriodEnd = currentPeriodEndSec,
                    cardBrand = resolvedPayment.cardBrand,
                    cardLast4 = resolvedPayment.cardLast4,
                    paymentMethodType = resolvedPayment.paymentMethodType,
                    cancelAtPeriodEnd = isCanceledAtPeriodEnd
                )
            }

            // NUNCA retornar NoCustomer/Inactive se houve erro na comunicação ou chave/modo Stripe incompatível!
            if (lastApiError != null) {
                Log.w(TAG, "Retornando Erro Stripe em vez de rebaixar para FREE: $lastApiError")
                return SubscriptionCheckResult.Error(lastApiError)
            }

            if (verifiedCustomerIds.isEmpty()) {
                Log.i(TAG, "Nenhum cliente Stripe com e-mail $cleanEmail cadastrado.")
                return SubscriptionCheckResult.NoCustomer
            }

            Log.i(TAG, "Cliente existe no Stripe mas não tem nenhuma assinatura ativa.")
            return SubscriptionCheckResult.Inactive(customerId = verifiedCustomerIds.first())
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao validar subscrição diretamente do Stripe", e)
            return SubscriptionCheckResult.Error(e.localizedMessage ?: "Erro na chamada de rede")
        }
    }

    /**
     * Creates a Stripe Checkout Session for subscription
     */
    suspend fun createStripeCheckoutSession(email: String, isAnnualPlan: Boolean): CheckoutSessionResult {
        val api = getStripeApi() ?: return CheckoutSessionResult.Error("API Stripe não inicializada")
        val authHeader = getStripeAuthHeader() ?: return CheckoutSessionResult.NotConfigured

        val rawPriceId = if (isAnnualPlan) {
            try { BuildConfig.STRIPE_ANNUAL_PRICE_ID } catch (e: Exception) { "" }
        } else {
            try { BuildConfig.STRIPE_MONTHLY_PRICE_ID } catch (e: Exception) { "" }
        }
        val priceId = rawPriceId.trim().removeSurrounding("\"").removeSurrounding("'")

        if (priceId.isBlank() || priceId == "price_monthly_placeholder" || priceId == "price_annual_placeholder") {
            return CheckoutSessionResult.Error("ID de Preço do Stripe não configurado. Verifique os Secrets do AI Studio.")
        }
        if (priceId.startsWith("prod_")) {
            return CheckoutSessionResult.Error("O ID configurado ($priceId) é de um Produto. No Stripe, informe o ID do Preço (que começa com 'price_')!")
        }

        try {
            Log.i(TAG, "Criando Checkout Session para: $email com PriceID: $priceId")
            val successUrl = "https://www.appbrizza.com.br/plano-ativado"

            val fields = mutableMapOf(
                "success_url" to successUrl,
                "cancel_url" to "$successUrl?cancel=true",
                "mode" to "subscription",
                "line_items[0][price]" to priceId,
                "line_items[0][quantity]" to "1"
            )

            val cleanEmail = email.trim()
            if (cleanEmail.isNotBlank() && cleanEmail.contains("@")) {
                fields["customer_email"] = cleanEmail
            }

            val brandedFields = fields.toMutableMap().apply {
                this["branding_settings[display_name]"] = "Assinatura Brizza"
            }

            var response = api.createCheckoutSession(
                authHeader = authHeader,
                stripeVersion = "2025-09-30.clover",
                fields = brandedFields
            )

            if (!response.isSuccessful && response.code() == 400) {
                val firstErrBody = response.errorBody()?.string().orEmpty()
                if (firstErrBody.contains("branding_settings", ignoreCase = true) ||
                    firstErrBody.contains("Stripe-Version", ignoreCase = true)
                ) {
                    Log.w(TAG, "Fallback checkout sem branding_settings: $firstErrBody")
                    response = api.createCheckoutSession(
                        authHeader = authHeader,
                        stripeVersion = null,
                        fields = fields
                    )
                } else {
                    // Preserve error message if 400 was for another reason
                    val cleanMsgFallback = try {
                        val json = org.json.JSONObject(firstErrBody)
                        json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() } ?: firstErrBody
                    } catch (_: Exception) {
                        firstErrBody.ifBlank { response.message() }
                    }
                    Log.e(TAG, "Erro Stripe Checkout: code=${response.code()} body=$firstErrBody")
                    return CheckoutSessionResult.Error(cleanMsgFallback)
                }
            }

            if (response.isSuccessful && response.body() != null) {
                val session = response.body()!!
                if (!session.url.isNullOrBlank()) {
                    return CheckoutSessionResult.Success(session.id, session.url)
                }
            }

            val errBody = response.errorBody()?.string() ?: response.message()
            Log.e(TAG, "Erro Stripe Checkout: code=${response.code()} body=$errBody")
            val cleanMsg = try {
                val json = org.json.JSONObject(errBody)
                val errObj = json.optJSONObject("error")
                val apiMsg = errObj?.optString("message") ?: errBody
                when {
                    response.code() == 401 || response.code() == 403 -> extractStripeErrorMessage(response.code(), errBody, response.message())
                    apiMsg.contains("cannot currently make", ignoreCase = true) -> "Esta conta do Stripe ainda não está liberada para cobranças reais. Finalize a verificação/ativação no painel do Stripe."
                    apiMsg.contains("No such price", ignoreCase = true) -> "Preço '$priceId' não encontrado no Stripe. Verifique se o Price ID e a Chave pertencem ao mesmo modo (Teste ou Produção)."
                    else -> apiMsg
                }
            } catch (e: Exception) {
                if (response.code() == 401 || response.code() == 403) {
                    extractStripeErrorMessage(response.code(), errBody, response.message())
                } else {
                    errBody
                }
            }
            return CheckoutSessionResult.Error(cleanMsg)
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao criar checkout session", e)
            return CheckoutSessionResult.Error(e.localizedMessage ?: "Falha de conexão com o Stripe")
        }
    }

    /**
     * Creates a Stripe Customer Portal session (Billing Portal)
     */
    suspend fun createStripePortalSession(email: String): PortalSessionResult {
        val api = getStripeApi() ?: return PortalSessionResult.Error("API Stripe não inicializada")
        val authHeader = getStripeAuthHeader() ?: return PortalSessionResult.NotConfigured

        try {
            Log.i(TAG, "Criando Portal Session para e-mail: $email")
            // 1. Find customer by email
            val customersRes = api.findCustomersByEmail(authHeader, email)
            if (!customersRes.isSuccessful) {
                val errBody = customersRes.errorBody()?.string() ?: customersRes.message()
                return PortalSessionResult.Error("Falha ao buscar cliente Stripe: $errBody")
            }

            val customers = customersRes.body()?.data ?: emptyList()
            if (customers.isEmpty()) {
                return PortalSessionResult.Error("Nenhum cliente cadastrado no Stripe encontrado para o e-mail $email")
            }

            val customerId = customers.first().id
            val returnUrl = "https://www.priorizeplanilhas.com.br/sst-de-bolso"

            val response = api.createPortalSession(
                authHeader = authHeader,
                customerId = customerId,
                returnUrl = returnUrl
            )

            if (response.isSuccessful && response.body() != null) {
                val session = response.body()!!
                if (!session.url.isNullOrBlank()) {
                    return PortalSessionResult.Success(session.url)
                }
            }

            val errBody = response.errorBody()?.string() ?: response.message()
            return PortalSessionResult.Error("Erro ao criar portal billing Stripe: $errBody")
        } catch (e: Exception) {
            Log.e(TAG, "Exceção ao criar portal billing session", e)
            return PortalSessionResult.Error(e.localizedMessage ?: "Falha de rede")
        }
    }

    /**
     * Cancels automatic renewal for a subscription at period end
     */
    suspend fun cancelSubscriptionRenewal(subscriptionId: String): Boolean {
        val api = getStripeApi() ?: return false
        val authHeader = getStripeAuthHeader() ?: return false
        return try {
            val response = api.updateSubscription(
                authHeader = authHeader,
                subscriptionId = subscriptionId,
                cancelAtPeriodEnd = true
            )
            response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao cancelar renovação no Stripe", e)
            false
        }
    }

    /**
     * Reactivates automatic renewal for a subscription
     */
    suspend fun reactivateSubscriptionRenewal(subscriptionId: String): Boolean {
        val api = getStripeApi() ?: return false
        val authHeader = getStripeAuthHeader() ?: return false
        return try {
            val response = api.updateSubscription(
                authHeader = authHeader,
                subscriptionId = subscriptionId,
                cancelAtPeriodEnd = false
            )
            response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao reativar renovação no Stripe", e)
            false
        }
    }
    private data class ResolvedPaymentMethod(
        val paymentMethodType: String? = null,
        val cardBrand: String? = null,
        val cardLast4: String? = null
    )

    private fun normalizeCardBrand(brand: String?): String? {
        return brand?.trim()?.takeIf { it.isNotBlank() }?.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString()
        }
    }

    private fun resolvedFromTypeAndCard(type: String?, card: StripeCardDetails?): ResolvedPaymentMethod? {
        val cleanType = type?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
        return when (cleanType) {
            "pix" -> ResolvedPaymentMethod(paymentMethodType = "PIX")
            "boleto" -> ResolvedPaymentMethod(paymentMethodType = "BOLETO")
            "link" -> ResolvedPaymentMethod(
                paymentMethodType = if (card != null) "CARD" else "LINK",
                cardBrand = normalizeCardBrand(card?.brand),
                cardLast4 = card?.last4
            )
            "card" -> ResolvedPaymentMethod(
                paymentMethodType = "CARD",
                cardBrand = normalizeCardBrand(card?.brand),
                cardLast4 = card?.last4
            )
            "" -> null
            else -> ResolvedPaymentMethod(
                paymentMethodType = cleanType.uppercase(java.util.Locale.ROOT),
                cardBrand = normalizeCardBrand(card?.brand),
                cardLast4 = card?.last4
            )
        }
    }

    private suspend fun resolveFromChargeId(
        api: StripeApi,
        authHeader: String,
        chargeId: String?
    ): ResolvedPaymentMethod? {
        val cleanId = chargeId?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return try {
            val res = api.getChargeById(authHeader, cleanId)
            if (res.isSuccessful) {
                val charge = res.body()
                resolvedFromTypeAndCard(
                    type = charge?.paymentMethodDetails?.type,
                    card = charge?.paymentMethodDetails?.card
                ) ?: charge?.paymentMethod?.let { pmId ->
                    resolveFromPaymentMethodId(api, authHeader, pmId)
                }
            } else null
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao consultar charge ($cleanId): ${e.message}")
            null
        }
    }

    private suspend fun resolveFromPaymentMethodId(
        api: StripeApi,
        authHeader: String,
        pmId: String?
    ): ResolvedPaymentMethod? {
        val cleanId = pmId?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return try {
            val res = api.getPaymentMethodById(authHeader, cleanId)
            if (res.isSuccessful) {
                val pm = res.body()
                resolvedFromTypeAndCard(pm?.type, pm?.card)
            } else null
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao consultar payment_method ($cleanId): ${e.message}")
            null
        }
    }

    private suspend fun resolveFromPaymentIntentId(
        api: StripeApi,
        authHeader: String,
        piId: String?
    ): ResolvedPaymentMethod? {
        val cleanId = piId?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return try {
            val res = api.getPaymentIntentById(authHeader, cleanId)
            if (res.isSuccessful) {
                val pi = res.body() ?: return null
                resolveFromChargeId(api, authHeader, pi.latestCharge)
                    ?: resolveFromPaymentMethodId(api, authHeader, pi.paymentMethod)
                    ?: if (pi.status == "succeeded" && pi.paymentMethodTypes?.singleOrNull()?.equals("pix", ignoreCase = true) == true) {
                        ResolvedPaymentMethod(paymentMethodType = "PIX")
                    } else null
            } else null
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao consultar payment_intent ($cleanId): ${e.message}")
            null
        }
    }

    private suspend fun resolveFromInvoice(
        api: StripeApi,
        authHeader: String,
        invoice: StripeInvoice
    ): ResolvedPaymentMethod? {
        return resolveFromChargeId(api, authHeader, invoice.charge)
            ?: resolveFromPaymentIntentId(api, authHeader, invoice.paymentIntent)
    }

    private suspend fun resolvePaymentMethodForSubscription(
        api: StripeApi,
        authHeader: String,
        subscription: StripeSubscription
    ): ResolvedPaymentMethod {
        try {
            // 1. Metodo padrao configurado na assinatura (ex.: card, pix, link)
            resolveFromPaymentMethodId(api, authHeader, subscription.defaultPaymentMethod)?.let { return it }

            // 2. Ultima fatura da assinatura (charge / payment_intent usados no checkout, inclusive Pix)
            val latestInvoiceId = subscription.latestInvoice?.trim()?.takeIf { it.isNotBlank() }
            if (latestInvoiceId != null) {
                val invRes = api.getInvoiceById(authHeader, latestInvoiceId)
                if (invRes.isSuccessful) {
                    invRes.body()?.let { inv ->
                        resolveFromInvoice(api, authHeader, inv)?.let { return it }
                    }
                }
            }

            // 3. Faturas pagas da assinatura
            val paidInvRes = api.getInvoices(authHeader, subscription.id, "paid", 3)
            if (paidInvRes.isSuccessful) {
                for (inv in paidInvRes.body()?.data.orEmpty()) {
                    resolveFromInvoice(api, authHeader, inv)?.let { return it }
                }
            }

            // 4. Cobranca mais recente bem-sucedida do cliente (captura Pix, Boleto, Cartao mesmo em APIs novas)
            val chargesRes = api.getCustomerCharges(authHeader, subscription.customer, 10)
            if (chargesRes.isSuccessful) {
                val latestCharge = chargesRes.body()?.data
                    ?.filter { it.paid == true || it.status == "succeeded" }
                    ?.maxByOrNull { it.created ?: 0L }
                if (latestCharge != null) {
                    resolvedFromTypeAndCard(
                        type = latestCharge.paymentMethodDetails?.type,
                        card = latestCharge.paymentMethodDetails?.card
                    )?.let { return it }
                    resolveFromPaymentMethodId(api, authHeader, latestCharge.paymentMethod)?.let { return it }
                }
            }

            // 5. PaymentIntents bem-sucedidos do cliente
            val piRes = api.getCustomerPaymentIntents(authHeader, subscription.customer, 10)
            if (piRes.isSuccessful) {
                val latestPi = piRes.body()?.data
                    ?.filter { it.status == "succeeded" }
                    ?.maxByOrNull { it.created ?: 0L }
                if (latestPi != null) {
                    resolveFromChargeId(api, authHeader, latestPi.latestCharge)?.let { return it }
                    resolveFromPaymentMethodId(api, authHeader, latestPi.paymentMethod)?.let { return it }
                    if (latestPi.paymentMethodTypes?.singleOrNull()?.equals("pix", ignoreCase = true) == true) {
                        return ResolvedPaymentMethod(paymentMethodType = "PIX")
                    }
                }
            }

            // 6. PaymentMethods anexados ao cliente (Pix ou Cartao)
            val allPmRes = api.getCustomerPaymentMethods(authHeader, subscription.customer, null)
            if (allPmRes.isSuccessful) {
                val pms = allPmRes.body()?.data.orEmpty()
                pms.firstOrNull { it.type.equals("pix", ignoreCase = true) }?.let {
                    return ResolvedPaymentMethod(paymentMethodType = "PIX")
                }
                pms.firstOrNull { it.card != null }?.let { pm ->
                    resolvedFromTypeAndCard(pm.type ?: "card", pm.card)?.let { return it }
                }
            }

            val cardPmRes = api.getCustomerPaymentMethods(authHeader, subscription.customer, "card")
            if (cardPmRes.isSuccessful) {
                val firstCard = cardPmRes.body()?.data?.firstOrNull()?.card
                if (firstCard != null) {
                    return ResolvedPaymentMethod(
                        paymentMethodType = "CARD",
                        cardBrand = normalizeCardBrand(firstCard.brand),
                        cardLast4 = firstCard.last4
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao resolver meio de pagamento Stripe: ${e.message}", e)
        }
        return ResolvedPaymentMethod()
    }

    private fun formatCurrencyCents(amountCents: Long, currency: String?): String {
        val cur = currency?.lowercase(java.util.Locale.ROOT) ?: "brl"
        val value = amountCents / 100.0
        return if (cur == "brl") {
            val nf = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("pt", "BR"))
            nf.format(value)
        } else {
            String.format(java.util.Locale("pt", "BR"), "%s %.2f", cur.uppercase(java.util.Locale.ROOT), value)
        }
    }

    private fun formatMonthReference(epochSeconds: Long): Pair<String, String> {
        val millis = epochSeconds * 1000L
        val tz = java.util.TimeZone.getTimeZone("America/Sao_Paulo")
        val locale = java.util.Locale("pt", "BR")
        val monthFmt = java.text.SimpleDateFormat("MMMM/yyyy", locale).apply { timeZone = tz }
        val ymFmt = java.text.SimpleDateFormat("yyyy-MM", locale).apply { timeZone = tz }
        val dateObj = java.util.Date(millis)
        val label = monthFmt.format(dateObj).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
        return Pair(label, ymFmt.format(dateObj))
    }

    suspend fun fetchBillingHistory(
        email: String,
        usuarioId: String,
        knownCustomerId: String? = null,
        knownSubscriptionId: String? = null
    ): StripeBillingHistoryResult {
        val api = getStripeApi() ?: return StripeBillingHistoryResult.Error("API Stripe não inicializada")
        val authHeader = getStripeAuthHeader() ?: return StripeBillingHistoryResult.NotConfigured
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return StripeBillingHistoryResult.Success(emptyList())

        return try {
            val customerIds = LinkedHashSet<String>()
            val subscriptionsMap = LinkedHashMap<String, StripeSubscription>()
            val invoicesMap = LinkedHashMap<String, StripeInvoice>()

            knownCustomerId?.trim()?.takeIf { it.isNotBlank() }?.let { customerIds.add(it) }

            val customersRes = api.findCustomersByEmail(authHeader, cleanEmail, 100)
            if (customersRes.isSuccessful) {
                customersRes.body()?.data?.forEach { customerIds.add(it.id) }
            }
            if (cleanEmail != cleanEmail.lowercase()) {
                val lowerRes = api.findCustomersByEmail(authHeader, cleanEmail.lowercase(), 100)
                if (lowerRes.isSuccessful) {
                    lowerRes.body()?.data?.forEach { customerIds.add(it.id) }
                }
            }

            val cleanKnownSubId = knownSubscriptionId?.trim()?.takeIf { it.isNotBlank() }
            if (cleanKnownSubId != null) {
                val subRes = api.getSubscriptionById(authHeader, cleanKnownSubId)
                if (subRes.isSuccessful) {
                    subRes.body()?.let { sub ->
                        subscriptionsMap[sub.id] = sub
                        if (sub.customer.isNotBlank()) customerIds.add(sub.customer)
                    }
                }
                val subInvRes = api.getInvoices(authHeader, cleanKnownSubId, "paid", 100)
                if (subInvRes.isSuccessful) {
                    subInvRes.body()?.data.orEmpty().forEach { inv ->
                        invoicesMap[inv.id] = inv
                    }
                }
            }

            for (custId in customerIds) {
                val subsRes = api.getSubscriptions(authHeader, custId, "all", 100)
                if (subsRes.isSuccessful) {
                    subsRes.body()?.data.orEmpty().forEach { sub ->
                        subscriptionsMap[sub.id] = sub
                    }
                }
                val invRes = api.getInvoicesByCustomer(authHeader, custId, "paid", 100)
                if (invRes.isSuccessful) {
                    invRes.body()?.data.orEmpty().forEach { inv ->
                        invoicesMap[inv.id] = inv
                    }
                }
            }

            // Garante captura das faturas pagas de cada assinatura (incluindo latest_invoice recém-compensada)
            for (sub in subscriptionsMap.values) {
                val subInvRes = api.getInvoices(authHeader, sub.id, "paid", 100)
                if (subInvRes.isSuccessful) {
                    subInvRes.body()?.data.orEmpty().forEach { inv ->
                        invoicesMap[inv.id] = inv
                    }
                }
                val latestInvId = sub.latestInvoice?.trim().orEmpty()
                if (latestInvId.isNotBlank() && !invoicesMap.containsKey(latestInvId)) {
                    val latestInvRes = api.getInvoiceById(authHeader, latestInvId)
                    if (latestInvRes.isSuccessful) {
                        val inv = latestInvRes.body()
                        if (inv != null && inv.status.equals("paid", ignoreCase = true)) {
                            invoicesMap[inv.id] = inv
                        }
                    }
                }
            }

            val annualPriceId = try {
                BuildConfig.STRIPE_ANNUAL_PRICE_ID.trim().removeSurrounding("\"").removeSurrounding("'")
            } catch (_: Exception) {
                ""
            }

            val items = mutableListOf<com.priorizedev.brizza.data.model.HistoricoAssinatura>()
            val resolvedPaymentBySub = mutableMapOf<String, ResolvedPaymentMethod>()

            for (sub in subscriptionsMap.values) {
                val item = sub.items?.data?.firstOrNull()
                val priceId = (item?.price?.id ?: item?.plan?.id ?: "").trim()
                val interval = item?.price?.recurring?.interval ?: item?.plan?.interval ?: ""
                val isAnnual = interval == "year" || (annualPriceId.isNotBlank() && priceId == annualPriceId)
                val planLabel = if (isAnnual) "ANUAL" else "PREMIUM"
                val amountCents = item?.price?.unitAmount ?: item?.plan?.amount ?: if (isAnnual) 13200L else 1699L
                val currency = item?.price?.currency ?: item?.plan?.currency ?: "brl"

                val payment = resolvePaymentMethodForSubscription(api, authHeader, sub)
                resolvedPaymentBySub[sub.id] = payment

                val startSec = sub.currentPeriodStart ?: sub.startDate ?: sub.created ?: 0L
                val endSec = resolveSubscriptionPeriodEndSeconds(sub) ?: sub.endedAtOrCancelFallback()
                val createdSec = sub.created ?: startSec
                val (_, ym) = if (createdSec > 0L) formatMonthReference(createdSec) else Pair("", "")
                val (refLabel, _) = if (createdSec > 0L) formatMonthReference(createdSec) else Pair("", "")

                val mappedStatus = when (sub.status.lowercase(java.util.Locale.ROOT)) {
                    "active" -> if (sub.cancelAtPeriodEnd == true) "CANCELAMENTO AGENDADO" else "ATIVA"
                    "trialing" -> "EM AVALIAÇÃO"
                    "past_due" -> "PAGAMENTO PENDENTE"
                    "canceled" -> "CANCELADA"
                    "unpaid", "incomplete_expired" -> "EXPIRADA"
                    else -> sub.status.uppercase(java.util.Locale.ROOT)
                }

                items.add(
                    com.priorizedev.brizza.data.model.HistoricoAssinatura(
                        id = "sub_${sub.id}",
                        usuarioEmail = cleanEmail,
                        usuarioId = usuarioId,
                        stripeCustomerId = sub.customer,
                        stripeSubscriptionId = sub.id,
                        stripeInvoiceId = sub.latestInvoice.orEmpty(),
                        tipoRegistro = "ASSINATURA",
                        plano = planLabel,
                        status = mappedStatus,
                        mesReferencia = refLabel,
                        competenciaYm = ym,
                        valorCentavos = amountCents,
                        valorFormatado = formatCurrencyCents(amountCents, currency),
                        metodoPagamento = payment.paymentMethodType.orEmpty(),
                        cartaoBandeira = payment.cardBrand.orEmpty(),
                        cartaoFinal = payment.cardLast4.orEmpty(),
                        periodoInicio = if (startSec > 0L) formatStripeTimestamp(startSec) else "",
                        periodoFim = if (endSec > 0L) formatStripeTimestamp(endSec) else "",
                        dataPagamento = if (createdSec > 0L) formatStripeTimestamp(createdSec) else "",
                        dataTimestamp = createdSec * 1000L,
                        origem = "STRIPE",
                        faturaUrl = ""
                    )
                )
            }

            for (inv in invoicesMap.values) {
                val paidAmount = inv.amountPaid ?: 0L
                val isPaid = inv.status.equals("paid", ignoreCase = true)
                val isCompensated = isPaid && (paidAmount > 0L || inv.statusTransitions?.paidAt != null)
                if (!isCompensated) continue

                val firstLine = inv.lines?.data?.firstOrNull()
                val pStart = firstLine?.period?.start ?: inv.periodStart ?: inv.created ?: 0L
                val pEnd = firstLine?.period?.end ?: inv.periodEnd ?: pStart
                val paidSec = inv.statusTransitions?.paidAt ?: inv.created ?: pStart
                val refEpoch = if (pStart > 0L) pStart else paidSec
                val (mesRef, compYm) = if (refEpoch > 0L) formatMonthReference(refEpoch) else Pair("Pagamento", "")

                val subObj = inv.subscription?.let { subscriptionsMap[it] }
                val subInterval = subObj?.items?.data?.firstOrNull()?.let { it.price?.recurring?.interval ?: it.plan?.interval } ?: ""
                val isAnnual = subInterval == "year" || (pEnd > pStart && (pEnd - pStart) > 60L * 86400L) || paidAmount >= 10000L
                val planLabel = if (isAnnual) "ANUAL" else "PREMIUM"

                val paymentFromInv = resolveFromInvoice(api, authHeader, inv)
                    ?: inv.subscription?.let { resolvedPaymentBySub[it] }
                    ?: ResolvedPaymentMethod()

                items.add(
                    com.priorizedev.brizza.data.model.HistoricoAssinatura(
                        id = "inv_${inv.id}",
                        usuarioEmail = cleanEmail,
                        usuarioId = usuarioId,
                        stripeCustomerId = inv.customer.orEmpty(),
                        stripeSubscriptionId = inv.subscription.orEmpty(),
                        stripeInvoiceId = inv.id,
                        tipoRegistro = "MENSALIDADE",
                        plano = planLabel,
                        status = "PAGO",
                        mesReferencia = mesRef,
                        competenciaYm = compYm,
                        valorCentavos = paidAmount,
                        valorFormatado = formatCurrencyCents(paidAmount, inv.currency),
                        metodoPagamento = paymentFromInv.paymentMethodType.orEmpty(),
                        cartaoBandeira = paymentFromInv.cardBrand.orEmpty(),
                        cartaoFinal = paymentFromInv.cardLast4.orEmpty(),
                        periodoInicio = if (pStart > 0L) formatStripeTimestamp(pStart) else "",
                        periodoFim = if (pEnd > 0L) formatStripeTimestamp(pEnd) else "",
                        dataPagamento = if (paidSec > 0L) formatStripeTimestamp(paidSec) else "",
                        dataTimestamp = paidSec * 1000L,
                        origem = "STRIPE",
                        faturaUrl = inv.hostedInvoiceUrl?.takeIf { it.isNotBlank() } ?: inv.invoicePdf.orEmpty()
                    )
                )
            }

            StripeBillingHistoryResult.Success(items.sortedByDescending { it.dataTimestamp })
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao buscar histórico de faturamento Stripe: ${e.message}", e)
            StripeBillingHistoryResult.Error(e.localizedMessage ?: "Falha de rede ao consultar histórico Stripe")
        }
    }

    private fun StripeSubscription.endedAtOrCancelFallback(): Long {
        return canceledAt ?: cancelAt ?: created ?: 0L
    }
}

sealed class StripeBillingHistoryResult {
    object NotConfigured : StripeBillingHistoryResult()
    data class Success(val items: List<com.priorizedev.brizza.data.model.HistoricoAssinatura>) : StripeBillingHistoryResult()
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
