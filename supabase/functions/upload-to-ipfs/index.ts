// ============================================================
// BlockID — Pinata IPFS Upload Edge Function
// ============================================================
// Receives encrypted document payload from Android client,
// uploads to Pinata IPFS, returns CID.
//
// Server secrets used:
//   PINATA_JWT — Pinata API authentication token
//
// NEVER exposes Pinata credentials to the client.
// ============================================================

import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
};

serve(async (req: Request) => {
  // Handle CORS preflight
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    // 1. Validate authorization
    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(
        JSON.stringify({ success: false, error: "Missing authorization" }),
        { status: 401, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // Verify the JWT using Supabase
    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const supabaseServiceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const supabase = createClient(supabaseUrl, supabaseServiceKey);

    const token = authHeader.replace("Bearer ", "");
    const { data: { user }, error: authError } = await supabase.auth.getUser(token);

    if (authError || !user) {
      return new Response(
        JSON.stringify({ success: false, error: "Invalid or expired token" }),
        { status: 401, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // 2. Parse request body
    const body = await req.json();
    const { encrypted_payload, file_name, document_type } = body;

    if (!encrypted_payload) {
      return new Response(
        JSON.stringify({ success: false, error: "Missing encrypted payload" }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // 3. Get Pinata credentials (server-side only)
    const pinataJwt = Deno.env.get("PINATA_JWT");
    if (!pinataJwt) {
      return new Response(
        JSON.stringify({
          success: false,
          error: "IPFS storage not configured",
          status: "NOT_CONFIGURED",
        }),
        { status: 503, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // 4. Decode the encrypted payload from Base64
    const payloadBytes = Uint8Array.from(atob(encrypted_payload), (c) =>
      c.charCodeAt(0)
    );

    // 5. Upload to Pinata
    const formData = new FormData();
    const blob = new Blob([payloadBytes], { type: "application/octet-stream" });
    formData.append("file", blob, `blockid_encrypted_${Date.now()}.bin`);

    const pinataMetadata = JSON.stringify({
      name: `blockid_${user.id}_${document_type || "doc"}_${Date.now()}`,
      keyvalues: {
        user_id: user.id,
        document_type: document_type || "unknown",
        encrypted: "true",
        version: "v1",
      },
    });
    formData.append("pinataMetadata", pinataMetadata);

    const pinataOptions = JSON.stringify({
      cidVersion: 1,
    });
    formData.append("pinataOptions", pinataOptions);

    const pinataResponse = await fetch(
      "https://api.pinata.cloud/pinning/pinFileToIPFS",
      {
        method: "POST",
        headers: {
          Authorization: `Bearer ${pinataJwt}`,
        },
        body: formData,
      }
    );

    if (!pinataResponse.ok) {
      const errorText = await pinataResponse.text();
      console.error("Pinata upload failed:", pinataResponse.status);
      return new Response(
        JSON.stringify({
          success: false,
          error: "Secure storage upload failed",
          status: "FAILED",
        }),
        { status: 502, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    const pinataResult = await pinataResponse.json();
    const ipfsCid = pinataResult.IpfsHash;

    // 6. Return safe result (CID only — no credentials)
    return new Response(
      JSON.stringify({
        success: true,
        ipfs_cid: ipfsCid,
        pin_size: pinataResult.PinSize,
        timestamp: pinataResult.Timestamp,
        status: "STORED",
      }),
      {
        status: 200,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      }
    );
  } catch (error) {
    console.error("Upload function error:", error.message);
    return new Response(
      JSON.stringify({ success: false, error: "Internal server error" }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  }
});
