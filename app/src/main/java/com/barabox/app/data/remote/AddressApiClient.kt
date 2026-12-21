package com.barabox.app.data.remote

import com.barabox.app.data.model.AddressApiResult
import com.barabox.app.data.model.AddressLabel
import com.barabox.app.data.model.UserAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Authenticated REST client for Supabase public.user_addresses (protected by RLS).
 */
class AddressApiClient(
    private val restUrlProvider: () -> String = { ApiConfig.supabaseRestUrl },
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_PUBLISHABLE_KEY },
    private val connectTimeoutMs: Int = 8000,
    private val readTimeoutMs: Int = 8000
) {
    private val baseUrl: String get() = restUrlProvider()

    suspend fun fetchAddresses(authToken: String?): AddressApiResult<List<UserAddress>> =
        withContext(Dispatchers.IO) {
            if (authToken.isNullOrBlank()) {
                return@withContext AddressApiResult.Error("Not authenticated.", isNetworkError = true)
            }
            try {
                val conn = openConnection("$baseUrl/user_addresses?select=*&order=is_default.desc,created_at.desc", "GET", authToken)
                val code = conn.responseCode
                val body = readResponse(conn, code)
                conn.disconnect()
                if (code in 200..299) {
                    val array = JSONArray(body)
                    val list = buildList {
                        for (i in 0 until array.length()) {
                            add(parseAddress(array.getJSONObject(i)))
                        }
                    }
                    AddressApiResult.Success(list, fromBackend = true)
                } else {
                    AddressApiResult.Error(extractMessage(body, "Failed to load addresses (HTTP $code)."))
                }
            } catch (e: Exception) {
                AddressApiResult.Error("Supabase unreachable: ${e.localizedMessage ?: "network error"}", isNetworkError = true)
            }
        }

    suspend fun saveAddress(
        address: UserAddress,
        isEdit: Boolean,
        authToken: String?,
        userId: String? = null
    ): AddressApiResult<UserAddress> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext AddressApiResult.Error("Not authenticated.", isNetworkError = true)
        }
        try {
            val isUuid = address.id.length >= 32 && address.id.contains("-")
            val endpoint = if (isEdit && isUuid) {
                "$baseUrl/user_addresses?id=eq.${address.id}"
            } else {
                "$baseUrl/user_addresses"
            }
            val method = if (isEdit && isUuid) "PATCH" else "POST"
            val conn = openConnection(endpoint, method, authToken).apply {
                doOutput = true
                setRequestProperty("Prefer", "return=representation")
            }

            val payload = JSONObject().apply {
                if (!userId.isNullOrBlank() && method == "POST") put("user_id", userId)
                put("label", address.label.displayName)
                put("recipient_name", address.recipientName)
                put("recipient_phone", address.recipientPhone)
                put("province", address.province)
                put("city", address.city)
                put("district", address.district)
                put("subdistrict", address.subdistrict)
                put("postal_code", address.postalCode)
                put("street_address", address.streetAddress)
                put("location_details", address.locationDetails)
                put("delivery_instructions", address.deliveryInstructions)
                if (address.latitude != null) put("latitude", address.latitude) else put("latitude", JSONObject.NULL)
                if (address.longitude != null) put("longitude", address.longitude) else put("longitude", JSONObject.NULL)
                put("is_default", address.isDefault)
            }

            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }

            val code = conn.responseCode
            val body = readResponse(conn, code)
            conn.disconnect()
            if (code in 200..299) {
                val arr = runCatching { JSONArray(body) }.getOrNull()
                val saved = if (arr != null && arr.length() > 0) parseAddress(arr.getJSONObject(0)) else address
                AddressApiResult.Success(saved, fromBackend = true)
            } else {
                AddressApiResult.Error(extractMessage(body, "Failed to save address (HTTP $code)."))
            }
        } catch (e: Exception) {
            AddressApiResult.Error("Supabase unreachable: ${e.localizedMessage ?: "network error"}", isNetworkError = true)
        }
    }

    suspend fun deleteAddress(addressId: String, authToken: String?): AddressApiResult<Boolean> =
        withContext(Dispatchers.IO) {
            if (authToken.isNullOrBlank()) {
                return@withContext AddressApiResult.Error("Not authenticated.", isNetworkError = true)
            }
            try {
                val conn = openConnection("$baseUrl/user_addresses?id=eq.$addressId", "DELETE", authToken)
                val code = conn.responseCode
                val body = readResponse(conn, code)
                conn.disconnect()
                if (code in 200..299) {
                    AddressApiResult.Success(true, fromBackend = true)
                } else {
                    AddressApiResult.Error(extractMessage(body, "Failed to delete address (HTTP $code)."))
                }
            } catch (e: Exception) {
                AddressApiResult.Error("Supabase unreachable: ${e.localizedMessage ?: "network error"}", isNetworkError = true)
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

    private fun parseAddress(obj: JSONObject): UserAddress {
        val lat = if (obj.isNull("latitude")) null else obj.optDouble("latitude").takeIf { !it.isNaN() }
        val lng = if (obj.isNull("longitude")) null else obj.optDouble("longitude").takeIf { !it.isNaN() }
        val rawLabel = obj.optString("label", "Home")
        val resolvedLabel = AddressLabel.entries.firstOrNull {
            it.displayName.equals(rawLabel, ignoreCase = true) || it.name.equals(rawLabel, ignoreCase = true)
        } ?: AddressLabel.HOME
        return UserAddress(
            id = obj.optString("id"),
            label = resolvedLabel,
            recipientName = obj.optString("recipient_name"),
            recipientPhone = obj.optString("recipient_phone"),
            province = obj.optString("province"),
            city = obj.optString("city"),
            district = obj.optString("district"),
            subdistrict = obj.optString("subdistrict"),
            postalCode = obj.optString("postal_code"),
            streetAddress = obj.optString("street_address"),
            locationDetails = obj.optString("location_details"),
            deliveryInstructions = obj.optString("delivery_instructions"),
            latitude = lat,
            longitude = lng,
            isDefault = obj.optBoolean("is_default", false)
        )
    }
}
