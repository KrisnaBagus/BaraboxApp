package com.barabox.app.data.model

enum class EquipmentCondition(val label: String) {
    GOOD("Good / Clean"),
    NEEDS_CLEANING("Needs Cleaning"),
    DAMAGED("Damaged (Needs Repair)"),
    MISSING("Missing")
}

enum class ReturnInspectionStatus(val label: String) {
    PENDING_COLLECTION("Pending Collection"),
    COLLECTED("Equipment Collected"),
    IN_INSPECTION("Inspection In Progress"),
    COMPLETED("Inspection Completed")
}

data class ReturnedEquipmentItem(
    val equipmentId: String,
    val equipmentName: String,
    val expectedQuantity: Int,
    val returnedUsableQuantity: Int,
    val damagedQuantity: Int = 0,
    val missingQuantity: Int = 0,
    val condition: EquipmentCondition = EquipmentCondition.GOOD,
    val itemNotes: String = ""
) {
    val isQuantityAccountingValid: Boolean
        get() = expectedQuantity > 0 &&
            returnedUsableQuantity >= 0 &&
            damagedQuantity >= 0 &&
            missingQuantity >= 0 &&
            (returnedUsableQuantity + damagedQuantity + missingQuantity) == expectedQuantity

    val hasIssue: Boolean
        get() = damagedQuantity > 0 || missingQuantity > 0
}

data class EquipmentReturnRecord(
    val orderNumber: String,
    val customerName: String,
    val pickupAddress: String,
    val pickupDate: String,
    val pickupTime: String,
    val pickupInstructions: String = "",
    val inspectionStatus: ReturnInspectionStatus = ReturnInspectionStatus.PENDING_COLLECTION,
    val items: List<ReturnedEquipmentItem> = emptyList(),
    val inspectionNotes: String = "",
    val inspectedAt: String? = null,
    val staffResponsible: String? = null,
    val inventoryRestored: Boolean = false,
    val issuesHandled: Boolean = true
) {
    val totalMissing: Int get() = items.sumOf { it.missingQuantity }
    val totalDamaged: Int get() = items.sumOf { it.damagedQuantity }
    val totalUsableReturned: Int get() = items.sumOf { it.returnedUsableQuantity }
    val hasIssues: Boolean get() = totalMissing > 0 || totalDamaged > 0
}
