// Supabase Edge Function: stripe-billing
// Deploy no painel do Supabase (Edge Functions > stripe-billing)
//
// Secrets necessários no Supabase (Edge Functions > Secrets):
//   - BRIZZA_STRIPE_SECRET_KEY (recomendado — chave de produção do Brizza, separada de outras funções)
//     (se não existir, usa STRIPE_SECRET_KEY como fallback)
//   - STRIPE_MONTHLY_PRICE_ID  (opcional - price_... do plano mensal)
//   - STRIPE_ANNUAL_PRICE_ID   (opcional - price_... do plano anual)
//
// SUPABASE_URL e SUPABASE_ANON_KEY já existem automaticamente no ambiente das Edge Functions.

const STRIPE_API_BASE = "https://api.stripe.com";

const ALLOWED_ORIGINS = new Set([
  "https://www.appbrizza.com.br",
  "https://appbrizza.com.br",
  "https://www.priorizeplanilhas.com.br",
]);

function buildCorsHeaders(req?: Request): Record<string, string> {
  const origin = req?.headers.get("Origin") ?? "";
  const headers: Record<string, string> = {
    "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    Vary: "Origin",
  };
  if (origin && ALLOWED_ORIGINS.has(origin)) {
    headers["Access-Control-Allow-Origin"] = origin;
  }
  return headers;
}

function jsonResponse(data: unknown, status = 200, req?: Request): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...buildCorsHeaders(req), "Content-Type": "application/json" },
  });
}

function isSubscriptionStatusActive(status: string): boolean {
  return status === "active" || status === "trialing" || status === "past_due";
}

function normalizeCardBrand(brand?: string | null): string {
  const b = (brand ?? "").trim();
  if (!b) return "";
  return b.charAt(0).toUpperCase() + b.slice(1);
}

interface ResolvedPayment {
  paymentMethodType: string;
  cardBrand: string;
  cardLast4: string;
}

function resolvedFromTypeAndCard(
  type?: string | null,
  card?: { brand?: string | null; last4?: string | null } | null,
): ResolvedPayment | null {
  const cleanType = (type ?? "").trim().toLowerCase();
  if (!cleanType) return null;
  if (cleanType === "pix") return { paymentMethodType: "PIX", cardBrand: "", cardLast4: "" };
  if (cleanType === "boleto") return { paymentMethodType: "BOLETO", cardBrand: "", cardLast4: "" };
  if (cleanType === "link") {
    return {
      paymentMethodType: card ? "CARD" : "LINK",
      cardBrand: normalizeCardBrand(card?.brand),
      cardLast4: card?.last4 ?? "",
    };
  }
  if (cleanType === "card") {
    return {
      paymentMethodType: "CARD",
      cardBrand: normalizeCardBrand(card?.brand),
      cardLast4: card?.last4 ?? "",
    };
  }
  return {
    paymentMethodType: cleanType.toUpperCase(),
    cardBrand: normalizeCardBrand(card?.brand),
    cardLast4: card?.last4 ?? "",
  };
}

function resolveSubscriptionPeriodEndSeconds(sub: any): number | null {
  if (typeof sub?.current_period_end === "number" && sub.current_period_end > 0) {
    return sub.current_period_end;
  }
  const items: any[] = sub?.items?.data ?? [];
  const itemEnds = items
    .map((it) => it?.current_period_end)
    .filter((v): v is number => typeof v === "number" && v > 0);
  if (itemEnds.length > 0) return Math.max(...itemEnds);

  if (sub?.status === "trialing" && typeof sub?.trial_end === "number" && sub.trial_end > 0) {
    return sub.trial_end;
  }
  if (typeof sub?.cancel_at === "number" && sub.cancel_at > 0) return sub.cancel_at;
  if (typeof sub?.trial_end === "number" && sub.trial_end > 0) return sub.trial_end;

  const firstItem = items[0];
  const interval = firstItem?.price?.recurring?.interval ?? firstItem?.plan?.interval ?? "month";
  const intervalCount = Math.max(
    1,
    Number(firstItem?.price?.recurring?.interval_count ?? firstItem?.plan?.interval_count ?? 1),
  );
  const anchorSec =
    sub?.current_period_start ??
    firstItem?.current_period_start ??
    sub?.billing_cycle_anchor ??
    sub?.start_date ??
    sub?.created ??
    0;

  if (!anchorSec || anchorSec <= 0) return null;

  const date = new Date(anchorSec * 1000);
  const nowMs = Date.now();
  let safety = 0;
  while (date.getTime() <= nowMs && safety < 120) {
    if (interval === "year") date.setUTCFullYear(date.getUTCFullYear() + intervalCount);
    else if (interval === "week") date.setUTCDate(date.getUTCDate() + 7 * intervalCount);
    else if (interval === "day") date.setUTCDate(date.getUTCDate() + intervalCount);
    else date.setUTCMonth(date.getUTCMonth() + intervalCount);
    safety++;
  }
  return Math.floor(date.getTime() / 1000);
}

