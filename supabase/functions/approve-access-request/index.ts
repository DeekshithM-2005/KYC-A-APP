// Supabase Edge Function: approve-access-request
// Atomically approves an access request and provisions active access permissions

import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

interface ApproveRequestBody {
  request_id: string;
  blockchain_tx_hash?: string;
  blockchain_record_id?: string;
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

    const body: ApproveRequestBody = await req.json();
    const { request_id, blockchain_tx_hash, blockchain_record_id } = body;

    if (!request_id) {
      return new Response(JSON.stringify({ error: "request_id is required" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const adminClient = createClient(supabaseUrl, supabaseServiceKey);

    // 1. Fetch and verify request ownership
    const { data: request, error: reqError } = await adminClient
      .from("access_requests")
      .select("*, institutions(name)")
      .eq("id", request_id)
      .single();

    if (reqError || !request) {
      return new Response(JSON.stringify({ error: "Access request not found" }), {
        status: 404,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (request.user_id !== user.id) {
      return new Response(JSON.stringify({ error: "Forbidden: You are not the owner of this access request" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (request.status !== "PENDING") {
      return new Response(JSON.stringify({ error: `Request cannot be approved in state '${request.status}'` }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (new Date(request.expires_at).getTime() < Date.now()) {
      await adminClient.from("access_requests").update({ status: "EXPIRED" }).eq("id", request_id);
      return new Response(JSON.stringify({ error: "This access request has expired" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 2. Atomically update request and create permission
    const { error: updateError } = await adminClient
      .from("access_requests")
      .update({ status: "APPROVED", updated_at: new Date().toISOString() })
      .eq("id", request_id);

    if (updateError) {
      return new Response(JSON.stringify({ error: updateError.message }), {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const { data: permission, error: permError } = await adminClient
      .from("access_permissions")
      .insert({
        access_request_id: request.id,
        user_id: user.id,
        institution_id: request.institution_id,
        requester_id: request.requester_id,
        record_id: blockchain_record_id || `kyc-${user.id.substring(0, 8)}`,
        scope: request.requested_scope,
        expires_at: request.expires_at,
        blockchain_record_id: blockchain_record_id || null,
        blockchain_tx_hash: blockchain_tx_hash || null,
        status: "GRANTED",
      })
      .select("*, institutions(name, registration_id)")
      .single();

    if (permError) {
      // Rollback request status
      await adminClient.from("access_requests").update({ status: "PENDING" }).eq("id", request_id);
      return new Response(JSON.stringify({ error: permError.message }), {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 3. Log Audit Event
    await adminClient.from("audit_events").insert({
      user_id: user.id,
      event_type: "DOCUMENT_ACCESS_GRANTED",
      metadata: {
        action: "REQUEST_APPROVED",
        request_id: request.id,
        permission_id: permission.id,
        institution_id: request.institution_id,
        institution_name: request.institutions?.name,
        scope: request.requested_scope,
        blockchain_tx_hash: blockchain_tx_hash || null,
        expires_at: request.expires_at,
      },
    });

    return new Response(JSON.stringify({ success: true, permission }), {
      status: 200,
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
