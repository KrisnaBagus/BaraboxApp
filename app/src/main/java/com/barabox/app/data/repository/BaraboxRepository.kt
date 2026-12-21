package com.barabox.app.data.repository

import com.barabox.app.core.utils.RentalDate
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.AddressApiResult
import com.barabox.app.data.model.AddressLabel
import com.barabox.app.data.model.BbqPackage
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.ButcherFoodItem
import com.barabox.app.data.model.EquipmentCondition
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.data.model.EquipmentReturnRecord
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.OrderTrackingSnapshot
import com.barabox.app.data.model.PaymentApiResult
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.PaymentSplitCalculator
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.PaymentTransaction
import com.barabox.app.data.model.ReturnInspectionStatus
import com.barabox.app.data.model.ReturnedEquipmentItem
import com.barabox.app.data.model.ScheduleApiResult
import com.barabox.app.data.model.SlotAvailabilityStatus
import com.barabox.app.data.model.SlotType
import com.barabox.app.data.model.TimeSlot
import com.barabox.app.data.model.TrackingConnectionMode
import com.barabox.app.data.model.TransactionStatus
import com.barabox.app.data.model.TwoStagePaymentSummary
import com.barabox.app.data.model.UserAddress
import com.barabox.app.data.remote.AddressApiClient
import com.barabox.app.data.remote.OrderApiClient
import com.barabox.app.data.remote.OrderApiResult
import com.barabox.app.data.remote.OrderTrackingClient
import com.barabox.app.data.remote.PaymentApiClient
import com.barabox.app.data.remote.ScheduleApiClient
import com.barabox.app.data.remote.TrackingApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Local mock repository managing Barabox inventory, catalogs, spots, and orders.
 * Structured so a remote API backend can replace this implementation cleanly in a later phase.
 */
