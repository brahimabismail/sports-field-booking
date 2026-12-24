package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.data.model.isVisible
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
    fun oldFieldsWithoutStatus_areVisible() {
        assertTrue(Field().isVisible())
    }
}
