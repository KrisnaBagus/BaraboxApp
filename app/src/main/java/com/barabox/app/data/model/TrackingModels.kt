package com.barabox.app.data.model

data class DriverInfo(
    val name: String,
    val phone: String,
    val vehiclePlate: String
)

/**
 * Represents actual GPS coordinates reported by an authorized driver device.
 * NEVER fabricate or populate this with mock coordinates.
 */
data class VerifiedDriverLocation(
    val latitude: Double,
    val longitude: Double,
    val recordedAt: String,
    val accuracyMeters: Float? = null
)

enum class TrackingConnectionMode(val label: String) {
    WEBSOCKET_LIVE("Live WebSocket"),
    POLLING_FALLBACK("Polling Sync"),
    OFFLINE_CACHED("Last Verified Status")
}

data class OrderTrackingSnapshot(
    val orderNumber: String,
    val currentStatus: OrderStatusStep,
    val paymentStatus: OrderPaymentStatus,
    val driverInfo: DriverInfo? = null,
    val verifiedLocation: VerifiedDriverLocation? = null,
    val lastUpdatedAt: String = "Just now",
    val connectionMode: TrackingConnectionMode = TrackingConnectionMode.OFFLINE_CACHED
) {
    val requiresRemainingPaymentOnArrival: Boolean
        get() = (currentStatus == OrderStatusStep.DRIVER_ARRIVED ||
            currentStatus == OrderStatusStep.AWAITING_FINAL_PAYMENT) &&
            paymentStatus != OrderPaymentStatus.FULLY_PAID

    val hasLiveGps: Boolean
        get() = verifiedLocation != null && currentStatus.isActiveTransitTask
}
