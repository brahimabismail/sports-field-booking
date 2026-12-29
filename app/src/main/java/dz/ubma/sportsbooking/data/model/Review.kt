package dz.ubma.sportsbooking.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Rating of a field after a finished booking. The document id is the id of the booking,
 * so a booking can never be rated twice.
 */
data class Review(
    @DocumentId
    var id: String = "",
    var fieldId: String = "",
    var fieldName: String = "",
    var ownerId: String = "",

    // Only the first name, because every user can read the reviews
    var customerName: String = "",

    // 1 to 5 stars
    var rating: Long = 0,
    var comment: String = "",
    var createdAt: Timestamp? = null
)
