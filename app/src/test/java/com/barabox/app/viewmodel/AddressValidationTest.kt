package com.barabox.app.viewmodel

import com.barabox.app.data.model.AddressLabel
import com.barabox.app.data.model.AddressValidator
import com.barabox.app.data.model.UserAddress
import com.barabox.app.data.repository.BaraboxRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressValidationTest {

    @Test
    fun validator_rejectsMissingFieldsAndInvalidPostalCode() {
        val invalid = UserAddress(
            id = "",
            recipientName = "A",
            recipientPhone = "123",
            province = "",
            city = "",
            district = "",
            postalCode = "653",
            streetAddress = "Jl"
        )
        val errors = AddressValidator.validate(invalid)
        assertTrue(errors.hasErrors)
        assertTrue(errors.recipientName != null)
        assertTrue(errors.recipientPhone != null)
        assertTrue(errors.province != null)
        assertTrue(errors.city != null)
        assertTrue(errors.district != null)
        assertTrue(errors.postalCode != null)
        assertTrue(errors.streetAddress != null)
    }

    @Test
    fun addEditDeleteAndDefaultAddress_maintainsSingleDefaultAndNullCoordinatesWhenUnpinned() {
        val repo = BaraboxRepository()
        val vm = BaraboxAppViewModel(repo)

        val newAddr = UserAddress(
            id = "addr_office_test",
            label = AddressLabel.OFFICE,
            recipientName = "Andi Wijaya",
            recipientPhone = "081299887766",
            province = "East Java",
            city = "Kota Malang",
            district = "Klojen",
            subdistrict = "Kauman",
            postalCode = "65119",
            streetAddress = "Jl. Basuki Rahmat No. 45",
            latitude = null,
            longitude = null,
            isDefault = true
        )

        var savedCallbackFired = false
        vm.saveUserAddress(newAddr, isEdit = false, onSaved = { savedCallbackFired = true })
        assertTrue(savedCallbackFired)

        val saved = repo.getAddressById("addr_office_test")!!
        assertTrue(saved.isDefault)
        // Coordinates must remain null when user did not pin on map (never fabricated)
        assertNull(saved.latitude)
        assertNull(saved.longitude)
        assertFalse(saved.hasPinnedCoordinates)
        // Only one default address exists
        assertEquals(1, vm.addresses.value.count { it.isDefault })

        // Edit with explicit map pin coordinates
        val edited = saved.copy(latitude = -7.9778, longitude = 112.6338, streetAddress = "Jl. Basuki Rahmat No. 45B")
        vm.saveUserAddress(edited, isEdit = true)
        val afterEdit = repo.getAddressById("addr_office_test")!!
        assertEquals(-7.9778, afterEdit.latitude!!, 0.0001)
        assertEquals(112.6338, afterEdit.longitude!!, 0.0001)
        assertTrue(afterEdit.hasPinnedCoordinates)

        // Checkout delivery & pickup sync
        vm.selectAddressForCheckout(afterEdit)
        assertEquals(afterEdit.formattedFullAddress(), vm.rentalConfig.value.deliveryAddress)
        assertEquals(afterEdit.formattedFullAddress(), vm.rentalConfig.value.pickupAddress)

        // Add a second non-default address, then delete default -> remaining address is promoted to default
        vm.saveUserAddress(
            afterEdit.copy(id = "addr_home_backup", label = AddressLabel.HOME, isDefault = false),
            isEdit = false
        )
        vm.deleteUserAddress("addr_office_test")
        assertNull(repo.getAddressById("addr_office_test"))
        assertEquals(1, vm.addresses.value.count { it.isDefault })
    }
}
