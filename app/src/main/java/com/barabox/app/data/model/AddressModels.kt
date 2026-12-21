package com.barabox.app.data.model

enum class AddressLabel(val displayName: String) {
    HOME("Home"),
    KOS("Kos"),
    OFFICE("Office"),
    OTHER("Other")
}

data class UserAddress(
    val id: String,
    val label: AddressLabel = AddressLabel.HOME,
    val recipientName: String,
    val recipientPhone: String,
    val province: String,
    val city: String,
    val district: String,
    val subdistrict: String = "",
    val postalCode: String,
    val streetAddress: String,
    val locationDetails: String = "",
    val deliveryInstructions: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isDefault: Boolean = false
) {
    val hasPinnedCoordinates: Boolean
        get() = latitude != null && longitude != null

    fun formattedFullAddress(): String = buildList {
        if (streetAddress.isNotBlank()) add(streetAddress.trim())
        if (subdistrict.isNotBlank()) add(subdistrict.trim())
        if (district.isNotBlank()) add("Kec. ${district.trim()}")
        if (city.isNotBlank()) add(city.trim())
        if (province.isNotBlank()) add(province.trim())
        if (postalCode.isNotBlank()) add(postalCode.trim())
    }.joinToString(", ")
}

data class AddressFormErrors(
    val recipientName: String? = null,
    val recipientPhone: String? = null,
    val province: String? = null,
    val city: String? = null,
    val district: String? = null,
    val postalCode: String? = null,
    val streetAddress: String? = null
) {
    val hasErrors: Boolean
        get() = listOf(
            recipientName,
            recipientPhone,
            province,
            city,
            district,
            postalCode,
            streetAddress
        ).any { !it.isNullOrBlank() }
}

object AddressValidator {
    fun validate(address: UserAddress): AddressFormErrors {
        val phoneDigits = address.recipientPhone.filter { it.isDigit() }
        val postalDigits = address.postalCode.filter { it.isDigit() }

        return AddressFormErrors(
            recipientName = if (address.recipientName.trim().length < 2) {
                "Recipient name is required"
            } else null,
            recipientPhone = if (phoneDigits.length !in 9..15) {
                "Enter a valid phone number (9–15 digits)"
            } else null,
            province = if (address.province.isBlank()) "Province is required" else null,
            city = if (address.city.isBlank()) "City is required" else null,
            district = if (address.district.isBlank()) "District is required" else null,
            postalCode = if (postalDigits.length != 5) "Postal code must be 5 digits" else null,
            streetAddress = if (address.streetAddress.trim().length < 5) {
                "Enter a complete street address"
            } else null
        )
    }
}

sealed class AddressApiResult<out T> {
    data class Success<T>(val data: T, val fromBackend: Boolean) : AddressApiResult<T>()
    data class Error(val message: String, val isNetworkError: Boolean = false) : AddressApiResult<Nothing>()
}
