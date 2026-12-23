package dz.ubma.sportsbooking.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.Timestamp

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

    // Timestamps
    @ServerTimestamp
    var createdAt: Timestamp? = null,

    var updatedAt: Timestamp? = null
)

object BookingStatus {
    const val PENDING = "PENDING"
    const val CONFIRMED = "CONFIRMED"
    const val REJECTED = "REJECTED"
    const val CANCELLED = "CANCELLED"
}
