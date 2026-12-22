package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FirebaseFirestore

class AdminRepository(
    private val firestore: FirebaseFirestore
) {

    /** Counts the documents of a collection on the server, without downloading them. */
    fun countDocuments(
        collection: String,
        onResult: (Long?, Exception?) -> Unit
    ) {
        firestore.collection(collection)
            .count()
            .get(AggregateSource.SERVER)
            .addOnSuccessListener { result ->
                onResult(result.count, null)
            }
            .addOnFailureListener { exception ->
                onResult(null, exception)
            }
    }
}
