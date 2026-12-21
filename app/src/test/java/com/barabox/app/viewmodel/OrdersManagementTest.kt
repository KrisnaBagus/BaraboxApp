package com.barabox.app.viewmodel

import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.repository.BaraboxRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrdersManagementTest {

    private fun makeOrder(
        orderNo: String,
        userId: String,
        status: OrderStatusStep,
        packageId: String? = "pkg_backyard_chair"
    ) = OrderSummary(
        orderNumber = orderNo,
        userId = userId,
        packageName = "Backyard Chair BBQ",
        packageId = packageId,
        locationName = "Villa Kusuma Pinus, Batu",
        orderDate = "6 Dec 2026",
        deliverySchedule = "Sat, 12 Dec 2026, 09:00 - 11:00",
        pickupSchedule = "Sat, 12 Dec 2026, 19:00 - 21:00",
        participantCount = 6,
        totalBaraboxPayment = 415_000,
        estimatedVenueCost = 0,
        paymentMethod = PaymentMethod.QRIS,
        currentStatus = status
    )

    @Test
    fun ordersAreStrictlyIsolatedByUserAndClassifiedByStatus() {
        val repo = BaraboxRepository()
        repo.addOrder(makeOrder("BBX-U1-ACTIVE", "user_1", OrderStatusStep.PREPARING))
        repo.addOrder(makeOrder("BBX-U1-DONE", "user_1", OrderStatusStep.COMPLETED))
        repo.addOrder(makeOrder("BBX-U2-ACTIVE", "user_2", OrderStatusStep.ON_DELIVERY))

        val user1Orders = repo.getOrdersForUser("user_1")
        assertEquals(2, user1Orders.size)
        assertTrue(user1Orders.none { it.orderNumber == "BBX-U2-ACTIVE" })

        val active = user1Orders.filter { it.currentStatus.isActiveStatus }
        val history = user1Orders.filter { !it.currentStatus.isActiveStatus }
        assertEquals(listOf("BBX-U1-ACTIVE"), active.map { it.orderNumber })
        assertEquals(listOf("BBX-U1-DONE"), history.map { it.orderNumber })
    }

    @Test
    fun cancellationPolicy_allowsBeforePrepAndBlocksAfterDeliveryStarts() {
        val repo = BaraboxRepository()
        repo.addOrder(makeOrder("BBX-CAN-OK", "user_1", OrderStatusStep.PENDING_DP))
        repo.addOrder(makeOrder("BBX-CAN-NO", "user_1", OrderStatusStep.ON_DELIVERY))

        // Another user cannot cancel user_1's order
        val wrongUser = repo.cancelOrder("BBX-CAN-OK", "user_2")
        assertFalse(wrongUser.first)

        // Owner can cancel PENDING_DP -> moves automatically to Order History (CANCELLED)
        val ok = repo.cancelOrder("BBX-CAN-OK", "user_1")
        assertTrue(ok.first)
        val cancelled = repo.getOrderByNumber("BBX-CAN-OK")!!
        assertEquals(OrderStatusStep.CANCELLED, cancelled.currentStatus)
        assertFalse(cancelled.currentStatus.isActiveStatus)

        // Owner cannot cancel ON_DELIVERY
        val blocked = repo.cancelOrder("BBX-CAN-NO", "user_1")
        assertFalse(blocked.first)
        assertEquals(OrderStatusStep.ON_DELIVERY, repo.getOrderByNumber("BBX-CAN-NO")!!.currentStatus)
    }

    @Test
    fun reviewAndReorder_workOnCompletedOrdersAndBlockDuplicates() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)
        repo.addOrder(makeOrder("BBX-HIST-1", "user_local", OrderStatusStep.COMPLETED, packageId = "pkg_lesehan_chill"))

        val firstReview = vm.submitOrderReview("BBX-HIST-1", 5, "Great grill and fast delivery!")
        assertTrue(firstReview.first)
        assertEquals(5, repo.getOrderByNumber("BBX-HIST-1")!!.userReviewRating)

        // Duplicate review rejected
        val dupReview = vm.submitOrderReview("BBX-HIST-1", 4, "Second try")
        assertFalse(dupReview.first)

        // Reorder restores package into cart cleanly
        assertTrue(vm.reorderFromHistory("BBX-HIST-1"))
        assertEquals("pkg_lesehan_chill", vm.cart.value.selectedPackageId)
    }
}
