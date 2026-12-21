package com.barabox.app.viewmodel

import com.barabox.app.core.utils.RentalDate
import com.barabox.app.data.model.SlotAvailabilityStatus
import com.barabox.app.data.model.SlotType
import com.barabox.app.data.model.TimeSlot
import com.barabox.app.data.repository.BaraboxRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleValidationTest {

    private val today = RentalDate(2026, 12, 6)

    @Test
    fun missingDeliverySlot_failsValidation() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)
        vm.updateEquipmentQuantity("eq_grill_set", 1)

        val config = RentalConfigState(
            startDate = RentalDate(2026, 12, 12),
            durationDays = 1,
            selectedDeliverySlot = null,
            selectedPickupSlot = TimeSlot("pck_19_21", SlotType.PICKUP, "19:00 - 21:00", "19:00", "21:00", 5, 1)
        )
        val result = vm.validateCompleteSchedule(config, mapOf("eq_grill_set" to 1), today)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage!!.contains("delivery", ignoreCase = true))
    }

    @Test
    fun missingPickupSlot_failsValidation() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)
        val config = RentalConfigState(
            startDate = RentalDate(2026, 12, 12),
            durationDays = 1,
            selectedDeliverySlot = TimeSlot("del_09_11", SlotType.DELIVERY, "09:00 - 11:00", "09:00", "11:00", 5, 2),
            selectedPickupSlot = null
        )
        val result = vm.validateCompleteSchedule(config, mapOf("eq_grill_set" to 1), today)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage!!.contains("pickup", ignoreCase = true))
    }

    @Test
    fun sameDayPickupBeforeUsageEnds_failsValidation() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)
        val config = RentalConfigState(
            startDate = RentalDate(2026, 12, 12),
            durationDays = 1,
            selectedDeliverySlot = TimeSlot("del_13_15", SlotType.DELIVERY, "13:00 - 15:00", "13:00", "15:00", 5, 1),
            selectedPickupSlot = TimeSlot("pck_15_17", SlotType.PICKUP, "15:00 - 17:00", "15:00", "17:00", 4, 1)
        )
        val result = vm.validateCompleteSchedule(config, mapOf("eq_grill_set" to 1), today)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage!!.contains("2 hours", ignoreCase = true))
    }

    @Test
    fun selectUnavailableSlot_isIgnored() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)
        val fullSlot = TimeSlot(
            id = "del_07_09",
            type = SlotType.DELIVERY,
            slotName = "07:00 - 09:00",
            startTime = "07:00",
            endTime = "09:00",
            maximumCapacity = 4,
            reservedCapacity = 4,
            availabilityStatus = SlotAvailabilityStatus.FULL
        )
        vm.selectDeliverySlot(fullSlot)
        assertNull(vm.rentalConfig.value.selectedDeliverySlot)
    }

    @Test
    fun twoDayRental_recalculatesPickupDateAndAllowsMorningPickup() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)
        val config = RentalConfigState(
            startDate = RentalDate(2026, 12, 12),
            durationDays = 2,
            selectedDeliverySlot = TimeSlot("del_15_17", SlotType.DELIVERY, "15:00 - 17:00", "15:00", "17:00", 4, 2),
            selectedPickupSlot = TimeSlot("pck_13_15", SlotType.PICKUP, "13:00 - 15:00", "13:00", "15:00", 4, 1),
            deliveryAddress = "Jl. Abdul Gani Atas No. 18, Batu",
            pickupAddress = "Jl. Abdul Gani Atas No. 18, Batu"
        )
        assertEquals(RentalDate(2026, 12, 13), config.returnDate)
        val result = vm.validateCompleteSchedule(config, mapOf("eq_grill_set" to 1), today)
        assertTrue(result.isValid)
    }

    @Test
    fun concurrentSlotReservations_preventOverbookingPastMaxCapacity() {
        val repo = BaraboxRepository()
        val date = RentalDate(2026, 12, 14) // day % 3 != 0 -> del_07_09 has max 4, reserved 1 (3 remaining)
        var succeeded = 0
        repeat(5) {
            val ok = repo.reservePreviewSlotsAtomically(
                deliveryDate = date,
                deliverySlotId = "del_07_09",
                pickupDate = date,
                pickupSlotId = "pck_19_21",
                isSameDay = true
            )
            if (ok) succeeded++
        }
        assertEquals(3, succeeded)
        val updatedDelivery = repo.previewDeliverySlotsForDate(date).first { it.id == "del_07_09" }
        assertEquals(SlotAvailabilityStatus.FULL, updatedDelivery.availabilityStatus)
        assertFalse(updatedDelivery.isSelectable)
    }
}
