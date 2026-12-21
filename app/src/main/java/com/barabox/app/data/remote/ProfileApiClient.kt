package com.barabox.app.data.remote

import com.barabox.app.data.model.NotificationPreferences
import com.barabox.app.data.model.ProfileApiResult
import com.barabox.app.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Authenticated HTTP client for Supabase Profiles & Auth endpoints.
 * Protected by strict Postgres Row-Level Security (RLS).
 */
class ProfileApiClient(
    private val restUrlProvider: () -> String = { ApiConfig.supabaseRestUrl },
    private val authUrlProvider: () -> String = { ApiConfig.supabaseAuthUrl },
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_PUBLISHABLE_KEY }
) {

    suspend fun fetchProfile(authToken: String?): ProfileApiResult<UserProfile> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext ProfileApiResult.Error("Authentication token required.", 401)
        }
        runCatching {
            val conn = openAuthorizedConnection("${restUrlProvider()}/profiles?select=*", "GET", authToken)
            val code = conn.responseCode
            val body = readBody(conn)
            conn.disconnect()
            if (code in 200..299) {
                val arr = JSONArray(body)
                if (arr.length() == 0) {
                    return@withContext ProfileApiResult.Error("Profile row not found", 404)
                }
                val data = arr.getJSONObject(0)
                val createdAt = data.optString("created_at", "").take(7)
                ProfileApiResult.Success(
                    UserProfile(
                        userId = data.optString("id", "user_local"),
                        fullName = data.optString("full_name", ""),
                        email = data.optString("email", ""),
                        pendingEmail = null,
                        emailVerified = true,
                        phoneNumber = data.optString("phone", ""),
                        avatarUri = data.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" },
                        membershipDate = if (createdAt.isNotBlank()) "Member since $createdAt" else "Member since 2026"
                    )
                )
            } else {
                ProfileApiResult.Error(extractError(body, "Failed to fetch profile"), code)
            }
        }.getOrElse {
            ProfileApiResult.Error("Could not reach Supabase profile server: ${it.message}")
        }
    }

    suspend fun updateProfile(
        fullName: String,
        phoneNumber: String,
        authToken: String?,
        userId: String? = null,
        email: String? = null
    ): ProfileApiResult<Boolean> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext ProfileApiResult.Error("Authentication token required.", 401)
        }
        runCatching {
            val url = if (!userId.isNullOrBlank()) {
                "${restUrlProvider()}/profiles"
            } else {
                "${restUrlProvider()}/profiles"
            }
            val conn = openAuthorizedConnection(url, "POST", authToken).apply {
                setRequestProperty("Prefer", "resolution=merge-duplicates")
            }
            val payload = JSONObject()
                .put("full_name", fullName.trim())
                .put("phone", phoneNumber.trim())
            if (!userId.isNullOrBlank()) payload.put("id", userId)
            if (!email.isNullOrBlank()) payload.put("email", email)
            writeJson(conn, payload)
            val code = conn.responseCode
            val body = readBody(conn)
            conn.disconnect()
            if (code in 200..299) {
                ProfileApiResult.Success(true)
            } else {
                ProfileApiResult.Error(extractError(body, "Profile update failed"), code)
            }
        }.getOrElse {
            ProfileApiResult.Error("Could not reach Supabase profile server: ${it.message}")
        }
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        authToken: String?
    ): ProfileApiResult<Boolean> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext ProfileApiResult.Error("Authentication token required.", 401)
        }
        runCatching {
            val conn = openAuthorizedConnection("${authUrlProvider()}/user", "PUT", authToken)
            val payload = JSONObject().put("password", newPassword)
            writeJson(conn, payload)
            val code = conn.responseCode
            val body = readBody(conn)
            conn.disconnect()
            if (code in 200..299) {
                ProfileApiResult.Success(true)
            } else {
                ProfileApiResult.Error(extractError(body, "Password change failed"), code)
            }
        }.getOrElse {
            ProfileApiResult.Error("Could not reach Supabase auth server: ${it.message}")
        }
    }

    suspend fun updateNotificationPreferences(
        prefs: NotificationPreferences,
        authToken: String?,
        userId: String? = null
    ): ProfileApiResult<Boolean> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank() || userId.isNullOrBlank()) {
            return@withContext ProfileApiResult.Error("Authentication required.", 401)
        }
        runCatching {
            val conn = openAuthorizedConnection("${restUrlProvider()}/profiles?id=eq.$userId", "PATCH", authToken)
            val prefsObj = JSONObject()
                .put("order_status_alerts", prefs.orderStatusAlerts)
                .put("delivery_arrival_alerts", prefs.deliveryArrivalAlerts)
                .put("payment_reminders", prefs.paymentReminders)
                .put("pickup_reminders", prefs.pickupReminders)
                .put("promo_updates", prefs.promoUpdates)
            writeJson(conn, JSONObject().put("notification_preferences", prefsObj))
            val code = conn.responseCode
            val body = readBody(conn)
            conn.disconnect()
            if (code in 200..299) {
                ProfileApiResult.Success(true)
            } else {
                ProfileApiResult.Error(extractError(body, "Failed to update notification settings"), code)
            }
        }.getOrElse {
            ProfileApiResult.Error("Could not reach Supabase server: ${it.message}")
        }
    }

    suspend fun logoutFromBackend(authToken: String?): ProfileApiResult<Boolean> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext ProfileApiResult.Success(true)
        }
        runCatching {
            val conn = openAuthorizedConnection("${authUrlProvider()}/logout", "POST", authToken)
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) ProfileApiResult.Success(true)
            else ProfileApiResult.Error("Logout returned HTTP $code", code)
        }.getOrElse {
            ProfileApiResult.Error("Could not reach Supabase for logout: ${it.message}")
        }
    }

    private fun openAuthorizedConnection(
        urlString: String,
        method: String,
        authToken: String
    ): HttpURLConnection {
        val conn = URL(urlString).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("apikey", apiKeyProvider())
        conn.setRequestProperty("Authorization", "Bearer $authToken")
        if (method == "POST" || method == "PUT" || method == "PATCH") {
            conn.doOutput = true
        }
        return conn
    }

    private fun writeJson(conn: HttpURLConnection, payload: JSONObject) {
        OutputStreamWriter(conn.outputStream).use { writer ->
            writer.write(payload.toString())
            writer.flush()
        }
    }

    private fun readBody(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private fun extractError(body: String, fallback: String): String {
        return runCatching {
            val obj = JSONObject(body)
            obj.optString("message").ifBlank { obj.optString("msg") }.ifBlank { fallback }
        }.getOrDefault(fallback)
    }
}
