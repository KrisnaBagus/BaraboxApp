package com.barabox.app.core.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SoftGray
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.RentalCalendarMath
import com.barabox.app.core.utils.RentalDate

private val WeekdayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@Composable
fun BaraBoxRentalCalendar(
    selectedStartDate: RentalDate,
    durationDays: Int,
    unavailableDates: Set<RentalDate>,
    onDateSelected: (RentalDate) -> Unit,
    modifier: Modifier = Modifier,
    today: RentalDate = RentalDate.today()
) {
    var displayedYear by rememberSaveable { mutableIntStateOf(selectedStartDate.year) }
    var displayedMonth by rememberSaveable { mutableIntStateOf(selectedStartDate.month) }

    val returnDate = RentalCalendarMath.calculateReturnDate(selectedStartDate, durationDays)
    val selectedRange = RentalCalendarMath.datesInRentalRange(selectedStartDate, durationDays).toSet()

    val canGoPrevious = (displayedYear > today.year) ||
        (displayedYear == today.year && displayedMonth > today.month)

    val daysInMonth = RentalCalendarMath.daysInMonth(displayedYear, displayedMonth)
    val leadingBlanks = RentalCalendarMath.firstDayWeekdayOffset(displayedYear, displayedMonth)

    val totalCells = leadingBlanks + daysInMonth
    val rows = (totalCells + 6) / 7

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Month & Year Navigation Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (canGoPrevious) {
                            val (ny, nm) = RentalCalendarMath.shiftMonth(displayedYear, displayedMonth, -1)
                            displayedYear = ny
                            displayedMonth = nm
                        }
                    },
                    enabled = canGoPrevious,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (canGoPrevious) HomeBackground else Color.Transparent)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = if (canGoPrevious) DarkBrown else SoftGray
                    )
                }

                Text(
                    text = RentalCalendarMath.formatMonthYear(displayedYear, displayedMonth),
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = {
                        val (ny, nm) = RentalCalendarMath.shiftMonth(displayedYear, displayedMonth, 1)
                        displayedYear = ny
                        displayedMonth = nm
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(HomeBackground)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = DarkBrown
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Weekday Labels
            Row(modifier = Modifier.fillMaxWidth()) {
                WeekdayLabels.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar Day Grid
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber in 1..daysInMonth) {
                            val cellDate = RentalDate(displayedYear, displayedMonth, dayNumber)
                            val isPast = RentalCalendarMath.isPastDate(cellDate, today)
                            val isUnavailable = cellDate in unavailableDates
                            val isStartOrEnd = cellDate == selectedStartDate || cellDate == returnDate
                            val isInRange = cellDate in selectedRange
                            val isToday = cellDate == today
                            val isSelectable = !isPast && !isUnavailable

                            val bgColor = when {
                                isStartOrEnd -> PrimaryOrange
                                isInRange -> OrangeContainer
                                isUnavailable -> SoftGray.copy(alpha = 0.55f)
                                else -> Color.Transparent
                            }
                            val textColor = when {
                                isStartOrEnd -> PureWhite
                                isPast -> SecondaryText.copy(alpha = 0.35f)
                                isUnavailable -> ErrorRed.copy(alpha = 0.65f)
                                isInRange -> DarkBrown
                                else -> PrimaryText
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .then(
                                        if (isToday && !isStartOrEnd) {
                                            Modifier.border(1.dp, PrimaryOrange, RoundedCornerShape(10.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(enabled = isSelectable) { onDateSelected(cellDate) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNumber.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = if (isStartOrEnd || isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                        textDecoration = if (isUnavailable) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (isUnavailable && !isPast) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(ErrorRed.copy(alpha = 0.7f))
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendItem(color = PrimaryOrange, label = "Selected")
                CalendarLegendItem(color = OrangeContainer, label = "Rental Span")
                CalendarLegendItem(color = SoftGray, label = "Unavailable")
            }
        }
    }
}

@Composable
private fun CalendarLegendItem(
    color: Color,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SecondaryText
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BaraBoxRentalCalendarPreview() {
    val sampleToday = RentalDate(2026, 12, 6)
    BaraboxTheme {
        BaraBoxRentalCalendar(
            selectedStartDate = RentalDate(2026, 12, 12),
            durationDays = 3,
            unavailableDates = setOf(
                RentalDate(2026, 12, 9),
                RentalDate(2026, 12, 19),
                RentalDate(2026, 12, 25)
            ),
            onDateSelected = {},
            today = sampleToday,
            modifier = Modifier.padding(16.dp)
        )
    }
}
