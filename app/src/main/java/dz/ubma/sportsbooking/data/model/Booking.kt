package dz.ubma.sportsbooking.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.Timestamp
import java.time.LocalDate
import java.time.LocalTime

data class Booking(

    @DocumentId
    var id: String = "",

    // Field (copied, so the lists do not need a second request)
    var fieldId: String = "",
    var fieldName: String = "",
    var fieldLocation: String = "",
    var fieldImageUrl: String = "",

    // Booking participants
    var userId: String = "",
    var ownerId: String = "",
    var customerName: String = "",
    var customerEmail: String = "",

    // Booking date and time (whole hours)
    var bookingDate: String = "",
    var startTime: String = "",
    var endTime: String = "",
    var startHour: Long = 0,
    var durationHours: Long = 0,

    // Price of the whole booking, in DA
    var totalPrice: Long = 0,

    // Booking status
    var status: String = BookingStatus.PENDING,

    // Written by the owner when rejecting (optional)
    var rejectionReason: String = "",

    // Written by the owner when cancelling an accepted booking (required).
    // Empty when the customer cancelled.
    var cancellationReason: String = "",

    // True once the customer rated the field
    var reviewed: Boolean = false,

    // Timestamps
    @ServerTimestamp
    var createdAt: Timestamp? = null,

    var updatedAt: Timestamp? = null
)

/** True once the given hour of the booking day is reached. */
private fun Booking.isPast(hour: Long): Boolean {
    // Dates like 2026-12-25 sort correctly as text
    val today = LocalDate.now().toString()

    return bookingDate < today || (bookingDate == today && hour <= LocalTime.now().hour)
}

private fun Booking.isActive(): Boolean =
    status == BookingStatus.PENDING || status == BookingStatus.CONFIRMED

fun Booking.hasStarted(): Boolean = isPast(startHour)

/** A request that can still be answered, or an accepted booking that is not finished yet. */
fun Booking.isUpcoming(): Boolean = when (status) {
    BookingStatus.PENDING -> !hasStarted()
    BookingStatus.CONFIRMED -> !isPast(startHour + durationHours)
    else -> false
}

/** The customer can rate the field once, after an accepted booking is finished. */
fun Booking.canBeReviewed(): Boolean =
    status == BookingStatus.CONFIRMED && isPast(startHour + durationHours) && !reviewed

/** True if the owner, not the customer, cancelled the booking. */
fun Booking.isCancelledByOwner(): Boolean =
    status == BookingStatus.CANCELLED && cancellationReason.isNotBlank()

/** Why the owner rejected or cancelled the booking, or "" */
val Booking.ownerReason: String
    get() = when (status) {
        BookingStatus.REJECTED -> rejectionReason
        BookingStatus.CANCELLED -> cancellationReason
        else -> ""
    }

/** Status shown to the users: a request that nobody answered in time is expired. */
val Booking.shownStatus: String
    get() = if (status == BookingStatus.PENDING && hasStarted()) BookingStatus.EXPIRED else status

fun Booking.canBeCancelled(): Boolean = isActive() && !hasStarted()

/** True if both bookings need the same field at the same hour. */
fun Booking.overlaps(other: Booking): Boolean =
    fieldId == other.fieldId &&
            bookingDate == other.bookingDate &&
            startHour < other.startHour + other.durationHours &&
            other.startHour < startHour + durationHours

object BookingStatus {
    const val PENDING = "PENDING"
    const val CONFIRMED = "CONFIRMED"
    const val REJECTED = "REJECTED"
    const val CANCELLED = "CANCELLED"

    // Only shown on the screen, never saved in Firestore (see shownStatus)
    const val EXPIRED = "EXPIRED"
}
