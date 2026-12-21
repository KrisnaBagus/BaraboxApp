package com.barabox.app.data.local

import com.barabox.app.data.model.BbqPackage
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.ButcherFoodItem
import com.barabox.app.data.model.EquipmentCategory
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.data.model.FoodCategory
import com.barabox.app.data.model.FuelPolicy
import com.barabox.app.data.model.OrderLineItemSnapshot
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.SeatingStyle

object BaraboxMockData {

    val readyMadePackages = listOf(
        BbqPackage(
            id = "pkg_backyard_chair",
            name = "Backyard Chair BBQ",
            capacityPeople = 6,
            seatingStyle = SeatingStyle.CHAIR,
            summaryHighlight = "6 people • Chairs & table • Grill + Butcher pack",
            description = "Complete outdoor chair-seating BBQ package for families or groups of 6. Includes Barabox portable grill, folding chairs, dining table, and marinated butcher cuts.",
            price = 380_000,
            includedEquipment = listOf(
                "1x Portable Charcoal & Gas Grill Set",
                "6x Folding Outdoor Chairs + Dining Table",
                "1x Warm Outdoor String & Camp Light",
                "Tongs, brush, grill mat, and heat gloves"
            ),
            includedButcherItems = listOf(
                "2x Marinated Beef Slice Bulgogi 500g (Malang Meat Shop)",
                "2x Bratwurst, Bakso & Enoki Pack (Harmoni Frozen & Seasoning)",
                "1x Coconut Briquette + Fire Starter (Nareswari Briquette)",
                "6x Iced Lemon Tea Outdoor Pack"
            ),
            includedEquipmentQuantities = mapOf(
                "eq_grill_set" to 1,
                "eq_folding_chair" to 6,
                "eq_string_light" to 1
            ),
            imageUrl = "https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=900&q=80"
        ),
        BbqPackage(
            id = "pkg_lesehan_chill",
            name = "Lesehan Chill BBQ",
            capacityPeople = 4,
            seatingStyle = SeatingStyle.LESEHAN,
            summaryHighlight = "4 people • Picnic mat & low table • Grill + Butcher pack",
            description = "Relaxed picnic-style BBQ setup for 4 people. Perfect for pine forests, parks, or villa lawns with waterproof mat, low table, grill set, and curated butcher meats.",
            price = 240_000,
            includedEquipment = listOf(
                "1x Portable Charcoal & Gas Grill Set",
                "2x Waterproof Picnic Mat + Low Table",
                "1x Warm Outdoor String & Camp Light",
                "Tongs, skewers, and fire safety tray"
            ),
            includedButcherItems = listOf(
                "1x Marinated Beef Slice Bulgogi 500g (Malang Meat Shop)",
                "1x Bratwurst, Bakso & Enoki Pack (Harmoni Frozen & Seasoning)",
                "1x Coconut Briquette + Fire Starter (Nareswari Briquette)",
                "4x Iced Lemon Tea Outdoor Pack"
            ),
            includedEquipmentQuantities = mapOf(
                "eq_grill_set" to 1,
                "eq_picnic_mat" to 2,
                "eq_string_light" to 1
            ),
            imageUrl = "https://images.unsplash.com/photo-1529193591184-b1d58069ecdd?auto=format&fit=crop&w=900&q=80"
        )
    )

