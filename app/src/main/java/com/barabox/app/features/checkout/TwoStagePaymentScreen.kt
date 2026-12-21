package com.barabox.app.features.checkout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barabox.app.core.components.BaraBoxEmptyState
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.DeepOrange
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.PaymentTransaction
import com.barabox.app.data.model.TransactionStatus
import com.barabox.app.data.model.TwoStagePaymentSummary
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun TwoStagePaymentScreen(
    orderNumber: String,
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenOrderTracking: (String) -> Unit,
    onNavigateToLogin: () -> Unit = {}
) {
    val summaries by appViewModel.paymentSummaries.collectAsStateWithLifecycle()
    val orders by appViewModel.orders.collectAsStateWithLifecycle()
    val session by appViewModel.session.collectAsStateWithLifecycle()
    val summary = summaries[orderNumber]
    val orderStatus = orders.find { it.orderNumber == orderNumber }?.currentStatus ?: OrderStatusStep.PENDING_DP

    LaunchedEffect(orderNumber) {
        appViewModel.pollOrderTrackingOnce(orderNumber)
    }

    if (summary == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeBackground),
            contentAlignment = Alignment.Center
        ) {
            BaraBoxEmptyState(
                title = "Payment record not found",
                description = "No payment breakdown exists for order $orderNumber.",
                actionLabel = "Go Back",
                onActionClick = onBackClick
            )
        }
        return
    }

    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isErrorFeedback by rememberSaveable { mutableStateOf(false) }

    TwoStagePaymentContent(
        summary = summary,
        orderStatus = orderStatus,
        isBackendAuthenticated = !session.authToken.isNullOrBlank(),
        feedbackMessage = feedbackMessage,
        isErrorFeedback = isErrorFeedback,
        onBackClick = onBackClick,
        onNavigateToLogin = onNavigateToLogin,
        onInitiateStagePayment = { stage, method ->
            feedbackMessage = null
            appViewModel.initiateStagePayment(
                orderNumber = orderNumber,
                stage = stage,
                method = method,
                onCreated = { tx ->
                    isErrorFeedback = false
                    feedbackMessage = "Payment session created (Ref: ${tx.reference}). Complete payment via Midtrans; status updates automatically once verified."
                },
                onError = { err ->
                    isErrorFeedback = true
                    feedbackMessage = err
                }
            )
        },
        onRefreshStatus = {
            appViewModel.pollOrderTrackingOnce(orderNumber)
            appViewModel.refreshOrderPaymentStatus(orderNumber) { err ->
                if (err != null) {
                    isErrorFeedback = true
                    feedbackMessage = err
                } else {
                    isErrorFeedback = false
                    feedbackMessage = "Payment status refreshed from server."
                }
            }
        },
        onTrackOrder = { onOpenOrderTracking(orderNumber) }
    )
}

