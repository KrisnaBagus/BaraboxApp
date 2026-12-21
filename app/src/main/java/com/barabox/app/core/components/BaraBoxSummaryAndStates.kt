package com.barabox.app.core.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.barabox.app.core.theme.CharcoalBlack
import com.barabox.app.core.theme.EmberRed
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
import com.barabox.app.core.theme.FireOrangeContainer
import com.barabox.app.core.theme.FireOrangeDark
import com.barabox.app.core.theme.MutedText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SoftGray
import com.barabox.app.core.theme.SubtleText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.PriceLineItem

@Composable
fun BaraBoxPriceSummary(
    lineItems: List<PriceLineItem>,
    totalBaraboxPayment: Int,
    modifier: Modifier = Modifier,
    estimatedVenueCost: Int? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Price Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = CharcoalBlack
            )
            Spacer(modifier = Modifier.height(10.dp))

            lineItems.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText
                    )
                    Text(
                        text = if (item.isDiscount) {
                            "-${CurrencyUtils.formatRupiah(item.amount)}"
                        } else {
                            CurrencyUtils.formatRupiah(item.amount)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.isDiscount) SuccessGreen else CharcoalBlack,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = WarmDivider)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Payable via Barabox",
                    style = MaterialTheme.typography.titleSmall,
                    color = CharcoalBlack,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = CurrencyUtils.formatRupiah(totalBaraboxPayment),
                    style = MaterialTheme.typography.titleLarge,
                    color = EmberRed,
                    fontWeight = FontWeight.Bold
                )
            }

            if (estimatedVenueCost != null && estimatedVenueCost > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FireOrangeContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = FireOrangeDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Estimated venue entrance/BBQ fee (~${CurrencyUtils.formatRupiah(estimatedVenueCost)}) is paid directly to the venue operator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FireOrangeDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BaraBoxOrderStatusTimeline(
    currentStatus: OrderStatusStep,
    modifier: Modifier = Modifier
) {
    val steps = OrderStatusStep.entries.filter { it != OrderStatusStep.CANCELLED }
    val currentIndex = steps.indexOf(currentStatus)

    Column(modifier = modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            val isCompleted = index < currentIndex
            val isCurrent = index == currentIndex
            val dotColor = when {
                isCompleted -> SuccessGreen
                isCurrent -> EmberRed
                else -> SoftGray
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = step.stepNumber.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) PureWhite else MutedText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (index < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(26.dp)
                                .background(if (isCompleted) SuccessGreen else WarmDivider)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isCurrent || isCompleted) CharcoalBlack else SubtleText,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                    )
                    Text(
                        text = step.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCurrent) EmberRed else MutedText
                    )
                }
            }
        }
    }
}

@Composable
fun BaraBoxEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(SoftGray),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MutedText,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CharcoalBlack,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedText,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Spacer(modifier = Modifier.height(16.dp))
            BaraBoxPrimaryButton(
                text = actionLabel,
                onClick = onActionClick,
                modifier = Modifier.width(200.dp)
            )
        }
    }
}

@Composable
fun BaraBoxLoadingState(
    message: String = "Preparing your BBQ experience...",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = EmberRed,
            trackColor = SoftGray,
            strokeWidth = 3.dp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun BaraBoxErrorState(
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String = "Try Again",
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(ErrorRedContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Something went wrong",
            style = MaterialTheme.typography.titleMedium,
            color = CharcoalBlack,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedText,
            textAlign = TextAlign.Center
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(16.dp))
            BaraBoxPrimaryButton(
                text = retryLabel,
                onClick = onRetry,
                modifier = Modifier.width(180.dp)
            )
        }
    }
}
