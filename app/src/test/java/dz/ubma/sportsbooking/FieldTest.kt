package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.data.model.isVisible
import dz.ubma.sportsbooking.data.model.statusAfterEdit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldTest {

    @Test
    fun onlyApprovedFields_areVisible() {
        assertTrue(Field(status = FieldStatus.ACTIVE).isVisible())
        assertFalse(Field(status = FieldStatus.PENDING).isVisible())
        assertFalse(Field(status = FieldStatus.REJECTED).isVisible())
    }

    @Test
    fun fieldsOfBlockedOwner_areHidden() {
        assertFalse(Field(status = FieldStatus.ACTIVE, ownerBlocked = true).isVisible())
    }

    @Test
    fun importantChange_needsNewApproval() {
        val original = Field(name = "Stadium", price = 3000, status = FieldStatus.ACTIVE)

        assertEquals(
            FieldStatus.PENDING,
            original.copy(name = "Other name").statusAfterEdit(original)
        )
        assertEquals(
            FieldStatus.ACTIVE,
            original.copy(price = 3500).statusAfterEdit(original)
        )
    }

    @Test
    fun newPlaceOnTheMap_needsNewApproval() {
        val original = Field(name = "Stadium", status = FieldStatus.ACTIVE)
        val moved = original.copy(latitude = 36.9, longitude = 7.76)

        assertEquals(FieldStatus.PENDING, moved.statusAfterEdit(original))
        assertEquals(FieldStatus.ACTIVE, moved.copy(price = 10).statusAfterEdit(moved))
    }

    @Test
    fun rejectedField_isSentAgainAfterAnyEdit() {
        val original = Field(name = "Stadium", status = FieldStatus.REJECTED)
        assertEquals(FieldStatus.PENDING, original.copy(price = 10).statusAfterEdit(original))
    }

    @Test
    fun oldFieldsWithoutStatus_areVisible() {
        assertTrue(Field().isVisible())
    }
}
