// Supabase Edge Function: verify-blockchain-tx
// Verifies Ethereum Sepolia transactions via Alchemy RPC server-side and updates ledger

import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

interface VerifyTxRequest {
  transaction_hash: string;
  submission_id?: string;
  record_id: string;
  network?: string;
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
    const alchemyUrl = Deno.env.get("ALCHEMY_SEPOLIA_URL") ?? "https://ethereum-sepolia-rpc.publicnode.com";

    // Authenticate caller
    const supabaseClient = createClient(supabaseUrl, supabaseAnonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const { data: { user }, error: userError } = await supabaseClient.auth.getUser();

    if (userError || !user) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const body: VerifyTxRequest = await req.json();
    const { transaction_hash, submission_id, record_id } = body;

    if (!transaction_hash || !record_id) {
      return new Response(JSON.stringify({ error: "Missing required transaction_hash or record_id" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Query RPC via Alchemy
    const rpcPayload = {
      jsonrpc: "2.0",
      method: "eth_getTransactionReceipt",
      params: [transaction_hash],
      id: 1,
    };

    const rpcResponse = await fetch(alchemyUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(rpcPayload),
    });

    const rpcData = await rpcResponse.json();
    const receipt = rpcData?.result;

    if (!receipt) {
      return new Response(JSON.stringify({
        success: true,
        confirmed: false,
        status: "PENDING",
        message: "Transaction receipt not found yet; transaction is pending in mempool.",
      }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const isSuccess = receipt.status === "0x1";
    const blockNumber = parseInt(receipt.blockNumber, 16);
    const gasUsed = parseInt(receipt.gasUsed, 16);

    // Use Service Role to securely update records
    const adminClient = createClient(supabaseUrl, supabaseServiceKey);

    const txStatus = isSuccess ? "CONFIRMED" : "FAILED";

    // 1. Update blockchain_transactions
    await adminClient
      .from("blockchain_transactions")
      .update({
        status: txStatus,
        block_number: blockNumber,
        gas_used: gasUsed,
        confirmed_at: isSuccess ? new Date().toISOString() : null,
      })
      .match({ transaction_hash, user_id: user.id });

    // 2. If success and submission_id provided, update kyc_submissions status
    if (isSuccess && submission_id) {
      await adminClient
        .from("kyc_submissions")
        .update({ status: "PENDING_REVIEW" })
        .match({ id: submission_id, user_id: user.id });
    }

    // 3. Log audit event
    await adminClient.from("audit_events").insert({
      user_id: user.id,
      event_type: isSuccess ? "BLOCKCHAIN_CONFIRMED" : "BLOCKCHAIN_FAILED",
      resource_id: record_id,
      details: {
        transaction_hash,
        block_number: blockNumber.toString(),
        network: "sepolia",
      },
    });

    return new Response(JSON.stringify({
      success: true,
      confirmed: isSuccess,
      status: txStatus,
      block_number: blockNumber,
      gas_used: gasUsed,
      transaction_hash,
    }), {
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });

  } catch (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