    val bbqSpots = listOf(
        // Outdoor BBQ Spots (Batu & Malang)
        BbqSpot(
            id = "spot_coban_talun",
            name = "Coban Talun Pine Camp",
            area = "Bumiaji, Batu",
            category = "Waterfalls",
            rating = 4.8,
            reviewCount = 156,
            distanceKm = 12.6,
            operatingHours = "07:00 - 18:00 WIB",
            description = "Lush highland waterfall and pine forest camping valley in Bumiaji, Batu ideal for group BBQ picnics under cool mountain air.",
            estimatedEntranceFee = 25_000,
            estimatedParkingFee = 5_000,
            estimatedBbqAreaFee = 35_000,
            fuelPolicy = FuelPolicy.BOTH,
            recommendedSeating = SeatingStyle.COMBINATION,
            facilities = listOf("Waterfall", "Pine Shade", "Parking"),
            imageUrl = "https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?auto=format&fit=crop&w=900&q=80",
            latitude = -7.8048,
            longitude = 112.5173,
            isVilla = false,
            bbqPermissionStatus = "BBQ Allowed (Charcoal & Gas)",
            permissionNote = "Entrance, parking, and BBQ clearing fees are paid directly at the Coban Talun gate."
        ),
        BbqSpot(
            id = "spot_coban_rondo",
            name = "Coban Rondo Pine Forest",
            area = "Pujon, Batu",
            category = "Waterfalls",
            rating = 4.8,
            reviewCount = 185,
            distanceKm = 11.4,
            operatingHours = "07:30 - 17:30 WIB",
            description = "Classic pine forest BBQ clearing near Coban Rondo waterfall with spacious shady picnic lawns and easy vehicle access.",
            estimatedEntranceFee = 30_000,
            estimatedParkingFee = 5_000,
            estimatedBbqAreaFee = 35_000,
            fuelPolicy = FuelPolicy.BOTH,
            recommendedSeating = SeatingStyle.LESEHAN,
            facilities = listOf("Waterfall", "Toilet", "Parking"),
            imageUrl = "https://images.unsplash.com/photo-1478131143081-80f7f84ca84d?auto=format&fit=crop&w=900&q=80",
            latitude = -7.8849,
            longitude = 112.4773,
            isVilla = false,
            bbqPermissionStatus = "BBQ Allowed (Charcoal & Gas)",
            permissionNote = "Keep charcoal inside the portable grill tray and dispose of cooled ash at designated bins."
        ),
        BbqSpot(
            id = "spot_coban_rais",
            name = "Coban Rais Highland Camp",
            area = "Oro-Oro Ombo, Batu",
            category = "Hill & Forest",
            rating = 4.8,
            reviewCount = 142,
            distanceKm = 8.4,
            operatingHours = "07:30 - 18:00 WIB",
            description = "Cool highland pine clearing in Oro-Oro Ombo with wide flat grilling zones, fresh breeze, and scenic hillside views.",
            estimatedEntranceFee = 15_000,
            estimatedParkingFee = 5_000,
            estimatedBbqAreaFee = 35_000,
            fuelPolicy = FuelPolicy.BOTH,
            recommendedSeating = SeatingStyle.LESEHAN,
            facilities = listOf("Pine Shade", "Toilet", "Parking"),
            imageUrl = "https://images.unsplash.com/photo-1510312305653-8ed496efae75?auto=format&fit=crop&w=900&q=80",
            latitude = -7.9114,
            longitude = 112.5236,
            isVilla = false,
            bbqPermissionStatus = "BBQ Allowed (Charcoal & Gas)",
            permissionNote = "Venue entrance and camping zone fees are paid directly to Coban Rais management."
        ),
        BbqSpot(
            id = "spot_bedengan_camp",
            name = "Bumi Perkemahan Bedengan",
            area = "Dau, Malang",
            category = "Hill & Forest",
            rating = 4.9,
            reviewCount = 210,
            distanceKm = 8.2,
            operatingHours = "06:30 - 20:00 WIB",
            description = "Scenic pine forest riverside camping ground in Dau, Malang with clear mountain stream and tranquil natural atmosphere.",
            estimatedEntranceFee = 20_000,
            estimatedParkingFee = 5_000,
            estimatedBbqAreaFee = 30_000,
            fuelPolicy = FuelPolicy.BOTH,
            recommendedSeating = SeatingStyle.LESEHAN,
            facilities = listOf("River", "Parking", "Campfire"),
            imageUrl = "https://images.unsplash.com/photo-1523987355523-c7b5b0dd90a7?auto=format&fit=crop&w=900&q=80",
            latitude = -7.9388,
            longitude = 112.5317,
            isVilla = false,
            bbqPermissionStatus = "BBQ Allowed (Charcoal & Gas)",
            permissionNote = "Pay entrance and riverside camping zone ticket directly to Bedengan Perhutani counter."
        ),
        BbqSpot(
            id = "spot_paralayang_view",
            name = "Paralayang Gunung Banyak View",
            area = "Songgokerto, Batu",
            category = "Hill & Forest",
            rating = 4.9,
            reviewCount = 194,
            distanceKm = 7.4,
            operatingHours = "08:00 - 21:00 WIB",
            description = "Elevated hillside viewpoint overlooking Batu city lights at twilight with cool highland breeze and panoramic deck.",
            estimatedEntranceFee = 25_000,
            estimatedParkingFee = 5_000,
            estimatedBbqAreaFee = 40_000,
            fuelPolicy = FuelPolicy.PORTABLE_GAS,
            recommendedSeating = SeatingStyle.CHAIR,
            facilities = listOf("City View", "Toilet", "Parking"),
            imageUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=900&q=80",
            latitude = -7.8617,
            longitude = 112.4952,
            isVilla = false,
            bbqPermissionStatus = "Portable Gas Only (No Open Charcoal)",
            permissionNote = "Due to high mountain winds and pine fire safety, only portable gas grills are permitted here."
        ),
        // BBQ-Friendly Villas (Batu & Malang)
        BbqSpot(
            id = "villa_kusuma_pinus",
            name = "Villa Kusuma Pinus Area",
            area = "Ngaglik, Batu",
            category = "Villa",
            rating = 4.9,
            reviewCount = 118,
            distanceKm = 4.2,
            operatingHours = "Check-in 14:00 - 22:00 WIB",
            description = "Private highland villa in Ngaglik, Batu with spacious pine-framed outdoor garden lawn built for family BBQ nights.",
            estimatedEntranceFee = 0,
            estimatedParkingFee = 0,
            estimatedBbqAreaFee = 0,
            fuelPolicy = FuelPolicy.BOTH,
            recommendedSeating = SeatingStyle.CHAIR,
            facilities = listOf("Outdoor Garden", "WiFi", "Private Parking"),
            imageUrl = "https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=900&q=80",
            latitude = -7.8806,
            longitude = 112.5152,
            isVilla = true,
            bbqPermissionStatus = "BBQ Allowed (Outdoor Garden)",
            permissionNote = "BaraBox delivers directly to the villa gate. Confirm BBQ setup time with your villa caretaker before handover."
        ),
        BbqSpot(
            id = "villa_panderman_hill",
            name = "Villa Panderman Hill Private",
            area = "Oro-Oro Ombo, Batu",
            category = "Villa",
            rating = 4.9,
            reviewCount = 96,
            distanceKm = 5.6,
            operatingHours = "Check-in 14:00 - 22:00 WIB",
            description = "Modern Batu hillside villa with private poolside deck and rooftop terrace overlooking Mount Panderman.",
            estimatedEntranceFee = 0,
            estimatedParkingFee = 0,
            estimatedBbqAreaFee = 0,
            fuelPolicy = FuelPolicy.BOTH,
            recommendedSeating = SeatingStyle.CHAIR,
            facilities = listOf("Poolside", "Rooftop", "Private Parking"),
            imageUrl = "https://images.unsplash.com/photo-1613490493576-7fde63acd811?auto=format&fit=crop&w=900&q=80",
            latitude = -7.8935,
            longitude = 112.5298,
            isVilla = true,
            bbqPermissionStatus = "BBQ Allowed (Poolside / Rooftop - Grill Mat Required)",
            permissionNote = "BaraBox includes a fire-resistant grill mat for poolside/rooftop stone decks. Confirm host quiet hours (22:00 WIB)."
        ),
        BbqSpot(
            id = "villa_dau_highland",
            name = "Villa Dau Highland Tidar",
            area = "Dau, Malang",
            category = "Villa",
            rating = 4.8,
            reviewCount = 84,
            distanceKm = 6.1,
            operatingHours = "Check-in 14:00 - 22:00 WIB",
            description = "Cozy family villa in Dau, Malang featuring a wide green backyard lawn ideal for chair or lesehan BBQ gatherings.",
            estimatedEntranceFee = 0,
            estimatedParkingFee = 0,
            estimatedBbqAreaFee = 0,
            fuelPolicy = FuelPolicy.BOTH,
            recommendedSeating = SeatingStyle.COMBINATION,
            facilities = listOf("Backyard Lawn", "Kitchen", "Private Parking"),
            imageUrl = "https://images.unsplash.com/photo-1580587771525-78b9dba3b914?auto=format&fit=crop&w=900&q=80",
            latitude = -7.9562,
            longitude = 112.5835,
            isVilla = true,
            bbqPermissionStatus = "BBQ Allowed (Backyard Lawn)",
            permissionNote = "Direct delivery to your villa backyard. Please coordinate gate access with the villa host prior to delivery."
        )
    )

