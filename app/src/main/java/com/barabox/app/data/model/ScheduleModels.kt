package com.barabox.app.data.model

enum class SlotType {
    DELIVERY,
    PICKUP
}

enum class SlotAvailabilityStatus {
    AVAILABLE,
    FULL,
    DISABLED,
    EXPIRED
}

data class TimeSlot(
    val id: String,
    val type: SlotType,
    val slotName: String,
    val startTime: String,
    val endTime: String,
    val maximumCapacity: Int,
    val reservedCapacity: Int,
    val availabilityStatus: SlotAvailabilityStatus = SlotAvailabilityStatus.AVAILABLE
) {
    val remainingCapacity: Int
        get() = (maximumCapacity - reservedCapacity).coerceAtLeast(0)

    val isSelectable: Boolean
        get() = availabilityStatus == SlotAvailabilityStatus.AVAILABLE && remainingCapacity > 0

    val startHour: Int
        get() = startTime.substringBefore(":").toIntOrNull() ?: 0

    val endHour: Int
        get() = endTime.substringBefore(":").toIntOrNull() ?: 0
}

data class ScheduleValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

sealed class ScheduleApiResult<out T> {
    data class Success<T>(val data: T, val fromBackend: Boolean) : ScheduleApiResult<T>()
    data class Error(val message: String, val isNetworkError: Boolean = false) : ScheduleApiResult<Nothing>()
}
