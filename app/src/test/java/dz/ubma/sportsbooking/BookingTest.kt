package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.canBeCancelled
import dz.ubma.sportsbooking.data.model.hasStarted
import dz.ubma.sportsbooking.data.model.isCancelledByOwner
import dz.ubma.sportsbooking.data.model.isUpcoming
import dz.ubma.sportsbooking.data.model.overlaps
import dz.ubma.sportsbooking.data.model.ownerReason
import dz.ubma.sportsbooking.data.model.shownStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingTest {

    private val tomorrow = LocalDate.now().plusDays(1).toString()
    private val yesterday = LocalDate.now().minusDays(1).toString()

    private fun booking(
        start: Long = 18,
        duration: Long = 2,
        date: String = tomorrow,
        status: String = BookingStatus.PENDING,
        fieldId: String = "field"
    ) = Booking(
        fieldId = fieldId,
        bookingDate = date,
        startHour = start,
        durationHours = duration,
        status = status
    )

    @Test
    fun overlap_whenHoursAreShared() {
        assertTrue(booking(18, 2).overlaps(booking(19, 1)))
        assertTrue(booking(19, 1).overlaps(booking(18, 2)))
    }

    @Test
    fun noOverlap_whenOneStartsAtTheEndOfTheOther() {
        assertFalse(booking(18, 2).overlaps(booking(20, 1)))
    }

    @Test
    fun noOverlap_onAnotherDayOrField() {
        assertFalse(booking().overlaps(booking(date = yesterday)))
        assertFalse(booking().overlaps(booking(fieldId = "other")))
    }

    @Test
    fun futureRequest_isUpcomingAndCanBeCancelled() {
        assertTrue(booking().isUpcoming())
        assertTrue(booking().canBeCancelled())
        assertTrue(booking(status = BookingStatus.CONFIRMED).canBeCancelled())
    }

    @Test
    fun closedBooking_cannotBeCancelled() {
        assertFalse(booking(status = BookingStatus.REJECTED).canBeCancelled())
        assertFalse(booking(status = BookingStatus.CANCELLED).isUpcoming())
    }

    @Test
    fun pastBooking_hasStartedAndCannotBeCancelled() {
        val past = booking(date = yesterday, status = BookingStatus.CONFIRMED)

        assertTrue(past.hasStarted())
        assertFalse(past.isUpcoming())
        assertFalse(past.canBeCancelled())
    }

    @Test
    fun ownerReason_dependsOnTheStatus() {
        val rejected = booking(status = BookingStatus.REJECTED).copy(rejectionReason = "Closed")
        val cancelled = booking(status = BookingStatus.CANCELLED).copy(cancellationReason = "Rain")

        assertEquals("Closed", rejected.ownerReason)
        assertEquals("Rain", cancelled.ownerReason)
        assertTrue(cancelled.isCancelledByOwner())
    }

    @Test
    fun cancellationWithoutReason_isFromTheCustomer() {
        val cancelled = booking(status = BookingStatus.CANCELLED)

        assertFalse(cancelled.isCancelledByOwner())
        assertEquals("", cancelled.ownerReason)
    }

    @Test
    fun unansweredRequest_isShownAsExpired() {
        assertEquals(BookingStatus.EXPIRED, booking(date = yesterday).shownStatus)
        assertEquals(BookingStatus.PENDING, booking().shownStatus)
        assertFalse(booking(date = yesterday).isUpcoming())
    }

    @Test
    fun acceptedBooking_neverExpires() {
        val past = booking(date = yesterday, status = BookingStatus.CONFIRMED)
        assertEquals(BookingStatus.CONFIRMED, past.shownStatus)
    }

    @Test
    fun texts_areFormatted() {
        assertEquals("08:00", BookingFormat.hour(8))
        assertEquals("1 hour", BookingFormat.duration(1))
        assertEquals("3 hours", BookingFormat.duration(3))
        assertEquals("25 December 2026", BookingFormat.date("2026-12-25"))
    }
}
