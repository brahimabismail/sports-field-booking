package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.OwnerStats
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class OwnerStatsTest {

    private fun booking(date: String, price: Long, status: String = BookingStatus.CONFIRMED) =
        Booking(
            bookingDate = date,
            startHour = 18,
            durationHours = 1,
            totalPrice = price,
            status = status
        )

    @Test
    fun income_countsOnlyAcceptedBookings() {
        val stats = OwnerStats.of(
            listOf(
                booking("2020-05-10", 3000),
                booking("2020-05-11", 2000, BookingStatus.PENDING),
                booking("2020-05-12", 2000, BookingStatus.REJECTED),
                booking("2020-05-13", 2000, BookingStatus.CANCELLED)
            ),
            today = LocalDate.of(2020, 5, 20)
        )
        assertEquals(3000L, stats.totalIncome)
    }

    @Test
    fun monthIncome_countsOnlyTheCurrentMonth() {
        val stats = OwnerStats.of(
            listOf(
                booking("2020-05-31", 3000),
                booking("2020-04-30", 1000),
                booking("2019-05-31", 500)
            ),
            today = LocalDate.of(2020, 5, 20)
        )
        assertEquals(3000L, stats.monthIncome)
        assertEquals(4500L, stats.totalIncome)
    }

    @Test
    fun upcoming_excludesFinishedBookings() {
        val tomorrow = LocalDate.now().plusDays(1).toString()
        val stats = OwnerStats.of(listOf(booking(tomorrow, 1000), booking("2020-05-10", 1000)))

        assertEquals(1, stats.upcomingCount)
    }
}
