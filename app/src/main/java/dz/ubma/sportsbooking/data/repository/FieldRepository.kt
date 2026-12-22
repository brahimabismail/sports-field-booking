package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Field
import com.google.firebase.auth.FirebaseAuth

class FieldRepository(
    private val firestore: FirebaseFirestore
) {

    fun addField(
        field: Field,
        onResult: (String?, Exception?) -> Unit
    ) {
        val ownerId = FirebaseAuth.getInstance().currentUser?.uid

        if (ownerId.isNullOrBlank()) {
            onResult(null, IllegalStateException("You must be logged in."))
            return
        }

        if (
            field.name.isBlank() ||
            field.location.isBlank() ||
            field.price <= 0 ||
            field.capacity <= 0
        ) {
            onResult(null, IllegalArgumentException("Invalid field information."))
            return
        }

        val newField = hashMapOf(
            "name" to field.name,
            "location" to field.location,
            "price" to field.price,
            "description" to field.description,
            "imageUrl" to field.imageUrl,
            "capacity" to field.capacity,
            "ownerId" to ownerId,
            "status" to "active"
        )

        firestore.collection("fields")
            .add(newField)
            .addOnSuccessListener { document ->
                onResult(document.id, null)
            }
            .addOnFailureListener { exception ->
                onResult(null, exception)
            }
    }


    /** Realtime list of the fields that belong to one owner, sorted by name. */
    fun listenToOwnerFields(
        ownerId: String,
        onResult: (List<Field>?, Exception?) -> Unit
    ): ListenerRegistration {

        return firestore.collection("fields")
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                // Sorted here, so Firestore does not need a composite index
                val fields = snapshot?.toObjects(Field::class.java).orEmpty()
                    .sortedBy { it.name.lowercase() }

                onResult(fields, null)
            }
    }

    fun listenToFields(
        onResult: (List<Field>?, Exception?) -> Unit
    ): ListenerRegistration {

        return firestore.collection("fields")
            .orderBy("name")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                val fields = snapshot?.toObjects(Field::class.java).orEmpty()

                onResult(fields, null)
            }
    }
}
