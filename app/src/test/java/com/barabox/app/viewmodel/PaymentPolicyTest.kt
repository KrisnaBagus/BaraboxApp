package com.barabox.app.viewmodel

import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.PaymentSplitCalculator
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.TransactionStatus
import com.barabox.app.data.repository.BaraboxRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentPolicyTest {

    private fun createPendingOrder(repo: BaraboxRepository, orderNo: String, total: Int) {
        repo.addOrder(
            OrderSummary(
                orderNumber = orderNo,
                packageName = "Backyard Chair BBQ",
                locationName = "Villa Kusuma Pinus, Batu",
                orderDate = "Sat, 12 Dec 2026",
                deliverySchedule = "Sat, 12 Dec 2026, 09:00 - 11:00",
                pickupSchedule = "Sat, 12 Dec 2026, 19:00 - 21:00",
                participantCount = 6,
                totalBaraboxPayment = total,
                estimatedVenueCost = 0,
                paymentMethod = PaymentMethod.QRIS,
                currentStatus = OrderStatusStep.PENDING_DP,
                isActive = true
            )
        )
    }

    @Test
    fun splitFiftyFifty_usesExactIntegerRupiahForEvenAndOddTotals() {
        val (dpEven, remEven) = PaymentSplitCalculator.splitFiftyFifty(500_000)
        assertEquals(250_000, dpEven)
        assertEquals(250_000, remEven)

        val (dpOdd, remOdd) = PaymentSplitCalculator.splitFiftyFifty(333_333)
        assertEquals(166_666, dpOdd)
        assertEquals(166_667, remOdd)
        assertEquals(333_333, dpOdd + remOdd)
    }

    @Test
    fun dpSuccess_enablesPreparationButBlocksHandoverUntilRemainingPaid() {
        val repo = BaraboxRepository()
        val orderNo = "BBX-PAY-001"
        createPendingOrder(repo, orderNo, 500_000)

        // Initially pending DP -> handover blocked
        assertFalse(repo.canHandoverEquipment(orderNo))

        // Verified DP webhook arrives
        val dpApplied = repo.applyVerifiedPaymentWebhook(
            orderNumber = orderNo,
            stage = PaymentStage.DP,
            reference = "DP-$orderNo",
            method = PaymentMethod.QRIS,
            newTxStatus = TransactionStatus.PAID,
            idempotencyKey = "wh-dp-001",
            paidAt = "6 Dec 2026 15:00"
        )
        assertTrue(dpApplied)

        val afterDp = repo.getPaymentSummary(orderNo)!!
        assertEquals(OrderPaymentStatus.DP_PAID, afterDp.paymentStatus)
        assertTrue(afterDp.isPreparationEligible)
        // CRITICAL: Handover MUST still be blocked until remaining 50% is paid
        assertFalse(afterDp.isHandoverAllowed)
        assertFalse(repo.canHandoverEquipment(orderNo))

        // Duplicate DP webhook is safely ignored (idempotency)
        val duplicate = repo.applyVerifiedPaymentWebhook(
            orderNumber = orderNo,
            stage = PaymentStage.DP,
            reference = "DP-$orderNo",
            method = PaymentMethod.QRIS,
            newTxStatus = TransactionStatus.PAID,
            idempotencyKey = "wh-dp-001",
            paidAt = "6 Dec 2026 15:00"
        )
        assertFalse(duplicate)

        // Driver arrives -> Remaining 50% verified PAID -> FULLY_PAID unlocks handover
        val remApplied = repo.applyVerifiedPaymentWebhook(
            orderNumber = orderNo,
            stage = PaymentStage.REMAINING,
            reference = "REM-$orderNo",
            method = PaymentMethod.VIRTUAL_ACCOUNT,
            newTxStatus = TransactionStatus.PAID,
            idempotencyKey = "wh-rem-001",
            paidAt = "12 Dec 2026 09:30"
        )
        assertTrue(remApplied)
        val afterRem = repo.getPaymentSummary(orderNo)!!
        assertEquals(OrderPaymentStatus.FULLY_PAID, afterRem.paymentStatus)
        assertTrue(afterRem.isHandoverAllowed)
        assertTrue(repo.canHandoverEquipment(orderNo))
    }

    @Test
    fun failedAndExpiredTransactions_keepHandoverStrictlyBlocked() {
        val repo = BaraboxRepository()
        val failedOrder = "BBX-PAY-FAIL"
        createPendingOrder(repo, failedOrder, 400_000)

        repo.applyVerifiedPaymentWebhook(
            orderNumber = failedOrder,
            stage = PaymentStage.DP,
            reference = "DP-$failedOrder",
            method = PaymentMethod.EWALLET,
            newTxStatus = TransactionStatus.FAILED,
            idempotencyKey = "wh-fail-1"
        )
        assertEquals(OrderPaymentStatus.FAILED, repo.getPaymentSummary(failedOrder)!!.paymentStatus)
        assertFalse(repo.canHandoverEquipment(failedOrder))

        val expiredOrder = "BBX-PAY-EXP"
        createPendingOrder(repo, expiredOrder, 400_000)
        repo.applyVerifiedPaymentWebhook(
            orderNumber = expiredOrder,
            stage = PaymentStage.DP,
            reference = "DP-$expiredOrder",
            method = PaymentMethod.QRIS,
            newTxStatus = TransactionStatus.EXPIRED,
            idempotencyKey = "wh-exp-1"
        )
        assertEquals(OrderPaymentStatus.EXPIRED, repo.getPaymentSummary(expiredOrder)!!.paymentStatus)
        assertFalse(repo.canHandoverEquipment(expiredOrder))
    }
}
