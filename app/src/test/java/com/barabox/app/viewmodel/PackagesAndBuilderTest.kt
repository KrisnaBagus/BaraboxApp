package com.barabox.app.viewmodel

import com.barabox.app.data.repository.BaraboxRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackagesAndBuilderTest {

    @Test
    fun readyMadePackage_doesNotDoubleChargeIncludedEquipment() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)

        // User previously added a grill (included in Backyard Chair BBQ) + cooler box (not included)
        vm.updateEquipmentQuantity("eq_grill_set", 1)
        vm.updateEquipmentQuantity("eq_cooler_box", 1)

        // Selecting Backyard Chair BBQ strips eq_grill_set so it is never charged twice
        vm.selectReadyMadePackage("pkg_backyard_chair")
        assertFalse(vm.cart.value.equipmentQuantities.containsKey("eq_grill_set"))
        assertEquals(1, vm.cart.value.equipmentQuantities["eq_cooler_box"])

        val summary = vm.computeGearRentalSummary(
            selectedQuantities = mapOf("eq_grill_set" to 1, "eq_cooler_box" to 1),
            durationDays = 1,
            selectedPackageId = "pkg_backyard_chair"
        )
        // Package (380k) + Cooler Box (20k) + Delivery (25k) + Service (10k) = 435k (grill NOT charged twice)
        assertEquals(380_000, summary.packageSubtotal)
        assertEquals(20_000, summary.rentalSubtotal)
        assertEquals(435_000, summary.grandTotal)
    }

    @Test
    fun packageAvailability_updatesDynamicallyFromActualEquipmentStock() {
        val repo = BaraboxRepository()
        val backyard = repo.getPackageById("pkg_backyard_chair")!!

        // Initial chairs = 24, Backyard requires 6 chairs -> max 4 sets available
        assertEquals(4, repo.getAvailablePackageCount(backyard))
        assertTrue(repo.isPackageAvailable(backyard))

        // Deplete grill stock (8 units) -> package immediately becomes unavailable
        assertTrue(repo.reserveEquipmentStock(mapOf("eq_grill_set" to 8)))
        assertEquals(0, repo.getAvailablePackageCount(backyard))
        assertFalse(repo.isPackageAvailable(backyard))
    }

    @Test
    fun customBuilder_calculatesEquipmentDurationPlusFoodAndBeveragesAndClampsStock() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)
        vm.clearSelectedPackage()

        // Clamp negative and excessive quantities strictly to 0..availableStock
        vm.updateEquipmentQuantity("eq_grill_set", -5)
        assertFalse(vm.cart.value.equipmentQuantities.containsKey("eq_grill_set"))

        vm.updateEquipmentQuantity("eq_grill_set", 999)
        assertEquals(8, vm.cart.value.equipmentQuantities["eq_grill_set"])

        // Set realistic custom order: 1x Grill (65k) + 1x Table (30k) for 2 days + 1x Bulgogi (68k) + 1x Lemon Tea (28k)
        vm.updateEquipmentQuantity("eq_grill_set", 1)
        vm.updateEquipmentQuantity("eq_folding_table", 1)
        vm.addFoodToCart("food_beef_bulgogi", 1)
        vm.addFoodToCart("bev_iced_lemon_tea", 1)

        val summary = vm.computeGearRentalSummary(durationDays = 2)
        // Equipment: (65k + 30k) * 2 = 190k; Food & Bev: 68k + 28k = 96k; Delivery 25k + Service 10k = 321k
        assertEquals(0, summary.packageSubtotal)
        assertEquals(190_000, summary.rentalSubtotal)
        assertEquals(96_000, summary.foodSubtotal)
        assertEquals(321_000, summary.grandTotal)
    }

    @Test
    fun confirmReadyMadePackageBooking_deductsIncludedEquipmentInventoryAtomically() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)

        val initialGrills = repo.getEquipmentById("eq_grill_set")!!.availableStock
        val initialChairs = repo.getEquipmentById("eq_folding_chair")!!.availableStock

        vm.selectReadyMadePackage("pkg_backyard_chair")
        val order = vm.confirmGearRentalBooking()

        assertNotNull(order)
        assertEquals("Backyard Chair BBQ", order!!.packageName)
        assertEquals(initialGrills - 1, repo.getEquipmentById("eq_grill_set")!!.availableStock)
        assertEquals(initialChairs - 6, repo.getEquipmentById("eq_folding_chair")!!.availableStock)
    }
}
