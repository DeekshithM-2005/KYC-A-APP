package com.blockid.app.feature.blockchain.data.remote

import com.blockid.app.feature.blockchain.data.BlockchainConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.math.BigInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ethereum JSON-RPC client communicating with Alchemy / Sepolia testnet nodes.
 * Features automated multi-endpoint fallback for high reliability.
 */
@Singleton
class EthereumRpcService @Inject constructor(
    private val httpClient: HttpClient,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private var activeRpcUrlIndex = 0

    private val currentRpcUrl: String
        get() = BlockchainConfig.RPC_ENDPOINTS[activeRpcUrlIndex % BlockchainConfig.RPC_ENDPOINTS.size]

    private fun rotateRpcUrl() {
        activeRpcUrlIndex = (activeRpcUrlIndex + 1) % BlockchainConfig.RPC_ENDPOINTS.size
    }

    /**
     * Executes an Ethereum JSON-RPC call with endpoint failover.
     */
    suspend fun executeRpc(method: String, params: JsonArray): Result<JsonElement> = withContext(Dispatchers.IO) {
        var lastException: Exception? = null

        for (attempt in BlockchainConfig.RPC_ENDPOINTS.indices) {
            val url = currentRpcUrl
            try {
                val payload = buildJsonObject {
                    put("jsonrpc", "2.0")
                    put("method", method)
                    put("params", params)
                    put("id", 1)
                }.toString()

                val response = httpClient.post(url) {
                    contentType(ContentType.Application.Json)
                    setBody(payload)
                }

                if (response.status.isSuccess()) {
                    val responseText = response.bodyAsText()
                    val parsed = json.parseToJsonElement(responseText).jsonObject

                    if (parsed.containsKey("error") && parsed["error"] != null) {
                        val errorObj = parsed["error"]?.jsonObject
                        val errorMsg = errorObj?.get("message")?.jsonPrimitive?.content ?: "RPC error"
                        return@withContext Result.failure(Exception("RPC error: $errorMsg"))
                    }

                    val resultElement = parsed["result"]
                    if (resultElement != null) {
                        return@withContext Result.success(resultElement)
                    } else {
                        return@withContext Result.failure(Exception("Null result from RPC"))
                    }
                } else {
                    lastException = Exception("HTTP ${response.status.value} from $url")
                    rotateRpcUrl()
                }
            } catch (e: Exception) {
                lastException = e
                rotateRpcUrl()
            }
        }

        Result.failure(lastException ?: Exception("All RPC endpoints failed"))
    }

    /**
     * Queries the latest block number on Sepolia testnet.
     */
    suspend fun getBlockNumber(): Result<Long> {
        val result = executeRpc("eth_blockNumber", buildJsonArray { })
        return result.mapCatching { element ->
            val hex = element.jsonPrimitive.content.removePrefix("0x")
            hex.toLong(16)
        }
    }

    /**
     * Queries the balance of an address on Sepolia in wei, formatted as SEP.
     */
    suspend fun getBalance(address: String): Result<String> {
        val params = buildJsonArray {
            add(kotlinx.serialization.json.JsonPrimitive(address))
            add(kotlinx.serialization.json.JsonPrimitive("latest"))
        }
        val result = executeRpc("eth_getBalance", params)
        return result.mapCatching { element ->
            val hex = element.jsonPrimitive.content.removePrefix("0x")
            val weiBigInt = BigInteger(hex, 16)
            val ethBigDecimal = BigDecimal(weiBigInt).divide(BigDecimal("1000000000000000000"))
            String.format("%.4f SEP", ethBigDecimal.toDouble())
        }
    }

    /**
     * Queries a transaction receipt by hash.
     * Returns null if transaction is still pending in mempool.
     */
    suspend fun getTransactionReceipt(txHash: String): Result<EthereumTransactionReceipt?> {
        val params = buildJsonArray {
            add(kotlinx.serialization.json.JsonPrimitive(txHash))
        }
        val result = executeRpc("eth_getTransactionReceipt", params)
        return result.mapCatching { element ->
            if (element is kotlinx.serialization.json.JsonNull) {
                null
            } else {
                val obj = element.jsonObject
                val statusHex = obj["status"]?.jsonPrimitive?.content ?: "0x0"
                val blockNumberHex = obj["blockNumber"]?.jsonPrimitive?.content?.removePrefix("0x")
                val gasUsedHex = obj["gasUsed"]?.jsonPrimitive?.content?.removePrefix("0x")

                EthereumTransactionReceipt(
                    transactionHash = txHash,
                    blockNumber = blockNumberHex?.toLongOrNull(16) ?: 0L,
                    status = if (statusHex == "0x1") "CONFIRMED" else "FAILED",
                    isSuccess = statusHex == "0x1",
                    gasUsed = gasUsedHex?.toLongOrNull(16),
                    from = obj["from"]?.jsonPrimitive?.content,
                    to = obj["to"]?.jsonPrimitive?.content
                )
            }
        }
    }

    /**
     * Executes a read-only smart contract call (eth_call).
     */
    suspend fun call(toContract: String, data: String): Result<String> {
        val callObj = buildJsonObject {
            put("to", toContract)
            put("data", data)
        }
        val params = buildJsonArray {
            add(callObj)
            add(kotlinx.serialization.json.JsonPrimitive("latest"))
        }
        val result = executeRpc("eth_call", params)
        return result.mapCatching { element ->
            element.jsonPrimitive.content
        }
    }

    /**
     * Queries current gas price in wei.
     */
    suspend fun getGasPrice(): Result<Long> {
        val result = executeRpc("eth_gasPrice", buildJsonArray { })
        return result.mapCatching { element ->
            val hex = element.jsonPrimitive.content.removePrefix("0x")
            hex.toLong(16)
        }
    }
}

/**
 * Representation of an on-chain transaction receipt.
 */
data class EthereumTransactionReceipt(
    val transactionHash: String,
    val blockNumber: Long,
    val status: String,
    val isSuccess: Boolean,
    val gasUsed: Long? = null,
    val from: String? = null,
    val to: String? = null,
)
