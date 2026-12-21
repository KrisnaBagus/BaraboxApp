package com.barabox.app.viewmodel

import com.barabox.app.data.model.EquipmentCondition
import com.barabox.app.data.model.OrderPaymentStatus
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.data.model.PaymentMethod
import com.barabox.app.data.model.ReturnInspectionStatus
import com.barabox.app.data.model.ReturnedEquipmentItem
import com.barabox.app.data.repository.BaraboxRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EquipmentReturnTest {

    private fun createOrderInStatus(
        orderNumber: String,
        status: OrderStatusStep
    ): OrderSummary = OrderSummary(
        orderNumber = orderNumber,
        userId = "user_krisna",
        packageName = "Custom BBQ Rental",
        locationName = "Jl. Abdul Gani Atas No. 18, Batu",
        pickupAddress = "Jl. Abdul Gani Atas No. 18, Batu",
        orderDate = "2026-12-06",
        rentalStartDate = "2026-12-06",
        rentalDurationDays = 1,
        deliverySchedule = "2026-12-06, 09:00 - 11:00",
        pickupSchedule = "2026-12-06, 19:00 - 21:00",
        participantCount = 4,
        totalBaraboxPayment = 320_000,
        estimatedVenueCost = 0,
        paymentMethod = PaymentMethod.QRIS,
        paymentStatus = OrderPaymentStatus.FULLY_PAID,
        currentStatus = status,
        isActive = status.isActiveStatus
    )

    @Test
    fun cleanReturnRestoresUsableStockAndCompletesOrder() {
        val repo = BaraboxRepository()
        val grillBefore = repo.getEquipmentById("eq_grill_set")!!
        val chairBefore = repo.getEquipmentById("eq_folding_chair")!!

        // Reserve equipment first so availableStock drops below totalStock
        assertTrue(repo.reserveEquipmentStock(mapOf("eq_grill_set" to 1, "eq_folding_chair" to 4)))
        assertEquals(grillBefore.availableStock - 1, repo.getEquipmentById("eq_grill_set")!!.availableStock)
        assertEquals(chairBefore.availableStock - 4, repo.getEquipmentById("eq_folding_chair")!!.availableStock)

        val order = createOrderInStatus("BBX-RET-CLEAN", OrderStatusStep.EQUIPMENT_COLLECTED)
        repo.addOrder(order)

        val (ok, message) = repo.completeEquipmentReturnInspection(
            orderNumber = "BBX-RET-CLEAN",
            items = listOf(
                ReturnedEquipmentItem(
                    equipmentId = "eq_grill_set",
                    equipmentName = "Portable BBQ Grill Set",
                    expectedQuantity = 1,
                    returnedUsableQuantity = 1,
                    condition = EquipmentCondition.GOOD
                ),
                ReturnedEquipmentItem(
                    equipmentId = "eq_folding_chair",
                    equipmentName = "Folding Camping Chair",
                    expectedQuantity = 4,
                    returnedUsableQuantity = 4,
                    condition = EquipmentCondition.GOOD
                )
            ),
            inspectionNotes = "All items cleaned and verified complete.",
            staffResponsible = "Staff Reza",
            inspectedAt = "2026-12-06 20:15",
            issuesHandled = true
        )

        assertTrue(ok)
        assertNull(message)
        assertEquals(grillBefore.availableStock, repo.getEquipmentById("eq_grill_set")!!.availableStock)
        assertEquals(chairBefore.availableStock, repo.getEquipmentById("eq_folding_chair")!!.availableStock)

        val updatedOrder = repo.getOrderByNumber("BBX-RET-CLEAN")!!
        assertEquals(OrderStatusStep.COMPLETED, updatedOrder.currentStatus)
        assertFalse(updatedOrder.isActive)

        val record = repo.getReturnRecord("BBX-RET-CLEAN")
        assertNotNull(record)
        assertTrue(record!!.inventoryRestored)
        assertEquals(ReturnInspectionStatus.COMPLETED, record.inspectionStatus)
        assertEquals(0, record.totalDamaged)
        assertEquals(0, record.totalMissing)
    }

    @Test
    fun orderCannotCompleteSimplyBecausePickupWasScheduled() {
        val repo = BaraboxRepository()
        val grillBefore = repo.getEquipmentById("eq_grill_set")!!
        assertTrue(repo.reserveEquipmentStock(mapOf("eq_grill_set" to 1)))

        val order = createOrderInStatus("BBX-RET-EARLY", OrderStatusStep.PICKUP_SCHEDULED)
        repo.addOrder(order)

        val (ok, message) = repo.completeEquipmentReturnInspection(
            orderNumber = "BBX-RET-EARLY",
            items = listOf(
                ReturnedEquipmentItem(
                    equipmentId = "eq_grill_set",
                    equipmentName = "Portable BBQ Grill Set",
                    expectedQuantity = 1,
                    returnedUsableQuantity = 1
                )
            ),
            inspectionNotes = "Premature attempt",
            staffResponsible = "Staff Reza",
            inspectedAt = "2026-12-06 18:00",
            issuesHandled = true
        )

        assertFalse(ok)
        assertNotNull(message)
        assertEquals(OrderStatusStep.PICKUP_SCHEDULED, repo.getOrderByNumber("BBX-RET-EARLY")!!.currentStatus)
        assertEquals(grillBefore.availableStock - 1, repo.getEquipmentById("eq_grill_set")!!.availableStock)
    }

    @Test
    fun damagedAndMissingEquipmentAreExcludedFromAvailableStockAndHoldCompletionUntilHandled() {
        val repo = BaraboxRepository()
        val chairBefore = repo.getEquipmentById("eq_folding_chair")!!
        assertTrue(repo.reserveEquipmentStock(mapOf("eq_folding_chair" to 4)))
        val stockAfterReserve = chairBefore.availableStock - 4

        val order = createOrderInStatus("BBX-RET-ISSUE", OrderStatusStep.EQUIPMENT_COLLECTED)
        repo.addOrder(order)

        // 2 usable, 1 damaged (needs repair), 1 missing -> only 2 should return to availableStock
        val (ok, message) = repo.completeEquipmentReturnInspection(
            orderNumber = "BBX-RET-ISSUE",
            items = listOf(
                ReturnedEquipmentItem(
                    equipmentId = "eq_folding_chair",
                    equipmentName = "Folding Camping Chair",
                    expectedQuantity = 4,
                    returnedUsableQuantity = 2,
                    damagedQuantity = 1,
                    missingQuantity = 1,
                    condition = EquipmentCondition.DAMAGED,
                    itemNotes = "1 chair frame bent, 1 chair missing"
                )
            ),
            inspectionNotes = "Awaiting customer confirmation on damaged & missing chairs.",
            staffResponsible = "Staff Andi",
            inspectedAt = "2026-12-06 21:00",
            issuesHandled = false
        )

        assertTrue(ok)
        assertNotNull(message)
        // Only the 2 usable chairs are returned to available stock
        assertEquals(stockAfterReserve + 2, repo.getEquipmentById("eq_folding_chair")!!.availableStock)

        val updatedOrder = repo.getOrderByNumber("BBX-RET-ISSUE")!!
        assertEquals(OrderStatusStep.INSPECTION, updatedOrder.currentStatus)
        assertTrue(updatedOrder.isActive)

        val record = repo.getReturnRecord("BBX-RET-ISSUE")!!
        assertEquals(ReturnInspectionStatus.IN_INSPECTION, record.inspectionStatus)
        assertEquals(2, record.totalUsableReturned)
        assertEquals(1, record.totalDamaged)
        assertEquals(1, record.totalMissing)
        assertTrue(record.hasIssues)
        assertFalse(record.issuesHandled)
    }

    @Test
    fun duplicateInventoryReturnIsPrevented() {
        val repo = BaraboxRepository()
        val grillBefore = repo.getEquipmentById("eq_grill_set")!!
        assertTrue(repo.reserveEquipmentStock(mapOf("eq_grill_set" to 2)))

        val order = createOrderInStatus("BBX-RET-DUP", OrderStatusStep.INSPECTION)
        repo.addOrder(order)

        val items = listOf(
            ReturnedEquipmentItem(
                equipmentId = "eq_grill_set",
                equipmentName = "Portable BBQ Grill Set",
                expectedQuantity = 2,
                returnedUsableQuantity = 1,
                damagedQuantity = 1,
                condition = EquipmentCondition.DAMAGED
            )
        )

        val (firstOk, _) = repo.completeEquipmentReturnInspection(
            orderNumber = "BBX-RET-DUP",
            items = items,
            inspectionNotes = "First inspection",
            staffResponsible = "Staff Andi",
            inspectedAt = "2026-12-06 20:30",
            issuesHandled = false
        )
        assertTrue(firstOk)
        val stockAfterFirst = repo.getEquipmentById("eq_grill_set")!!.availableStock
        assertEquals(grillBefore.availableStock - 1, stockAfterFirst)

        // Second submission on same order must be blocked so stock is never double-incremented
        val (secondOk, secondMessage) = repo.completeEquipmentReturnInspection(
            orderNumber = "BBX-RET-DUP",
            items = items,
            inspectionNotes = "Duplicate submission",
            staffResponsible = "Staff Andi",
            inspectedAt = "2026-12-06 20:35",
            issuesHandled = true
        )
        assertFalse(secondOk)
        assertNotNull(secondMessage)
        assertEquals(stockAfterFirst, repo.getEquipmentById("eq_grill_set")!!.availableStock)
    }

    @Test
    fun invalidQuantityAccountingIsRejected() {
        val repo = BaraboxRepository()
        val order = createOrderInStatus("BBX-RET-BADQTY", OrderStatusStep.EQUIPMENT_COLLECTED)
        repo.addOrder(order)

        val (ok, message) = repo.completeEquipmentReturnInspection(
            orderNumber = "BBX-RET-BADQTY",
            items = listOf(
                ReturnedEquipmentItem(
                    equipmentId = "eq_grill_set",
                    equipmentName = "Portable BBQ Grill Set",
                    expectedQuantity = 2,
                    returnedUsableQuantity = 1,
                    damagedQuantity = 0,
                    missingQuantity = 0
                )
            ),
            inspectionNotes = "Mismatched count",
            staffResponsible = "Staff Reza",
            inspectedAt = "2026-12-06 20:40",
            issuesHandled = true
        )

        assertFalse(ok)
        assertNotNull(message)
        assertNull(repo.getReturnRecord("BBX-RET-BADQTY"))
        assertEquals(OrderStatusStep.EQUIPMENT_COLLECTED, repo.getOrderByNumber("BBX-RET-BADQTY")!!.currentStatus)
    }
}
