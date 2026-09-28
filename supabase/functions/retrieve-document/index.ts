// ============================================================
// BlockID — Document Retrieval Edge Function
// ============================================================
// Permission-controlled IPFS document retrieval.
// Validates user ownership before returning encrypted content.
// ============================================================

import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
};

serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    // 1. Authenticate
    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return jsonResponse(401, { success: false, error: "Missing authorization" });
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const supabaseServiceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const supabase = createClient(supabaseUrl, supabaseServiceKey);

    const token = authHeader.replace("Bearer ", "");
    const { data: { user }, error: authError } = await supabase.auth.getUser(token);

    if (authError || !user) {
      return jsonResponse(401, { success: false, error: "Invalid or expired token" });
    }

    // 2. Parse request
    const body = await req.json();
    const { document_id } = body;

    if (!document_id) {
      return jsonResponse(400, { success: false, error: "Missing document_id" });
    }

    // 3. Verify document ownership
    const { data: document, error: docError } = await supabase
      .from("documents")
      .select("*")
      .eq("id", document_id)
      .eq("user_id", user.id)
      .single();

    if (docError || !document) {
      return jsonResponse(403, {
        success: false,
        error: "Document not found or not authorized",
      });
    }

    if (!document.ipfs_cid) {
      return jsonResponse(404, {
        success: false,
        error: "Document not yet stored on IPFS",
      });
    }

    // 4. Retrieve from Pinata gateway
    const pinataJwt = Deno.env.get("PINATA_JWT");
    const pinataGateway = Deno.env.get("PINATA_GATEWAY") || "https://gateway.pinata.cloud";

    if (!pinataJwt) {
      return jsonResponse(503, {
        success: false,
        error: "IPFS retrieval not configured",
      });
    }

    const gatewayUrl = `${pinataGateway}/ipfs/${document.ipfs_cid}`;
    const gatewayResponse = await fetch(gatewayUrl, {
      headers: {
        "x-pinata-gateway-token": pinataJwt,
      },
    });

    if (!gatewayResponse.ok) {
      return jsonResponse(502, {
        success: false,
        error: "Failed to retrieve document from secure storage",
      });
    }

    const encryptedBytes = await gatewayResponse.arrayBuffer();
    const base64Payload = btoa(
      String.fromCharCode(...new Uint8Array(encryptedBytes))
    );

    // 5. Create audit event
    await supabase.from("audit_events").insert({
      user_id: user.id,
      event_type: "DOCUMENT_RETRIEVED",
      related_resource_id: document_id,
      metadata: {
        ipfs_cid: document.ipfs_cid,
        document_type: document.document_type,
      },
    });

    // 6. Return encrypted payload
    return jsonResponse(200, {
      success: true,
      document_id: document.id,
      encrypted_payload: base64Payload,
      wrapped_dek: document.wrapped_dek,
      encryption_version: document.encryption_version,
      sha256_hash: document.sha256_hash,
    });
  } catch (error) {
    console.error("Retrieve document error:", error.message);
    return jsonResponse(500, { success: false, error: "Internal server error" });
  }
});

function jsonResponse(status: number, body: Record<string, unknown>) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}
