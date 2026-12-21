package com.barabox.app.viewmodel

import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.ProfileValidator
import com.barabox.app.data.model.TransactionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileFeatureTest {

    @Test
    fun profileInfoUpdateValidatesAndPersists() {
        val vm = BaraboxAppViewModel()
        vm.signInMock("Krisna Pratama", "krisna@barabox.id")

        val (badOk, badErrs) = vm.updateProfileInfo("K", "123")
        assertFalse(badOk)
        assertNotNull(badErrs.fullNameError)
        assertNotNull(badErrs.phoneError)

        val (ok, errs) = vm.updateProfileInfo("Krisna Aditama", "+62 813-9876-5432")
        assertTrue(ok)
        assertFalse(errs.hasErrors)
        assertEquals("Krisna Aditama", vm.userProfile.value.fullName)
        assertEquals("+62 813-9876-5432", vm.userProfile.value.phoneNumber)
        assertEquals("Krisna Aditama", vm.session.value.userName)
    }

    @Test
    fun secureEmailUpdateRequiresValidVerificationCode() {
        val vm = BaraboxAppViewModel()
        vm.signInMock("Krisna Pratama", "krisna@barabox.id")

        val (invalidEmailOk, _) = vm.requestEmailChange("not-an-email")
        assertFalse(invalidEmailOk)

        val (reqOk, _) = vm.requestEmailChange("krisna.new@barabox.id")
        assertTrue(reqOk)
        assertEquals("krisna.new@barabox.id", vm.userProfile.value.pendingEmail)
        assertEquals("krisna@barabox.id", vm.userProfile.value.email)

        val (wrongCodeOk, _) = vm.verifyEmailChange("000000")
        assertFalse(wrongCodeOk)
        assertEquals("krisna@barabox.id", vm.userProfile.value.email)

        val (rightCodeOk, _) = vm.verifyEmailChange("482916")
        assertTrue(rightCodeOk)
        assertEquals("krisna.new@barabox.id", vm.userProfile.value.email)
        assertNull(vm.userProfile.value.pendingEmail)
        assertTrue(vm.userProfile.value.emailVerified)
    }

    @Test
    fun passwordChangeEnforcesCurrentPasswordAndStrength() {
        val vm = BaraboxAppViewModel()

        val (wrongCurrentOk, wrongCurrentErrs) = vm.changePassword("wrongpass", "NewSecure123", "NewSecure123")
        assertFalse(wrongCurrentOk)
        assertNotNull(wrongCurrentErrs.currentPasswordError)

        val (mismatchOk, mismatchErrs) = vm.changePassword("barabox123", "NewSecure123", "Different123")
        assertFalse(mismatchOk)
        assertNotNull(mismatchErrs.confirmPasswordError)

        val (ok, errs) = vm.changePassword("barabox123", "NewSecure123", "NewSecure123")
        assertTrue(ok)
        assertFalse(errs.hasErrors)

        // Old password must no longer work
        val (reuseOldOk, _) = vm.changePassword("barabox123", "AnotherPass99", "AnotherPass99")
        assertFalse(reuseOldOk)
    }

    @Test
    fun profilePictureUploadValidatesMimeTypeAndFileSize() {
        val vm = BaraboxAppViewModel()

        val (badMimeOk, badMimeErr) = vm.updateProfilePicture("content://avatar/1", "application/pdf", 50_000L)
        assertFalse(badMimeOk)
        assertNotNull(badMimeErr)

        val (tooBigOk, tooBigErr) = vm.updateProfilePicture(
            "content://avatar/2",
            "image/jpeg",
            ProfileValidator.MAX_AVATAR_SIZE_BYTES + 1024L
        )
        assertFalse(tooBigOk)
        assertNotNull(tooBigErr)

        val (ok, err) = vm.updateProfilePicture("content://avatar/valid.png", "image/png", 250_000L)
        assertTrue(ok)
        assertNull(err)
        assertEquals("content://avatar/valid.png", vm.userProfile.value.avatarUri)
    }

    @Test
    fun paymentHistoryIsStrictlyScopedToAuthenticatedUser() {
        val vm = BaraboxAppViewModel()
        val myUserId = vm.session.value.userId

        val foreignOrder = OrderSummary(
            orderNumber = "BBX-OTHER-USER",
            userId = "user_someone_else",
            packageName = "Private Party Pack",
            locationName = "Malang",
            orderDate = "2026-12-06",
            deliverySchedule = "2026-12-06, 09:00 - 11:00",
            pickupSchedule = "2026-12-06, 19:00 - 21:00",
            participantCount = 6,
            totalBaraboxPayment = 400_000,
            estimatedVenueCost = 0,
            paymentMethod = PaymentMethod.QRIS,
            paymentStatus = OrderPaymentStatus.DP_PAID,
            currentStatus = OrderStatusStep.DP_PAID
        )
        vm.repository.addOrder(foreignOrder)
        vm.repository.applyVerifiedPaymentWebhook(
            orderNumber = "BBX-OTHER-USER",
            stage = PaymentStage.DP,
            reference = "TX-FOREIGN-1",
            method = PaymentMethod.QRIS,
            newTxStatus = TransactionStatus.PAID,
            idempotencyKey = "idem-foreign-1",
            paidAt = "2026-12-06 10:00"
        )

        val myHistory = vm.getUserPaymentHistory()
        assertTrue(myHistory.none { it.orderNumber == "BBX-OTHER-USER" })
        assertTrue(vm.repository.getOrdersForUser(myUserId).none { it.orderNumber == "BBX-OTHER-USER" })
    }

    @Test
    fun favoritesNotificationsAndAddressesWorkAndLogoutClearsSession() {
        val vm = BaraboxAppViewModel()
        vm.signInMock("Krisna Pratama", "krisna@barabox.id")

        // Addresses start empty for a new account and persist when added
        assertTrue(vm.addresses.value.isEmpty())

        // Saved BBQ Spots & Favorite BBQ Packages
        vm.toggleFavoriteSpot("spot_coban_talun")
        assertTrue("spot_coban_talun" in vm.favoriteSpotIds.value)
        vm.toggleFavoriteSpot("spot_coban_talun")
        assertFalse("spot_coban_talun" in vm.favoriteSpotIds.value)

        val firstPkgId = vm.packages.value.first().id
        vm.toggleFavoritePackage(firstPkgId)
        assertTrue(firstPkgId in vm.favoritePackageIds.value)

        // Notification preferences
        vm.updateNotificationPreferences { it.copy(promoUpdates = true, pickupReminders = false) }
        assertTrue(vm.notificationPreferences.value.promoUpdates)
        assertFalse(vm.notificationPreferences.value.pickupReminders)

        // Logout clears session & sensitive profile fields
        vm.signOut()
        assertFalse(vm.session.value.isLoggedIn)
        assertNull(vm.session.value.authToken)
        assertEquals("Guest", vm.userProfile.value.fullName)
        assertEquals("", vm.userProfile.value.email)
        assertEquals(0, vm.cart.value.totalItemCount)
    }
}
