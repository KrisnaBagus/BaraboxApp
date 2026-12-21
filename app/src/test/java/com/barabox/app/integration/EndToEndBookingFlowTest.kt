package com.barabox.app.integration

import com.barabox.app.core.utils.RentalCalendarMath
import com.barabox.app.core.utils.RentalDate
import com.barabox.app.data.model.AddressLabel
import com.barabox.app.data.model.EquipmentCondition
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.PaymentSplitCalculator
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.ReturnedEquipmentItem
import com.barabox.app.data.model.TransactionStatus
import com.barabox.app.data.model.UserAddress
import com.barabox.app.viewmodel.BaraboxAppViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 10 End-to-End Integration & Multi-User QA Test Suite.
 * Exercises Phases 1–9 together across ViewModel, Repository, Inventory,
 * Scheduling, Two-Stage 50% Payments, Tracking, Equipment Inspection, and Profile.
 */
class EndToEndBookingFlowTest {

    @Test
    fun fullLifecycleFromPackageSelectionToInspectionCompletionAndReview() {
        val vm = BaraboxAppViewModel()

        // 1. User Sign-In & Profile + Address Creation/Selection (Phases 3 & 9)
        vm.signInMock("Krisna Pratama", "krisna@barabox.id")
        // Brand-new account must start with empty addresses, orders, and payment history
        assertTrue(vm.addresses.value.isEmpty())
        assertTrue(vm.orders.value.isEmpty())
        assertTrue(vm.getUserPaymentHistory().isEmpty())

        val createdAddr = vm.repository.upsertAddressLocal(
            UserAddress(
                id = "",
                label = AddressLabel.HOME,
                recipientName = "Krisna Pratama",
                recipientPhone = "081234567890",
                province = "East Java",
                city = "Kota Batu",
                district = "Batu",
                subdistrict = "Ngaglik",
                postalCode = "65311",
                streetAddress = "Jl. Abdul Gani Atas No. 18",
                isDefault = true
            )
        )
        val defaultAddr = vm.repository.getDefaultAddress()
        assertNotNull(defaultAddr)
        assertEquals(createdAddr.id, defaultAddr!!.id)
        vm.selectAddressForCheckout(defaultAddr)
        assertEquals(defaultAddr.id, vm.rentalConfig.value.selectedAddressId)

        // 2. Ready-Made Package + No Double-Charging Deduplication (Phase 4)
        val pkg = vm.packages.value.first()
        val includedGrillId = pkg.includedEquipmentQuantities.keys.first()
        vm.updateEquipmentQuantity(includedGrillId, 2)
        vm.selectReadyMadePackage(pkg.id)
        // Included equipment must be stripped from standalone cart to prevent double-charging
        assertFalse(vm.cart.value.equipmentQuantities.containsKey(includedGrillId))

        // 3. Rental Calendar + Duration + Delivery & Pickup Scheduling (Phases 1 & 2)
        val startDate = RentalDate.today().plusDays(2)
        vm.updateRentalConfig { it.copy(startDate = startDate, durationDays = 2) }
        val expectedReturnDate = RentalCalendarMath.calculateReturnDate(startDate, 2)
        assertEquals(expectedReturnDate, vm.rentalConfig.value.returnDate)

        val delSlot = vm.rentalConfig.value.deliverySlots.first { it.isSelectable }
        vm.selectDeliverySlot(delSlot)
        val pckSlot = vm.rentalConfig.value.pickupSlots.first { it.isSelectable }
        vm.selectPickupSlot(pckSlot)
        assertTrue(
            vm.repository.reservePreviewSlotsAtomically(
                deliveryDate = startDate,
                deliverySlotId = delSlot.id,
                pickupDate = expectedReturnDate,
                pickupSlotId = pckSlot.id,
                isSameDay = false
            )
        )

        // 4. Inventory Reservation & Order Creation (Phases 4, 5, 6)
        val stockBefore = pkg.includedEquipmentQuantities.mapValues { (eqId, _) ->
            vm.repository.getEquipmentById(eqId)!!.availableStock
        }
        assertTrue(vm.repository.reserveEquipmentStock(pkg.includedEquipmentQuantities))

        val orderNumber = "BBX-E2E-1001"
        val total = 500_000
        val (expectedDp, expectedRem) = PaymentSplitCalculator.splitFiftyFifty(total)
        assertEquals(250_000, expectedDp)
        assertEquals(250_000, expectedRem)

        val order = OrderSummary(
            orderNumber = orderNumber,
            userId = vm.session.value.userId,
            packageName = pkg.name,
            packageId = pkg.id,
            locationName = defaultAddr.formattedFullAddress(),
            pickupAddress = defaultAddr.formattedFullAddress(),
            orderDate = startDate.toIsoString(),
            rentalStartDate = startDate.toIsoString(),
            rentalDurationDays = 2,
            deliverySchedule = "${startDate.toIsoString()}, ${delSlot.slotName}",
            pickupSchedule = "${expectedReturnDate.toIsoString()}, ${pckSlot.slotName}",
            participantCount = pkg.capacityPeople,
            totalBaraboxPayment = total,
            estimatedVenueCost = 0,
            paymentMethod = PaymentMethod.QRIS,
            paymentStatus = OrderPaymentStatus.PENDING_DP,
            currentStatus = OrderStatusStep.PENDING_DP
        )
        vm.repository.addOrder(order)

        // 5. Two-Stage 50% Payment Policy & Handover Lock (Phase 5)
        assertFalse(vm.canHandoverOrder(orderNumber))

        // Verified 50% DP webhook
        assertTrue(
            vm.repository.applyVerifiedPaymentWebhook(
                orderNumber = orderNumber,
                stage = PaymentStage.DP,
                reference = "DP-E2E-01",
                method = PaymentMethod.QRIS,
                newTxStatus = TransactionStatus.PAID,
                idempotencyKey = "idem-dp-e2e-01",
                paidAt = "2026-12-06 08:00"
            )
        )
        // Duplicate DP webhook must be ignored
        assertFalse(
            vm.repository.applyVerifiedPaymentWebhook(
                orderNumber = orderNumber,
                stage = PaymentStage.DP,
                reference = "DP-E2E-01",
                method = PaymentMethod.QRIS,
                newTxStatus = TransactionStatus.PAID,
                idempotencyKey = "idem-dp-e2e-01",
                paidAt = "2026-12-06 08:01"
            )
        )
        // Still cannot hand over equipment with only 50% DP paid
        assertFalse(vm.canHandoverOrder(orderNumber))

        // Driver arrives -> Remaining 50% verified -> Handover unlocked
        assertTrue(
            vm.repository.applyVerifiedPaymentWebhook(
                orderNumber = orderNumber,
                stage = PaymentStage.REMAINING,
                reference = "REM-E2E-01",
                method = PaymentMethod.EWALLET,
                newTxStatus = TransactionStatus.PAID,
                idempotencyKey = "idem-rem-e2e-01",
                paidAt = "2026-12-06 09:15"
            )
        )
        assertTrue(vm.canHandoverOrder(orderNumber))

        // 6. Tracking Snapshot Never Fabricates GPS (Phase 7)
        val snapshot = vm.repository.getEffectiveTrackingSnapshot(orderNumber)
        assertNotNull(snapshot)
        assertNull(snapshot!!.verifiedLocation)

        // Advance order through delivery, active rental, and pickup to EQUIPMENT_COLLECTED
        while (vm.repository.getOrderByNumber(orderNumber)!!.currentStatus != OrderStatusStep.EQUIPMENT_COLLECTED) {
            vm.repository.advanceOrderStatus(orderNumber)
        }
        assertEquals(OrderStatusStep.EQUIPMENT_COLLECTED, vm.repository.getOrderByNumber(orderNumber)!!.currentStatus)

        // 7. Equipment Return, Inspection & Usable Inventory Restoration (Phase 8)
        val returnedItems = pkg.includedEquipmentQuantities.map { (eqId, qty) ->
            ReturnedEquipmentItem(
                equipmentId = eqId,
                equipmentName = vm.repository.getEquipmentById(eqId)!!.name,
                expectedQuantity = qty,
                returnedUsableQuantity = qty,
                condition = EquipmentCondition.GOOD
            )
        }
        val (inspOk, inspErr) = vm.repository.completeEquipmentReturnInspection(
            orderNumber = orderNumber,
            items = returnedItems,
            inspectionNotes = "All package gear returned in clean condition.",
            staffResponsible = "Staff Reza",
            inspectedAt = "2026-12-07 20:00",
            issuesHandled = true
        )
        assertTrue(inspOk)
        assertNull(inspErr)

        // Stock fully restored
        stockBefore.forEach { (eqId, beforeQty) ->
            assertEquals(beforeQty, vm.repository.getEquipmentById(eqId)!!.availableStock)
        }
        // Order moved to Order History (COMPLETED)
        val completedOrder = vm.repository.getOrderByNumber(orderNumber)!!
        assertEquals(OrderStatusStep.COMPLETED, completedOrder.currentStatus)
        assertFalse(completedOrder.isActive)

        // 8. Review & Payment History (Phases 6 & 9)
        val (revOk, revErr) = vm.submitOrderReview(orderNumber, 5, "Smooth delivery, clean grill!")
        assertTrue(revOk)
        assertNull(revErr)

        val history = vm.getUserPaymentHistory().filter { it.orderNumber == orderNumber }
        assertEquals(2, history.size)
        assertTrue(history.any { it.stage == PaymentStage.DP && it.amount == 250_000 })
        assertTrue(history.any { it.stage == PaymentStage.REMAINING && it.amount == 250_000 })
    }

