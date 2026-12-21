package com.barabox.app.viewmodel

import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.OrderTrackingSnapshot
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.VerifiedDriverLocation
import com.barabox.app.data.repository.BaraboxRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RealtimeTrackingTest {

    @Test
    fun offlineFallbackSnapshot_neverFabricatesDriverGpsCoordinates() {
        val repo = BaraboxRepository()
        repo.addOrder(
            OrderSummary(
                orderNumber = "BBX-20261205-014",
                userId = "user_local",
                packageName = "Backyard Chair BBQ",
                locationName = "Batu",
                orderDate = "2026-12-05",
                deliverySchedule = "2026-12-12, 09:00 - 11:00",
                pickupSchedule = "2026-12-12, 19:00 - 21:00",
                participantCount = 4,
                totalBaraboxPayment = 415_000,
                estimatedVenueCost = 0,
                paymentMethod = PaymentMethod.QRIS,
                paymentStatus = OrderPaymentStatus.DP_PAID,
                currentStatus = OrderStatusStep.ON_DELIVERY
            )
        )
        val snapshot = repo.getEffectiveTrackingSnapshot("BBX-20261205-014")!!
        assertNull(snapshot.verifiedLocation)
        assertFalse(snapshot.hasLiveGps)
    }

    @Test
    fun liveGpsOnlyActiveDuringTransitAndStopsWhenTaskEnds() {
        val realLoc = VerifiedDriverLocation(-7.8806, 112.5152, "2026-12-12T09:15:00+07:00", 8.5f)

        val onDelivery = OrderTrackingSnapshot(
            orderNumber = "BBX-TRK-1",
            currentStatus = OrderStatusStep.ON_DELIVERY,
            paymentStatus = OrderPaymentStatus.DP_PAID,
            verifiedLocation = realLoc
        )
        assertTrue(onDelivery.hasLiveGps)

        val onPickup = onDelivery.copy(currentStatus = OrderStatusStep.ON_PICKUP)
        assertTrue(onPickup.hasLiveGps)
        assertTrue(onPickup.currentStatus.isPickupPhase)

        // Task ended -> GPS must not display as active live tracking
        val completed = onDelivery.copy(currentStatus = OrderStatusStep.COMPLETED)
        assertFalse(completed.hasLiveGps)
        val activeRental = onDelivery.copy(currentStatus = OrderStatusStep.ACTIVE_RENTAL)
        assertFalse(activeRental.hasLiveGps)
    }

    @Test
    fun driverArrival_promptsRemaining50PercentPaymentUntilFullyPaid() {
        val arrivedUnpaid = OrderTrackingSnapshot(
            orderNumber = "BBX-TRK-2",
            currentStatus = OrderStatusStep.DRIVER_ARRIVED,
            paymentStatus = OrderPaymentStatus.DP_PAID
        )
        assertTrue(arrivedUnpaid.requiresRemainingPaymentOnArrival)

        val awaitingFinal = arrivedUnpaid.copy(currentStatus = OrderStatusStep.AWAITING_FINAL_PAYMENT)
        assertTrue(awaitingFinal.requiresRemainingPaymentOnArrival)

        val arrivedFullyPaid = arrivedUnpaid.copy(paymentStatus = OrderPaymentStatus.FULLY_PAID)
        assertFalse(arrivedFullyPaid.requiresRemainingPaymentOnArrival)
    }
}
