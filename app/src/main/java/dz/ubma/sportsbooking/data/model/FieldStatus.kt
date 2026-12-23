package dz.ubma.sportsbooking.data.model

/** Values of the "status" field in the Firestore "fields" collection. */
object FieldStatus {
    const val PENDING = "pending"
    const val ACTIVE = "active"
    const val REJECTED = "rejected"
}

/** Customers see a field only if an admin approved it and its owner is not blocked. */
fun Field.isVisible(): Boolean = status == FieldStatus.ACTIVE && !ownerBlocked