class BaraboxRepository(
    private val scheduleApiClient: ScheduleApiClient = ScheduleApiClient(),
    private val addressApiClient: AddressApiClient = AddressApiClient(),
    private val paymentApiClient: PaymentApiClient = PaymentApiClient(),
    private val trackingClient: OrderTrackingClient = OrderTrackingClient(),
    private val orderApiClient: OrderApiClient = OrderApiClient()
) {
    // Local reservation counter keyed by "YYYY-MM-DD|slotId" for offline/unit-test concurrency guards
    private val localSlotReservations = mutableMapOf<String, Int>()
    private val processedWebhookKeys = mutableSetOf<String>()
    private val _packages = MutableStateFlow(BaraboxMockData.readyMadePackages)
    val packages: StateFlow<List<BbqPackage>> = _packages.asStateFlow()

    private val _spots = MutableStateFlow(BaraboxMockData.bbqSpots)
    val spots: StateFlow<List<BbqSpot>> = _spots.asStateFlow()

    private val _equipment = MutableStateFlow(BaraboxMockData.equipmentCatalog)
    val equipment: StateFlow<List<EquipmentItem>> = _equipment.asStateFlow()

    private val _butcherItems = MutableStateFlow(BaraboxMockData.butcherCatalog)
    val butcherItems: StateFlow<List<ButcherFoodItem>> = _butcherItems.asStateFlow()

    private val _orders = MutableStateFlow<List<OrderSummary>>(emptyList())
    val orders: StateFlow<List<OrderSummary>> = _orders.asStateFlow()

    private val _paymentSummaries = MutableStateFlow<Map<String, TwoStagePaymentSummary>>(emptyMap())
    val paymentSummaries: StateFlow<Map<String, TwoStagePaymentSummary>> = _paymentSummaries.asStateFlow()

    private val _trackingSnapshots = MutableStateFlow<Map<String, OrderTrackingSnapshot>>(emptyMap())
    val trackingSnapshots: StateFlow<Map<String, OrderTrackingSnapshot>> = _trackingSnapshots.asStateFlow()

    private val _returnRecords = MutableStateFlow<Map<String, EquipmentReturnRecord>>(emptyMap())
    val returnRecords: StateFlow<Map<String, EquipmentReturnRecord>> = _returnRecords.asStateFlow()

    fun clearUserScopedData() {
        _orders.value = emptyList()
        _paymentSummaries.value = emptyMap()
        _trackingSnapshots.value = emptyMap()
        _returnRecords.value = emptyMap()
        _addresses.value = emptyList()
    }

    suspend fun syncOrdersFromBackend(authToken: String?) {
        if (authToken.isNullOrBlank()) return
        val activeRes = orderApiClient.fetchOrders("active", 1, 50, authToken)
        val historyRes = orderApiClient.fetchOrders("history", 1, 50, authToken)
        val combined = buildList {
            if (activeRes is OrderApiResult.Success) addAll(activeRes.data.orders)
            if (historyRes is OrderApiResult.Success) addAll(historyRes.data.orders)
        }
        if (activeRes is OrderApiResult.Success || historyRes is OrderApiResult.Success) {
            _orders.value = combined
            combined.forEach { order ->
                val payRes = paymentApiClient.fetchOrderPayments(
                    orderNumber = order.orderNumber,
                    authToken = authToken,
                    totalAmount = order.totalBaraboxPayment
                )
                if (payRes is PaymentApiResult.Success) {
                    _paymentSummaries.update { it + (order.orderNumber to payRes.data) }
                } else {
                    val (dp, rem) = PaymentSplitCalculator.splitFiftyFifty(order.totalBaraboxPayment)
                    _paymentSummaries.update {
                        it + (order.orderNumber to TwoStagePaymentSummary(
                            orderNumber = order.orderNumber,
                            totalAmount = order.totalBaraboxPayment,
                            dpAmount = dp,
                            remainingAmount = rem,
                            paymentStatus = order.paymentStatus,
                            transactions = emptyList()
                        ))
                    }
                }
            }
        }
    }

    suspend fun createOrderOnBackend(order: OrderSummary, authToken: String?): OrderApiResult<String> =
        orderApiClient.createOrder(order, authToken)

    fun getReturnRecord(orderNumber: String): EquipmentReturnRecord? = _returnRecords.value[orderNumber]

    /**
     * Atomically records staff equipment inspection, restores ONLY usable equipment to availableStock,
     * prevents duplicate inventory returns, and marks the order COMPLETED only once all rules pass.
     */
    @Synchronized
    fun completeEquipmentReturnInspection(
        orderNumber: String,
        items: List<ReturnedEquipmentItem>,
        inspectionNotes: String,
        staffResponsible: String,
        inspectedAt: String,
        issuesHandled: Boolean
    ): Pair<Boolean, String?> {
        val order = getOrderByNumber(orderNumber) ?: return false to "Order not found."

        // Completion Rule: Must be collected or in inspection (never complete simply because pickup was scheduled)
        if (order.currentStatus != OrderStatusStep.EQUIPMENT_COLLECTED &&
            order.currentStatus != OrderStatusStep.INSPECTION
        ) {
            return false to "Equipment must be collected before inspection can be completed (current: ${order.currentStatus.title})."
        }

        val existing = _returnRecords.value[orderNumber]
        if (existing?.inventoryRestored == true) {
            return false to "Inventory return has already been processed for this order."
        }

        if (items.isEmpty() || items.any { !it.isQuantityAccountingValid }) {
            return false to "Returned usable + damaged + missing quantities must equal expected quantity for every item."
        }

        // Restore ONLY usable returned equipment back to availableStock (damaged & missing remain excluded)
        val usableRestores = items.associate { it.equipmentId to it.returnedUsableQuantity }
        _equipment.update { catalog ->
            catalog.map { eq ->
                val addBack = usableRestores[eq.id] ?: 0
                if (addBack > 0) {
                    eq.copy(availableStock = (eq.availableStock + addBack).coerceAtMost(eq.totalStock))
                } else eq
            }
        }

        val hasIssues = items.any { it.hasIssue }
        val canCompleteOrder = !hasIssues || issuesHandled

        val record = EquipmentReturnRecord(
            orderNumber = orderNumber,
            customerName = existing?.customerName ?: "Customer",
            pickupAddress = order.pickupAddress,
            pickupDate = order.pickupSchedule.substringBefore(","),
            pickupTime = order.pickupSchedule.substringAfter(",", "").trim(),
            pickupInstructions = existing?.pickupInstructions.orEmpty(),
            inspectionStatus = if (canCompleteOrder) ReturnInspectionStatus.COMPLETED else ReturnInspectionStatus.IN_INSPECTION,
            items = items,
            inspectionNotes = inspectionNotes.trim(),
            inspectedAt = inspectedAt,
            staffResponsible = staffResponsible,
            inventoryRestored = true,
            issuesHandled = canCompleteOrder
        )
        _returnRecords.update { it + (orderNumber to record) }

        val finalStatus = if (canCompleteOrder) OrderStatusStep.COMPLETED else OrderStatusStep.INSPECTION
        _orders.update { list ->
            list.map {
                if (it.orderNumber == orderNumber) {
                    it.copy(currentStatus = finalStatus, isActive = finalStatus.isActiveStatus)
                } else it
            }
        }

        return true to if (canCompleteOrder) {
            null
        } else {
            "Inventory updated, but order remains in Inspection until damaged/missing equipment issues are resolved."
        }
    }

    suspend fun pollOrderTracking(orderNumber: String, authToken: String?): TrackingApiResult<OrderTrackingSnapshot> {
        val result = trackingClient.fetchTrackingSnapshot(orderNumber, authToken)
        if (result is TrackingApiResult.Success) {
            _trackingSnapshots.update { it + (orderNumber to result.data) }
            syncOrderStatusFromTracking(orderNumber, result.data.currentStatus, result.data.paymentStatus)
        }
        return result
    }

    fun getEffectiveTrackingSnapshot(orderNumber: String): OrderTrackingSnapshot? {
        val cached = _trackingSnapshots.value[orderNumber]
        if (cached != null) return cached
        val order = getOrderByNumber(orderNumber) ?: return null
        val pay = getPaymentSummary(orderNumber)
        return OrderTrackingSnapshot(
            orderNumber = order.orderNumber,
            currentStatus = order.currentStatus,
            paymentStatus = pay?.paymentStatus ?: order.paymentStatus,
            driverInfo = null,
            verifiedLocation = null, // NEVER fabricated
            lastUpdatedAt = order.orderDate,
            connectionMode = TrackingConnectionMode.OFFLINE_CACHED
        )
    }

    private fun syncOrderStatusFromTracking(
        orderNumber: String,
        status: OrderStatusStep,
        paymentStatus: OrderPaymentStatus
    ) {
        _orders.update { list ->
            list.map { order ->
                if (order.orderNumber == orderNumber) {
                    order.copy(
                        currentStatus = status,
                        paymentStatus = paymentStatus,
                        isActive = status.isActiveStatus
                    )
                } else order
            }
        }
    }

    private val _addresses = MutableStateFlow<List<UserAddress>>(emptyList())
    val addresses: StateFlow<List<UserAddress>> = _addresses.asStateFlow()

    fun getAddressById(id: String): UserAddress? = _addresses.value.find { it.id == id }

    fun getDefaultAddress(): UserAddress? =
        _addresses.value.firstOrNull { it.isDefault } ?: _addresses.value.firstOrNull()

    fun upsertAddressLocal(address: UserAddress): UserAddress {
        val finalId = address.id.ifBlank { "addr_${System.currentTimeMillis()}" }
        val normalized = address.copy(id = finalId)
        _addresses.update { list ->
            val exists = list.any { it.id == finalId }
            val updatedList = if (exists) {
                list.map { if (it.id == finalId) normalized else it }
            } else {
                list + normalized
            }
            if (normalized.isDefault || updatedList.none { it.isDefault }) {
                updatedList.map { it.copy(isDefault = it.id == finalId) }
            } else {
                updatedList
            }
        }
        return normalized
    }

    fun deleteAddressLocal(addressId: String) {
        _addresses.update { list ->
            val remaining = list.filterNot { it.id == addressId }
            if (remaining.isNotEmpty() && remaining.none { it.isDefault }) {
                remaining.mapIndexed { idx, item -> item.copy(isDefault = idx == 0) }
            } else {
                remaining
            }
        }
    }

    fun setDefaultAddressLocal(addressId: String) {
        _addresses.update { list ->
            list.map { it.copy(isDefault = it.id == addressId) }
        }
    }

    suspend fun syncAddressesFromBackend(authToken: String?): AddressApiResult<List<UserAddress>> {
        val result = addressApiClient.fetchAddresses(authToken)
        if (result is AddressApiResult.Success) {
            _addresses.value = result.data
        }
        return result
    }

    suspend fun saveAddressToBackend(
        address: UserAddress,
        isEdit: Boolean,
        authToken: String?,
        userId: String? = null
    ): AddressApiResult<UserAddress> = addressApiClient.saveAddress(address, isEdit, authToken, userId)

    suspend fun deleteAddressFromBackend(
        addressId: String,
        authToken: String?
    ): AddressApiResult<Boolean> = addressApiClient.deleteAddress(addressId, authToken)

    fun getSpotById(id: String): BbqSpot? = _spots.value.find { it.id == id }

    fun getEquipmentById(id: String): EquipmentItem? = _equipment.value.find { it.id == id }

    fun getPackageById(id: String): BbqPackage? = _packages.value.find { it.id == id }

    /**
     * Live package availability derived strictly from actual equipment inventory (no fake availability).
     */
    fun isPackageAvailable(pkg: BbqPackage): Boolean {
        val inventory = _equipment.value.associateBy { it.id }
        return pkg.includedEquipmentQuantities.all { (eqId, requiredQty) ->
            val stock = inventory[eqId]?.availableStock ?: 0
            stock >= requiredQty
        }
    }

    fun getAvailablePackageCount(pkg: BbqPackage): Int {
        if (pkg.includedEquipmentQuantities.isEmpty()) return 0
        val inventory = _equipment.value.associateBy { it.id }
        return pkg.includedEquipmentQuantities.minOf { (eqId, requiredQty) ->
            val stock = inventory[eqId]?.availableStock ?: 0
            if (requiredQty <= 0) 0 else stock / requiredQty
        }
    }

    fun getOrderByNumber(orderNumber: String): OrderSummary? =
        _orders.value.find { it.orderNumber == orderNumber }

    /**
     * Returns dates that are unavailable due to full booking capacity or maintenance.
     * In Phase 10, this will query the Laravel backend availability endpoint.
     */
    fun getUnavailableDates(
        today: RentalDate = RentalDate.today(),
        selectedEquipment: Map<String, Int> = emptyMap()
    ): Set<RentalDate> {
        val baseBlackout = mutableSetOf(
            today.plusDays(4),
            today.plusDays(11),
            today.plusDays(19)
        )
        // High-demand grill reservations block an additional peak weekend date in mock inventory
        val grillQty = selectedEquipment["eq_grill_set"] ?: 0
        if (grillQty >= 4) {
            baseBlackout.add(today.plusDays(6))
        }
        return baseBlackout
    }

    /**
     * Loads delivery slots from Laravel backend; falls back to clearly labeled offline preview slots
     * when the local API server is unreachable (never claiming backend verification).
     */
    suspend fun loadDeliverySlots(date: RentalDate): Pair<List<TimeSlot>, ScheduleApiResult<List<TimeSlot>>> {
        val remote = scheduleApiClient.fetchDeliverySlots(date)
        return when (remote) {
            is ScheduleApiResult.Success -> remote.data to remote
            is ScheduleApiResult.Error -> previewDeliverySlotsForDate(date) to remote
        }
    }

    /**
     * Loads pickup slots independently from delivery slots, enforcing calendar-day usage-end rules.
     */
    suspend fun loadPickupSlots(
        pickupDate: RentalDate,
        deliveryEndTime: String?,
        isSameDay: Boolean
    ): Pair<List<TimeSlot>, ScheduleApiResult<List<TimeSlot>>> {
        val remote = scheduleApiClient.fetchPickupSlots(pickupDate, deliveryEndTime, isSameDay)
        return when (remote) {
            is ScheduleApiResult.Success -> remote.data to remote
            is ScheduleApiResult.Error -> previewPickupSlotsForDate(pickupDate, deliveryEndTime, isSameDay) to remote
        }
    }

    suspend fun revalidateSchedulesWithBackend(
        deliveryDate: RentalDate,
        deliverySlotId: String,
        pickupDate: RentalDate,
        pickupSlotId: String
    ): ScheduleApiResult<Boolean> = scheduleApiClient.revalidateSchedules(
        deliveryDate = deliveryDate,
        deliverySlotId = deliverySlotId,
        pickupDate = pickupDate,
        pickupSlotId = pickupSlotId
    )

    fun previewDeliverySlotsForDate(date: RentalDate): List<TimeSlot> {
        val dateKey = date.toIsoString()
        val morningFull = date.day % 3 == 0
        val base = listOf(
            TimeSlot("del_07_09", SlotType.DELIVERY, "07:00 - 09:00", "07:00", "09:00", 4, if (morningFull) 4 else 1),
            TimeSlot("del_09_11", SlotType.DELIVERY, "09:00 - 11:00", "09:00", "11:00", 5, 2),
            TimeSlot("del_13_15", SlotType.DELIVERY, "13:00 - 15:00", "13:00", "15:00", 5, 1),
            TimeSlot("del_15_17", SlotType.DELIVERY, "15:00 - 17:00", "15:00", "17:00", 4, 2)
        )
        return base.map { slot ->
            val extra = localSlotReservations["$dateKey|${slot.id}"] ?: 0
            val reserved = (slot.reservedCapacity + extra).coerceAtMost(slot.maximumCapacity)
            val status = if (reserved >= slot.maximumCapacity) {
                SlotAvailabilityStatus.FULL
            } else {
                SlotAvailabilityStatus.AVAILABLE
            }
            slot.copy(reservedCapacity = reserved, availabilityStatus = status)
        }
    }

    fun previewPickupSlotsForDate(
        pickupDate: RentalDate,
        deliveryEndTime: String?,
        isSameDay: Boolean
    ): List<TimeSlot> {
        val dateKey = pickupDate.toIsoString()
        val deliveryEndHour = deliveryEndTime?.substringBefore(":")?.toIntOrNull() ?: 9
        val minSameDayPickupHour = deliveryEndHour + 2
        val afternoonFull = pickupDate.day % 4 == 0

        val base = listOf(
            TimeSlot("pck_13_15", SlotType.PICKUP, "13:00 - 15:00", "13:00", "15:00", 4, 1),
            TimeSlot("pck_15_17", SlotType.PICKUP, "15:00 - 17:00", "15:00", "17:00", 4, if (afternoonFull) 4 else 1),
            TimeSlot("pck_17_19", SlotType.PICKUP, "17:00 - 19:00", "17:00", "19:00", 5, 2),
            TimeSlot("pck_19_21", SlotType.PICKUP, "19:00 - 21:00", "19:00", "21:00", 5, 1)
        )
        return base.map { slot ->
            val extra = localSlotReservations["$dateKey|${slot.id}"] ?: 0
            val reserved = (slot.reservedCapacity + extra).coerceAtMost(slot.maximumCapacity)
            val tooEarlyForSameDay = isSameDay && slot.startHour < minSameDayPickupHour
            val status = when {
                tooEarlyForSameDay -> SlotAvailabilityStatus.DISABLED
                reserved >= slot.maximumCapacity -> SlotAvailabilityStatus.FULL
                else -> SlotAvailabilityStatus.AVAILABLE
            }
            slot.copy(reservedCapacity = reserved, availabilityStatus = status)
        }
    }

    /**
     * Atomically reserves local preview slot capacity (synchronized for concurrent reservation tests).
     */
    @Synchronized
    fun reservePreviewSlotsAtomically(
        deliveryDate: RentalDate,
        deliverySlotId: String,
        pickupDate: RentalDate,
        pickupSlotId: String,
        isSameDay: Boolean
    ): Boolean {
        val currentDel = previewDeliverySlotsForDate(deliveryDate).find { it.id == deliverySlotId }
            ?: return false
        if (!currentDel.isSelectable) return false

        val currentPck = previewPickupSlotsForDate(pickupDate, currentDel.endTime, isSameDay)
            .find { it.id == pickupSlotId }
            ?: return false
        if (!currentPck.isSelectable) return false

        val delKey = "${deliveryDate.toIsoString()}|$deliverySlotId"
        val pckKey = "${pickupDate.toIsoString()}|$pickupSlotId"
        localSlotReservations[delKey] = (localSlotReservations[delKey] ?: 0) + 1
        localSlotReservations[pckKey] = (localSlotReservations[pckKey] ?: 0) + 1
        return true
    }

    fun reserveEquipmentStock(equipmentQuantities: Map<String, Int>): Boolean {
        val current = _equipment.value
        val canReserve = equipmentQuantities.all { (id, qty) ->
            val item = current.find { it.id == id }
            item != null && qty in 0..item.availableStock
        }
        if (!canReserve) return false

        _equipment.update { list ->
            list.map { item ->
                val reserved = equipmentQuantities[item.id] ?: 0
                if (reserved > 0) {
                    item.copy(availableStock = (item.availableStock - reserved).coerceAtLeast(0))
                } else {
                    item
                }
            }
        }
        return true
    }

    fun addOrder(order: OrderSummary) {
        _orders.update { listOf(order) + it }
        val (dp, rem) = PaymentSplitCalculator.splitFiftyFifty(order.totalBaraboxPayment)
        _paymentSummaries.update { map ->
            map + (order.orderNumber to TwoStagePaymentSummary(
                orderNumber = order.orderNumber,
                totalAmount = order.totalBaraboxPayment,
                dpAmount = dp,
                remainingAmount = rem,
                paymentStatus = OrderPaymentStatus.PENDING_DP,
                transactions = emptyList()
            ))
        }
    }

    fun getPaymentSummary(orderNumber: String): TwoStagePaymentSummary? =
        _paymentSummaries.value[orderNumber]

    suspend fun createPaymentSession(
        orderNumber: String,
        stage: PaymentStage,
        method: PaymentMethod,
        authToken: String?,
        userId: String? = null
    ): PaymentApiResult<PaymentTransaction> {
        val currentSummary = _paymentSummaries.value[orderNumber]
        val stageAmount = when (stage) {
            PaymentStage.DP -> currentSummary?.dpAmount ?: 0
            PaymentStage.REMAINING -> currentSummary?.remainingAmount ?: 0
        }
        val result = paymentApiClient.createStagePayment(
            orderNumber = orderNumber,
            stage = stage,
            method = method,
            authToken = authToken,
            userId = userId,
            amount = stageAmount
        )
        if (result is PaymentApiResult.Success) {
            _paymentSummaries.update { map ->
                val current = map[orderNumber] ?: return@update map
                // Replace any previous PENDING transaction for the same stage so duplicates never pile up
                val updatedTx = current.transactions.filterNot {
                    it.reference == result.data.reference ||
                        (it.stage == stage && it.status == TransactionStatus.PENDING)
                } + result.data
                map + (orderNumber to current.copy(transactions = updatedTx))
            }
        }
        return result
    }

    suspend fun refreshPaymentSummaryFromBackend(
        orderNumber: String,
        authToken: String?
    ): PaymentApiResult<TwoStagePaymentSummary> {
        val knownTotal = _paymentSummaries.value[orderNumber]?.totalAmount
            ?: getOrderByNumber(orderNumber)?.totalBaraboxPayment
            ?: 0
        val result = paymentApiClient.fetchOrderPayments(orderNumber, authToken, knownTotal)
        if (result is PaymentApiResult.Success) {
            _paymentSummaries.update { it + (orderNumber to result.data) }
            syncOrderPaymentStatus(orderNumber, result.data.paymentStatus)
        }
        return result
    }

    /**
     * Applies a verified backend webhook transition with idempotency key deduplication.
     * Used by backend sync & unit tests; never triggered directly by unverified frontend buttons.
     */
    @Synchronized
    fun applyVerifiedPaymentWebhook(
        orderNumber: String,
        stage: PaymentStage,
        reference: String,
        method: PaymentMethod,
        newTxStatus: TransactionStatus,
        idempotencyKey: String,
        paidAt: String? = null
    ): Boolean {
        if (idempotencyKey in processedWebhookKeys) {
            return false // Duplicate webhook safely ignored
        }
        val current = _paymentSummaries.value[orderNumber] ?: return false
        processedWebhookKeys.add(idempotencyKey)

        val amount = if (stage == PaymentStage.DP) current.dpAmount else current.remainingAmount
        val receipt = if (newTxStatus == TransactionStatus.PAID) "RCP-${stage.name}-${reference.takeLast(6)}" else null
        val tx = PaymentTransaction(
            reference = reference,
            stage = stage,
            method = method,
            amount = amount,
            status = newTxStatus,
            paidAt = paidAt,
            receiptNumber = receipt
        )
        val updatedTransactions = current.transactions.filterNot { it.reference == reference } + tx

        val nextOrderPaymentStatus = when {
            stage == PaymentStage.DP && newTxStatus == TransactionStatus.PAID -> OrderPaymentStatus.DP_PAID
            stage == PaymentStage.REMAINING && newTxStatus == TransactionStatus.PAID -> {
                val dpPaid = updatedTransactions.any { it.stage == PaymentStage.DP && it.status == TransactionStatus.PAID }
                if (dpPaid) OrderPaymentStatus.FULLY_PAID else OrderPaymentStatus.PENDING_DP
            }
            newTxStatus == TransactionStatus.EXPIRED -> OrderPaymentStatus.EXPIRED
            newTxStatus == TransactionStatus.FAILED -> OrderPaymentStatus.FAILED
            else -> current.paymentStatus
        }

        val updatedSummary = current.copy(
            paymentStatus = nextOrderPaymentStatus,
            transactions = updatedTransactions
        )
        _paymentSummaries.update { it + (orderNumber to updatedSummary) }
        syncOrderPaymentStatus(orderNumber, nextOrderPaymentStatus)
        return true
    }

    /**
     * Enforces handover lock: staff cannot hand over equipment unless backend confirmed FULLY_PAID.
     */
    fun canHandoverEquipment(orderNumber: String): Boolean {
        val summary = _paymentSummaries.value[orderNumber] ?: return false
        return summary.isHandoverAllowed
    }

    private fun syncOrderPaymentStatus(orderNumber: String, status: OrderPaymentStatus) {
        _orders.update { list ->
            list.map { order ->
                if (order.orderNumber != orderNumber) return@map order
                val promotedStep = when {
                    status == OrderPaymentStatus.DP_PAID && order.currentStatus == OrderStatusStep.PENDING_DP ->
                        OrderStatusStep.DP_PAID
                    status == OrderPaymentStatus.FULLY_PAID &&
                        (order.currentStatus == OrderStatusStep.DRIVER_ARRIVED || order.currentStatus == OrderStatusStep.AWAITING_FINAL_PAYMENT) ->
                        OrderStatusStep.FULLY_PAID
                    else -> order.currentStatus
                }
                order.copy(
                    paymentStatus = status,
                    currentStatus = promotedStep,
                    isActive = promotedStep.isActiveStatus
                )
            }
        }
    }

    fun getOrdersForUser(userId: String): List<OrderSummary> =
        _orders.value.filter { it.userId == userId }

    fun cancelOrder(orderNumber: String, userId: String): Pair<Boolean, String?> {
        val order = _orders.value.find { it.orderNumber == orderNumber && it.userId == userId }
            ?: return false to "Order not found for your account."
        if (!order.canCancel) {
            return false to "Orders in '${order.currentStatus.title}' status can no longer be cancelled."
        }
        _orders.update { list ->
            list.map {
                if (it.orderNumber == orderNumber && it.userId == userId) {
                    it.copy(
                        currentStatus = OrderStatusStep.CANCELLED,
                        isActive = false
                    )
                } else it
            }
        }
        return true to null
    }

    fun submitOrderReview(
        orderNumber: String,
        userId: String,
        rating: Int,
        comment: String
    ): Pair<Boolean, String?> {
        val order = _orders.value.find { it.orderNumber == orderNumber && it.userId == userId }
            ?: return false to "Order not found for your account."
        if (order.currentStatus != OrderStatusStep.COMPLETED) {
            return false to "Only completed orders can be reviewed."
        }
        if (order.userReviewRating != null) {
            return false to "You have already reviewed this order."
        }
        val safeRating = rating.coerceIn(1, 5)
        _orders.update { list ->
            list.map {
                if (it.orderNumber == orderNumber && it.userId == userId) {
                    it.copy(
                        userReviewRating = safeRating,
                        userReviewComment = comment.trim()
                    )
                } else it
            }
        }
        return true to null
    }

    fun advanceOrderStatus(orderNumber: String) {
        val progression = OrderStatusStep.entries.filter { it != OrderStatusStep.CANCELLED }
        _orders.update { list ->
            list.map { order ->
                if (order.orderNumber != orderNumber || order.currentStatus == OrderStatusStep.CANCELLED) {
                    return@map order
                }
                val idx = progression.indexOf(order.currentStatus)
                if (idx < 0 || idx >= progression.lastIndex) return@map order
                val nextStatus = progression[idx + 1]
                order.copy(
                    currentStatus = nextStatus,
                    isActive = nextStatus.isActiveStatus
                )
            }
        }
    }
}
