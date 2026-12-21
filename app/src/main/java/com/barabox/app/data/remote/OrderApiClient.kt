package com.barabox.app.data.remote

import com.barabox.app.data.model.OrderLineItemSnapshot
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.PaymentMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class PaginatedOrdersResponse(
    val orders: List<OrderSummary>,
    val currentPage: Int,
    val lastPage: Int,
    val total: Int
) {
    val hasMore: Boolean get() = currentPage < lastPage
}

sealed class OrderApiResult<out T> {
    data class Success<T>(val data: T) : OrderApiResult<T>()
    data class Error(val message: String, val isNetworkError: Boolean = false) : OrderApiResult<Nothing>()
}

/**
 * Authenticated REST client for Supabase public.orders (protected by RLS).
 */
class OrderApiClient(
    private val restUrlProvider: () -> String = { ApiConfig.supabaseRestUrl },
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_PUBLISHABLE_KEY },
    private val connectTimeoutMs: Int = 8000,
    private val readTimeoutMs: Int = 8000
) {
    private val baseUrl: String get() = restUrlProvider()

    suspend fun createOrder(
        order: OrderSummary,
        authToken: String?
    ): OrderApiResult<String> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext OrderApiResult.Error("Not authenticated.", isNetworkError = true)
        }
        try {
            val conn = openConnection("$baseUrl/orders", "POST", authToken).apply {
                doOutput = true
                setRequestProperty("Prefer", "return=representation")
            }
            val itemsJson = JSONArray()
            order.items.forEach { item ->
                itemsJson.put(
                    JSONObject()
                        .put("item_id", item.itemId)
                        .put("name", item.name)
                        .put("quantity", item.quantity)
                        .put("unit_price", item.unitPrice)
                        .put("is_package", item.isPackage)
                )
            }
            val payload = JSONObject().apply {
                put("order_number", order.orderNumber)
                put("user_id", order.userId)
                if (!order.packageId.isNullOrBlank()) put("package_id", order.packageId)
                put("package_name", order.packageName)
                put("delivery_address", order.locationName)
                put("pickup_address", order.pickupAddress)
                put("order_date", order.orderDate)
                put("rental_start_date", order.rentalStartDate)
                put("rental_duration_days", order.rentalDurationDays)
                put("delivery_schedule", order.deliverySchedule)
                put("pickup_schedule", order.pickupSchedule)
                put("participant_count", order.participantCount)
                put("total_amount", order.totalBaraboxPayment)
                put("payment_method", order.paymentMethod.name)
                put("payment_status", order.paymentStatus.name)
                put("current_status", order.currentStatus.name)
                put("items", itemsJson)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val body = readResponse(conn, code)
            conn.disconnect()
            if (code in 200..299) {
                OrderApiResult.Success(order.orderNumber)
            } else {
                OrderApiResult.Error(extractMessage(body, "Failed to save order to Supabase (HTTP $code)."))
            }
        } catch (e: Exception) {
            OrderApiResult.Error("Supabase unreachable (${e.localizedMessage ?: "offline"}).", isNetworkError = true)
        }
    }

    suspend fun fetchOrders(
        tab: String,
        page: Int = 1,
        perPage: Int = 50,
        authToken: String?
    ): OrderApiResult<PaginatedOrdersResponse> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext OrderApiResult.Error("Not authenticated.", isNetworkError = true)
        }
        try {
            val conn = openConnection("$baseUrl/orders?select=*&order=created_at.desc", "GET", authToken)
            val code = conn.responseCode
            val body = readResponse(conn, code)
            conn.disconnect()
            if (code in 200..299) {
                val arr = JSONArray(body)
                val all = buildList {
                    for (i in 0 until arr.length()) {
                        add(parseOrder(arr.getJSONObject(i)))
                    }
                }
                val filtered = if (tab == "history") {
                    all.filter { !it.isActive }
                } else {
                    all.filter { it.isActive }
                }
                OrderApiResult.Success(
                    PaginatedOrdersResponse(
                        orders = filtered,
                        currentPage = 1,
                        lastPage = 1,
                        total = filtered.size
                    )
                )
            } else {
                OrderApiResult.Error(extractMessage(body, "Failed to load orders (HTTP $code)."))
            }
        } catch (e: Exception) {
            OrderApiResult.Error("Supabase unreachable (${e.localizedMessage ?: "offline"}).", isNetworkError = true)
        }
    }

    suspend fun cancelOrder(orderNumber: String, reason: String, authToken: String?): OrderApiResult<Boolean> =
        withContext(Dispatchers.IO) {
            if (authToken.isNullOrBlank()) {
                return@withContext OrderApiResult.Error("Not authenticated.", isNetworkError = true)
            }
            try {
                val conn = openConnection("$baseUrl/orders?order_number=eq.$orderNumber", "PATCH", authToken)
                    .apply { doOutput = true }
                val payload = JSONObject().put("current_status", "CANCELLED")
                OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
                val code = conn.responseCode
                val body = readResponse(conn, code)
                conn.disconnect()
                if (code in 200..299) {
                    OrderApiResult.Success(true)
                } else {
                    OrderApiResult.Error(extractMessage(body, "Cannot cancel order (HTTP $code)."))
                }
            } catch (e: Exception) {
                OrderApiResult.Error("Supabase unreachable.", isNetworkError = true)
            }
        }

    suspend fun submitReview(
        orderNumber: String,
        rating: Int,
        comment: String,
        authToken: String?
    ): OrderApiResult<Boolean> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext OrderApiResult.Error("Not authenticated.", isNetworkError = true)
        }
        try {
            val conn = openConnection("$baseUrl/orders?order_number=eq.$orderNumber", "PATCH", authToken)
                .apply { doOutput = true }
            val payload = JSONObject()
                .put("user_review_rating", rating)
                .put("user_review_comment", comment)
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val body = readResponse(conn, code)
            conn.disconnect()
            if (code in 200..299) {
                OrderApiResult.Success(true)
            } else {
                OrderApiResult.Error(extractMessage(body, "Cannot submit review (HTTP $code)."))
            }
        } catch (e: Exception) {
            OrderApiResult.Error("Supabase unreachable.", isNetworkError = true)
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

    private fun parseOrder(obj: JSONObject): OrderSummary {
        val status = runCatching {
            OrderStatusStep.valueOf(obj.optString("current_status", "PENDING_DP").uppercase())
        }.getOrDefault(OrderStatusStep.PENDING_DP)
        val payStatus = runCatching {
            OrderPaymentStatus.valueOf(obj.optString("payment_status", "PENDING_DP").uppercase())
        }.getOrDefault(OrderPaymentStatus.PENDING_DP)
        val method = runCatching {
            PaymentMethod.valueOf(obj.optString("payment_method", "QRIS").uppercase())
        }.getOrDefault(PaymentMethod.QRIS)

        val itemsArr = obj.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val it = itemsArr.getJSONObject(i)
                add(
                    OrderLineItemSnapshot(
                        itemId = it.optString("item_id"),
                        name = it.optString("name"),
                        quantity = it.optInt("quantity", 1),
                        unitPrice = it.optInt("unit_price", 0),
                        isPackage = it.optBoolean("is_package", false)
                    )
                )
            }
        }

        return OrderSummary(
            orderNumber = obj.optString("order_number"),
            userId = obj.optString("user_id", "user_local"),
            packageName = obj.optString("package_name"),
            packageId = obj.optString("package_id").takeIf { it.isNotBlank() && it != "null" },
            locationName = obj.optString("delivery_address"),
            pickupAddress = obj.optString("pickup_address"),
            orderDate = obj.optString("order_date"),
            rentalStartDate = obj.optString("rental_start_date"),
            rentalDurationDays = obj.optInt("rental_duration_days", 1),
            deliverySchedule = obj.optString("delivery_schedule"),
            pickupSchedule = obj.optString("pickup_schedule"),
            participantCount = obj.optInt("participant_count", 4),
            totalBaraboxPayment = obj.optInt("total_amount", 0),
            estimatedVenueCost = 0,
            paymentMethod = method,
            paymentStatus = payStatus,
            currentStatus = status,
            items = items,
            userReviewRating = if (obj.isNull("user_review_rating")) null else obj.optInt("user_review_rating"),
            userReviewComment = obj.optString("user_review_comment").takeIf { it.isNotBlank() && it != "null" },
            isActive = status.isActiveStatus
        )
    }
}
