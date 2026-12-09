import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(data: Record<string, unknown>, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function isSensitiveMessage(message: string): boolean {
  const text = message.toLowerCase();
  // Backend-only safety check: avoid storing authentication/payment secrets.
  return /\\b(otp|one[ -]?time password|verification code|security code|login code|upi pin|atm pin|cvv|card pin)\\b/.test(text)
    || /\\b(?:otp|code|pin)\\s*(?:is|:|-)??\\s*\\d{4,8}\\b/.test(text)
    || /\\b\\d{4,8}\\s*(?:is your )?(?:otp|verification code)\\b/.test(text);
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "POST") return json({ success: false, error: "POST required" }, 405);

  let stage = "initialization";

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");

    if (!supabaseUrl || !anonKey || !serviceRoleKey) {
      return json({ success: false, error: "Server configuration incomplete" }, 500);
    }

    stage = "authentication";
    const authorization = req.headers.get("Authorization");
    if (!authorization?.startsWith("Bearer ")) {
      return json({ success: false, error: "Login required" }, 401);
    }

    const userClient = createClient(supabaseUrl, anonKey, {
      global: { headers: { Authorization: authorization } },
      auth: { persistSession: false, autoRefreshToken: false },
    });

    const { data: authData, error: authError } = await userClient.auth.getUser();
    if (authError || !authData.user) {
      return json({ success: false, error: "Invalid login session" }, 401);
    }

    const adminClient = createClient(supabaseUrl, serviceRoleKey, {
      auth: { persistSession: false, autoRefreshToken: false },
    });

    stage = "customer_lookup";
    const { data: customer, error: customerError } = await adminClient
      .from("rupi_customers")
      .select("id, status")
      .eq("auth_user_id", authData.user.id)
      .maybeSingle();

    if (customerError) {
      console.error("SMS receive customer lookup failed:", customerError.message);
      return json({ success: false, error: "Customer lookup failed" }, 500);
    }
    if (!customer || customer.status !== "active") {
      return json({ success: false, error: "Active customer not found" }, 403);
    }

    stage = "request_validation";
    let body: Record<string, unknown>;
    try {
      body = await req.json();
    } catch {
      return json({ success: false, error: "Invalid JSON request body" }, 400);
    }

    const deviceId = String(body.device_id ?? "");
    const sender = String(body.sender ?? "").slice(0, 100);
    const message = String(body.message ?? "");
    const receivedAt = body.received_at ? new Date(String(body.received_at)) : new Date();

    const uuidPattern =
      /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

    if (!uuidPattern.test(deviceId)) {
      return json({ success: false, error: "Valid device ID required" }, 400);
    }
    if (!message.trim() || message.length > 5000) {
      return json({ success: false, error: "Invalid message" }, 400);
    }
    if (Number.isNaN(receivedAt.getTime())) {
      return json({ success: false, error: "Invalid received time" }, 400);
    }

    stage = "device_validation";
    const { data: device, error: deviceError } = await adminClient
      .from("rupi_devices")
      .select("id")
      .eq("id", deviceId)
      .eq("customer_id", customer.id)
      .maybeSingle();

    if (deviceError) {
      console.error("SMS receive device lookup failed:", deviceError.message);
      return json({ success: false, error: "Device lookup failed" }, 500);
    }
    if (!device) {
      return json({ success: false, error: "Device not registered to this customer" }, 403);
    }

    stage = "consent_validation";
    const { data: consent, error: consentError } = await adminClient
      .from("rupi_consents")
      .select("id")
      .eq("customer_id", customer.id)
      .eq("device_id", deviceId)
      .eq("sms_consent", true)
      .is("revoked_at", null)
      .limit(1)
      .maybeSingle();

    if (consentError) {
      console.error("SMS receive consent lookup failed:", consentError.message);
      return json({ success: false, error: "Consent lookup failed" }, 500);
    }
    if (!consent) {
      return json({ success: false, error: "Active SMS consent required" }, 403);
    }

    // Synthetic diagnostic message is accepted through the same authenticated
    // device + consent checks, but is not inserted as a real customer SMS.
    if (sender === "RUPI_PAY_TEST") {
      return json({
        success: true,
        accepted: true,
        test: true,
        message: "Server accepted the synthetic SMS forwarding test.",
      });
    }

    // Sensitive authentication/payment codes are never stored or forwarded.
    if (isSensitiveMessage(message)) {
      return json({
        success: true,
        accepted: false,
        filtered: true,
        reason: "Sensitive security message was not forwarded.",
      });
    }

    stage = "message_insert";
    const { data: savedMessage, error: insertError } = await adminClient
      .from("rupi_sms_messages")
      .insert({
        customer_id: customer.id,
        device_id: device.id,
        sender,
        message_body: message,
        received_at: receivedAt.toISOString(),
      })
      .select("id")
      .single();

    if (insertError || !savedMessage) {
      console.error("SMS receive insert failed:", insertError?.message ?? "No inserted row returned");
      return json({ success: false, error: "SMS message could not be saved" }, 500);
    }

    // Admin notification contains metadata only; never include SMS body or codes.
    const { error: notificationError } = await adminClient
      .from("rupi_admin_notifications")
      .insert({
        event_type: "SMS_RECEIVED",
        customer_id: String(customer.id),
        device_id: String(device.id),
        device_model: String(device.device_model ?? "Unknown device"),
        message_id: String(savedMessage.id),
      });

    if (notificationError) {
      console.error("SMS admin notification insert failed:", notificationError.message);
    }

    return json({ success: true, accepted: true, notification_created: !notificationError });
  } catch (error) {
    console.error("SMS receive unexpected failure at", stage, error);
    return json({
      success: false,
      error: "SMS receive request failed",
      stage,
    }, 500);
  }
});