    @Test
    fun multiUserDataIsolationAndLogoutSecurity() {
        val vm = BaraboxAppViewModel()
        vm.signInMock("User Alpha", "alpha@barabox.id")
        val alphaUserId = vm.session.value.userId

        val betaOrder = OrderSummary(
            orderNumber = "BBX-BETA-99",
            userId = "user_beta_isolated",
            packageName = "Villa Couple Pack",
            locationName = "Batu",
            orderDate = "2026-12-06",
            deliverySchedule = "2026-12-06, 09:00 - 11:00",
            pickupSchedule = "2026-12-06, 19:00 - 21:00",
            participantCount = 2,
            totalBaraboxPayment = 220_000,
            estimatedVenueCost = 0,
            paymentMethod = PaymentMethod.VIRTUAL_ACCOUNT,
            paymentStatus = OrderPaymentStatus.PENDING_DP,
            currentStatus = OrderStatusStep.PENDING_DP
        )
        vm.repository.addOrder(betaOrder)

        // User Alpha must NOT see, cancel, or review User Beta's order
        assertTrue(vm.repository.getOrdersForUser(alphaUserId).none { it.orderNumber == "BBX-BETA-99" })
        val (cancelOk, _) = vm.cancelOrder("BBX-BETA-99")
        assertFalse(cancelOk)
        val (reviewOk, _) = vm.submitOrderReview("BBX-BETA-99", 5, "Unauthorized")
        assertFalse(reviewOk)
        assertTrue(vm.getUserPaymentHistory().none { it.orderNumber == "BBX-BETA-99" })

        // Logout clears session, profile email, and cart
        vm.updateEquipmentQuantity("eq_grill_set", 1)
        vm.signOut()
        assertFalse(vm.session.value.isLoggedIn)
        assertNull(vm.session.value.authToken)
        assertEquals("", vm.userProfile.value.email)
        assertEquals(0, vm.cart.value.totalItemCount)
        assertTrue(vm.notifications.value.isEmpty())
    }

    @Test
    fun notificationsAreEmptyByDefaultAndOnlyEmitOnRealOrderAndDeliveryEvents() {
        val vm = BaraboxAppViewModel()
        // No fake pre-seeded notifications
        assertTrue(vm.notifications.value.isEmpty())

        // Placing a real booking emits an order-created notification
        vm.updateEquipmentQuantity("eq_grill_set", 1)
        val startDate = RentalDate.today().plusDays(2)
        vm.updateRentalConfig { it.copy(startDate = startDate, durationDays = 1) }
        val order = vm.confirmGearRentalBooking()
        assertNotNull(order)
        assertEquals(1, vm.notifications.value.size)
        assertTrue(vm.notifications.value.first().title.contains("Pesanan Dibuat"))

        // Shipping / delivery transition emits a real delivery notification
        vm.notifyOrderStatusTransition(order!!.orderNumber, OrderStatusStep.ON_DELIVERY)
        assertEquals(2, vm.notifications.value.size)
        assertTrue(vm.notifications.value.first().title.contains("Barang Sedang Dikirim"))

        // Cancelling emits a cancellation notification; signOut clears all
        vm.signOut()
        assertTrue(vm.notifications.value.isEmpty())
    }
}
