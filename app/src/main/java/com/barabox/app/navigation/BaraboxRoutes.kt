package com.barabox.app.navigation

/**
 * Centralized navigation routes covering all 24 Barabox screens plus Splash.
 */
object BaraboxRoutes {
    // Entry
    const val SPLASH = "splash"

    // Group A — Authentication (Screens 01-03)
    const val LOGIN = "auth/login"
    const val REGISTER = "auth/register"
    const val FORGOT_PASSWORD = "auth/forgot_password"
    const val COMPLETE_PROFILE = "auth/complete_profile"

    // Group B — Customer Home & Discovery (Screens 04-10)
    const val HOME = "home"
    const val SPOT_DISCOVERY = "spots"
    const val SPOT_DETAIL = "spots/{spotId}"
    const val EQUIPMENT_CATALOG = "equipment"
    const val EQUIPMENT_DETAIL = "equipment/{equipmentId}"
    const val GEAR_SELECTION = "gear/selection"
    const val RENTAL_CONFIG = "gear/rental_config"
    const val RENTAL_ORDER_SUMMARY = "gear/order_summary"
    const val BUTCHER_CATALOG = "butcher"
    const val PACKAGES_CATALOG = "packages"
    const val PACKAGE_DETAIL = "packages/{packageId}"

    // Group C — Custom BBQ Builder (Screens 11-14)
    const val BUILDER_STEP_1 = "builder/step1"
    const val BUILDER_STEP_2 = "builder/step2"
    const val BUILDER_STEP_3 = "builder/step3"
    const val BUILDER_STEP_4 = "builder/step4"

    // Group D — Booking & Transaction (Screens 15-22)
    const val ADDRESS_PICKER = "checkout/address"
    const val ADDRESS_FORM = "addresses/form?addressId={addressId}"
    const val SCHEDULER = "checkout/schedule"
    const val PRICE_BREAKDOWN = "checkout/price"
    const val PAYMENT_METHOD = "checkout/payment/{orderNumber}"
    const val ORDER_CONFIRMATION = "checkout/confirmation/{orderNumber}"
    const val MY_ORDERS = "orders"
    const val ORDER_TRACKING = "orders/{orderNumber}"
    const val PROFILE = "profile"
    const val PROFILE_EDIT = "profile/edit"
    const val PROFILE_PAYMENT_HISTORY = "profile/payments"
    const val PROFILE_SAVED_SPOTS = "profile/saved_spots"
    const val PROFILE_FAVORITE_PACKAGES = "profile/favorite_packages"
    const val PROFILE_NOTIFICATIONS = "profile/notifications"
    const val PROFILE_PRIVACY_SECURITY = "profile/privacy_security"
    const val PROFILE_HELP_CENTER = "profile/help_center"
    const val PROFILE_FAQ = "profile/faq"
    const val PROFILE_CONTACT_US = "profile/contact_us"
    const val PROFILE_PRIVACY_POLICY = "profile/privacy_policy"
    const val PROFILE_TERMS = "profile/terms"

    // Separate Business Portals (Screens 23-24)
    const val PARTNER_DASHBOARD = "portal/partner"
    const val ADMIN_DASHBOARD = "portal/admin"

    fun spotDetail(spotId: String) = "spots/$spotId"
    fun equipmentDetail(equipmentId: String) = "equipment/$equipmentId"
    fun packageDetail(packageId: String) = "packages/$packageId"
    fun orderConfirmation(orderNumber: String) = "checkout/confirmation/$orderNumber"
    fun paymentMethod(orderNumber: String) = "checkout/payment/$orderNumber"
    fun orderTracking(orderNumber: String) = "orders/$orderNumber"
    fun addressForm(addressId: String? = null) =
        if (addressId.isNullOrBlank()) "addresses/form?addressId=" else "addresses/form?addressId=$addressId"

    val bottomNavRoutes = setOf(
        HOME,
        SPOT_DISCOVERY,
        EQUIPMENT_CATALOG,
        BUILDER_STEP_1,
        MY_ORDERS,
        PROFILE
    )
}
