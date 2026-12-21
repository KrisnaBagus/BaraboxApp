package com.barabox.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.core.utils.RentalCalendarMath
import com.barabox.app.core.utils.RentalDate
import com.barabox.app.data.model.AddressApiResult
import com.barabox.app.data.model.AddressValidator
import com.barabox.app.data.model.BbqPackage
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.ButcherFoodItem
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.data.model.EquipmentReturnRecord
import com.barabox.app.data.model.LocationType
import com.barabox.app.data.model.NotificationPreferences
import com.barabox.app.data.model.OrderLineItemSnapshot
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.OrderTrackingSnapshot
import com.barabox.app.data.model.PaymentApiResult
import com.barabox.app.data.model.PaymentHistoryEntry
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.PaymentTransaction
import com.barabox.app.data.model.ProfileValidationErrors
import com.barabox.app.data.model.ProfileValidator
import com.barabox.app.data.model.ScheduleApiResult
import com.barabox.app.data.model.ScheduleValidationResult
import com.barabox.app.data.model.SeatingStyle
import com.barabox.app.data.model.SecurityPreferences
import com.barabox.app.data.model.TimeSlot
import com.barabox.app.data.model.TwoStagePaymentSummary
import com.barabox.app.data.model.UserAddress
import com.barabox.app.data.model.UserProfile
import com.barabox.app.data.remote.ProfileApiClient
import com.barabox.app.data.repository.BaraboxRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuilderDraftState(
    val locationType: LocationType = LocationType.OUTDOOR_SPOT,
    val selectedSpotId: String? = null,
    val customAddress: String = "",
    val participantCount: Int = 4,
    val seatingStyle: SeatingStyle = SeatingStyle.CHAIR,
    val selectedEquipment: Map<String, Int> = emptyMap(),
    val selectedButcherItems: Map<String, Int> = emptyMap()
)

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val timeAgo: String,
    val isRead: Boolean = false
)

data class SharedCartState(
    val selectedPackageId: String? = null,
    val equipmentQuantities: Map<String, Int> = emptyMap(),
    val foodQuantities: Map<String, Int> = emptyMap()
) {
    val totalItemCount: Int
        get() = (if (selectedPackageId != null) 1 else 0) +
            equipmentQuantities.values.sum() +
            foodQuantities.values.sum()
}

data class RentalConfigState(
    val startDate: RentalDate = RentalDate.today().plusDays(1),
    val durationDays: Int = 1,
    val deliverySlots: List<TimeSlot> = emptyList(),
    val selectedDeliverySlot: TimeSlot? = null,
    val pickupSlots: List<TimeSlot> = emptyList(),
    val selectedPickupSlot: TimeSlot? = null,
    val selectedAddressId: String? = null,
    val deliveryAddress: String = "",
    val deliveryNotes: String = "",
    val pickupAddress: String = "",
    val allowDifferentPickupAddress: Boolean = false,
    val pickupInstructions: String = "",
    val isLoadingSlots: Boolean = false,
    val slotStatusNotice: String? = null,
    val isBackendVerified: Boolean = false
) {
    val returnDate: RentalDate
        get() = RentalCalendarMath.calculateReturnDate(startDate, durationDays)

    val deliveryTimeSlot: String
        get() = selectedDeliverySlot?.slotName ?: "Not selected"

    val returnTimeSlot: String
        get() = selectedPickupSlot?.slotName ?: "Not selected"
}

data class RentalPriceSummary(
    val totalUnits: Int,
    val productTypeCount: Int,
    val singleSessionSubtotal: Int,
    val durationDays: Int,
    val packageSubtotal: Int = 0,
    val rentalSubtotal: Int,
    val foodSubtotal: Int = 0,
    val deliveryFee: Int,
    val serviceFee: Int,
    val grandTotal: Int
)

data class AppSessionState(
    val isLoggedIn: Boolean = false,
    val userId: String = "user_local",
    val userName: String = "Guest",
    val userEmailOrPhone: String = "",
    val activeCity: String = "Malang & Batu",
    val authToken: String? = null
)

/**
 * Shared application ViewModel coordinating repository data, auth session,
 * and persistent custom BBQ builder state across screens.
 */