async function stripeRequest(
  stripeKey: string,
  method: "GET" | "POST",
  path: string,
  formBody?: Record<string, string>,
  extraHeaders?: Record<string, string>,
): Promise<{ ok: boolean; status: number; data: any; rawText: string }> {
  const headers: Record<string, string> = {
    Authorization: `Bearer ${stripeKey}`,
    ...(extraHeaders ?? {}),
  };
  let body: string | undefined;
  if (method === "POST" && formBody) {
    headers["Content-Type"] = "application/x-www-form-urlencoded";
    body = new URLSearchParams(formBody).toString();
  }
  const resp = await fetch(`${STRIPE_API_BASE}${path}`, { method, headers, body });
  const rawText = await resp.text();
  let data: any = null;
  try {
    data = JSON.parse(rawText);
  } catch {
    data = null;
  }
  return { ok: resp.ok, status: resp.status, data, rawText };
}

function extractStripeError(res: { status: number; data: any; rawText: string }): {
  code: string;
  message: string;
} {
  const errObj = res.data?.error;
  const code = String(errObj?.code ?? "");
  const message = String(errObj?.message ?? res.rawText ?? `Erro Stripe HTTP ${res.status}`);
  return { code, message };
}

async function verifyAuthenticatedEmail(req: Request): Promise<string | null> {
  const authHeader = req.headers.get("Authorization") ?? "";
  if (!authHeader.toLowerCase().startsWith("bearer ")) return null;
  const supabaseUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace(/\/+$/, "");
  const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
  if (!supabaseUrl || !supabaseAnonKey) return null;

  const resp = await fetch(`${supabaseUrl}/auth/v1/user`, {
    method: "GET",
    headers: {
      apikey: supabaseAnonKey,
      Authorization: authHeader,
    },
  });
  if (!resp.ok) return null;
  const user = await resp.json();
  const email = typeof user?.email === "string" ? user.email.trim() : "";
  return email || null;
}

async function getUserLinkedStripeIds(
  req: Request,
  authEmail: string,
): Promise<{ customerId: string; subscriptionId: string }> {
  const empty = { customerId: "", subscriptionId: "" };
  try {
    const authHeader = req.headers.get("Authorization") ?? "";
    const supabaseUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace(/\/+$/, "");
    const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
    if (!authHeader || !supabaseUrl || !supabaseAnonKey) return empty;
    const url = `${supabaseUrl}/rest/v1/usuarios?select=customer_id,stripe_subscription_id&email=ilike.${encodeURIComponent(authEmail)}&limit=1`;
    const resp = await fetch(url, {
      method: "GET",
      headers: {
        apikey: supabaseAnonKey,
        Authorization: authHeader,
      },
    });
    if (!resp.ok) return empty;
    const rows = await resp.json();
    const row = Array.isArray(rows) ? rows[0] : null;
    return {
      customerId: String(row?.customer_id ?? "").trim(),
      subscriptionId: String(row?.stripe_subscription_id ?? "").trim(),
    };
  } catch {
    return empty;
  }
}

async function customerBelongsToEmail(
  stripeKey: string,
  customerId: string,
  authEmail: string,
): Promise<boolean> {
  if (!/^cus_[A-Za-z0-9_]+$/.test(customerId)) return false;
  const res = await stripeRequest(stripeKey, "GET", `/v1/customers/${encodeURIComponent(customerId)}`);
  if (!res.ok || !res.data || res.data.deleted) return false;
  const custEmail = String(res.data.email ?? "").trim().toLowerCase();
  return custEmail.length > 0 && custEmail === authEmail.trim().toLowerCase();
}

