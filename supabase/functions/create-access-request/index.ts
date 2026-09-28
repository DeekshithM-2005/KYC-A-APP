// Supabase Edge Function: create-access-request
// Allows verified institutions to submit formal, scoped KYC access requests to users

import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

interface CreateAccessRequestBody {
  target_user_id?: string;
  block_id?: string;
  qr_token?: string;
  requested_scope: {
    identity?: boolean;
    kycStatus?: boolean;
    documentAuthenticity?: boolean;
    address?: boolean;
    rawDocument?: boolean;
  };
  purpose: string;
  duration_seconds: number;
  message?: string;
}

serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(JSON.stringify({ error: "Missing Authorization header" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
    const supabaseServiceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

    const userClient = createClient(supabaseUrl, supabaseAnonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const { data: { user }, error: authError } = await userClient.auth.getUser();
    if (authError || !user) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const adminClient = createClient(supabaseUrl, supabaseServiceKey);

    // 1. Verify caller is an active verifier
    const { data: verifierProfile, error: vpError } = await adminClient
      .from("verifier_profiles")
      .select("id, institution_id, role, status")
      .eq("user_id", user.id)
      .single();

    if (vpError || !verifierProfile || verifierProfile.status !== "ACTIVE") {
      return new Response(JSON.stringify({ error: "Forbidden: Caller is not an authorized verifier" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const body: CreateAccessRequestBody = await req.json();
    const { target_user_id, block_id, qr_token, requested_scope, purpose, duration_seconds, message } = body;

    if (!purpose || purpose.trim().length === 0) {
      return new Response(JSON.stringify({ error: "Purpose is required and cannot be empty" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (!duration_seconds || duration_seconds <= 0) {
      return new Response(JSON.stringify({ error: "Valid duration_seconds is required" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 2. Resolve target user
    let targetUserId = target_user_id;

    if (qr_token) {
      const { data: qrRecord, error: qrError } = await adminClient
        .from("temporary_qr_tokens")
        .select("user_id, expires_at, used")
        .eq("token", qr_token)
        .single();

      if (qrError || !qrRecord) {
        return new Response(JSON.stringify({ error: "Invalid QR verification token" }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }

      if (qrRecord.used || new Date(qrRecord.expires_at).getTime() < Date.now()) {
        return new Response(JSON.stringify({ error: "QR verification token has expired or already been used" }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }

      targetUserId = qrRecord.user_id;
      // Mark token as used
      await adminClient.from("temporary_qr_tokens").update({ used: true }).eq("token", qr_token);
    } else if (block_id) {
      const { data: userProfile, error: profError } = await adminClient
        .from("profiles")
        .select("id")
        .eq("block_id", block_id)
        .single();

      if (profError || !userProfile) {
        return new Response(JSON.stringify({ error: `User with BlockID identifier '${block_id}' not found` }), {
          status: 404,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }
      targetUserId = userProfile.id;
    }

    if (!targetUserId) {
      return new Response(JSON.stringify({ error: "Target user could not be identified" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const expiresAt = new Date(Date.now() + duration_seconds * 1000).toISOString();

    const scope = {
      identity: Boolean(requested_scope?.identity),
      kycStatus: Boolean(requested_scope?.kycStatus),
      documentAuthenticity: Boolean(requested_scope?.documentAuthenticity),
      address: Boolean(requested_scope?.address),
      rawDocument: Boolean(requested_scope?.rawDocument),
    };

    // 3. Create access request record
    const { data: newRequest, error: insertError } = await adminClient
      .from("access_requests")
      .insert({
        requester_id: verifierProfile.id,
        institution_id: verifierProfile.institution_id,
        user_id: targetUserId,
        requested_scope: scope,
        purpose: purpose.trim(),
        message: message?.trim() || null,
        expires_at: expiresAt,
        status: "PENDING",
      })
      .select("*, institutions(name, registration_id)")
      .single();

    if (insertError) {
      return new Response(JSON.stringify({ error: insertError.message }), {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 4. Log Audit Event
    await adminClient.from("audit_events").insert({
      user_id: targetUserId,
      event_type: "DOCUMENT_ACCESS_GRANTED", // or custom event type
      metadata: {
        action: "REQUEST_CREATED",
        request_id: newRequest.id,
        institution_id: verifierProfile.institution_id,
        requester_id: verifierProfile.id,
        scope: scope,
        purpose: purpose.trim(),
        expires_at: expiresAt,
      },
    });

    return new Response(JSON.stringify({ success: true, request: newRequest }), {
      status: 201,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : "Unknown error";
    return new Response(JSON.stringify({ error: message }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
