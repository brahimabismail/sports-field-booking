package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.data.model.isVisible
import dz.ubma.sportsbooking.data.model.statusAfterEdit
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

        val newField = hashMapOf<String, Any>(
            "name" to field.name,
            "location" to field.location,
            "price" to field.price,
            "description" to field.description,
            "imageUrl" to field.imageUrl,
            "capacity" to field.capacity,
            "openHour" to field.openHour,
            "closeHour" to field.closeHour,
            "ownerId" to ownerId,
            // An admin has to approve it before customers can see it
            "status" to FieldStatus.PENDING
        )
        newField.putAll(mapPoint(field))

        firestore.collection("fields")
            .add(newField)
            .addOnSuccessListener { document ->
                onResult(document.id, null)
            }
            .addOnFailureListener { exception ->
                onResult(null, exception)
            }
    }


    /** Updates the editable information of a field, and its status if it has to change. */
    fun updateField(
        field: Field,
        original: Field,
        onResult: (Exception?) -> Unit
    ) {
        val changes = mutableMapOf<String, Any>(
            "name" to field.name,
            "location" to field.location,
            "price" to field.price,
            "description" to field.description,
            "imageUrl" to field.imageUrl,
            "capacity" to field.capacity,
            "openHour" to field.openHour,
            "closeHour" to field.closeHour
        )

        changes.putAll(mapPoint(field))

        val status = field.statusAfterEdit(original)
        if (status != original.status) {
            changes["status"] = status
        }

        firestore.collection("fields")
            .document(field.id)
            .update(changes)
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { exception -> onResult(exception) }
    }

    /** The place chosen on the map, or nothing if the owner did not choose one. */
    private fun mapPoint(field: Field): Map<String, Any> {
        val latitude = field.latitude ?: return emptyMap()
        val longitude = field.longitude ?: return emptyMap()

        return mapOf("latitude" to latitude, "longitude" to longitude)
    }

    /** Admin only: approves or rejects a field. */
    fun setStatus(
        fieldId: String,
        status: String,
        onResult: (Exception?) -> Unit
    ) {
        firestore.collection("fields")
            .document(fieldId)
            .update(
                mapOf<String, Any>(
                    "status" to status,
                    "statusChangedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { exception -> onResult(exception) }
    }

    fun deleteField(
        fieldId: String,
        onResult: (Exception?) -> Unit
    ) {
        firestore.collection("fields")
            .document(fieldId)
            .delete()
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { exception -> onResult(exception) }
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

    /** The fields shown to customers. */
    fun listenToFields(
        onResult: (List<Field>?, Exception?) -> Unit
    ): ListenerRegistration {

        return listenToAllFields { fields, error ->
            onResult(fields?.filter { it.isVisible() }, error)
        }
    }

    /** Every field, also the pending and rejected ones (admin). */
    fun listenToAllFields(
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
