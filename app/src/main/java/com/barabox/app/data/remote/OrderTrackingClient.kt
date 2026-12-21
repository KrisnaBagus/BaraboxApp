package com.barabox.app.data.remote

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.barabox.app.data.model.DriverInfo
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderTrackingSnapshot
import com.barabox.app.data.model.TrackingConnectionMode
import com.barabox.app.data.model.VerifiedDriverLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

sealed class TrackingApiResult<out T> {
    data class Success<T>(val data: T) : TrackingApiResult<T>()
    data class Error(val message: String, val isNetworkError: Boolean = false) : TrackingApiResult<Nothing>()
}

/**
 * REST polling fallback & authorized driver GPS uploader for Laravel Tracking endpoints.
 * NEVER fabricates GPS coordinates.
 */
class OrderTrackingClient(
    private val restUrlProvider: () -> String = { ApiConfig.supabaseRestUrl },
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_PUBLISHABLE_KEY },
    private val connectTimeoutMs: Int = 8000,
    private val readTimeoutMs: Int = 8000
) {
    private val baseUrl: String get() = restUrlProvider()
    suspend fun fetchTrackingSnapshot(
        orderNumber: String,
        authToken: String?
    ): TrackingApiResult<OrderTrackingSnapshot> = withContext(Dispatchers.IO) {
        if (authToken.isNullOrBlank()) {
            return@withContext TrackingApiResult.Error("Sign in to sync live tracking.", isNetworkError = true)
        }
        try {
            val conn = openConnection(
                "$baseUrl/orders?order_number=eq.$orderNumber&select=current_status,payment_status,updated_at",
                "GET",
                authToken
            )
            val code = conn.responseCode
            val body = readResponse(conn, code)
            conn.disconnect()

            if (code in 200..299) {
                val arr = org.json.JSONArray(body)
                if (arr.length() == 0) {
                    return@withContext TrackingApiResult.Error("Order not found in Supabase.")
                }
                val data = arr.getJSONObject(0)
                val status = runCatching {
                    OrderStatusStep.valueOf(data.optString("current_status", "PENDING_DP").uppercase())
                }.getOrDefault(OrderStatusStep.PENDING_DP)
                val paymentStatus = runCatching {
                    OrderPaymentStatus.valueOf(data.optString("payment_status", "PENDING_DP").uppercase())
                }.getOrDefault(OrderPaymentStatus.PENDING_DP)

                TrackingApiResult.Success(
                    OrderTrackingSnapshot(
                        orderNumber = orderNumber,
                        currentStatus = status,
                        paymentStatus = paymentStatus,
                        driverInfo = null,
                        verifiedLocation = null, // Never fabricated
                        lastUpdatedAt = data.optString("updated_at", "Verified").take(19).replace("T", " "),
                        connectionMode = TrackingConnectionMode.POLLING_FALLBACK
                    )
                )
            } else {
                TrackingApiResult.Error("Failed to fetch tracking (HTTP $code).")
            }
        } catch (e: Exception) {
            TrackingApiResult.Error("Tracking server unreachable.", isNetworkError = true)
        }
    }

    /**
     * Authorized driver-side endpoint to report actual device GPS coordinates during active transit tasks.
     */
    suspend fun reportDriverLocation(
        orderNumber: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float?,
        driverAuthToken: String
    ): TrackingApiResult<Boolean> = withContext(Dispatchers.IO) {
        try {
            val conn = openConnection("$baseUrl/driver/orders/$orderNumber/location", "POST", driverAuthToken)
                .apply { doOutput = true }
            val payload = JSONObject().apply {
                put("latitude", latitude)
                put("longitude", longitude)
                if (accuracyMeters != null) put("accuracy_meters", accuracyMeters.toDouble())
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) {
                TrackingApiResult.Success(true)
            } else {
                TrackingApiResult.Error("Rejected by server (HTTP $code).")
            }
        } catch (e: Exception) {
            TrackingApiResult.Error("Unable to upload driver GPS.", isNetworkError = true)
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
}

/**
 * Authorized driver-side GPS reporter.
 * Strictly checks Android location permissions, listens to actual GPS hardware fixes,
 * and stops updates immediately when the delivery/pickup task ends.
 */
class DriverLocationReporter(private val context: Context) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private var activeListener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun startReporting(
        minTimeMs: Long = 10_000L,
        minDistanceMeters: Float = 15f,
        onActualLocation: (Location) -> Unit
    ): Boolean {
        if (!hasLocationPermission() || locationManager == null) return false
        stopReporting()

        val listener = LocationListener { location -> onActualLocation(location) }
        activeListener = listener

        val provider = when {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return false
        }
        locationManager.requestLocationUpdates(provider, minTimeMs, minDistanceMeters, listener)
        return true
    }

    fun stopReporting() {
        activeListener?.let { listener ->
            runCatching { locationManager?.removeUpdates(listener) }
        }
        activeListener = null
    }
}
