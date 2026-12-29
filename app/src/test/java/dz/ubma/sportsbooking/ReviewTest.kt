package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.canBeReviewed
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTest {

    private fun booking(days: Long, status: String = BookingStatus.CONFIRMED) = Booking(
        bookingDate = LocalDate.now().plusDays(days).toString(),
        startHour = 18,
        durationHours = 1,
        status = status
    )

    @Test
    fun onlyFinishedAcceptedBookings_canBeReviewed() {
        assertTrue(booking(-1).canBeReviewed())
        assertFalse(booking(1).canBeReviewed())
        assertFalse(booking(-1, BookingStatus.PENDING).canBeReviewed())
        assertFalse(booking(-1, BookingStatus.CANCELLED).canBeReviewed())
    }

    @Test
    fun booking_isReviewedOnlyOnce() {
        assertFalse(booking(-1).copy(reviewed = true).canBeReviewed())
    }

    @Test
    fun average_isShownWithOneDecimal() {
        assertEquals("★ 4.5 (2)", ReviewFormat.average(9, 2))
        assertEquals("No reviews yet", ReviewFormat.average(0, 0))
    }

    @Test
    fun stars_areAlwaysFive() {
        assertEquals("★★★★☆", ReviewFormat.stars(4))
        assertEquals("★★★★★", ReviewFormat.stars(5))
    }

    @Test
    fun onlyTheFirstName_isPublic() {
        assertEquals("Ahmed", ReviewFormat.firstName("Ahmed Benali"))
    }
}
