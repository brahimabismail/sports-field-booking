package dz.ubma.sportsbooking.data.model

import java.time.LocalDate

/** Numbers of the Owner dashboard, computed from the accepted bookings. */
data class OwnerStats(
    // Price of the accepted bookings of the current month, in DA
    val monthIncome: Long = 0,

    // Price of all the accepted bookings, in DA
    val totalIncome: Long = 0,

    // Accepted bookings that are not finished yet
    val upcomingCount: Int = 0
) {
    companion object {
        fun of(bookings: List<Booking>, today: LocalDate = LocalDate.now()): OwnerStats {
            val accepted = bookings.filter { it.status == BookingStatus.CONFIRMED }

            // "2026-12-24" -> "2026-12"
            val month = today.toString().substring(0, 7)

            return OwnerStats(
                monthIncome = accepted
                    .filter { it.bookingDate.startsWith(month) }
                    .sumOf { it.totalPrice },
                totalIncome = accepted.sumOf { it.totalPrice },
                upcomingCount = accepted.count { it.isUpcoming() }
            )
        }
    }
}
