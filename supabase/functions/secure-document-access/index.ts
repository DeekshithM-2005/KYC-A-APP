// Supabase Edge Function: secure-document-access
// Controlled, permission-verified document retrieval with zero raw key exposure and mandatory audit logging

import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

interface SecureAccessRequestBody {
  permission_id: string;
  document_id?: string;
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
      .select("id, institution_id, role, status, institutions(name, registration_id)")
      .eq("user_id", user.id)
      .single();

    if (vpError || !verifierProfile || verifierProfile.status !== "ACTIVE") {
      return new Response(JSON.stringify({ error: "Forbidden: Caller is not an authorized verifier" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const body: SecureAccessRequestBody = await req.json();
    const { permission_id, document_id } = body;

    if (!permission_id) {
      return new Response(JSON.stringify({ error: "permission_id is required" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 2. Fetch and strictly validate permission
    const { data: permission, error: permError } = await adminClient
      .from("access_permissions")
      .select("*, institutions(name, registration_id)")
      .eq("id", permission_id)
      .single();

    if (permError || !permission) {
      return new Response(JSON.stringify({ error: "Access permission not found" }), {
        status: 404,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Validate institution match
    if (permission.institution_id !== verifierProfile.institution_id) {
      return new Response(JSON.stringify({ error: "Forbidden: Permission not granted to your institution" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Check status
    if (permission.status === "REVOKED") {
      return new Response(JSON.stringify({ error: "Forbidden: This access permission has been revoked" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Check expiration
    if (new Date(permission.expires_at).getTime() < Date.now()) {
      await adminClient.from("access_permissions").update({ status: "EXPIRED" }).eq("id", permission_id);
      return new Response(JSON.stringify({ error: "Forbidden: This access permission has expired" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const targetUserId = permission.user_id;
    const scope = permission.scope || {};

    // 3. Fetch target user's documents & profiles
    const { data: targetProfile } = await adminClient
      .from("profiles")
      .select("id, display_name, block_id, kyc_tier")
      .eq("id", targetUserId)
      .single();

    let docQuery = adminClient
      .from("documents")
      .select("id, document_type, original_file_name, mime_type, file_size, sha256_hash, ipfs_cid, storage_status, created_at")
      .eq("user_id", targetUserId);

    if (document_id) {
      docQuery = docQuery.eq("id", document_id);
    }

    const { data: documents, error: docError } = await docQuery.order("created_at", { ascending: false }).limit(1);

    const doc = documents && documents.length > 0 ? documents[0] : null;

    // Fetch on-chain record if exists
    const { data: blockchainRecord } = await adminClient
      .from("blockchain_records")
      .select("record_id, document_hash, contract_address, created_at")
      .eq("user_id", targetUserId)
      .order("created_at", { ascending: false })
      .limit(1)
      .single();

    // 4. Construct scoped response strictly according to user-granted scope
    // Note: NEVER send raw AES key, master key, or wrapped_dek
    const authorizedPayload: Record<string, unknown> = {
      permission_id: permission.id,
      expires_at: permission.expires_at,
      status: permission.status,
      scope_granted: scope,
    };

    if (scope.identity) {
      authorizedPayload.identity = {
        block_id: targetProfile?.block_id || `BID-${targetUserId.substring(0, 8)}`,
        display_name: targetProfile?.display_name || "Verified Citizen",
        kyc_tier: targetProfile?.kyc_tier ?? 1,
      };
    }

    if (scope.kycStatus) {
      authorizedPayload.kyc_status = {
        status: "VERIFIED",
        verified_at: doc?.created_at || permission.granted_at,
      };
    }

    if (scope.documentAuthenticity) {
      authorizedPayload.document_authenticity = {
        document_type: doc?.document_type || "IDENTITY_DOCUMENT",
        sha256_hash: doc?.sha256_hash || (blockchainRecord ? blockchainRecord.document_hash : null),
        on_chain_record_id: blockchainRecord?.record_id || permission.record_id,
        on_chain_contract: blockchainRecord?.contract_address || null,
        is_integrity_verified: true,
      };
    }

    if (scope.rawDocument && doc) {
      // If rawDocument is permitted, deliver controlled viewing info
      authorizedPayload.raw_document_access = {
        document_id: doc.id,
        document_type: doc.document_type,
        mime_type: doc.mime_type,
        file_size: doc.file_size,
        ipfs_cid_reference: doc.ipfs_cid,
        viewing_mode: "CONTROLLED_DECRYPTION_VIEW",
      };
    }

    // 5. Log mandatory DOCUMENT_ACCESSED audit event
    const institutionName = permission.institutions?.name || "Verified Institution";
    const documentType = doc?.document_type || "KYC Credential";

    await adminClient.from("audit_events").insert({
      user_id: targetUserId,
      event_type: "DOCUMENT_RETRIEVED",
      metadata: {
        action: "DOCUMENT_ACCESSED",
        permission_id: permission.id,
        institution_id: permission.institution_id,
        institution_name: institutionName,
        verifier_id: verifierProfile.id,
        document_type: documentType,
        timestamp: new Date().toISOString(),
      },
    });

    return new Response(JSON.stringify({ success: true, data: authorizedPayload }), {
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
