package com.barabox.app.features.equipment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barabox.app.core.components.BaraBoxQuantitySelector
import com.barabox.app.core.components.BaraBoxRentalCalendar
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SoftGray
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.RentalCalendarMath
import com.barabox.app.core.utils.RentalDate
import com.barabox.app.data.model.ScheduleValidationResult
import com.barabox.app.data.model.SlotAvailabilityStatus
import com.barabox.app.data.model.SlotType
import com.barabox.app.data.model.TimeSlot
import com.barabox.app.viewmodel.BaraboxAppViewModel
import com.barabox.app.viewmodel.RentalConfigState

private val QuickAddresses = listOf(
    "Villa Kusuma Pinus Area, Ngaglik, Batu",
    "Coban Talun Pine Camp, Bumiaji, Batu",
    "Bumi Perkemahan Bedengan, Dau, Malang"
)

@Composable
fun RentalConfigScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenSavedAddresses: () -> Unit = {},
    onContinueToOrderSummary: () -> Unit
) {
    val config by appViewModel.rentalConfig.collectAsStateWithLifecycle()
    val cart by appViewModel.cart.collectAsStateWithLifecycle()
    val today = RentalDate.today()
    val unavailableDates = appViewModel.getUnavailableRentalDates(today, cart.equipmentQuantities)
    val scheduleValidation = appViewModel.validateCompleteSchedule(config, cart.equipmentQuantities, today)

    LaunchedEffect(Unit) {
        appViewModel.refreshScheduleSlotsFromBackend()
    }

    RentalConfigContent(
        config = config,
        today = today,
        unavailableDates = unavailableDates,
        scheduleValidation = scheduleValidation,
        onBackClick = onBackClick,
        onOpenSavedAddresses = onOpenSavedAddresses,
        onRetryLoadSlots = appViewModel::refreshScheduleSlotsFromBackend,
        onSelectStartDate = appViewModel::selectRentalStartDate,
        onSelectDuration = appViewModel::selectRentalDuration,
        onSelectDeliverySlot = appViewModel::selectDeliverySlot,
        onSelectPickupSlot = appViewModel::selectPickupSlot,
        onUpdateConfig = { updated -> appViewModel.updateRentalConfig { updated } },
        onContinueToOrderSummary = onContinueToOrderSummary
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RentalConfigContent(
    config: RentalConfigState,
    today: RentalDate,
    unavailableDates: Set<RentalDate>,
    scheduleValidation: ScheduleValidationResult,
    onBackClick: () -> Unit,
    onOpenSavedAddresses: () -> Unit = {},
    onRetryLoadSlots: () -> Unit,
    onSelectStartDate: (RentalDate) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectDeliverySlot: (TimeSlot) -> Unit,
    onSelectPickupSlot: (TimeSlot) -> Unit,
    onUpdateConfig: (RentalConfigState) -> Unit,
    onContinueToOrderSummary: () -> Unit
) {
    var validationMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = HomeBackground,
        topBar = {
            BaraBoxTopBar(
                title = "Delivery & Pickup Schedule",
                subtitle = "Calendar dates, delivery window & pickup",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(color = PureWhite, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = WarmDivider)
                    Button(
                        onClick = {
                            if (!scheduleValidation.isValid) {
                                validationMessage = scheduleValidation.errorMessage
                            } else {
                                validationMessage = null
                                onContinueToOrderSummary()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryOrange,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Review Order Summary",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Backend / Offline Preview Status Banner
            if (!config.slotStatusNotice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OrangeContainer,
                    border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = PrimaryOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = config.slotStatusNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onRetryLoadSlots,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Retry loading slots",
                                tint = PrimaryOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (!validationMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRedContainer,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = validationMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 1. Rental Calendar (Start Date)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Rental Start Date (Delivery Date)",
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold
                )
                BaraBoxRentalCalendar(
                    selectedStartDate = config.startDate,
                    durationDays = config.durationDays,
                    unavailableDates = unavailableDates,
                    onDateSelected = { picked ->
                        validationMessage = null
                        onSelectStartDate(picked)
                    },
                    today = today
                )
            }

            // 2. Rental Duration
            ScheduleSectionCard(
                title = "2. Rental Duration (Calendar Days)",
                icon = Icons.Outlined.CalendarMonth,
                accentColor = PrimaryOrange
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1 to "1 Day", 2 to "2 Days", 3 to "3 Days").forEach { (days, label) ->
                        SelectablePill(
                            label = label,
                            selected = config.durationDays == days,
                            onClick = {
                                validationMessage = null
                                onSelectDuration(days)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Custom (${RentalCalendarMath.MIN_DURATION_DAYS}–${RentalCalendarMath.MAX_DURATION_DAYS} days)",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    BaraBoxQuantitySelector(
                        quantity = config.durationDays,
                        onIncrement = { onSelectDuration(config.durationDays + 1) },
                        onDecrement = { onSelectDuration(config.durationDays - 1) },
                        minQuantity = RentalCalendarMath.MIN_DURATION_DAYS,
                        maxQuantity = RentalCalendarMath.MAX_DURATION_DAYS
                    )
                }
            }

            // 3. DELIVERY SCHEDULE (Visually highlighted in Primary Orange)
            ScheduleSectionCard(
                title = "3. Delivery Schedule",
                subtitle = "Delivery Date: ${config.startDate.formatShort()}",
                icon = Icons.Outlined.LocalShipping,
                accentColor = PrimaryOrange
            ) {
                if (config.isLoadingSlots) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Loading delivery slots...",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                } else {
                    SlotGrid(
                        slots = config.deliverySlots,
                        selectedSlotId = config.selectedDeliverySlot?.id,
                        accentColor = PrimaryOrange,
                        onSelectSlot = { slot ->
                            validationMessage = null
                            onSelectDeliverySlot(slot)
                        }
                    )
                }

                config.selectedDeliverySlot?.let { chosen ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SuccessGreenContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Estimated delivery window: ${chosen.slotName} on ${config.startDate.formatDayMonth()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Delivery Address",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenSavedAddresses),
                        shape = RoundedCornerShape(50),
                        color = OrangeContainer
                    ) {
                        Text(
                            text = "Choose Saved Address →",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryOrange,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = config.deliveryAddress,
                    onValueChange = { addr ->
                        onUpdateConfig(
                            config.copy(
                                deliveryAddress = addr,
                                pickupAddress = if (config.pickupAddress == config.deliveryAddress) addr else config.pickupAddress
                            )
                        )
                    },
                    label = { Text("Delivery Address / BBQ Spot") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = PrimaryOrange
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryOrange,
                        unfocusedBorderColor = WarmDivider,
                        focusedContainerColor = HomeBackground,
                        unfocusedContainerColor = HomeBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickAddresses.forEach { addr ->
                        SelectablePill(
                            label = addr.substringBefore(","),
                            selected = config.deliveryAddress == addr,
                            onClick = {
                                onUpdateConfig(
                                    config.copy(deliveryAddress = addr, pickupAddress = addr)
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = config.deliveryNotes,
                    onValueChange = { onUpdateConfig(config.copy(deliveryNotes = it)) },
                    label = { Text("Delivery Notes (optional)") },
                    placeholder = { Text("Gate code, villa caretaker name, or landmark...") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryOrange,
                        unfocusedBorderColor = WarmDivider,
                        focusedContainerColor = HomeBackground,
                        unfocusedContainerColor = HomeBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. EQUIPMENT PICKUP SCHEDULE (Visually distinguished in Dark Brown)
            ScheduleSectionCard(
                title = "4. Equipment Pickup Schedule",
                subtitle = "Pickup Date: ${config.returnDate.formatShort()} (Day ${config.durationDays})",
                icon = Icons.AutoMirrored.Outlined.AssignmentReturn,
                accentColor = DarkBrown
            ) {
                Text(
                    text = if (config.durationDays == 1) {
                        "Same-day pickup must occur after your BBQ session ends (minimum 2 hours after delivery)."
                    } else {
                        "Multi-day rental ends on ${config.returnDate.formatShort()}. Choose your pickup window."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
                Spacer(modifier = Modifier.height(10.dp))

                SlotGrid(
                    slots = config.pickupSlots,
                    selectedSlotId = config.selectedPickupSlot?.id,
                    accentColor = DarkBrown,
                    onSelectSlot = { slot ->
                        validationMessage = null
                        onSelectPickupSlot(slot)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HomeBackground,
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Pickup Address (defaults to delivery address)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                        Text(
                            text = config.pickupAddress.ifBlank { config.deliveryAddress },
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = config.pickupInstructions,
                    onValueChange = { onUpdateConfig(config.copy(pickupInstructions = it)) },
                    label = { Text("Pickup Instructions (optional)") },
                    placeholder = { Text("Call upon arrival, equipment left with villa security...") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DarkBrown,
                        unfocusedBorderColor = WarmDivider,
                        focusedContainerColor = HomeBackground,
                        unfocusedContainerColor = HomeBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SlotGrid(
    slots: List<TimeSlot>,
    selectedSlotId: String?,
    accentColor: androidx.compose.ui.graphics.Color,
    onSelectSlot: (TimeSlot) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { slot ->
                    val isSelected = slot.id == selectedSlotId
                    val selectable = slot.isSelectable
                    val bgColor = when {
                        isSelected -> accentColor
                        !selectable -> SoftGray.copy(alpha = 0.65f)
                        else -> HomeBackground
                    }
                    val borderColor = when {
                        isSelected -> accentColor
                        !selectable -> WarmDivider
                        else -> WarmDivider
                    }
                    val statusText = when {
                        slot.availabilityStatus == SlotAvailabilityStatus.FULL -> "Full"
                        slot.availabilityStatus == SlotAvailabilityStatus.DISABLED -> "Unavailable"
                        slot.availabilityStatus == SlotAvailabilityStatus.EXPIRED -> "Expired"
                        else -> "${slot.remainingCapacity} slots left"
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = selectable) { onSelectSlot(slot) },
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = slot.slotName,
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isSelected -> PureWhite
                                    !selectable -> SecondaryText.copy(alpha = 0.6f)
                                    else -> PrimaryText
                                },
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isSelected -> PureWhite.copy(alpha = 0.9f)
                                    !selectable -> ErrorRed.copy(alpha = 0.75f)
                                    else -> SuccessGreen
                                }
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ScheduleSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) PrimaryOrange else HomeBackground,
        border = BorderStroke(1.dp, if (selected) PrimaryOrange else WarmDivider)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) PureWhite else DarkBrown,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun RentalConfigPreview() {
    val sampleToday = RentalDate(2026, 12, 6)
    val delSlots = listOf(
        TimeSlot("del_07_09", SlotType.DELIVERY, "07:00 - 09:00", "07:00", "09:00", 4, 4, SlotAvailabilityStatus.FULL),
        TimeSlot("del_09_11", SlotType.DELIVERY, "09:00 - 11:00", "09:00", "11:00", 5, 2, SlotAvailabilityStatus.AVAILABLE)
    )
    val pckSlots = listOf(
        TimeSlot("pck_17_19", SlotType.PICKUP, "17:00 - 19:00", "17:00", "19:00", 5, 2, SlotAvailabilityStatus.AVAILABLE),
        TimeSlot("pck_19_21", SlotType.PICKUP, "19:00 - 21:00", "19:00", "21:00", 5, 1, SlotAvailabilityStatus.AVAILABLE)
    )
    BaraboxTheme {
        RentalConfigContent(
            config = RentalConfigState(
                startDate = RentalDate(2026, 12, 12),
                durationDays = 2,
                deliverySlots = delSlots,
                selectedDeliverySlot = delSlots[1],
                pickupSlots = pckSlots,
                selectedPickupSlot = pckSlots[0]
            ),
            today = sampleToday,
            unavailableDates = setOf(RentalDate(2026, 12, 10)),
            scheduleValidation = ScheduleValidationResult(true),
            onBackClick = {},
            onRetryLoadSlots = {},
            onSelectStartDate = {},
            onSelectDuration = {},
            onSelectDeliverySlot = {},
            onSelectPickupSlot = {},
            onUpdateConfig = {},
            onContinueToOrderSummary = {}
        )
    }
}