    val equipmentCatalog = listOf(
        EquipmentItem(
            id = "eq_grill_set",
            name = "Portable Charcoal & Gas Grill Set",
            category = EquipmentCategory.GRILL,
            description = "Heavy-duty dual-fuel outdoor grill with stainless grate, heat shield, and carrying case.",
            capacityLabel = "Capacity 4-6 people",
            pricePerSession = 65_000,
            unitLabel = "session",
            availableStock = 8,
            totalStock = 12,
            condition = "Sanitized & Inspected (Grade A)",
            includedAccessories = listOf("Stainless Grill Grate", "Food Tongs", "Silicone Basting Brush", "Heat-Resistant Gloves"),
            imageUrl = "https://images.unsplash.com/photo-1558030006-450675393462?auto=format&fit=crop&w=800&q=80"
        ),
        EquipmentItem(
            id = "eq_folding_chair",
            name = "Folding Outdoor Chair + Side Table",
            category = EquipmentCategory.CHAIRS,
            description = "Ergonomic canvas folding chair paired with a compact aluminum side table.",
            capacityLabel = "1 person / set",
            pricePerSession = 20_000,
            unitLabel = "set",
            availableStock = 24,
            totalStock = 30,
            condition = "Clean & Sturdy (Grade A)",
            includedAccessories = listOf("1x Folding Chair", "1x Compact Side Table", "Carry Bag"),
            imageUrl = "https://images.unsplash.com/photo-1504851149312-7a075b496cc7?auto=format&fit=crop&w=800&q=80"
        ),
        EquipmentItem(
            id = "eq_picnic_mat",
            name = "Waterproof Picnic Mat + Low Table",
            category = EquipmentCategory.MATS,
            description = "Extra-thick waterproof woven mat with foldable wooden low table for comfortable lesehan grilling.",
            capacityLabel = "2-4 people / set",
            pricePerSession = 25_000,
            unitLabel = "set",
            availableStock = 18,
            totalStock = 20,
            condition = "Freshly Washed (Grade A)",
            includedAccessories = listOf("200x200cm Waterproof Mat", "Foldable Low Table", "4x Ground Pegs"),
            imageUrl = "https://images.unsplash.com/photo-1526491109672-74740652b963?auto=format&fit=crop&w=800&q=80"
        ),
        EquipmentItem(
            id = "eq_string_light",
            name = "Warm Outdoor String & Camp Light",
            category = EquipmentCategory.LIGHTING,
            description = "Rechargeable warm-amber LED string lights and camp lantern for cozy twilight BBQs.",
            capacityLabel = "5m string + lantern",
            pricePerSession = 15_000,
            unitLabel = "set",
            availableStock = 15,
            totalStock = 18,
            condition = "Fully Charged (Grade A)",
            includedAccessories = listOf("5m Warm LED String", "Camp Lantern", "USB Power Bank"),
            imageUrl = "https://images.unsplash.com/photo-1478131143081-80f7f84ca84d?auto=format&fit=crop&w=800&q=80"
        ),
        EquipmentItem(
            id = "eq_cooler_box",
            name = "Cooler Box + Ice Pack",
            category = EquipmentCategory.ADDITIONAL,
            description = "24L insulated cooler box with reusable ice packs to keep butcher cuts chilled outdoors.",
            capacityLabel = "24L capacity",
            pricePerSession = 20_000,
            unitLabel = "set",
            availableStock = 10,
            totalStock = 12,
            condition = "Food-Grade Sanitized",
            includedAccessories = listOf("24L Cooler Box", "4x Frozen Gel Ice Packs"),
            imageUrl = "https://images.unsplash.com/photo-1537905569824-f89f14cceb68?auto=format&fit=crop&w=800&q=80"
        ),
        EquipmentItem(
            id = "eq_utensils_kit",
            name = "Stainless BBQ Utensils & Skewer Kit",
            category = EquipmentCategory.UTENSILS,
            description = "Complete heavy-duty stainless tongs, spatula, basting brush, skewers, and heat-resistant gloves.",
            capacityLabel = "1 full kit",
            pricePerSession = 15_000,
            unitLabel = "set",
            availableStock = 16,
            totalStock = 20,
            condition = "Food-Grade Sanitized",
            includedAccessories = listOf("2x Long Tongs", "Basting Brush", "12x Skewers", "Heat Gloves"),
            imageUrl = "https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=800&q=80"
        ),
        EquipmentItem(
            id = "eq_folding_table",
            name = "Foldable Aluminum Camp Dining Table",
            category = EquipmentCategory.TABLES,
            description = "Lightweight roll-top aluminum outdoor table seating up to 6 people comfortably.",
            capacityLabel = "Up to 6 people",
            pricePerSession = 30_000,
            unitLabel = "unit",
            availableStock = 12,
            totalStock = 15,
            condition = "Clean & Sturdy (Grade A)",
            includedAccessories = listOf("120x60cm Roll-Top Table", "Carry Bag"),
            imageUrl = "https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?auto=format&fit=crop&w=800&q=80"
        )
    )

