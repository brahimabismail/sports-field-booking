package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.BookingRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingRulesTest {

    @Test
    fun startHours_followWorkingHours() {
        assertEquals(listOf(9, 10, 11), BookingRules.freeStartHours(9, 12, emptySet()))
    }

    @Test
    fun startHours_excludeBookedHours() {
        assertEquals(listOf(9, 11), BookingRules.freeStartHours(9, 12, setOf(10)))
    }

    @Test
    fun startHours_excludePastHoursOfToday() {
        assertEquals(listOf(11), BookingRules.freeStartHours(9, 12, emptySet(), firstHour = 11))
    }

    @Test
    fun startHours_areEmptyWhenEverythingIsBooked() {
        assertTrue(BookingRules.freeStartHours(9, 11, setOf(9, 10)).isEmpty())
    }

    @Test
    fun duration_isAtMostThreeHours() {
        assertEquals(listOf(1, 2, 3), BookingRules.possibleDurations(9, 23, emptySet()))
    }

    @Test
    fun duration_stopsAtClosingTime() {
        assertEquals(listOf(1, 2), BookingRules.possibleDurations(21, 23, emptySet()))
    }

    @Test
    fun duration_stopsBeforeTheNextBooking() {
        assertEquals(listOf(1), BookingRules.possibleDurations(18, 23, setOf(19)))
    }

    @Test
    fun duration_canEndAtMidnight() {
        assertEquals(listOf(1), BookingRules.possibleDurations(23, 24, emptySet()))
    }
}
