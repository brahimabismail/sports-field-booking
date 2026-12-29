package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import dz.ubma.sportsbooking.data.model.FieldStatus

class AdminRepository(
    private val firestore: FirebaseFirestore
) {

    /** Counts the documents of a collection on the server, without downloading them. */
    fun countDocuments(
        collection: String,
        onResult: (Long?, Exception?) -> Unit
    ) {
        count(firestore.collection(collection), onResult)
    }

    /** Fields that an admin still has to approve or reject. */
    fun countPendingFields(onResult: (Long?, Exception?) -> Unit) {
        count(
            firestore.collection("fields").whereEqualTo("status", FieldStatus.PENDING),
            onResult
        )
    }

    private fun count(query: Query, onResult: (Long?, Exception?) -> Unit) {
        query.count()
            .get(AggregateSource.SERVER)
            .addOnSuccessListener { result ->
                onResult(result.count, null)
            }
            .addOnFailureListener { exception ->
                onResult(null, exception)
            }
    }
}
