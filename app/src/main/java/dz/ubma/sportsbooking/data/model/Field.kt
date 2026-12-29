
package dz.ubma.sportsbooking.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class Field(
    @DocumentId var id: String = "",
    var name: String = "",
    var location: String = "",
    var price: Long = 0,
    var description: String = "",
    var imageUrl: String = "",
    var capacity: Long = 0,
    var ownerId: String = "",

    // Working hours, set by the owner: open from 8 to 23 = last booking ends at 23:00
    var openHour: Long = DEFAULT_OPEN_HOUR,
    var closeHour: Long = DEFAULT_CLOSE_HOUR,

    // Exact place chosen on the map by the owner (optional)
    var latitude: Double? = null,
    var longitude: Double? = null,

    // Updated with each review: average = ratingSum / ratingCount
    var ratingSum: Long = 0,
    var ratingCount: Long = 0,

    // Changed by an admin. Fields without a status existed before approvals: they are active
    var status: String = FieldStatus.ACTIVE,
    var ownerBlocked: Boolean = false,

    // Last time an admin approved or rejected the field
    var statusChangedAt: Timestamp? = null
) {
    companion object {
        // Also used for fields created before working hours existed (see firestore.rules)
        const val DEFAULT_OPEN_HOUR = 8L
        const val DEFAULT_CLOSE_HOUR = 23L
    }
}