async function findCustomerIdsForEmail(
  stripeKey: string,
  authEmail: string,
  includePaginatedFallback: boolean,
): Promise<{ customerIds: string[]; lastError: string | null }> {
  const ids = new Set<string>();
  let lastError: string | null = null;
  const cleanEmail = authEmail.trim();
  const lowerEmail = cleanEmail.toLowerCase();

  const res1 = await stripeRequest(
    stripeKey,
    "GET",
    `/v1/customers?email=${encodeURIComponent(cleanEmail)}&limit=100`,
  );
  if (res1.ok) {
    for (const c of res1.data?.data ?? []) {
      if (c?.id) ids.add(c.id);
    }
  } else {
    lastError = extractStripeError(res1).message;
  }

  if (cleanEmail !== lowerEmail) {
    const res2 = await stripeRequest(
      stripeKey,
      "GET",
      `/v1/customers?email=${encodeURIComponent(lowerEmail)}&limit=100`,
    );
    if (res2.ok) {
      for (const c of res2.data?.data ?? []) {
        if (c?.id) ids.add(c.id);
      }
    } else if (!lastError) {
      lastError = extractStripeError(res2).message;
    }
  }

  if (includePaginatedFallback && ids.size === 0 && !lastError) {
    let startingAfter: string | null = null;
    let pagesChecked = 0;
    while (pagesChecked < 5) {
      const qs = startingAfter
        ? `/v1/customers?limit=100&starting_after=${encodeURIComponent(startingAfter)}`
        : `/v1/customers?limit=100`;
      const listRes = await stripeRequest(stripeKey, "GET", qs);
      if (!listRes.ok) {
        lastError = extractStripeError(listRes).message;
        break;
      }
      const list: any[] = listRes.data?.data ?? [];
      for (const c of list) {
        if (String(c?.email ?? "").trim().toLowerCase() === lowerEmail && c?.id) {
          ids.add(c.id);
        }
      }
      if (ids.size > 0 || !listRes.data?.has_more || list.length === 0) break;
      startingAfter = list[list.length - 1]?.id ?? null;
      if (!startingAfter) break;
      pagesChecked++;
    }
  }

  return { customerIds: Array.from(ids), lastError };
}

async function resolveFromPaymentMethodId(
  stripeKey: string,
  pmId?: string | null,
): Promise<ResolvedPayment | null> {
  const cleanId = (pmId ?? "").trim();
  if (!cleanId) return null;
  const res = await stripeRequest(stripeKey, "GET", `/v1/payment_methods/${encodeURIComponent(cleanId)}`);
  if (!res.ok || !res.data) return null;
  return resolvedFromTypeAndCard(res.data.type, res.data.card);
}

async function resolveFromChargeId(
  stripeKey: string,
  chargeId?: string | null,
): Promise<ResolvedPayment | null> {
  const cleanId = (chargeId ?? "").trim();
  if (!cleanId) return null;
  const res = await stripeRequest(stripeKey, "GET", `/v1/charges/${encodeURIComponent(cleanId)}`);
  if (!res.ok || !res.data) return null;
  const fromDetails = resolvedFromTypeAndCard(
    res.data.payment_method_details?.type,
    res.data.payment_method_details?.card,
  );
  if (fromDetails) return fromDetails;
  return await resolveFromPaymentMethodId(stripeKey, res.data.payment_method);
}

async function resolveFromPaymentIntentId(
  stripeKey: string,
  piId?: string | null,
): Promise<ResolvedPayment | null> {
  const cleanId = (piId ?? "").trim();
  if (!cleanId) return null;
  const res = await stripeRequest(stripeKey, "GET", `/v1/payment_intents/${encodeURIComponent(cleanId)}`);
  if (!res.ok || !res.data) return null;
  const pi = res.data;
  const fromCharge = await resolveFromChargeId(stripeKey, pi.latest_charge);
  if (fromCharge) return fromCharge;
  const fromPm = await resolveFromPaymentMethodId(stripeKey, pi.payment_method);
  if (fromPm) return fromPm;
  const types: string[] = pi.payment_method_types ?? [];
  if (pi.status === "succeeded" && types.length === 1 && types[0].toLowerCase() === "pix") {
    return { paymentMethodType: "PIX", cardBrand: "", cardLast4: "" };
  }
  return null;
}

async function resolveFromInvoice(stripeKey: string, inv: any): Promise<ResolvedPayment | null> {
  const fromCharge = await resolveFromChargeId(stripeKey, inv?.charge);
  if (fromCharge) return fromCharge;
  return await resolveFromPaymentIntentId(stripeKey, inv?.payment_intent);
}

