package dz.ubma.sportsbooking.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.Timestamp

data class Booking(

    @DocumentId
    var id: String = "",

    // Booking participants
    var fieldId: String = "",
    var fieldName: String = "",
    var userId: String = "",
    var ownerId: String = "",

    // Booking date and time
    var bookingDate: String = "",
    var startTime: String = "",
    var endTime: String = "",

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
