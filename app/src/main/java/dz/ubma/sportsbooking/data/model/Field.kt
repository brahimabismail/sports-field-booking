
package dz.ubma.sportsbooking.data.model

import com.google.firebase.firestore.DocumentId

data class Field(
    @DocumentId var id: String = "",
    var name: String = "",
    var location: String = "",
    var price: Long = 0,
    var description: String = "",
    var imageUrl: String = "",
    var capacity: Long = 0,
    var ownerId: String = ""
)
