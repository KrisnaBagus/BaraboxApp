package com.barabox.app.data.model

data class UserProfile(
    val userId: String = "user_local",
    val fullName: String = "",
    val email: String = "",
    val pendingEmail: String? = null,
    val emailVerified: Boolean = true,
    val phoneNumber: String = "",
    val avatarUri: String? = null,
    val membershipDate: String = "Member since Dec 2026",
    val activeCity: String = "Malang & Batu"
) {
    val isProfileComplete: Boolean
        get() = fullName.trim().length >= 2 && phoneNumber.filter { it.isDigit() }.length >= 9
}

data class NotificationPreferences(
    val orderStatusAlerts: Boolean = true,
    val deliveryArrivalAlerts: Boolean = true,
    val paymentReminders: Boolean = true,
    val pickupReminders: Boolean = true,
    val promoUpdates: Boolean = false
)

data class SecurityPreferences(
    val twoStepEmailVerification: Boolean = true,
    val loginActivityAlerts: Boolean = true,
    val maskPhoneForDrivers: Boolean = false
)

data class PaymentHistoryEntry(
    val orderNumber: String,
    val packageOrTitle: String,
    val transactionReference: String,
    val stage: PaymentStage,
    val method: PaymentMethod,
    val amount: Int,
    val status: TransactionStatus,
    val paidAt: String,
    val receiptNumber: String?
)

sealed class ProfileApiResult<out T> {
    data class Success<T>(val data: T) : ProfileApiResult<T>()
    data class Error(val message: String, val httpCode: Int? = null) : ProfileApiResult<Nothing>()
}

data class ProfileValidationErrors(
    val fullNameError: String? = null,
    val phoneError: String? = null,
    val emailError: String? = null,
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val avatarError: String? = null
) {
    val hasErrors: Boolean
        get() = listOf(
            fullNameError,
            phoneError,
            emailError,
            currentPasswordError,
            newPasswordError,
            confirmPasswordError,
            avatarError
        ).any { it != null }
}

object ProfileValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val ALLOWED_IMAGE_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    const val MAX_AVATAR_SIZE_BYTES = 2 * 1024 * 1024L // 2 MB

    fun validateBasicInfo(fullName: String, phoneNumber: String): ProfileValidationErrors {
        val cleanName = fullName.trim()
        val digits = phoneNumber.filter { it.isDigit() }
        return ProfileValidationErrors(
            fullNameError = when {
                cleanName.isBlank() -> "Full name is required."
                cleanName.length < 2 -> "Full name must be at least 2 characters."
                else -> null
            },
            phoneError = when {
                digits.isBlank() -> "Phone number is required."
                digits.length < 9 || digits.length > 15 -> "Enter a valid phone number (9–15 digits)."
                else -> null
            }
        )
    }

    fun validateEmail(email: String): String? {
        val clean = email.trim()
        return when {
            clean.isBlank() -> "Email address is required."
            !EMAIL_REGEX.matches(clean) -> "Enter a valid email address."
            else -> null
        }
    }

    fun validatePasswordChange(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): ProfileValidationErrors {
        return ProfileValidationErrors(
            currentPasswordError = if (currentPassword.isBlank()) "Current password is required." else null,
            newPasswordError = when {
                newPassword.length < 8 -> "New password must be at least 8 characters."
                newPassword == currentPassword -> "New password must differ from current password."
                else -> null
            },
            confirmPasswordError = if (confirmPassword != newPassword) "Passwords do not match." else null
        )
    }

    fun validateAvatarUpload(uri: String?, mimeType: String?, sizeBytes: Long?): String? {
        if (uri.isNullOrBlank()) return "Please select an image."
        if (!mimeType.isNullOrBlank() && mimeType.lowercase() !in ALLOWED_IMAGE_MIME_TYPES) {
            return "Profile photo must be JPG, PNG, or WEBP."
        }
        if (sizeBytes != null && sizeBytes > MAX_AVATAR_SIZE_BYTES) {
            return "Profile photo must be 2 MB or smaller."
        }
        return null
    }
}