async function resolvePaymentMethodForSubscription(
  stripeKey: string,
  sub: any,
): Promise<ResolvedPayment> {
  const empty: ResolvedPayment = { paymentMethodType: "", cardBrand: "", cardLast4: "" };
  try {
    const fromDefault = await resolveFromPaymentMethodId(stripeKey, sub?.default_payment_method);
    if (fromDefault) return fromDefault;

    if (typeof sub?.latest_invoice === "string" && sub.latest_invoice.trim()) {
      const invRes = await stripeRequest(
        stripeKey,
        "GET",
        `/v1/invoices/${encodeURIComponent(sub.latest_invoice.trim())}`,
      );
      if (invRes.ok && invRes.data) {
        const fromInv = await resolveFromInvoice(stripeKey, invRes.data);
        if (fromInv) return fromInv;
      }
    }

    const paidInvRes = await stripeRequest(
      stripeKey,
      "GET",
      `/v1/invoices?subscription=${encodeURIComponent(sub.id)}&status=paid&limit=3`,
    );
    if (paidInvRes.ok) {
      for (const inv of paidInvRes.data?.data ?? []) {
        const fromInv = await resolveFromInvoice(stripeKey, inv);
        if (fromInv) return fromInv;
      }
    }

    const chargesRes = await stripeRequest(
      stripeKey,
      "GET",
      `/v1/charges?customer=${encodeURIComponent(sub.customer)}&limit=10`,
    );
    if (chargesRes.ok) {
      const paidCharges = (chargesRes.data?.data ?? [])
        .filter((c: any) => c?.paid === true || c?.status === "succeeded")
        .sort((a: any, b: any) => (b?.created ?? 0) - (a?.created ?? 0));
      const latestCharge = paidCharges[0];
      if (latestCharge) {
        const fromDetails = resolvedFromTypeAndCard(
          latestCharge.payment_method_details?.type,
          latestCharge.payment_method_details?.card,
        );
        if (fromDetails) return fromDetails;
        const fromPm = await resolveFromPaymentMethodId(stripeKey, latestCharge.payment_method);
        if (fromPm) return fromPm;
      }
    }

    const piRes = await stripeRequest(
      stripeKey,
      "GET",
      `/v1/payment_intents?customer=${encodeURIComponent(sub.customer)}&limit=10`,
    );
    if (piRes.ok) {
      const succeededPis = (piRes.data?.data ?? [])
        .filter((p: any) => p?.status === "succeeded")
        .sort((a: any, b: any) => (b?.created ?? 0) - (a?.created ?? 0));
      const latestPi = succeededPis[0];
      if (latestPi) {
        const fromCharge = await resolveFromChargeId(stripeKey, latestPi.latest_charge);
        if (fromCharge) return fromCharge;
        const fromPm = await resolveFromPaymentMethodId(stripeKey, latestPi.payment_method);
        if (fromPm) return fromPm;
        const types: string[] = latestPi.payment_method_types ?? [];
        if (types.length === 1 && types[0].toLowerCase() === "pix") {
          return { paymentMethodType: "PIX", cardBrand: "", cardLast4: "" };
        }
      }
    }

    const pmAllRes = await stripeRequest(
      stripeKey,
      "GET",
      `/v1/payment_methods?customer=${encodeURIComponent(sub.customer)}`,
    );
    if (pmAllRes.ok) {
      const pms: any[] = pmAllRes.data?.data ?? [];
      if (pms.some((p) => String(p?.type ?? "").toLowerCase() === "pix")) {
        return { paymentMethodType: "PIX", cardBrand: "", cardLast4: "" };
      }
      const cardPm = pms.find((p) => p?.card);
      if (cardPm) {
        const resolved = resolvedFromTypeAndCard(cardPm.type ?? "card", cardPm.card);
        if (resolved) return resolved;
      }
    }

    const pmCardRes = await stripeRequest(
      stripeKey,
      "GET",
      `/v1/payment_methods?customer=${encodeURIComponent(sub.customer)}&type=card`,
    );
    if (pmCardRes.ok) {
      const firstCard = pmCardRes.data?.data?.[0]?.card;
      if (firstCard) {
        return {
          paymentMethodType: "CARD",
          cardBrand: normalizeCardBrand(firstCard.brand),
          cardLast4: firstCard.last4 ?? "",
        };
      }
    }
  } catch (err) {
    console.warn("Erro ao resolver meio de pagamento Stripe:", err);
  }
  return empty;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: buildCorsHeaders(req) });
  }
  if (req.method !== "POST") {
    return jsonResponse({ error: "method_not_allowed", message: "Use POST." }, 405);
  }

  const authEmail = await verifyAuthenticatedEmail(req);
  if (!authEmail) {
    return jsonResponse({ error: "unauthorized", message: "Token de autenticação inválido ou ausente." }, 401);
  }

  const rawStripeKey =
    (Deno.env.get("BRIZZA_STRIPE_SECRET_KEY") ?? "").trim() ||
    (Deno.env.get("STRIPE_SECRET_KEY") ?? "").trim();
  const stripeKey = rawStripeKey.replace(/^["']|["']$/g, "");
  if (!stripeKey || stripeKey === "sk_test_placeholder") {
    return jsonResponse(
      {
        error: "stripe_not_configured",
        message: "BRIZZA_STRIPE_SECRET_KEY não configurada nos Secrets da Edge Function no Supabase.",
      },
      503,
    );
  }
  if (stripeKey.startsWith("sk_test_") || stripeKey.startsWith("rk_test_")) {
    return jsonResponse(
      {
        error: "stripe_test_mode_key",
        message:
          "A chave Stripe configurada no Supabase está em MODO TESTE. Crie o Secret BRIZZA_STRIPE_SECRET_KEY com a chave de produção (sk_live_ ou rk_live_).",
      },
      503,
    );
  }

  let body: any = {};
  try {
    body = await req.json();
  } catch {
    return jsonResponse({ error: "invalid_json", message: "Corpo JSON inválido." }, 400);
  }

  const action = String(body?.action ?? "").trim();
  const envAnnualPrice = (Deno.env.get("STRIPE_ANNUAL_PRICE_ID") ?? "").trim().replace(/^["']|["']$/g, "");
  const envMonthlyPrice = (Deno.env.get("STRIPE_MONTHLY_PRICE_ID") ?? "").trim().replace(/^["']|["']$/g, "");
  const linkedIds = await getUserLinkedStripeIds(req, authEmail);

  try {
    if (action === "verify_subscription") {
      const annualPriceId = envAnnualPrice || String(body?.annualPriceId ?? "").trim();
      const verifiedCustomerIds = new Set<string>();
      const activeSubscriptions = new Map<string, any>();
      let lastError: string | null = null;

      const { customerIds, lastError: findErr } = await findCustomerIdsForEmail(stripeKey, authEmail, true);
      customerIds.forEach((id) => verifiedCustomerIds.add(id));
      if (findErr) lastError = findErr;

      const knownSubId = String(body?.knownSubscriptionId ?? "").trim() || linkedIds.subscriptionId;
      if (/^sub_[A-Za-z0-9_]+$/.test(knownSubId)) {
        const subRes = await stripeRequest(stripeKey, "GET", `/v1/subscriptions/${encodeURIComponent(knownSubId)}`);
        if (subRes.ok && subRes.data) {
          const sub = subRes.data;
          const custId = String(sub.customer ?? "").trim();
          const belongs =
            verifiedCustomerIds.has(custId) ||
            (linkedIds.subscriptionId && knownSubId === linkedIds.subscriptionId) ||
            (linkedIds.customerId && custId === linkedIds.customerId) ||
            (custId && (await customerBelongsToEmail(stripeKey, custId, authEmail)));
          if (belongs) {
            if (custId) verifiedCustomerIds.add(custId);
            if (isSubscriptionStatusActive(String(sub.status ?? ""))) {
              activeSubscriptions.set(sub.id, sub);
            }
          }
        } else if (subRes.status !== 404) {
          lastError = lastError ?? extractStripeError(subRes).message;
        }
      }

      const knownCustId = String(body?.knownCustomerId ?? "").trim() || linkedIds.customerId;
      if (
        /^cus_[A-Za-z0-9_]+$/.test(knownCustId) &&
        !verifiedCustomerIds.has(knownCustId) &&
        ((linkedIds.customerId && knownCustId === linkedIds.customerId) ||
          (await customerBelongsToEmail(stripeKey, knownCustId, authEmail)))
      ) {
        verifiedCustomerIds.add(knownCustId);
      }

      for (const custId of verifiedCustomerIds) {
        const subsRes = await stripeRequest(
          stripeKey,
          "GET",
          `/v1/subscriptions?customer=${encodeURIComponent(custId)}&status=all&limit=100`,
        );
        if (subsRes.ok) {
          for (const sub of subsRes.data?.data ?? []) {
            if (isSubscriptionStatusActive(String(sub?.status ?? ""))) {
              activeSubscriptions.set(sub.id, sub);
            }
          }
        } else {
          lastError = lastError ?? extractStripeError(subsRes).message;
        }
      }

      let bestSub: any = null;
      let bestScore = -1;
      for (const sub of activeSubscriptions.values()) {
        const score = resolveSubscriptionPeriodEndSeconds(sub) ?? Number(sub.created ?? 0);
        if (score >= bestScore) {
          bestScore = score;
          bestSub = sub;
        }
      }

      if (bestSub) {
        const firstItem = bestSub.items?.data?.[0];
        const priceId = String(firstItem?.price?.id ?? firstItem?.plan?.id ?? "").trim();
        const interval = String(firstItem?.price?.recurring?.interval ?? firstItem?.plan?.interval ?? "");
        const planType =
          interval === "year" || (annualPriceId && priceId === annualPriceId) ? "ANUAL" : "PREMIUM";
        const payment = await resolvePaymentMethodForSubscription(stripeKey, bestSub);
        const currentPeriodEnd = resolveSubscriptionPeriodEndSeconds(bestSub);
        const cancelAtPeriodEnd =
          bestSub.cancel_at_period_end === true ||
          bestSub.canceled_at != null ||
          bestSub.status === "canceled";

        return jsonResponse({
          status: "active",
          subscriptionId: bestSub.id,
          customerId: bestSub.customer,
          planType,
          currentPeriodEnd,
          cardBrand: payment.cardBrand || null,
          cardLast4: payment.cardLast4 || null,
          paymentMethodType: payment.paymentMethodType || null,
          cancelAtPeriodEnd,
        });
      }

      if (lastError) {
        return jsonResponse({ error: "stripe_error", message: lastError }, 502);
      }
      if (verifiedCustomerIds.size === 0) {
        return jsonResponse({ status: "no_customer" });
      }
      return jsonResponse({
        status: "inactive",
        customerId: Array.from(verifiedCustomerIds)[0],
      });
    }

    if (action === "create_checkout") {
      const isAnnualPlan = Boolean(body?.isAnnualPlan);
      const priceId = isAnnualPlan
        ? envAnnualPrice || "price_1URYkUGPtx7veBYvAskY36RO"
        : envMonthlyPrice || "price_1URYkCGPtx7veBYvCIeiEpsI";

      if (!/^price_[A-Za-z0-9_]+$/.test(priceId)) {
        return jsonResponse(
          {
            error: "invalid_price_id",
            message: "ID de Preço do Stripe não configurado ou inválido (deve começar com 'price_').",
          },
          400,
        );
      }

      const successUrl = "https://www.appbrizza.com.br/plano-ativado";
      const baseFields: Record<string, string> = {
        success_url: successUrl,
        cancel_url: `${successUrl}?cancel=true`,
        mode: "subscription",
        "line_items[0][price]": priceId,
        "line_items[0][quantity]": "1",
        customer_email: authEmail,
      };
      const brandedFields: Record<string, string> = {
        ...baseFields,
        "branding_settings[display_name]": "Assinatura Brizza",
      };

      let res = await stripeRequest(stripeKey, "POST", "/v1/checkout/sessions", brandedFields, {
        "Stripe-Version": "2025-09-30.clover",
      });

      if (
        !res.ok &&
        res.status === 400 &&
        (res.rawText.toLowerCase().includes("branding_settings") ||
          res.rawText.toLowerCase().includes("stripe-version"))
      ) {
        res = await stripeRequest(stripeKey, "POST", "/v1/checkout/sessions", baseFields);
      }

      if (res.ok && res.data?.url) {
        return jsonResponse({
          sessionId: String(res.data.id ?? ""),
          checkoutUrl: String(res.data.url),
        });
      }

      const err = extractStripeError(res);
      return jsonResponse({ error: err.code || "checkout_error", message: err.message }, res.status || 502);
    }

    if (action === "create_portal") {
      const { customerIds, lastError } = await findCustomerIdsForEmail(stripeKey, authEmail, false);
      const targetCustomerId =
        customerIds[0] || (/^cus_[A-Za-z0-9_]+$/.test(linkedIds.customerId) ? linkedIds.customerId : "");
      if (lastError && !targetCustomerId) {
        return jsonResponse({ error: "stripe_error", message: lastError }, 502);
      }
      if (!targetCustomerId) {
        return jsonResponse(
          {
            error: "no_customer",
            message: `Nenhum cliente cadastrado no Stripe encontrado para o e-mail ${authEmail}.`,
          },
          404,
        );
      }

      const portalRes = await stripeRequest(stripeKey, "POST", "/v1/billing_portal/sessions", {
        customer: targetCustomerId,
        return_url: "https://www.priorizeplanilhas.com.br/sst-de-bolso",
      });
      if (portalRes.ok && portalRes.data?.url) {
        return jsonResponse({ portalUrl: String(portalRes.data.url) });
      }
      const err = extractStripeError(portalRes);
      return jsonResponse(
        { error: err.code || "portal_error", message: err.message },
        portalRes.status || 502,
      );
    }

    if (action === "cancel_renewal" || action === "reactivate_renewal") {
      const subscriptionId = String(body?.subscriptionId ?? "").trim();
      if (!/^sub_[A-Za-z0-9_]+$/.test(subscriptionId)) {
        return jsonResponse({ error: "invalid_subscription_id", message: "ID de assinatura inválido." }, 400);
      }

      // Garante que a assinatura realmente pertence ao usuário autenticado no JWT
      const subRes = await stripeRequest(
        stripeKey,
        "GET",
        `/v1/subscriptions/${encodeURIComponent(subscriptionId)}`,
      );
      if (!subRes.ok || !subRes.data) {
        const err = extractStripeError(subRes);
        return jsonResponse({ error: err.code || "not_found", message: err.message }, subRes.status || 404);
      }
      const subCustId = String(subRes.data.customer ?? "").trim();
      const ownerOk =
        (linkedIds.subscriptionId && subscriptionId === linkedIds.subscriptionId) ||
        (linkedIds.customerId && subCustId === linkedIds.customerId) ||
        (await customerBelongsToEmail(stripeKey, subCustId, authEmail));
      if (!ownerOk) {
        return jsonResponse(
          { error: "forbidden", message: "Esta assinatura não pertence à conta autenticada." },
          403,
        );
      }

      const cancelAtPeriodEnd = action === "cancel_renewal" ? "true" : "false";
      const updateRes = await stripeRequest(
        stripeKey,
        "POST",
        `/v1/subscriptions/${encodeURIComponent(subscriptionId)}`,
        { cancel_at_period_end: cancelAtPeriodEnd },
      );
      if (!updateRes.ok) {
        const err = extractStripeError(updateRes);
        return jsonResponse(
          { error: err.code || "update_failed", message: err.message },
          updateRes.status || 502,
        );
      }
      return jsonResponse({ success: true });
    }

    if (action === "billing_history") {
      const annualPriceId = envAnnualPrice || String(body?.annualPriceId ?? "").trim();
      const customerIds = new Set<string>();
      const subscriptionsMap = new Map<string, any>();
      const invoicesMap = new Map<string, any>();

      const { customerIds: foundIds } = await findCustomerIdsForEmail(stripeKey, authEmail, false);
      foundIds.forEach((id) => customerIds.add(id));

      const knownCustId = String(body?.knownCustomerId ?? "").trim() || linkedIds.customerId;
      if (
        /^cus_[A-Za-z0-9_]+$/.test(knownCustId) &&
        !customerIds.has(knownCustId) &&
        ((linkedIds.customerId && knownCustId === linkedIds.customerId) ||
          (await customerBelongsToEmail(stripeKey, knownCustId, authEmail)))
      ) {
        customerIds.add(knownCustId);
      }

      const knownSubId = String(body?.knownSubscriptionId ?? "").trim() || linkedIds.subscriptionId;
      if (/^sub_[A-Za-z0-9_]+$/.test(knownSubId)) {
        const subRes = await stripeRequest(stripeKey, "GET", `/v1/subscriptions/${encodeURIComponent(knownSubId)}`);
        if (subRes.ok && subRes.data) {
          const custId = String(subRes.data.customer ?? "").trim();
          const belongs =
            customerIds.has(custId) ||
            (linkedIds.subscriptionId && knownSubId === linkedIds.subscriptionId) ||
            (linkedIds.customerId && custId === linkedIds.customerId) ||
            (custId && (await customerBelongsToEmail(stripeKey, custId, authEmail)));
          if (belongs) {
            subscriptionsMap.set(subRes.data.id, subRes.data);
            if (custId) customerIds.add(custId);
          }
        }
      }

      for (const custId of customerIds) {
        const subsRes = await stripeRequest(
          stripeKey,
          "GET",
          `/v1/subscriptions?customer=${encodeURIComponent(custId)}&status=all&limit=100`,
        );
        if (subsRes.ok) {
          for (const sub of subsRes.data?.data ?? []) {
            if (sub?.id) subscriptionsMap.set(sub.id, sub);
          }
        }
        const invRes = await stripeRequest(
          stripeKey,
          "GET",
          `/v1/invoices?customer=${encodeURIComponent(custId)}&status=paid&limit=100`,
        );
        if (invRes.ok) {
          for (const inv of invRes.data?.data ?? []) {
            if (inv?.id) invoicesMap.set(inv.id, inv);
          }
        }
      }

      for (const sub of subscriptionsMap.values()) {
        const subInvRes = await stripeRequest(
          stripeKey,
          "GET",
          `/v1/invoices?subscription=${encodeURIComponent(sub.id)}&status=paid&limit=100`,
        );
        if (subInvRes.ok) {
          for (const inv of subInvRes.data?.data ?? []) {
            if (inv?.id) invoicesMap.set(inv.id, inv);
          }
        }
        const latestInvId = String(sub.latest_invoice ?? "").trim();
        if (latestInvId && !invoicesMap.has(latestInvId)) {
          const latestInvRes = await stripeRequest(
            stripeKey,
            "GET",
            `/v1/invoices/${encodeURIComponent(latestInvId)}`,
          );
          if (
            latestInvRes.ok &&
            latestInvRes.data &&
            String(latestInvRes.data.status ?? "").toLowerCase() === "paid"
          ) {
            invoicesMap.set(latestInvRes.data.id, latestInvRes.data);
          }
        }
      }

      const resolvedPaymentBySub = new Map<string, ResolvedPayment>();
      const outSubscriptions: any[] = [];

      for (const sub of subscriptionsMap.values()) {
        const firstItem = sub.items?.data?.[0];
        const priceId = String(firstItem?.price?.id ?? firstItem?.plan?.id ?? "").trim();
        const interval = String(firstItem?.price?.recurring?.interval ?? firstItem?.plan?.interval ?? "");
        const isAnnual = interval === "year" || (Boolean(annualPriceId) && priceId === annualPriceId);
        const plan = isAnnual ? "ANUAL" : "PREMIUM";
        const amountCents = Number(
          firstItem?.price?.unit_amount ?? firstItem?.plan?.amount ?? (isAnnual ? 13200 : 1699),
        );
        const currency = String(firstItem?.price?.currency ?? firstItem?.plan?.currency ?? "brl");
        const payment = await resolvePaymentMethodForSubscription(stripeKey, sub);
        resolvedPaymentBySub.set(sub.id, payment);

        const startSec = Number(sub.current_period_start ?? sub.start_date ?? sub.created ?? 0);
        const endSec = Number(
          resolveSubscriptionPeriodEndSeconds(sub) ?? sub.canceled_at ?? sub.cancel_at ?? sub.created ?? 0,
        );
        const createdSec = Number(sub.created ?? startSec);
        const rawStatus = String(sub.status ?? "").toLowerCase();
        const statusLabel =
          rawStatus === "active"
            ? sub.cancel_at_period_end === true
              ? "CANCELAMENTO AGENDADO"
              : "ATIVA"
            : rawStatus === "trialing"
            ? "EM AVALIAÇÃO"
            : rawStatus === "past_due"
            ? "PAGAMENTO PENDENTE"
            : rawStatus === "canceled"
            ? "CANCELADA"
            : rawStatus === "unpaid" || rawStatus === "incomplete_expired"
            ? "EXPIRADA"
            : rawStatus.toUpperCase();

        outSubscriptions.push({
          id: sub.id,
          customerId: String(sub.customer ?? ""),
          latestInvoiceId: String(sub.latest_invoice ?? ""),
          plan,
          statusLabel,
          amountCents,
          currency,
          paymentMethodType: payment.paymentMethodType,
          cardBrand: payment.cardBrand,
          cardLast4: payment.cardLast4,
          periodStart: startSec,
          periodEnd: endSec,
          created: createdSec,
        });
      }

      const outInvoices: any[] = [];
      for (const inv of invoicesMap.values()) {
        const paidAmount = Number(inv.amount_paid ?? 0);
        const isPaid = String(inv.status ?? "").toLowerCase() === "paid";
        const paidAt = Number(inv.status_transitions?.paid_at ?? 0);
        if (!isPaid || (paidAmount <= 0 && paidAt <= 0)) continue;

        const firstLine = inv.lines?.data?.[0];
        const pStart = Number(firstLine?.period?.start ?? inv.period_start ?? inv.created ?? 0);
        const pEnd = Number(firstLine?.period?.end ?? inv.period_end ?? pStart);
        const finalPaidSec = paidAt > 0 ? paidAt : Number(inv.created ?? pStart);

        const subObj = inv.subscription ? subscriptionsMap.get(inv.subscription) : null;
        const subInterval = String(
          subObj?.items?.data?.[0]?.price?.recurring?.interval ??
            subObj?.items?.data?.[0]?.plan?.interval ??
            "",
        );
        const isAnnual =
          subInterval === "year" || (pEnd > pStart && pEnd - pStart > 60 * 86400) || paidAmount >= 10000;
        const plan = isAnnual ? "ANUAL" : "PREMIUM";

        const payment =
          (await resolveFromInvoice(stripeKey, inv)) ??
          (inv.subscription ? resolvedPaymentBySub.get(inv.subscription) : undefined) ?? {
            paymentMethodType: "",
            cardBrand: "",
            cardLast4: "",
          };

        outInvoices.push({
          id: inv.id,
          customerId: String(inv.customer ?? ""),
          subscriptionId: String(inv.subscription ?? ""),
          plan,
          amountPaid: paidAmount,
          currency: String(inv.currency ?? "brl"),
          paymentMethodType: payment.paymentMethodType,
          cardBrand: payment.cardBrand,
          cardLast4: payment.cardLast4,
          periodStart: pStart,
          periodEnd: pEnd,
          paidAt: finalPaidSec,
          invoiceUrl: String(inv.hosted_invoice_url || inv.invoice_pdf || ""),
        });
      }

      return jsonResponse({
        email: authEmail,
        subscriptions: outSubscriptions,
        invoices: outInvoices,
      });
    }

    return jsonResponse({ error: "unknown_action", message: `Ação desconhecida: ${action}` }, 400);
  } catch (err) {
    console.error("Erro inesperado na Edge Function stripe-billing:", err);
    return jsonResponse({ error: "internal_error", message: "Erro interno ao consultar o Stripe." }, 500);
  }
});
