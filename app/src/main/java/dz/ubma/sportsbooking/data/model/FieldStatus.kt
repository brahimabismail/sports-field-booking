package dz.ubma.sportsbooking.data.model

/** Values of the "status" field in the Firestore "fields" collection. */
object FieldStatus {
    const val PENDING = "pending"
    const val ACTIVE = "active"
    const val REJECTED = "rejected"
}

/**
 * Status of a field after its owner edited it. An admin approves again a rejected field,
 * and an active field whose name, location, description or photo changed.
 * The price, the capacity and the hours can change freely (same rule in firestore.rules).
 */
fun Field.statusAfterEdit(original: Field): String {
    val hasImportantChange = name != original.name ||
            location != original.location ||
            latitude != original.latitude ||
            longitude != original.longitude ||
            description != original.description ||
            imageUrl != original.imageUrl

    return when (original.status) {
        FieldStatus.REJECTED -> FieldStatus.PENDING
        FieldStatus.ACTIVE -> if (hasImportantChange) FieldStatus.PENDING else FieldStatus.ACTIVE
        else -> original.status
    }
}

/** Customers see a field only if an admin approved it and its owner is not blocked. */
fun Field.isVisible(): Boolean = status == FieldStatus.ACTIVE && !ownerBlocked
