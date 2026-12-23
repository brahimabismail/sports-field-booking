package dz.ubma.sportsbooking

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
}