@Composable
fun TwoStagePaymentContent(
    summary: TwoStagePaymentSummary,
    orderStatus: OrderStatusStep = OrderStatusStep.PENDING_DP,
    isBackendAuthenticated: Boolean = true,
    feedbackMessage: String?,
    isErrorFeedback: Boolean,
    onBackClick: () -> Unit,
    onNavigateToLogin: () -> Unit = {},
    onInitiateStagePayment: (PaymentStage, PaymentMethod) -> Unit,
    onRefreshStatus: () -> Unit,
    onTrackOrder: () -> Unit
) {
    var selectedMethod by rememberSaveable { mutableStateOf(PaymentMethod.QRIS) }
    val nextStage = when (summary.paymentStatus) {
        OrderPaymentStatus.UNPAID,
        OrderPaymentStatus.PENDING_DP,
        OrderPaymentStatus.FAILED,
        OrderPaymentStatus.EXPIRED -> PaymentStage.DP
        OrderPaymentStatus.DP_PAID,
        OrderPaymentStatus.AWAITING_REMAINING -> PaymentStage.REMAINING
        OrderPaymentStatus.FULLY_PAID -> null
    }
    val hasDriverArrived = orderStatus.stepNumber >= OrderStatusStep.DRIVER_ARRIVED.stepNumber
    val waitingForDriverArrival = nextStage == PaymentStage.REMAINING && !hasDriverArrived
    val nextStageAmount = when (nextStage) {
        PaymentStage.DP -> summary.dpAmount
        PaymentStage.REMAINING -> summary.remainingAmount
        null -> 0
    }

    Scaffold(
        containerColor = HomeBackground,
        topBar = {
            BaraBoxTopBar(
                title = "50/50 Payment & Receipts",
                subtitle = summary.orderNumber,
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(color = PureWhite, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = WarmDivider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTrackOrder,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DarkBrown),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Track Order", fontWeight = FontWeight.Bold)
                        }
                        if (nextStage != null) {
                            Button(
                                onClick = { onInitiateStagePayment(nextStage, selectedMethod) },
                                enabled = !waitingForDriverArrival,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryOrange,
                                    contentColor = PureWhite,
                                    disabledContainerColor = WarmDivider,
                                    disabledContentColor = SecondaryText
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (waitingForDriverArrival) {
                                        "Menunggu Kurir Tiba"
                                    } else {
                                        "Pay ${if (nextStage == PaymentStage.DP) "50% DP" else "50% Balance"} • ${CurrencyUtils.formatRupiah(nextStageAmount)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Two-Stage Breakdown Hero Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DarkBrown
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Order Amount",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.8f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (summary.isHandoverAllowed) SuccessGreen else PrimaryOrange
                        ) {
                            Text(
                                text = summary.paymentStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = CurrencyUtils.formatRupiah(summary.totalAmount),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    HorizontalDivider(color = PureWhite.copy(alpha = 0.16f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Stage 1: 50% DP (Before Prep)",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.75f)
                            )
                            Text(
                                text = CurrencyUtils.formatRupiah(summary.dpAmount),
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Stage 2: 50% Balance (On Arrival)",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.75f)
                            )
                            Text(
                                text = CurrencyUtils.formatRupiah(summary.remainingAmount),
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Handover Security Lock Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (summary.isHandoverAllowed) SuccessGreenContainer else OrangeContainer,
                border = BorderStroke(
                    1.dp,
                    if (summary.isHandoverAllowed) SuccessGreen.copy(alpha = 0.35f) else PrimaryOrange.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (summary.isHandoverAllowed) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (summary.isHandoverAllowed) SuccessGreen else DeepOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            summary.isHandoverAllowed ->
                                "FULLY PAID — Verified by backend. Equipment handover is unlocked for delivery staff."
                            waitingForDriverArrival ->
                                "DP 50% sudah lunas (Status: ${orderStatus.title}). Tombol pelunasan sisa 50% akan terbuka otomatis setelah barang & kurir tiba di lokasi."
                            else ->
                                "Handover Locked — Remaining 50% balance must be paid and verified by backend upon driver arrival BEFORE equipment handover."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (!isBackendAuthenticated && nextStage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorRedContainer,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Masuk Akun Diperlukan untuk Pembayaran",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ErrorRed
                        )
                        Text(
                            text = "Untuk membuat transaksi DP 50% atau pelunasan 50% melalui backend Laravel & Midtrans, silakan masuk atau daftar akun terlebih dahulu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        Button(
                            onClick = onNavigateToLogin,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Masuk / Daftar Sekarang", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErrorFeedback) ErrorRedContainer else SuccessGreenContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isErrorFeedback) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (isErrorFeedback) ErrorRed else SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isErrorFeedback) ErrorRed else DarkBrown
                        )
                    }
                }
            }

            // Payment Method Selection (when next stage is payable)
            if (nextStage != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Select Payment Method (Midtrans)",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        PaymentMethod.entries.forEach { method ->
                            val isSelected = method == selectedMethod
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedMethod = method },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) OrangeContainer else HomeBackground,
                                border = BorderStroke(1.dp, if (isSelected) PrimaryOrange else WarmDivider)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedMethod = method },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryOrange)
                                    )
                                    Column {
                                        Text(
                                            text = method.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PrimaryText,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = method.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SecondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Transaction History & Receipts
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, WarmDivider)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Receipt,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Transaction History & Receipts",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onRefreshStatus),
                            shape = RoundedCornerShape(50),
                            color = HomeBackground,
                            border = BorderStroke(1.dp, WarmDivider)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh status",
                                    tint = PrimaryOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Verify",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (summary.transactions.isEmpty()) {
                        Text(
                            text = "No payment transactions initiated yet. Tap 'Pay 50% DP' below to generate a Midtrans payment session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    } else {
                        summary.transactions.forEach { tx ->
                            TransactionReceiptCard(tx)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionReceiptCard(tx: PaymentTransaction) {
    val badgeBg = when (tx.status) {
        TransactionStatus.PAID -> SuccessGreenContainer
        TransactionStatus.PENDING -> OrangeContainer
        TransactionStatus.FAILED, TransactionStatus.EXPIRED -> ErrorRedContainer
    }
    val badgeText = when (tx.status) {
        TransactionStatus.PAID -> SuccessGreen
        TransactionStatus.PENDING -> DeepOrange
        TransactionStatus.FAILED, TransactionStatus.EXPIRED -> ErrorRed
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HomeBackground,
        border = BorderStroke(1.dp, WarmDivider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tx.stage.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold
                )
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = tx.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "Ref: ${tx.reference} • ${tx.method.label}",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
            Text(
                text = CurrencyUtils.formatRupiah(tx.amount),
                style = MaterialTheme.typography.titleSmall,
                color = PrimaryOrange,
                fontWeight = FontWeight.ExtraBold
            )
            tx.expiresAt?.let { deadline ->
                Text(
                    text = "Payment deadline: $deadline",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepOrange
                )
            }
            tx.receiptNumber?.let { receipt ->
                Text(
                    text = "Receipt #$receipt • Paid ${tx.paidAt.orEmpty()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun TwoStagePaymentPreview() {
    BaraboxTheme {
        TwoStagePaymentContent(
            summary = TwoStagePaymentSummary(
                orderNumber = "BBX-20261206-108",
                totalAmount = 500_000,
                dpAmount = 250_000,
                remainingAmount = 250_000,
                paymentStatus = OrderPaymentStatus.DP_PAID,
                transactions = listOf(
                    PaymentTransaction(
                        reference = "DP-BBX-20261206-108",
                        stage = PaymentStage.DP,
                        method = PaymentMethod.QRIS,
                        amount = 250_000,
                        status = TransactionStatus.PAID,
                        paidAt = "6 Dec 2026, 15:10 WIB",
                        receiptNumber = "RCP-DP-108"
                    )
                )
            ),
            feedbackMessage = null,
            isErrorFeedback = false,
            onBackClick = {},
            onInitiateStagePayment = { _, _ -> },
            onRefreshStatus = {},
            onTrackOrder = {}
        )
    }
}
