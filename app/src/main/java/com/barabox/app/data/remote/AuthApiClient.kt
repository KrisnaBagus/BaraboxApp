package com.barabox.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AuthSessionResponse(
    val userId: String,
    val name: String,
    val email: String,
    val phone: String?,
    val token: String
)

sealed class AuthApiResult {
    data class Success(val session: AuthSessionResponse) : AuthApiResult()
    data class Error(val message: String, val isNetworkError: Boolean = false) : AuthApiResult()
}

/**
 * Authenticates Android users directly against Supabase Auth (HTTPS)
 * and synchronizes their profile row in public.profiles (protected by RLS).
 */
class AuthApiClient(
    private val authUrlProvider: () -> String = { ApiConfig.supabaseAuthUrl },
    private val restUrlProvider: () -> String = { ApiConfig.supabaseRestUrl },
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_PUBLISHABLE_KEY }
) {
    suspend fun login(identifier: String, password: String): AuthApiResult = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim()
        val email = if (cleanId.contains("@")) cleanId.lowercase() else "${cleanId.filter { it.isDigit() }}@barabox.id"

        try {
            val payload = JSONObject()
                .put("email", email)
                .put("password", password)

            val conn = openSupabaseConnection("${authUrlProvider()}/token?grant_type=password", "POST", null)
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val body = readBody(conn, code)
            conn.disconnect()

            if (code in 200..299) {
                val json = JSONObject(body)
                val accessToken = json.getString("access_token")
                val userObj = json.getJSONObject("user")
                val userId = userObj.getString("id")
                val userEmail = userObj.optString("email", email)
                val meta = userObj.optJSONObject("user_metadata")
                val metaName = meta?.optString("full_name").orEmpty().ifBlank { "BaraBox Member" }
                val metaPhone = meta?.optString("phone").orEmpty()

                // Fetch or seed profile in public.profiles
                val profile = fetchOrSeedProfile(userId, metaName, userEmail, metaPhone, accessToken)

                AuthApiResult.Success(
                    AuthSessionResponse(
                        userId = userId,
                        name = profile.first.ifBlank { metaName },
                        email = userEmail,
                        phone = profile.second.takeIf { it.isNotBlank() },
                        token = accessToken
                    )
                )
            } else {
                val rawErr = extractSupabaseError(body, "Email atau password salah.")
                val friendly = when {
                    rawErr.contains("Email not confirmed", ignoreCase = true) ->
                        "Email belum dikonfirmasi. Cek inbox email Anda atau matikan 'Confirm email' di Supabase Auth."
                    rawErr.contains("Invalid login credentials", ignoreCase = true) ->
                        "Email atau password salah."
                    else -> rawErr
                }
                AuthApiResult.Error(friendly, isNetworkError = false)
            }
        } catch (e: Exception) {
            AuthApiResult.Error(
                "Tidak dapat terhubung ke server Supabase (${e.localizedMessage ?: "offline"}).",
                isNetworkError = true
            )
        }
    }

    suspend fun register(name: String, identifier: String, password: String): AuthApiResult = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val cleanId = identifier.trim()
        val isEmail = cleanId.contains("@")
        val email = if (isEmail) cleanId.lowercase() else "${cleanId.filter { it.isDigit() }}@barabox.id"
        val phone = if (isEmail) "" else cleanId

        try {
            val payload = JSONObject()
                .put("email", email)
                .put("password", password)
                .put(
                    "data",
                    JSONObject()
                        .put("full_name", cleanName)
                        .put("phone", phone)
                )

            val conn = openSupabaseConnection("${authUrlProvider()}/signup", "POST", null)
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val body = readBody(conn, code)
            conn.disconnect()

            if (code in 200..299) {
                val json = JSONObject(body)
                val userObj = json.optJSONObject("user") ?: json
                val userId = userObj.optString("id", "")
                val accessToken = json.optString("access_token", "")

                if (userId.isNotBlank() && accessToken.isNotBlank()) {
                    // Seed public.profiles immediately when session is returned
                    upsertProfile(userId, cleanName, email, phone, accessToken)
                }

                AuthApiResult.Success(
                    AuthSessionResponse(
                        userId = userId.ifBlank { "pending_user" },
                        name = cleanName,
                        email = email,
                        phone = phone.takeIf { it.isNotBlank() },
                        token = accessToken
                    )
                )
            } else {
                val rawErr = extractSupabaseError(body, "Pendaftaran gagal (HTTP $code).")
                val friendly = when {
                    rawErr.contains("already registered", ignoreCase = true) ->
                        "Email ini sudah terdaftar. Silakan langsung Login."
                    else -> rawErr
                }
                AuthApiResult.Error(friendly, isNetworkError = false)
            }
        } catch (e: Exception) {
            AuthApiResult.Error(
                "Tidak dapat terhubung ke server Supabase (${e.localizedMessage ?: "offline"}).",
                isNetworkError = true
            )
        }
    }

    private fun fetchOrSeedProfile(
        userId: String,
        fallbackName: String,
        email: String,
        fallbackPhone: String,
        accessToken: String
    ): Pair<String, String> {
        return runCatching {
            val conn = openSupabaseConnection(
                "${restUrlProvider()}/profiles?id=eq.$userId&select=full_name,phone",
                "GET",
                accessToken
            )
            val code = conn.responseCode
            val body = readBody(conn, code)
            conn.disconnect()
            if (code in 200..299) {
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    val row = arr.getJSONObject(0)
                    return@runCatching row.optString("full_name", fallbackName) to row.optString("phone", "")
                }
            }
            upsertProfile(userId, fallbackName, email, fallbackPhone, accessToken)
            fallbackName to fallbackPhone
        }.getOrDefault(fallbackName to fallbackPhone)
    }

    private fun upsertProfile(
        userId: String,
        fullName: String,
        email: String,
        phone: String,
        accessToken: String
    ) {
        runCatching {
            val conn = openSupabaseConnection("${restUrlProvider()}/profiles", "POST", accessToken).apply {
                setRequestProperty("Prefer", "resolution=merge-duplicates")
            }
            val payload = JSONObject()
                .put("id", userId)
                .put("full_name", fullName)
                .put("email", email)
                .put("phone", phone)
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            conn.responseCode
            conn.disconnect()
        }
    }

    private fun openSupabaseConnection(url: String, method: String, bearerToken: String?): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("apikey", apiKeyProvider())
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            if (method == "POST" || method == "PUT" || method == "PATCH") {
                doOutput = true
            }
        }
    }

    private fun readBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private fun extractSupabaseError(body: String, fallback: String): String {
        return runCatching {
            val obj = JSONObject(body)
            obj.optString("msg")
                .ifBlank { obj.optString("error_description") }
                .ifBlank { obj.optString("message") }
                .ifBlank { fallback }
        }.getOrDefault(fallback)
    }
}
