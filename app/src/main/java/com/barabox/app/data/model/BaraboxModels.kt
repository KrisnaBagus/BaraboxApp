package com.barabox.app.data.model

enum class FuelPolicy(val label: String) {
    CHARCOAL("Charcoal Only"),
    PORTABLE_GAS("Portable Gas Only"),
    BOTH("Charcoal & Portable Gas")
}

enum class SeatingStyle(val label: String) {
    CHAIR("Chair Seating"),
    LESEHAN("Mat / Lesehan"),
    COMBINATION("Chairs & Picnic Mat")
}

enum class EquipmentCategory(val label: String) {
    ALL("All"),
    GRILL("BBQ Grill"),
    CHAIRS("Chairs"),
    TABLES("Tables"),
    MATS("Picnic Mats"),
    LIGHTING("Lighting"),
    UTENSILS("BBQ Utensils"),
    ADDITIONAL("Additional")
}

enum class FoodCategory(val label: String) {
    ALL("All"),
    MEAT_SLICES("Meat Slices"),
    SAUSAGES_MEATBALLS("Sausages & Meatballs"),
    BRIQUETTES("Briquettes"),
    BEVERAGES("Beverages")
}

enum class OrderStatusStep(val stepNumber: Int, val title: String, val subtitle: String) {
    PENDING_DP(1, "Pending DP", "Waiting for verified 50% down payment"),
    DP_PAID(2, "DP Paid", "50% down payment verified — queued for prep"),
    PREPARING(3, "Preparing", "BaraBox & butcher partners preparing your box"),
    READY_FOR_DELIVERY(4, "Ready for Delivery", "Sanitized gear and fresh cuts packed"),
    ON_DELIVERY(5, "On Delivery", "Delivery driver heading to your location"),
    DRIVER_ARRIVED(6, "Driver Arrived", "Driver has arrived at your delivery address"),
    AWAITING_FINAL_PAYMENT(7, "Awaiting Final Payment", "Pay remaining 50% balance before handover"),
    FULLY_PAID(8, "Fully Paid", "100% verified — equipment handover unlocked"),
    EQUIPMENT_DELIVERED(9, "Equipment Handed Over", "Rental gear & food handed over safely"),
    ACTIVE_RENTAL(10, "Active Rental", "Enjoy your outdoor BBQ session"),
    PICKUP_SCHEDULED(11, "Pickup Scheduled", "Equipment collection scheduled"),
    DRIVER_ASSIGNED(12, "Driver Assigned", "Pickup driver assigned to your order"),
    ON_PICKUP(13, "On Pickup", "Driver on the way to collect rental gear"),
    PICKUP_DRIVER_ARRIVED(14, "Driver Arrived (Pickup)", "Driver arrived to collect rental gear"),
    EQUIPMENT_COLLECTED(15, "Equipment Collected", "Rental equipment collected by driver"),
    INSPECTION(16, "Inspection", "Cleaning and equipment quality inspection"),
    COMPLETED(17, "Completed", "Order completed — thank you for grilling with BaraBox"),
    CANCELLED(18, "Cancelled", "Order was cancelled");

    val isActiveStatus: Boolean
        get() = this != COMPLETED && this != CANCELLED

    val isCancellable: Boolean
        get() = this == PENDING_DP || this == DP_PAID

    val isActiveTransitTask: Boolean
        get() = this == ON_DELIVERY || this == ON_PICKUP

    val isPickupPhase: Boolean
        get() = stepNumber in 11..17
}

enum class PaymentMethod(val label: String, val description: String) {
    QRIS("QRIS", "Scan QR with any Indonesian e-wallet or mobile banking"),
    EWALLET("E-Wallet", "GoPay, OVO, Dana, ShopeePay"),
    VIRTUAL_ACCOUNT("Virtual Account Transfer", "BCA, Mandiri, BNI, BRI")
}

enum class LocationType(val label: String) {
    HOME_VILLA("Home / Villa"),
    OUTDOOR_SPOT("Outdoor BBQ Spot")
}

data class BbqSpot(
    val id: String,
    val name: String,
    val area: String,
    val category: String = "Forest",
    val rating: Double,
    val reviewCount: Int,
    val distanceKm: Double,
    val operatingHours: String,
    val description: String,
    val estimatedEntranceFee: Int,
    val estimatedParkingFee: Int,
    val estimatedBbqAreaFee: Int,
    val fuelPolicy: FuelPolicy,
    val recommendedSeating: SeatingStyle,
    val facilities: List<String>,
    val imageUrl: String = "",
    val latitude: Double = -7.8826,
    val longitude: Double = 112.5260,
    val isVilla: Boolean = false,
    val bbqPermissionStatus: String = "BBQ Allowed (Charcoal & Gas)",
    val permissionNote: String = "Pay entrance/BBQ fee directly at venue."
)

data class EquipmentItem(
    val id: String,
    val name: String,
    val category: EquipmentCategory,
    val description: String,
    val capacityLabel: String,
    val pricePerSession: Int,
    val unitLabel: String,
    val availableStock: Int,
    val totalStock: Int,
    val condition: String,
    val includedAccessories: List<String>,
    val imageUrl: String = ""
)

data class ButcherFoodItem(
    val id: String,
    val name: String,
    val partnerId: String,
    val partnerName: String,
    val category: FoodCategory,
    val description: String,
    val weightOrServing: String,
    val price: Int,
    val availableStock: Int,
    val imageUrl: String = ""
)

data class BbqPackage(
    val id: String,
    val name: String,
    val capacityPeople: Int,
    val seatingStyle: SeatingStyle,
    val summaryHighlight: String,
    val description: String,
    val price: Int,
    val includedEquipment: List<String>,
    val includedButcherItems: List<String>,
    val includedEquipmentQuantities: Map<String, Int> = emptyMap(),
    val imageUrl: String = ""
)

data class PriceLineItem(
    val label: String,
    val amount: Int,
    val isDiscount: Boolean = false
)

data class OrderLineItemSnapshot(
    val itemId: String,
    val name: String,
    val quantity: Int,
    val unitPrice: Int,
    val isPackage: Boolean = false
)

data class OrderSummary(
    val orderNumber: String,
    val userId: String = "user_local",
    val packageName: String,
    val packageId: String? = null,
    val locationName: String,
    val pickupAddress: String = locationName,
    val orderDate: String,
    val rentalStartDate: String = orderDate,
    val rentalDurationDays: Int = 1,
    val deliverySchedule: String,
    val pickupSchedule: String,
    val participantCount: Int,
    val totalBaraboxPayment: Int,
    val estimatedVenueCost: Int,
    val paymentMethod: PaymentMethod,
    val paymentStatus: OrderPaymentStatus = OrderPaymentStatus.PENDING_DP,
    val currentStatus: OrderStatusStep,
    val items: List<OrderLineItemSnapshot> = emptyList(),
    val userReviewRating: Int? = null,
    val userReviewComment: String? = null,
    val isActive: Boolean = currentStatus.isActiveStatus
) {
    val dpAmount: Int get() = PaymentSplitCalculator.splitFiftyFifty(totalBaraboxPayment).first
    val remainingAmount: Int get() = PaymentSplitCalculator.splitFiftyFifty(totalBaraboxPayment).second
    val isHandoverAllowed: Boolean get() = paymentStatus == OrderPaymentStatus.FULLY_PAID
    val canCancel: Boolean get() = currentStatus.isCancellable
    val canReview: Boolean get() = currentStatus == OrderStatusStep.COMPLETED && userReviewRating == null
}