    val butcherCatalog = listOf(
        ButcherFoodItem(
            id = "food_beef_bulgogi",
            name = "Marinated Beef Slice Bulgogi 500g",
            partnerId = "partner_malang_meat",
            partnerName = "Malang Meat Shop",
            category = FoodCategory.MEAT_SLICES,
            description = "US shortplate beef slices marinated in savory-sweet Korean bulgogi glaze with toasted sesame.",
            weightOrServing = "500g • 2-3 servings",
            price = 68_000,
            availableStock = 25
        ),
        ButcherFoodItem(
            id = "food_sausage_briquette",
            name = "Sausage & Briquette Pack",
            partnerId = "partner_harmoni",
            partnerName = "Harmoni Frozen & Seasoning",
            category = FoodCategory.SAUSAGES_MEATBALLS,
            description = "Smoked beef sausages paired with quick-light coconut charcoal briquettes for hassle-free grilling.",
            weightOrServing = "500g sausage + 1kg briquette",
            price = 55_000,
            availableStock = 28
        ),
        ButcherFoodItem(
            id = "food_bratwurst_pack",
            name = "Bratwurst, Bakso & Enoki Pack",
            partnerId = "partner_harmoni",
            partnerName = "Harmoni Frozen & Seasoning",
            category = FoodCategory.SAUSAGES_MEATBALLS,
            description = "Grill-ready smoked beef bratwurst, artisan beef meatballs, fresh enoki mushrooms, and BBQ glaze.",
            weightOrServing = "650g combo pack",
            price = 49_000,
            availableStock = 30
        ),
        ButcherFoodItem(
            id = "food_briquette",
            name = "Coconut Briquette + Fire Starter",
            partnerId = "partner_nareswari",
            partnerName = "Nareswari Briquette",
            category = FoodCategory.BRIQUETTES,
            description = "Low-smoke high-heat coconut shell charcoal briquettes with quick-ignite fire starter cubes.",
            weightOrServing = "1.5kg • 3h burn time",
            price = 22_000,
            availableStock = 40
        ),
        ButcherFoodItem(
            id = "bev_iced_lemon_tea",
            name = "Cold-Brew Lemon Tea Outdoor Jug (1.5L)",
            partnerId = "partner_harmoni",
            partnerName = "Harmoni Frozen & Seasoning",
            category = FoodCategory.BEVERAGES,
            description = "Refreshing chilled lemon tea in insulated bottle, serves 4–6 guests.",
            weightOrServing = "1.5L • 4-6 servings",
            price = 28_000,
            availableStock = 20
        ),
        ButcherFoodItem(
            id = "bev_mineral_pack",
            name = "Highland Mineral Water 6-Pack",
            partnerId = "partner_harmoni",
            partnerName = "Harmoni Frozen & Seasoning",
            category = FoodCategory.BEVERAGES,
            description = "6x 600ml chilled mountain spring water bottles for outdoor grilling.",
            weightOrServing = "6x 600ml",
            price = 18_000,
            availableStock = 35
        )
    )

