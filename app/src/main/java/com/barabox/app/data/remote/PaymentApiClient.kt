package com.barabox.app.data.remote

import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.PaymentApiResult
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.PaymentSplitCalculator
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.PaymentTransaction
import com.barabox.app.data.model.TransactionStatus
import com.barabox.app.data.model.TwoStagePaymentSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Authenticated REST client for BaraBox two-stage payments backed by Supabase public.payment_transactions.
 * NEVER stores payment gateway secret keys and NEVER fabricates PAID confirmations.
 */
class PaymentApiClient(
    private val restUrlProvider: () -> String = { ApiConfig.supabaseRestUrl },
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_PUBLISHABLE_KEY },
    private val connectTimeoutMs: Int = 8000,
    private val readTimeoutMs: Int = 8000
) {
    private val baseUrl: String get() = restUrlProvider()

    suspend fun createStagePayment(
        orderNumber: String,
        stage: PaymentStage,
        method: PaymentMethod,
        authToken: String?,
        userId: String? = null,
        amount: Int = 0
    ): PaymentApiResult<PaymentTransaction> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext PaymentApiResult.Error(
                "Silakan login terlebih dahulu untuk membuat transaksi pembayaran.",
                isNetworkError = false
            )
        }
        try {
            val reference = "${stage.name}-$orderNumber-${(1000..9999).random()}"

            // Check if a PENDING transaction already exists for this order + stage so we don't create duplicates
            val checkConn = openConnection(
                "$baseUrl/payment_transactions?order_number=eq.$orderNumber&stage=eq.${stage.name}&status=eq.PENDING&select=id,payment_reference",
                "GET",
                authToken
            )
            val checkCode = checkConn.responseCode
            val checkBody = readResponse(checkConn, checkCode)
            checkConn.disconnect()

            val existingPendingId = if (checkCode in 200..299) {
                val arr = runCatching { JSONArray(checkBody) }.getOrNull()
                if (arr != null && arr.length() > 0) arr.getJSONObject(0).optString("id").takeIf { it.isNotBlank() } else null
            } else null

            val endpoint = if (existingPendingId != null) {
                "$baseUrl/payment_transactions?id=eq.$existingPendingId"
            } else {
                "$baseUrl/payment_transactions"
            }
            val httpMethod = if (existingPendingId != null) "PATCH" else "POST"

            val conn = openConnection(endpoint, httpMethod, authToken).apply {
                doOutput = true
                setRequestProperty("Prefer", "return=representation")
            }

            val payload = JSONObject().apply {
                if (existingPendingId == null) {
                    if (!userId.isNullOrBlank()) put("user_id", userId)
                    put("order_number", orderNumber)
                    put("stage", stage.name)
                    put("amount", amount.coerceAtLeast(1000))
                    put("status", "PENDING")
                }
                put("payment_reference", reference)
                put("payment_method", method.name)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }

            val code = conn.responseCode
            val body = readResponse(conn, code)
            conn.disconnect()

            if (code in 200..299) {
                val arr = JSONArray(body)
                val obj = if (arr.length() > 0) arr.getJSONObject(0) else payload
                PaymentApiResult.Success(parseTransaction(obj))
            } else {
                PaymentApiResult.Error(extractMessage(body, "Gagal membuat sesi pembayaran (HTTP $code)."))
            }
        } catch (e: Exception) {
            PaymentApiResult.Error(
                "Server pembayaran tidak terjangkau (${e.localizedMessage ?: "offline"}). Tidak ada transaksi yang diproses.",
                isNetworkError = true
            )
        }
    }

    suspend fun fetchOrderPayments(
        orderNumber: String,
        authToken: String?,
        totalAmount: Int = 0
    ): PaymentApiResult<TwoStagePaymentSummary> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext PaymentApiResult.Error(
                "Silakan login untuk memverifikasi status pembayaran.",
                isNetworkError = false
            )
        }
        try {
            val conn = openConnection(
                "$baseUrl/payment_transactions?order_number=eq.$orderNumber&order=created_at.asc",
                "GET",
                authToken
            )
            val code = conn.responseCode
            val body = readResponse(conn, code)
            conn.disconnect()

            if (code in 200..299) {
                val arr = JSONArray(body)
                val transactions = buildList {
                    for (i in 0 until arr.length()) {
                        add(parseTransaction(arr.getJSONObject(i)))
                    }
                }
                val (dp, rem) = PaymentSplitCalculator.splitFiftyFifty(totalAmount)
                val dpPaid = transactions.any { it.stage == PaymentStage.DP && it.status == TransactionStatus.PAID }
                val remPaid = transactions.any { it.stage == PaymentStage.REMAINING && it.status == TransactionStatus.PAID }
                val status = when {
                    dpPaid && remPaid -> OrderPaymentStatus.FULLY_PAID
                    dpPaid -> OrderPaymentStatus.DP_PAID
                    else -> OrderPaymentStatus.PENDING_DP
                }

                PaymentApiResult.Success(
                    TwoStagePaymentSummary(
                        orderNumber = orderNumber,
                        totalAmount = totalAmount,
                        dpAmount = dp,
                        remainingAmount = rem,
                        paymentStatus = status,
                        transactions = transactions
                    )
                )
            } else {
                PaymentApiResult.Error(extractMessage(body, "Gagal memuat status pembayaran (HTTP $code)."))
            }
        } catch (e: Exception) {
            PaymentApiResult.Error(
                "Gagal verifikasi pembayaran (${e.localizedMessage ?: "offline"}).",
                isNetworkError = true
            )
        }
    }

    private fun openConnection(url: String, method: String, authToken: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("apikey", apiKeyProvider())
            setRequestProperty("Authorization", "Bearer $authToken")
        }

    private fun readResponse(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
    }

    private fun extractMessage(body: String, fallback: String): String =
        runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty().ifBlank { fallback }

    private fun parseTransaction(obj: JSONObject): PaymentTransaction {
        val stage = runCatching {
            PaymentStage.valueOf(obj.optString("stage", "DP").uppercase())
        }.getOrDefault(PaymentStage.DP)

        val method = runCatching {
            PaymentMethod.valueOf(obj.optString("payment_method", "QRIS").uppercase())
        }.getOrDefault(PaymentMethod.QRIS)

        val status = runCatching {
            TransactionStatus.valueOf(obj.optString("status", "PENDING").uppercase())
        }.getOrDefault(TransactionStatus.PENDING)

        return PaymentTransaction(
            reference = obj.optString("payment_reference"),
            stage = stage,
            method = method,
            amount = obj.optInt("amount", 0),
            status = status,
            expiresAt = obj.optString("expires_at").takeIf { it.isNotBlank() && it != "null" },
            paidAt = obj.optString("paid_at").takeIf { it.isNotBlank() && it != "null" },
            receiptNumber = obj.optString("receipt_number").takeIf { it.isNotBlank() && it != "null" },
            paymentUrl = obj.optString("payment_url").takeIf { it.isNotBlank() && it != "null" }
        )
    }
}
