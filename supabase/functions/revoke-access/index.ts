// Supabase Edge Function: revoke-access
// Allows identity owners to revoke previously granted access permissions with immediate effect

import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

interface RevokeAccessBody {
  permission_id: string;
  reason?: string;
  blockchain_tx_hash?: string;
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

    const body: RevokeAccessBody = await req.json();
    const { permission_id, reason, blockchain_tx_hash } = body;

    if (!permission_id) {
      return new Response(JSON.stringify({ error: "permission_id is required" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const adminClient = createClient(supabaseUrl, supabaseServiceKey);

    // 1. Fetch and verify permission ownership
    const { data: permission, error: permError } = await adminClient
      .from("access_permissions")
      .select("*, institutions(name)")
      .eq("id", permission_id)
      .single();

    if (permError || !permission) {
      return new Response(JSON.stringify({ error: "Access permission not found" }), {
        status: 404,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (permission.user_id !== user.id) {
      return new Response(JSON.stringify({ error: "Forbidden: You are not the owner of this permission" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (permission.status !== "GRANTED") {
      return new Response(JSON.stringify({ error: `Permission is already ${permission.status}` }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const now = new Date().toISOString();

    // 2. Mark permission REVOKED
    const { error: updatePermError } = await adminClient
      .from("access_permissions")
      .update({
        status: "REVOKED",
        revoked_at: now,
        blockchain_tx_hash: blockchain_tx_hash || permission.blockchain_tx_hash,
      })
      .eq("id", permission_id);

    if (updatePermError) {
      return new Response(JSON.stringify({ error: updatePermError.message }), {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 3. Mark underlying request REVOKED
    if (permission.access_request_id) {
      await adminClient
        .from("access_requests")
        .update({ status: "REVOKED", updated_at: now })
        .eq("id", permission.access_request_id);
    }

    // 4. Log Audit Event
    await adminClient.from("audit_events").insert({
      user_id: user.id,
      event_type: "DOCUMENT_ACCESS_REVOKED",
      metadata: {
        action: "ACCESS_REVOKED",
        permission_id: permission.id,
        institution_id: permission.institution_id,
        institution_name: permission.institutions?.name,
        reason: reason || "Revoked by user",
        blockchain_tx_hash: blockchain_tx_hash || null,
        revoked_at: now,
      },
    });

    return new Response(JSON.stringify({ success: true, message: "Permission revoked successfully" }), {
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
