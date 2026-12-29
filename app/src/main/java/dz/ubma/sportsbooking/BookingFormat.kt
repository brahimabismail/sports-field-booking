package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** Texts shared by the booking screens. */
object BookingFormat {

    private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

    /** 8 -> "08:00" */
    fun hour(hour: Int): String = String.format(Locale.US, "%02d:00", hour)

    fun duration(hours: Long): String = if (hours == 1L) "1 hour" else "$hours hours"

    /** "2026-12-25" -> "25 December 2026" */
    fun date(isoDate: String): String = try {
        LocalDate.parse(isoDate).format(dateFormatter)
    } catch (e: DateTimeParseException) {
        isoDate
    }

    /** "25 December 2026  |  18:00 - 20:00" */
    fun dateTime(booking: Booking): String =
        "${date(booking.bookingDate)}  |  ${booking.startTime} - ${booking.endTime}"

    fun statusColor(status: String): Int = when (status) {
        BookingStatus.PENDING -> R.color.color_primary
        BookingStatus.CONFIRMED -> R.color.success_color
        BookingStatus.EXPIRED -> R.color.text_secondary
        else -> R.color.error_color
    }
}
