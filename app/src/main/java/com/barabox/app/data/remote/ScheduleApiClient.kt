package com.barabox.app.data.remote

import com.barabox.app.core.utils.RentalDate
import com.barabox.app.data.model.ScheduleApiResult
import com.barabox.app.data.model.SlotAvailabilityStatus
import com.barabox.app.data.model.SlotType
import com.barabox.app.data.model.TimeSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * REST client for BaraBox Delivery & Pickup scheduling backed by Supabase public.time_slots.
 * Always includes the public Supabase publishable apikey header.
 */
class ScheduleApiClient(
    private val restUrlProvider: () -> String = { ApiConfig.supabaseRestUrl },
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_PUBLISHABLE_KEY },
    private val connectTimeoutMs: Int = 8000,
    private val readTimeoutMs: Int = 8000
) {
    private val baseUrl: String get() = restUrlProvider()

    companion object {
        const val DEFAULT_BASE_URL = "${ApiConfig.SUPABASE_URL}/rest/v1"
    }

    suspend fun fetchDeliverySlots(date: RentalDate): ScheduleApiResult<List<TimeSlot>> =
        withContext(Dispatchers.IO) {
            fetchSlots(
                endpoint = "$baseUrl/time_slots?slot_type=eq.DELIVERY&is_active=eq.true&order=start_time.asc",
                type = SlotType.DELIVERY,
                deliveryEndTime = null,
                isSameDay = false
            )
        }

    suspend fun fetchPickupSlots(
        pickupDate: RentalDate,
        deliveryEndTime: String? = null,
        isSameDay: Boolean = false
    ): ScheduleApiResult<List<TimeSlot>> = withContext(Dispatchers.IO) {
        fetchSlots(
            endpoint = "$baseUrl/time_slots?slot_type=eq.PICKUP&is_active=eq.true&order=start_time.asc",
            type = SlotType.PICKUP,
            deliveryEndTime = deliveryEndTime,
            isSameDay = isSameDay
        )
    }

    /**
     * Revalidates that both deliverySlotId and pickupSlotId exist and are active in Supabase public.time_slots.
     */
    suspend fun revalidateSchedules(
        deliveryDate: RentalDate,
        deliverySlotId: String,
        pickupDate: RentalDate,
        pickupSlotId: String
    ): ScheduleApiResult<Boolean> = withContext(Dispatchers.IO) {
        try {
            val endpoint = "$baseUrl/time_slots?id=in.($deliverySlotId,$pickupSlotId)&is_active=eq.true&select=id,maximum_capacity"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json")
                setRequestProperty("apikey", apiKeyProvider())
            }
            val code = connection.responseCode
            val body = readResponseBody(connection, code)
            connection.disconnect()

            if (code in 200..299) {
                val arr = JSONArray(body)
                if (arr.length() >= 2) {
                    ScheduleApiResult.Success(true, fromBackend = true)
                } else {
                    ScheduleApiResult.Error(
                        message = "Slot pengiriman atau penjemputan yang dipilih tidak tersedia. Silakan pilih slot lain.",
                        isNetworkError = false
                    )
                }
            } else {
                val errorMessage = runCatching {
                    JSONObject(body).optString("message")
                }.getOrNull().orEmpty().ifBlank { "Validasi jadwal gagal (HTTP $code)." }
                ScheduleApiResult.Error(errorMessage, isNetworkError = false)
            }
        } catch (e: Exception) {
            ScheduleApiResult.Error(
                message = "Tidak dapat terhubung ke server jadwal (${e.localizedMessage ?: "offline"}).",
                isNetworkError = true
            )
        }
    }

    private fun fetchSlots(
        endpoint: String,
        type: SlotType,
        deliveryEndTime: String?,
        isSameDay: Boolean
    ): ScheduleApiResult<List<TimeSlot>> {
        return try {
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json")
                setRequestProperty("apikey", apiKeyProvider())
            }
            val code = connection.responseCode
            val body = readResponseBody(connection, code)
            connection.disconnect()

            if (code in 200..299) {
                val array = JSONArray(body)
                val deliveryEndHour = deliveryEndTime?.substringBefore(":")?.toIntOrNull() ?: 9
                val minSameDayPickupHour = deliveryEndHour + 2
                val slots = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val startTime = obj.optString("start_time")
                        val startHour = startTime.substringBefore(":").toIntOrNull() ?: 0
                        val tooEarlyForSameDay = type == SlotType.PICKUP && isSameDay && startHour < minSameDayPickupHour
                        val maxCap = obj.optInt("maximum_capacity", 5)
                        val status = if (tooEarlyForSameDay) {
                            SlotAvailabilityStatus.DISABLED
                        } else {
                            SlotAvailabilityStatus.AVAILABLE
                        }
                        add(
                            TimeSlot(
                                id = obj.optString("id"),
                                type = type,
                                slotName = obj.optString("slot_name"),
                                startTime = startTime,
                                endTime = obj.optString("end_time"),
                                maximumCapacity = maxCap,
                                reservedCapacity = 0,
                                availabilityStatus = status
                            )
                        )
                    }
                }
                ScheduleApiResult.Success(slots, fromBackend = true)
            } else {
                ScheduleApiResult.Error("Gagal memuat slot jadwal (HTTP $code).", isNetworkError = false)
            }
        } catch (e: Exception) {
            ScheduleApiResult.Error(
                message = "Server jadwal offline (${e.localizedMessage ?: "network error"}).",
                isNetworkError = true
            )
        }
    }

    private fun readResponseBody(connection: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        return stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
    }
}
