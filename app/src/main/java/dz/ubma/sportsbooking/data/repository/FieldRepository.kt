package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Field

class FieldRepository(
    private val firestore: FirebaseFirestore
) {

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
