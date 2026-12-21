package com.barabox.app.data.model

enum class PaymentStage(val label: String) {
    DP("50% Down Payment"),
    REMAINING("50% Remaining Balance")
}

enum class OrderPaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PENDING_DP("Pending 50% DP"),
    DP_PAID("DP Paid (Preparing)"),
    AWAITING_REMAINING("Awaiting 50% Remaining Balance"),
    FULLY_PAID("Fully Paid"),
    FAILED("Payment Failed"),
    EXPIRED("Payment Expired")
}

enum class TransactionStatus(val label: String) {
    PENDING("Pending Verification"),
    PAID("Verified Paid"),
    FAILED("Failed"),
    EXPIRED("Expired")
}

data class PaymentTransaction(
    val reference: String,
    val stage: PaymentStage,
    val method: PaymentMethod,
    val amount: Int,
    val status: TransactionStatus,
    val expiresAt: String? = null,
    val paidAt: String? = null,
    val receiptNumber: String? = null,
    val paymentUrl: String? = null
)

data class TwoStagePaymentSummary(
    val orderNumber: String,
    val totalAmount: Int,
    val dpAmount: Int,
    val remainingAmount: Int,
    val paymentStatus: OrderPaymentStatus,
    val transactions: List<PaymentTransaction> = emptyList(),
    val statusMessage: String? = null
) {
    val isPreparationEligible: Boolean
        get() = paymentStatus == OrderPaymentStatus.DP_PAID ||
            paymentStatus == OrderPaymentStatus.AWAITING_REMAINING ||
            paymentStatus == OrderPaymentStatus.FULLY_PAID

    /**
     * CRITICAL POLICY: Equipment handover is strictly blocked unless backend confirms FULLY_PAID.
     */
    val isHandoverAllowed: Boolean
        get() = paymentStatus == OrderPaymentStatus.FULLY_PAID
}

/**
 * Display preview helper using integer Rupiah arithmetic (authoritative calculation runs in Laravel backend).
 */
object PaymentSplitCalculator {
    fun splitFiftyFifty(totalRupiah: Int): Pair<Int, Int> {
        val safeTotal = totalRupiah.coerceAtLeast(0)
        val dp = safeTotal / 2
        val remaining = safeTotal - dp
        return dp to remaining
    }
}

sealed class PaymentApiResult<out T> {
    data class Success<T>(val data: T) : PaymentApiResult<T>()
    data class Error(val message: String, val isNetworkError: Boolean = false) : PaymentApiResult<Nothing>()
}