    val sampleOrders = listOf(
        OrderSummary(
            orderNumber = "BBX-20261205-014",
            userId = "user_local",
            packageName = "Backyard Chair BBQ",
            packageId = "pkg_backyard_chair",
            locationName = "Villa Kusuma Pinus Area, Ngaglik, Batu",
            pickupAddress = "Villa Kusuma Pinus Area, Ngaglik, Batu",
            orderDate = "5 Dec 2026",
            rentalStartDate = "Sat, 12 Dec 2026",
            rentalDurationDays = 1,
            deliverySchedule = "Sat, 12 Dec 2026, 09:00 - 11:00",
            pickupSchedule = "Sat, 12 Dec 2026, 19:00 - 21:00",
            participantCount = 6,
            totalBaraboxPayment = 415_000,
            estimatedVenueCost = 0,
            paymentMethod = PaymentMethod.QRIS,
            paymentStatus = OrderPaymentStatus.DP_PAID,
            currentStatus = OrderStatusStep.ON_DELIVERY,
            items = listOf(
                OrderLineItemSnapshot("pkg_backyard_chair", "Backyard Chair BBQ (6 People)", 1, 380_000, isPackage = true)
            )
        ),
        OrderSummary(
            orderNumber = "BBX-20261122-008",
            userId = "user_local",
            packageName = "Lesehan Chill BBQ",
            packageId = "pkg_lesehan_chill",
            locationName = "Coban Rais Highland Camp, Oro-Oro Ombo, Batu",
            pickupAddress = "Coban Rais Highland Camp, Oro-Oro Ombo, Batu",
            orderDate = "22 Nov 2026",
            rentalStartDate = "Sun, 22 Nov 2026",
            rentalDurationDays = 1,
            deliverySchedule = "Sun, 22 Nov 2026, 09:00 - 11:00",
            pickupSchedule = "Sun, 22 Nov 2026, 17:00 - 19:00",
            participantCount = 4,
            totalBaraboxPayment = 275_000,
            estimatedVenueCost = 55_000,
            paymentMethod = PaymentMethod.EWALLET,
            paymentStatus = OrderPaymentStatus.FULLY_PAID,
            currentStatus = OrderStatusStep.COMPLETED,
            items = listOf(
                OrderLineItemSnapshot("pkg_lesehan_chill", "Lesehan Chill BBQ (4 People)", 1, 240_000, isPackage = true)
            )
        )
    )
}