class BaraboxAppViewModel(
    val repository: BaraboxRepository = BaraboxRepository(),
    private val profileApiClient: ProfileApiClient = ProfileApiClient()
) : ViewModel() {

    val packages: StateFlow<List<BbqPackage>> = repository.packages
    val spots: StateFlow<List<BbqSpot>> = repository.spots
    val equipment: StateFlow<List<EquipmentItem>> = repository.equipment
    val butcherItems: StateFlow<List<ButcherFoodItem>> = repository.butcherItems
    val orders: StateFlow<List<OrderSummary>> = repository.orders
    val addresses: StateFlow<List<UserAddress>> = repository.addresses
    val paymentSummaries: StateFlow<Map<String, TwoStagePaymentSummary>> = repository.paymentSummaries
    val trackingSnapshots: StateFlow<Map<String, OrderTrackingSnapshot>> = repository.trackingSnapshots
    val returnRecords: StateFlow<Map<String, EquipmentReturnRecord>> = repository.returnRecords

    fun pollOrderTrackingOnce(orderNumber: String) {
        val token = _session.value.authToken ?: return
        val previousStatus = repository.getOrderByNumber(orderNumber)?.currentStatus
        viewModelScope.launch {
            repository.pollOrderTracking(orderNumber, token)
            val updatedStatus = repository.getOrderByNumber(orderNumber)?.currentStatus
            if (updatedStatus != null && updatedStatus != previousStatus) {
                notifyOrderStatusTransition(orderNumber, updatedStatus)
            }
        }
    }

    private val _session = MutableStateFlow(AppSessionState())
    val session: StateFlow<AppSessionState> = _session.asStateFlow()

    private val _builderDraft = MutableStateFlow(BuilderDraftState())
    val builderDraft: StateFlow<BuilderDraftState> = _builderDraft.asStateFlow()

    private val _cart = MutableStateFlow(SharedCartState())
    val cart: StateFlow<SharedCartState> = _cart.asStateFlow()

    private val _favoriteSpotIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteSpotIds: StateFlow<Set<String>> = _favoriteSpotIds.asStateFlow()

    private val _favoritePackageIds = MutableStateFlow<Set<String>>(emptySet())
    val favoritePackageIds: StateFlow<Set<String>> = _favoritePackageIds.asStateFlow()

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _notificationPreferences = MutableStateFlow(NotificationPreferences())
    val notificationPreferences: StateFlow<NotificationPreferences> = _notificationPreferences.asStateFlow()

    private val _securityPreferences = MutableStateFlow(SecurityPreferences())
    val securityPreferences: StateFlow<SecurityPreferences> = _securityPreferences.asStateFlow()

    private val _showNavigationGuidePopup = MutableStateFlow(false)
    val showNavigationGuidePopup: StateFlow<Boolean> = _showNavigationGuidePopup.asStateFlow()

    fun requestNavigationGuidePopup() {
        _showNavigationGuidePopup.value = true
    }

    fun dismissNavigationGuidePopup() {
        _showNavigationGuidePopup.value = false
    }

    fun syncUserDataFromBackend() {
        val token = _session.value.authToken ?: return
        viewModelScope.launch {
            val profileRes = profileApiClient.fetchProfile(token)
            if (profileRes is com.barabox.app.data.model.ProfileApiResult.Success) {
                _userProfile.value = profileRes.data.copy(activeCity = _session.value.activeCity)
            }
            repository.syncAddressesFromBackend(token)
            repository.getDefaultAddress()?.let { selectAddressForCheckout(it) }
            repository.syncOrdersFromBackend(token)
        }
    }

    private var currentLocalPassword: String = "barabox123"
    private var pendingEmailVerificationCode: String? = null

    private val _rentalConfig = MutableStateFlow(RentalConfigState())
    val rentalConfig: StateFlow<RentalConfigState> = _rentalConfig.asStateFlow()

    init {
        loadPreviewSlotsSynchronously()
    }

    private fun loadPreviewSlotsSynchronously() {
        val current = _rentalConfig.value
        val delSlots = repository.previewDeliverySlotsForDate(current.startDate)
        val validDelivery = current.selectedDeliverySlot?.let { sel ->
            delSlots.find { it.id == sel.id && it.isSelectable }
        }
        val pckSlots = repository.previewPickupSlotsForDate(
            pickupDate = current.returnDate,
            deliveryEndTime = validDelivery?.endTime,
            isSameDay = current.durationDays == 1
        )
        val validPickup = current.selectedPickupSlot?.let { sel ->
            pckSlots.find { it.id == sel.id && it.isSelectable }
        }
        _rentalConfig.update {
            it.copy(
                deliverySlots = delSlots,
                selectedDeliverySlot = validDelivery,
                pickupSlots = pckSlots,
                selectedPickupSlot = validPickup
            )
        }
    }

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    fun pushNotification(title: String, message: String, timeAgo: String = "Just now") {
        val next = AppNotification(
            id = "notif_${System.currentTimeMillis()}_${(100..999).random()}",
            title = title,
            message = message,
            timeAgo = timeAgo,
            isRead = false
        )
        _notifications.update { listOf(next) + it }
    }

    fun notifyOrderStatusTransition(orderNumber: String, newStatus: OrderStatusStep) {
        val prefs = _notificationPreferences.value
        val order = repository.getOrderByNumber(orderNumber)
        when (newStatus) {
            OrderStatusStep.PREPARING -> if (prefs.orderStatusAlerts) {
                pushNotification(
                    title = "Pesanan Sedang Disiapkan",
                    message = "Order $orderNumber sedang disiapkan oleh tim BaraBox & Butcher Pack."
                )
            }
            OrderStatusStep.ON_DELIVERY -> if (prefs.orderStatusAlerts) {
                pushNotification(
                    title = "Barang Sedang Dikirim",
                    message = "Pesanan $orderNumber sedang dalam perjalanan menuju ${order?.locationName ?: "alamat Anda"}."
                )
            }
            OrderStatusStep.DRIVER_ARRIVED, OrderStatusStep.AWAITING_FINAL_PAYMENT -> if (prefs.deliveryArrivalAlerts) {
                val remLabel = order?.let { CurrencyUtils.formatRupiah(it.remainingAmount) } ?: "sisa 50%"
                pushNotification(
                    title = "Kurir Tiba — Selesaikan Pelunasan",
                    message = "Kurir telah tiba untuk $orderNumber. Selesaikan pelunasan $remLabel sebelum serah terima alat."
                )
            }
            OrderStatusStep.EQUIPMENT_DELIVERED -> if (prefs.orderStatusAlerts) {
                pushNotification(
                    title = "Peralatan BBQ Diserahkan",
                    message = "Peralatan untuk $orderNumber telah diserahkan. Selamat menikmati sesi BBQ Anda!"
                )
            }
            OrderStatusStep.PICKUP_SCHEDULED, OrderStatusStep.ON_PICKUP -> if (prefs.pickupReminders) {
                pushNotification(
                    title = if (newStatus == OrderStatusStep.ON_PICKUP) "Kurir Menuju Penjemputan" else "Penjemputan Dijadwalkan",
                    message = "Status penjemputan alat untuk $orderNumber: ${newStatus.title}."
                )
            }
            OrderStatusStep.COMPLETED -> if (prefs.orderStatusAlerts) {
                pushNotification(
                    title = "Pesanan Selesai",
                    message = "Inspeksi alat untuk $orderNumber selesai. Terima kasih telah menggunakan BaraBox!"
                )
            }
            else -> Unit
        }
    }

    val availableServiceAreas: List<String> = listOf(
        "Malang & Batu",
        "Kota Batu (Coban Rais, Oro-Oro Ombo)",
        "Malang Kota (Lowokwaru, Klojen)",
        "Dau & Karangploso"
    )

    fun updateActiveCity(city: String) {
        _session.update { it.copy(activeCity = city) }
    }

    fun selectLocationType(locationType: LocationType) {
        _builderDraft.update { it.copy(locationType = locationType) }
    }

    fun selectSpot(spotId: String) {
        val spot = repository.getSpotById(spotId)
        _builderDraft.update {
            it.copy(
                locationType = if (spot?.isVilla == true) LocationType.HOME_VILLA else LocationType.OUTDOOR_SPOT,
                selectedSpotId = spotId
            )
        }
        if (spot != null) {
            val formatted = "${spot.name}, ${spot.area}"
            _rentalConfig.update {
                it.copy(
                    deliveryAddress = formatted,
                    pickupAddress = formatted
                )
            }
        }
    }

    fun saveUserAddress(
        address: UserAddress,
        isEdit: Boolean,
        onSaved: (UserAddress) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val errors = AddressValidator.validate(address)
        if (errors.hasErrors) {
            onError("Please fix the highlighted address fields.")
            return
        }
        val savedLocal = repository.upsertAddressLocal(address)
        if (savedLocal.isDefault || _rentalConfig.value.selectedAddressId == savedLocal.id) {
            selectAddressForCheckout(savedLocal)
        }
        val token = _session.value.authToken
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                val remote = repository.saveAddressToBackend(savedLocal, isEdit, token, _session.value.userId)
                if (remote is AddressApiResult.Success) {
                    repository.upsertAddressLocal(remote.data)
                }
            }
        }
        onSaved(savedLocal)
    }

    fun deleteUserAddress(addressId: String) {
        repository.deleteAddressLocal(addressId)
        if (_rentalConfig.value.selectedAddressId == addressId) {
            repository.getDefaultAddress()?.let { selectAddressForCheckout(it) }
        }
        val token = _session.value.authToken
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                repository.deleteAddressFromBackend(addressId, token)
            }
        }
    }

    fun setDefaultUserAddress(addressId: String) {
        repository.setDefaultAddressLocal(addressId)
        repository.getAddressById(addressId)?.let { selectAddressForCheckout(it) }
    }

    fun selectAddressForCheckout(address: UserAddress) {
        val full = address.formattedFullAddress()
        _rentalConfig.update { current ->
            current.copy(
                selectedAddressId = address.id,
                deliveryAddress = full,
                pickupAddress = if (current.allowDifferentPickupAddress) current.pickupAddress else full,
                deliveryNotes = address.deliveryInstructions.ifBlank { current.deliveryNotes }
            )
        }
    }

    fun toggleFavoriteSpot(spotId: String) {
        _favoriteSpotIds.update { current ->
            if (spotId in current) current - spotId else current + spotId
        }
    }

    fun updateRentalConfig(transform: (RentalConfigState) -> RentalConfigState) {
        _rentalConfig.update(transform)
    }

    fun getUnavailableRentalDates(
        today: RentalDate = RentalDate.today(),
        selectedQuantities: Map<String, Int> = _cart.value.equipmentQuantities
    ): Set<RentalDate> = repository.getUnavailableDates(today, selectedQuantities)

    fun refreshScheduleSlotsFromBackend() {
        val current = _rentalConfig.value
        _rentalConfig.update { it.copy(isLoadingSlots = true, slotStatusNotice = null) }
        viewModelScope.launch {
            val (delSlots, delResult) = repository.loadDeliverySlots(current.startDate)
            val retainedDelivery = current.selectedDeliverySlot?.let { sel ->
                delSlots.find { it.id == sel.id && it.isSelectable }
            }
            val (pckSlots, pckResult) = repository.loadPickupSlots(
                pickupDate = current.returnDate,
                deliveryEndTime = retainedDelivery?.endTime,
                isSameDay = current.durationDays == 1
            )
            val retainedPickup = current.selectedPickupSlot?.let { sel ->
                pckSlots.find { it.id == sel.id && it.isSelectable }
            }
            val backendOk = delResult is ScheduleApiResult.Success && pckResult is ScheduleApiResult.Success
            val notice = when {
                backendOk -> null
                delResult is ScheduleApiResult.Error -> "Offline preview mode — ${delResult.message}"
                pckResult is ScheduleApiResult.Error -> "Offline preview mode — ${pckResult.message}"
                else -> null
            }
            _rentalConfig.update {
                it.copy(
                    deliverySlots = delSlots,
                    selectedDeliverySlot = retainedDelivery,
                    pickupSlots = pckSlots,
                    selectedPickupSlot = retainedPickup,
                    isLoadingSlots = false,
                    slotStatusNotice = notice,
                    isBackendVerified = backendOk
                )
            }
        }
    }

    fun selectRentalStartDate(date: RentalDate) {
        _rentalConfig.update { it.copy(startDate = date) }
        loadPreviewSlotsSynchronously()
        refreshScheduleSlotsFromBackend()
    }

    fun selectRentalDuration(days: Int) {
        val clamped = days.coerceIn(
            RentalCalendarMath.MIN_DURATION_DAYS,
            RentalCalendarMath.MAX_DURATION_DAYS
        )
        _rentalConfig.update { it.copy(durationDays = clamped) }
        loadPreviewSlotsSynchronously()
        refreshScheduleSlotsFromBackend()
    }

    fun selectDeliverySlot(slot: TimeSlot) {
        if (!slot.isSelectable) return
        val current = _rentalConfig.value
        val updatedPickupSlots = repository.previewPickupSlotsForDate(
            pickupDate = current.returnDate,
            deliveryEndTime = slot.endTime,
            isSameDay = current.durationDays == 1
        )
        val retainedPickup = current.selectedPickupSlot?.let { sel ->
            updatedPickupSlots.find { it.id == sel.id && it.isSelectable }
        }
        _rentalConfig.update {
            it.copy(
                selectedDeliverySlot = slot,
                pickupSlots = updatedPickupSlots,
                selectedPickupSlot = retainedPickup
            )
        }
    }

    fun selectPickupSlot(slot: TimeSlot) {
        if (!slot.isSelectable) return
        _rentalConfig.update { it.copy(selectedPickupSlot = slot) }
    }

    fun validateCompleteSchedule(
        config: RentalConfigState = _rentalConfig.value,
        selectedQuantities: Map<String, Int> = _cart.value.equipmentQuantities,
        today: RentalDate = RentalDate.today()
    ): ScheduleValidationResult {
        val (inventoryOk, inventoryErr) = validateRentalInventoryForPeriod(
            selectedQuantities = selectedQuantities,
            durationDays = config.durationDays,
            startDate = config.startDate,
            today = today
        )
        if (!inventoryOk) {
            return ScheduleValidationResult(false, inventoryErr)
        }
        val deliverySlot = config.selectedDeliverySlot
            ?: return ScheduleValidationResult(false, "Please select an available delivery time slot.")
        if (!deliverySlot.isSelectable) {
            return ScheduleValidationResult(false, "Selected delivery slot is no longer available.")
        }
        val pickupSlot = config.selectedPickupSlot
            ?: return ScheduleValidationResult(false, "Please select an available pickup time slot.")
        if (!pickupSlot.isSelectable) {
            return ScheduleValidationResult(false, "Selected pickup slot is no longer available.")
        }
        if (config.durationDays == 1 && pickupSlot.startHour < deliverySlot.endHour + 2) {
            return ScheduleValidationResult(
                false,
                "Pickup time must be at least 2 hours after delivery (${deliverySlot.endTime}) on a 1-day rental."
            )
        }
        if (config.deliveryAddress.isBlank()) {
            return ScheduleValidationResult(false, "Please enter a delivery address.")
        }
        return ScheduleValidationResult(true, null)
    }

    fun revalidateAndConfirmGearRentalBooking(
        onConfirmed: (OrderSummary) -> Unit,
        onError: (String) -> Unit
    ) {
        val config = _rentalConfig.value
        val validation = validateCompleteSchedule(config)
        if (!validation.isValid) {
            onError(validation.errorMessage ?: "Invalid rental schedule.")
            return
        }
        val deliverySlot = config.selectedDeliverySlot ?: return
        val pickupSlot = config.selectedPickupSlot ?: return

        viewModelScope.launch {
            val remoteCheck = repository.revalidateSchedulesWithBackend(
                deliveryDate = config.startDate,
                deliverySlotId = deliverySlot.id,
                pickupDate = config.returnDate,
                pickupSlotId = pickupSlot.id
            )
            when (remoteCheck) {
                is ScheduleApiResult.Success -> {
                    val order = confirmGearRentalBooking()
                    if (order != null) onConfirmed(order) else onError("Unable to reserve equipment stock.")
                }
                is ScheduleApiResult.Error -> {
                    if (!remoteCheck.isNetworkError) {
                        // Backend explicitly rejected expired/full slot -> reload slots
                        refreshScheduleSlotsFromBackend()
                        onError(remoteCheck.message)
                    } else {
                        // Server unreachable in local dev: reserve against local preview capacity guard
                        val localOk = repository.reservePreviewSlotsAtomically(
                            deliveryDate = config.startDate,
                            deliverySlotId = deliverySlot.id,
                            pickupDate = config.returnDate,
                            pickupSlotId = pickupSlot.id,
                            isSameDay = config.durationDays == 1
                        )
                        if (!localOk) {
                            loadPreviewSlotsSynchronously()
                            onError("Selected slot capacity is full. Please choose another slot.")
                        } else {
                            val order = confirmGearRentalBooking()
                            if (order != null) onConfirmed(order) else onError("Unable to reserve equipment stock.")
                        }
                    }
                }
            }
        }
    }

    fun computeGearRentalSummary(
        selectedQuantities: Map<String, Int> = _cart.value.equipmentQuantities,
        durationDays: Int = _rentalConfig.value.durationDays,
        selectedPackageId: String? = _cart.value.selectedPackageId,
        selectedFoodQuantities: Map<String, Int> = _cart.value.foodQuantities
    ): RentalPriceSummary {
        val catalog = _equipmentCatalogSnapshot()
        val foodCatalog = repository.butcherItems.value.associateBy { it.id }
        val activePackage = selectedPackageId?.let { repository.getPackageById(it) }
        val includedIds = activePackage?.includedEquipmentQuantities?.keys ?: emptySet()

        var singleSessionEquipment = 0
        var totalUnits = if (activePackage != null) 1 else 0
        var typeCount = if (activePackage != null) 1 else 0

        // Business Rule: Equipment already included in a selected ready-made package MUST NOT be charged twice
        selectedQuantities.forEach { (id, qty) ->
            if (qty > 0 && id !in includedIds) {
                val item = catalog[id]
                if (item != null) {
                    singleSessionEquipment += item.pricePerSession * qty
                    totalUnits += qty
                    typeCount += 1
                }
            }
        }

        var foodSubtotal = 0
        selectedFoodQuantities.forEach { (id, qty) ->
            if (qty > 0) {
                val food = foodCatalog[id]
                if (food != null) {
                    foodSubtotal += food.price * qty
                    totalUnits += qty
                    typeCount += 1
                }
            }
        }

        val safeDays = durationDays.coerceAtLeast(1)
        val packageSubtotal = (activePackage?.price ?: 0) * safeDays
        val equipmentRentalSubtotal = singleSessionEquipment * safeDays
        val hasItems = totalUnits > 0
        val deliveryFee = if (hasItems) 25_000 else 0
        val serviceFee = if (hasItems) 10_000 else 0
        val grandTotal = packageSubtotal + equipmentRentalSubtotal + foodSubtotal + deliveryFee + serviceFee

        return RentalPriceSummary(
            totalUnits = totalUnits,
            productTypeCount = typeCount,
            singleSessionSubtotal = singleSessionEquipment + (activePackage?.price ?: 0),
            durationDays = safeDays,
            packageSubtotal = packageSubtotal,
            rentalSubtotal = equipmentRentalSubtotal,
            foodSubtotal = foodSubtotal,
            deliveryFee = deliveryFee,
            serviceFee = serviceFee,
            grandTotal = grandTotal
        )
    }

    private fun _equipmentCatalogSnapshot(): Map<String, EquipmentItem> =
        repository.equipment.value.associateBy { it.id }

    fun validateRentalInventoryForPeriod(
        selectedQuantities: Map<String, Int> = _cart.value.equipmentQuantities,
        durationDays: Int = _rentalConfig.value.durationDays,
        startDate: RentalDate = _rentalConfig.value.startDate,
        today: RentalDate = RentalDate.today(),
        selectedPackageId: String? = _cart.value.selectedPackageId,
        selectedFoodQuantities: Map<String, Int> = _cart.value.foodQuantities
    ): Pair<Boolean, String?> {
        if (RentalCalendarMath.isPastDate(startDate, today)) {
            return false to "Rental start date cannot be in the past."
        }
        if (durationDays !in RentalCalendarMath.MIN_DURATION_DAYS..RentalCalendarMath.MAX_DURATION_DAYS) {
            return false to "Rental duration must be between ${RentalCalendarMath.MIN_DURATION_DAYS} and ${RentalCalendarMath.MAX_DURATION_DAYS} days."
        }
        val activePackage = selectedPackageId?.let { repository.getPackageById(it) }
        val combinedEquipment = buildCombinedEquipmentReservationMap(activePackage, selectedQuantities)
        val hasAnySelection = activePackage != null ||
            combinedEquipment.values.sum() > 0 ||
            selectedFoodQuantities.values.sum() > 0
        if (!hasAnySelection) {
            return false to "Select a BBQ package or at least one item to continue."
        }

        val unavailable = repository.getUnavailableDates(today, combinedEquipment)
        val range = RentalCalendarMath.datesInRentalRange(startDate, durationDays)
        val conflictDate = range.firstOrNull { it in unavailable }
        if (conflictDate != null) {
            return false to "Date ${conflictDate.formatDayMonth()} within your rental span is unavailable. Please choose another start date or shorter duration."
        }

        if (activePackage != null && !repository.isPackageAvailable(activePackage)) {
            return false to "${activePackage.name} is currently out of stock based on equipment inventory."
        }

        val catalog = _equipmentCatalogSnapshot()
        combinedEquipment.forEach { (id, qty) ->
            val item = catalog[id] ?: return false to "Selected equipment is no longer available."
            if (qty < 0) return false to "Quantity cannot be negative."
            if (qty > item.availableStock) {
                return false to "${item.name} only has ${item.availableStock} left in stock."
            }
        }
        return true to null
    }

    private fun buildCombinedEquipmentReservationMap(
        activePackage: BbqPackage?,
        individualEquipment: Map<String, Int>
    ): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        val includedIds = activePackage?.includedEquipmentQuantities?.keys ?: emptySet()
        activePackage?.includedEquipmentQuantities?.forEach { (id, qty) ->
            result[id] = qty
        }
        // Only reserve non-included individual equipment to prevent duplicate reservation/charging
        individualEquipment.forEach { (id, qty) ->
            if (qty > 0 && id !in includedIds) {
                result[id] = (result[id] ?: 0) + qty
            }
        }
        return result
    }

    fun confirmGearRentalBooking(): OrderSummary? {
        val cartState = _cart.value
        val activePackage = cartState.selectedPackageId?.let { repository.getPackageById(it) }
        val selectedEquip = cartState.equipmentQuantities.filterValues { it > 0 }
        val selectedFood = cartState.foodQuantities.filterValues { it > 0 }

        val (valid, _) = validateRentalInventoryForPeriod(
            selectedQuantities = selectedEquip,
            selectedPackageId = cartState.selectedPackageId,
            selectedFoodQuantities = selectedFood
        )
        if (!valid) return null

        val combinedEquipment = buildCombinedEquipmentReservationMap(activePackage, selectedEquip)
        if (combinedEquipment.isNotEmpty()) {
            val reserved = repository.reserveEquipmentStock(combinedEquipment)
            if (!reserved) return null
        }

        val config = _rentalConfig.value
        val summary = computeGearRentalSummary(
            selectedQuantities = selectedEquip,
            durationDays = config.durationDays,
            selectedPackageId = cartState.selectedPackageId,
            selectedFoodQuantities = selectedFood
        )
        val orderNumber = "BBX-20261206-${(100..999).random()}"
        val packageLabel = when {
            activePackage != null -> activePackage.name
            summary.productTypeCount == 1 && selectedEquip.size == 1 -> {
                repository.getEquipmentById(selectedEquip.keys.first())?.name ?: "Custom BBQ Order"
            }
            else -> "Custom BBQ Order (${summary.totalUnits} items)"
        }

        val snapshotItems = buildList {
            if (activePackage != null) {
                add(OrderLineItemSnapshot(activePackage.id, activePackage.name, 1, activePackage.price, isPackage = true))
            }
            val includedIds = activePackage?.includedEquipmentQuantities?.keys ?: emptySet()
            selectedEquip.forEach { (id, qty) ->
                if (id !in includedIds) {
                    repository.getEquipmentById(id)?.let { eq ->
                        add(OrderLineItemSnapshot(eq.id, eq.name, qty, eq.pricePerSession))
                    }
                }
            }
            selectedFood.forEach { (id, qty) ->
                repository.butcherItems.value.find { it.id == id }?.let { food ->
                    add(OrderLineItemSnapshot(food.id, food.name, qty, food.price))
                }
            }
        }

        val order = OrderSummary(
            orderNumber = orderNumber,
            userId = _session.value.userId,
            packageName = packageLabel,
            packageId = activePackage?.id,
            locationName = config.deliveryAddress.ifBlank { "Batu & Malang Delivery" },
            pickupAddress = config.pickupAddress.ifBlank { config.deliveryAddress },
            orderDate = config.startDate.formatShort(),
            rentalStartDate = config.startDate.formatShort(),
            rentalDurationDays = config.durationDays,
            deliverySchedule = "${config.startDate.formatShort()}, ${config.deliveryTimeSlot}",
            pickupSchedule = "${config.returnDate.formatShort()}, ${config.returnTimeSlot}",
            participantCount = activePackage?.capacityPeople ?: _builderDraft.value.participantCount,
            totalBaraboxPayment = summary.grandTotal,
            estimatedVenueCost = 0,
            paymentMethod = PaymentMethod.QRIS,
            paymentStatus = OrderPaymentStatus.PENDING_DP,
            currentStatus = OrderStatusStep.PENDING_DP,
            items = snapshotItems,
            isActive = true
        )
        repository.addOrder(order)
        val token = _session.value.authToken
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                repository.createOrderOnBackend(order, token)
            }
        }
        if (_notificationPreferences.value.orderStatusAlerts) {
            pushNotification(
                title = "Pesanan Dibuat ($orderNumber)",
                message = "${order.packageName} berhasil dipesan. Selesaikan DP 50% (${CurrencyUtils.formatRupiah(order.dpAmount)}) agar pesanan mulai disiapkan."
            )
        }

        // Clear selected package, equipment, and food cleanly after booking confirmation
        _cart.value = SharedCartState()
        _builderDraft.update { it.copy(selectedEquipment = emptyMap(), selectedButcherItems = emptyMap()) }
        return order
    }

    fun addFoodToCart(foodId: String, delta: Int = 1) {
        val maxStock = repository.butcherItems.value.find { it.id == foodId }?.availableStock ?: 50
        _cart.update { current ->
            val updated = current.foodQuantities.toMutableMap()
            val next = ((updated[foodId] ?: 0) + delta).coerceIn(0, maxStock)
            if (next == 0) updated.remove(foodId) else updated[foodId] = next
            current.copy(foodQuantities = updated)
        }
        _builderDraft.update { draft ->
            val updated = draft.selectedButcherItems.toMutableMap()
            val next = ((updated[foodId] ?: 0) + delta).coerceIn(0, maxStock)
            if (next == 0) updated.remove(foodId) else updated[foodId] = next
            draft.copy(selectedButcherItems = updated)
        }
    }

    fun addEquipmentToCart(equipmentId: String, delta: Int = 1) {
        val currentQty = _cart.value.equipmentQuantities[equipmentId] ?: 0
        updateEquipmentQuantity(equipmentId, currentQty + delta)
    }

    fun removeEquipmentFromSelection(equipmentId: String) {
        updateEquipmentQuantity(equipmentId, 0)
    }

    fun initiateStagePayment(
        orderNumber: String,
        stage: PaymentStage,
        method: PaymentMethod,
        onCreated: (PaymentTransaction) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = repository.createPaymentSession(orderNumber, stage, method, _session.value.authToken, _session.value.userId)) {
                is PaymentApiResult.Success -> {
                    if (_notificationPreferences.value.paymentReminders) {
                        pushNotification(
                            title = "Menunggu Pembayaran ${stage.label}",
                            message = "Sesi ${method.label} untuk $orderNumber (${CurrencyUtils.formatRupiah(res.data.amount)}) telah dibuat. Ref: ${res.data.reference}."
                        )
                    }
                    onCreated(res.data)
                }
                is PaymentApiResult.Error -> onError(res.message)
            }
        }
    }

    fun refreshOrderPaymentStatus(
        orderNumber: String,
        onComplete: (String?) -> Unit = {}
    ) {
        val beforeStatus = repository.getPaymentSummary(orderNumber)?.paymentStatus
        viewModelScope.launch {
            when (val res = repository.refreshPaymentSummaryFromBackend(orderNumber, _session.value.authToken)) {
                is PaymentApiResult.Success -> {
                    val afterStatus = res.data.paymentStatus
                    if (afterStatus != beforeStatus && _notificationPreferences.value.paymentReminders) {
                        when (afterStatus) {
                            OrderPaymentStatus.DP_PAID -> pushNotification(
                                title = "DP 50% Terverifikasi",
                                message = "Pembayaran DP 50% (${CurrencyUtils.formatRupiah(res.data.dpAmount)}) untuk $orderNumber diterima. Tim mulai menyiapkan pesanan Anda."
                            )
                            OrderPaymentStatus.FULLY_PAID -> pushNotification(
                                title = "Pembayaran Lunas (100%)",
                                message = "Pelunasan $orderNumber telah terverifikasi. Serah terima peralatan BBQ kini dibuka."
                            )
                            else -> Unit
                        }
                    }
                    onComplete(null)
                }
                is PaymentApiResult.Error -> onComplete(res.message)
            }
        }
    }

    fun canHandoverOrder(orderNumber: String): Boolean = repository.canHandoverEquipment(orderNumber)

    fun cancelOrder(orderNumber: String): Pair<Boolean, String?> {
        val result = repository.cancelOrder(orderNumber, _session.value.userId)
        if (result.first && _notificationPreferences.value.orderStatusAlerts) {
            pushNotification(
                title = "Pesanan Dibatalkan",
                message = "Order $orderNumber telah dibatalkan."
            )
        }
        return result
    }

    fun submitOrderReview(orderNumber: String, rating: Int, comment: String): Pair<Boolean, String?> =
        repository.submitOrderReview(orderNumber, _session.value.userId, rating, comment)

    fun reorderFromHistory(orderNumber: String): Boolean {
        val order = repository.getOrderByNumber(orderNumber) ?: return false
        if (order.userId != _session.value.userId) return false
        if (!order.packageId.isNullOrBlank()) {
            selectReadyMadePackage(order.packageId)
            return true
        }
        clearSelectedPackage()
        order.items.forEach { snap ->
            if (repository.getEquipmentById(snap.itemId) != null) {
                updateEquipmentQuantity(snap.itemId, snap.quantity)
            } else {
                addFoodToCart(snap.itemId, snap.quantity)
            }
        }
        return true
    }

    fun selectReadyMadePackage(packageId: String) {
        val pkg = repository.getPackageById(packageId) ?: return
        val includedIds = pkg.includedEquipmentQuantities.keys
        // Strip any individual equipment already included in the package to prevent double-charging
        _cart.update { current ->
            current.copy(
                selectedPackageId = packageId,
                equipmentQuantities = current.equipmentQuantities.filterKeys { it !in includedIds }
            )
        }
        _builderDraft.update { draft ->
            draft.copy(selectedEquipment = draft.selectedEquipment.filterKeys { it !in includedIds })
        }
    }

    fun clearSelectedPackage() {
        _cart.update { it.copy(selectedPackageId = null) }
    }

    fun markAllNotificationsRead() {
        _notifications.update { list -> list.map { it.copy(isRead = true) } }
    }

    fun applyAuthenticatedSession(
        userId: String,
        name: String,
        email: String,
        phone: String?,
        authToken: String?
    ) {
        val cleanName = name.ifBlank { "Barabox Member" }
        val cleanPhone = phone?.trim().orEmpty()
        _session.update {
            it.copy(
                isLoggedIn = true,
                userId = userId.ifBlank { "user_local" },
                userName = cleanName,
                userEmailOrPhone = email.ifBlank { cleanPhone },
                authToken = authToken
            )
        }
        _userProfile.value = UserProfile(
            userId = userId.ifBlank { "user_local" },
            fullName = cleanName,
            email = email.trim(),
            pendingEmail = null,
            emailVerified = true,
            phoneNumber = cleanPhone,
            avatarUri = null,
            membershipDate = "Member since Dec 2026",
            activeCity = _session.value.activeCity
        )
    }

    fun signInMock(name: String, emailOrPhone: String) {
        val cleanName = name.ifBlank { "Barabox Member" }
        val cleanIdentifier = emailOrPhone.trim()
        _session.update {
            it.copy(
                isLoggedIn = true,
                userName = cleanName,
                userEmailOrPhone = cleanIdentifier
            )
        }
        _userProfile.update { current ->
            current.copy(
                userId = _session.value.userId,
                fullName = cleanName,
                email = if (cleanIdentifier.contains("@")) cleanIdentifier else "",
                phoneNumber = if (!cleanIdentifier.contains("@")) cleanIdentifier else "",
                activeCity = _session.value.activeCity
            )
        }
    }

    fun signOut() {
        val token = _session.value.authToken
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                profileApiClient.logoutFromBackend(token)
            }
        }
        _session.update { AppSessionState() }
        _userProfile.value = UserProfile(
            userId = "user_local",
            fullName = "Guest",
            email = "",
            pendingEmail = null,
            emailVerified = false,
            phoneNumber = "",
            avatarUri = null,
            membershipDate = "Not signed in"
        )
        _cart.value = SharedCartState()
        _notifications.value = emptyList()
        _showNavigationGuidePopup.value = false
        repository.clearUserScopedData()
        _rentalConfig.update { it.copy(selectedAddressId = null, deliveryAddress = "", pickupAddress = "") }
        pendingEmailVerificationCode = null
    }

    fun updateProfileInfo(
        fullName: String,
        phoneNumber: String
    ): Pair<Boolean, ProfileValidationErrors> {
        val errors = ProfileValidator.validateBasicInfo(fullName, phoneNumber)
        if (errors.hasErrors) return false to errors

        val cleanName = fullName.trim()
        val cleanPhone = phoneNumber.trim()
        _userProfile.update { it.copy(fullName = cleanName, phoneNumber = cleanPhone) }
        _session.update { it.copy(userName = cleanName) }

        val token = _session.value.authToken
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                profileApiClient.updateProfile(
                    fullName = cleanName,
                    phoneNumber = cleanPhone,
                    authToken = token,
                    userId = _session.value.userId,
                    email = _userProfile.value.email
                )
            }
        }
        return true to errors
    }

    fun requestEmailChange(newEmail: String): Pair<Boolean, String> {
        val error = ProfileValidator.validateEmail(newEmail)
        if (error != null) return false to error
        val cleanEmail = newEmail.trim().lowercase()
        if (cleanEmail.equals(_userProfile.value.email, ignoreCase = true)) {
            return false to "New email must be different from your current email."
        }
        val code = "482916"
        pendingEmailVerificationCode = code
        _userProfile.update { it.copy(pendingEmail = cleanEmail) }
        return true to "Verification code sent to $cleanEmail. Enter 6-digit code ($code) to confirm."
    }

    fun verifyEmailChange(code: String): Pair<Boolean, String> {
        val pending = _userProfile.value.pendingEmail
            ?: return false to "No pending email change request."
        if (code.trim() != pendingEmailVerificationCode) {
            return false to "Invalid verification code. Please check your email and try again."
        }
        _userProfile.update {
            it.copy(
                email = pending,
                pendingEmail = null,
                emailVerified = true
            )
        }
        _session.update { it.copy(userEmailOrPhone = pending) }
        pendingEmailVerificationCode = null
        return true to "Email updated and verified successfully."
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Pair<Boolean, ProfileValidationErrors> {
        val errors = ProfileValidator.validatePasswordChange(currentPassword, newPassword, confirmPassword)
        if (errors.hasErrors) return false to errors
        if (currentPassword != currentLocalPassword) {
            return false to ProfileValidationErrors(currentPasswordError = "Current password is incorrect.")
        }
        currentLocalPassword = newPassword

        val token = _session.value.authToken
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                profileApiClient.changePassword(currentPassword, newPassword, confirmPassword, token)
            }
        }
        return true to ProfileValidationErrors()
    }

    fun updateProfilePicture(
        uri: String?,
        mimeType: String? = "image/jpeg",
        sizeBytes: Long? = null
    ): Pair<Boolean, String?> {
        val error = ProfileValidator.validateAvatarUpload(uri, mimeType, sizeBytes)
        if (error != null) return false to error
        _userProfile.update { it.copy(avatarUri = uri) }
        return true to null
    }

    fun toggleFavoritePackage(packageId: String) {
        _favoritePackageIds.update { current ->
            if (packageId in current) current - packageId else current + packageId
        }
    }

    fun updateNotificationPreferences(
        transform: (NotificationPreferences) -> NotificationPreferences
    ) {
        val updated = transform(_notificationPreferences.value)
        _notificationPreferences.value = updated
        val token = _session.value.authToken
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                profileApiClient.updateNotificationPreferences(updated, token, _session.value.userId)
            }
        }
    }

    fun updateSecurityPreferences(
        transform: (SecurityPreferences) -> SecurityPreferences
    ) {
        _securityPreferences.update(transform)
    }

    fun getUserPaymentHistory(): List<PaymentHistoryEntry> {
        val userId = _session.value.userId
        val userOrders = repository.getOrdersForUser(userId)
        val summaries = paymentSummaries.value
        return userOrders.flatMap { order ->
            val summary = summaries[order.orderNumber]
            val txs = summary?.transactions.orEmpty()
            txs.map { tx ->
                PaymentHistoryEntry(
                    orderNumber = order.orderNumber,
                    packageOrTitle = order.packageName,
                    transactionReference = tx.reference,
                    stage = tx.stage,
                    method = tx.method,
                    amount = tx.amount,
                    status = tx.status,
                    paidAt = tx.paidAt ?: order.orderDate,
                    receiptNumber = tx.receiptNumber
                )
            }
        }
    }

    fun updateParticipantCount(count: Int) {
        _builderDraft.update { it.copy(participantCount = count.coerceIn(2, 30)) }
    }

    fun updateEquipmentQuantity(equipmentId: String, newQuantity: Int) {
        val stock = repository.getEquipmentById(equipmentId)?.availableStock ?: 0
        val clamped = newQuantity.coerceIn(0, stock)
        _cart.update { current ->
            val updated = current.equipmentQuantities.toMutableMap()
            if (clamped == 0) updated.remove(equipmentId) else updated[equipmentId] = clamped
            current.copy(equipmentQuantities = updated)
        }
        _builderDraft.update { draft ->
            val updated = draft.selectedEquipment.toMutableMap()
            if (clamped == 0) updated.remove(equipmentId) else updated[equipmentId] = clamped
            draft.copy(selectedEquipment = updated)
        }
    }

    fun updateFoodQuantity(foodId: String, newQuantity: Int) {
        val clamped = newQuantity.coerceAtLeast(0)
        _builderDraft.update { draft ->
            val updated = draft.selectedButcherItems.toMutableMap()
            if (clamped == 0) updated.remove(foodId) else updated[foodId] = clamped
            draft.copy(selectedButcherItems = updated)
        }
    }

    fun resetBuilderDraft() {
        _builderDraft.value = BuilderDraftState()
    }
}
